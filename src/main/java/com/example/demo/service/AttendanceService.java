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
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final WorkerRepository workerRepository;
    private final SiteRepository siteRepository;
    private final OvertimeEntryRepository overtimeEntryRepository;

    private final org.springframework.data.redis.core.RedisTemplate<String, Object> redisTemplate;
    private static final String ACTIVE_WORKERS_KEY = "active_workers";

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

        Boolean hasActiveClockIn = false;
        try {
            hasActiveClockIn = redisTemplate.opsForHash().hasKey(ACTIVE_WORKERS_KEY, workerId.toString());
        } catch (Exception e) {
            log.warn("Redis unavailable during clockIn: {}", e.getMessage());
            Optional<AttendanceLog> activeLog = attendanceRepository.findFirstByWorkerIdAndClockOutIsNullOrderByClockInDesc(workerId);
            hasActiveClockIn = activeLog.isPresent();
        }

        if (Boolean.TRUE.equals(hasActiveClockIn)) {
            throw new DuplicateClockInException("Worker is already clocked in at Site: " + site.getSiteName());
        }

        AttendanceLog attendanceLog = AttendanceLog.builder()
                .worker(worker)
                .site(site)
                .clockIn(LocalDateTime.now())
                .build();
        
        AttendanceLog savedLog = attendanceRepository.save(attendanceLog);

        com.example.demo.dto.ActiveWorkerDTO activeWorker = new com.example.demo.dto.ActiveWorkerDTO(
                worker.getId(),
                worker.getName(),
                site.getId(),
                site.getSiteName(),
                savedLog.getClockIn(),
                worker.getDesignation().name()
        );
        try {
            redisTemplate.opsForHash().put(ACTIVE_WORKERS_KEY, workerId.toString(), activeWorker);
            redisTemplate.expire(ACTIVE_WORKERS_KEY, Duration.ofHours(16));
        } catch (Exception e) {
            log.warn("Redis unavailable during clockIn save: {}", e.getMessage());
        }

        return savedLog;
    }

    @Transactional
    public AttendanceLog clockOut(UUID workerId) {
        Boolean hasActiveClockIn = true; // Optimistic fallback
        try {
            hasActiveClockIn = redisTemplate.opsForHash().hasKey(ACTIVE_WORKERS_KEY, workerId.toString());
        } catch (Exception e) {
            log.warn("Redis unavailable during clockOut: {}", e.getMessage());
        }

        if (!Boolean.TRUE.equals(hasActiveClockIn)) {
            throw new WorkerNotClockedInException("Worker is not clocked in");
        }

        AttendanceLog attendanceLog = attendanceRepository.findFirstByWorkerIdAndClockOutIsNullOrderByClockInDesc(workerId)
                .orElseThrow(() -> new WorkerNotClockedInException("Worker is not clocked in"));

        attendanceLog.setClockOut(LocalDateTime.now());
        
        long minutesWorked = Duration.between(attendanceLog.getClockIn(), attendanceLog.getClockOut()).toMinutes();
        BigDecimal totalHoursWorked = BigDecimal.valueOf(minutesWorked).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        attendanceLog.setTotalHoursWorked(totalHoursWorked);

        if (totalHoursWorked.compareTo(BigDecimal.valueOf(16)) > 0) {
            attendanceLog.setFlagged(true);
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
                attendanceLog.setOvertimeHours(actualOt);
                createOvertimeEntries(attendanceLog.getWorker(), attendanceLog, today, actualOt);
            } else {
                attendanceLog.setOvertimeHours(BigDecimal.ZERO);
            }
        } else {
            attendanceLog.setOvertimeHours(BigDecimal.ZERO);
        }

        AttendanceLog savedLog = attendanceRepository.save(attendanceLog);
        try {
            redisTemplate.opsForHash().delete(ACTIVE_WORKERS_KEY, workerId.toString());
        } catch (Exception e) {
            log.warn("Redis unavailable during clockOut delete: {}", e.getMessage());
        }
        
        return savedLog;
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

    public java.util.List<com.example.demo.dto.ActiveWorkerDTO> getActiveWorkers() {
        try {
            java.util.Map<Object, Object> rawMap = redisTemplate.opsForHash().entries(ACTIVE_WORKERS_KEY);
            return rawMap.values().stream()
                    .map(v -> (com.example.demo.dto.ActiveWorkerDTO) v)
                    .collect(java.util.stream.Collectors.toList());
        } catch (org.springframework.data.redis.RedisConnectionFailureException e) {
            throw new com.example.demo.exception.CacheUnavailableException("CACHE_UNAVAILABLE");
        }
    }

    public org.springframework.data.domain.Page<AttendanceLog> getAttendanceLog(UUID workerId, LocalDate from, LocalDate to, org.springframework.data.domain.Pageable pageable) {
        LocalDateTime startOfDay = from.atStartOfDay();
        LocalDateTime endOfDay = to.atTime(23, 59, 59, 999999999);
        return attendanceRepository.findByWorkerAndDateRange(workerId, startOfDay, endOfDay, pageable);
    }
}
