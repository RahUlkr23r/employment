package com.example.demo.service;

import com.example.demo.entity.*;
import com.example.demo.exception.DuplicateClockInException;
import com.example.demo.exception.WorkerNotClockedInException;
import com.example.demo.repository.AttendanceRepository;
import com.example.demo.repository.OvertimeEntryRepository;
import com.example.demo.repository.SiteRepository;
import com.example.demo.repository.WorkerRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final WorkerRepository workerRepository;
    private final SiteRepository siteRepository;
    private final OvertimeEntryRepository overtimeEntryRepository;

    @Transactional
    public AttendanceLog clockIn(UUID workerId, UUID siteId) {
        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> new EntityNotFoundException("Worker not found"));
        if (!worker.isActive()) {
            throw new IllegalArgumentException("Worker is inactive");
        }

        Site site = siteRepository.findById(siteId)
                .orElseThrow(() -> new EntityNotFoundException("Site not found"));
        if (!site.isActive()) {
            throw new IllegalArgumentException("Site is inactive");
        }

        Optional<AttendanceLog> activeLog = attendanceRepository.findFirstByWorkerIdAndClockOutIsNullOrderByClockInDesc(workerId);
        if (activeLog.isPresent()) {
            throw new DuplicateClockInException("Worker is already clocked in");
        }

        AttendanceLog log = AttendanceLog.builder()
                .worker(worker)
                .site(site)
                .clockIn(LocalDateTime.now())
                .build();

        return attendanceRepository.save(log);
    }

    @Transactional
    public AttendanceLog clockOut(UUID workerId) {
        AttendanceLog log = attendanceRepository.findFirstByWorkerIdAndClockOutIsNullOrderByClockInDesc(workerId)
                .orElseThrow(() -> new WorkerNotClockedInException("Worker is not clocked in"));

        log.setClockOut(LocalDateTime.now());
        
        long minutesWorked = Duration.between(log.getClockIn(), log.getClockOut()).toMinutes();
        BigDecimal totalHoursWorked = BigDecimal.valueOf(minutesWorked).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        log.setTotalHoursWorked(totalHoursWorked);

        if (totalHoursWorked.compareTo(BigDecimal.valueOf(16)) > 0) {
            log.setFlagged(true);
        }

        BigDecimal overtimeHours = BigDecimal.ZERO;
        if (totalHoursWorked.compareTo(BigDecimal.valueOf(8)) > 0) {
            overtimeHours = totalHoursWorked.subtract(BigDecimal.valueOf(8));
        }

        if (overtimeHours.compareTo(BigDecimal.ZERO) > 0) {
            LocalDate today = LocalDate.now();
            YearMonth yearMonth = YearMonth.from(today);
            LocalDate startOfMonth = yearMonth.atDay(1);
            LocalDate endOfMonth = yearMonth.atEndOfMonth();

            BigDecimal existingOt = overtimeEntryRepository.sumOvertimeHoursByWorkerAndMonth(workerId, startOfMonth, endOfMonth);
            BigDecimal remainingOtCapacity = BigDecimal.valueOf(60).subtract(existingOt);

            if (remainingOtCapacity.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal actualOt = overtimeHours.min(remainingOtCapacity);
                log.setOvertimeHours(actualOt);
                createOvertimeEntries(log.getWorker(), log, today, actualOt);
            } else {
                log.setOvertimeHours(BigDecimal.ZERO);
            }
        } else {
            log.setOvertimeHours(BigDecimal.ZERO);
        }

        return attendanceRepository.save(log);
    }

    private void createOvertimeEntries(Worker worker, AttendanceLog log, LocalDate date, BigDecimal overtimeHours) {
        BigDecimal baseRate = worker.getDailyWageRate().divide(BigDecimal.valueOf(8), 2, RoundingMode.HALF_UP);

        BigDecimal firstBracketLimit = BigDecimal.valueOf(2);
        BigDecimal firstBracketHours = overtimeHours.min(firstBracketLimit);
        
        if (firstBracketHours.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal amount = firstBracketHours.multiply(BigDecimal.valueOf(1.5)).multiply(baseRate).setScale(2, RoundingMode.HALF_UP);
            OvertimeEntry entry1 = OvertimeEntry.builder()
                    .worker(worker)
                    .attendanceLog(log)
                    .date(date)
                    .overtimeHours(firstBracketHours)
                    .overtimeRate(BigDecimal.valueOf(1.5))
                    .amount(amount)
                    .settlementStatus(SettlementStatus.PENDING)
                    .build();
            overtimeEntryRepository.save(entry1);
        }

        BigDecimal secondBracketHours = overtimeHours.subtract(firstBracketLimit);
        if (secondBracketHours.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal amount = secondBracketHours.multiply(BigDecimal.valueOf(2.0)).multiply(baseRate).setScale(2, RoundingMode.HALF_UP);
            OvertimeEntry entry2 = OvertimeEntry.builder()
                    .worker(worker)
                    .attendanceLog(log)
                    .date(date)
                    .overtimeHours(secondBracketHours)
                    .overtimeRate(BigDecimal.valueOf(2.0))
                    .amount(amount)
                    .settlementStatus(SettlementStatus.PENDING)
                    .build();
            overtimeEntryRepository.save(entry2);
        }
    }
}
