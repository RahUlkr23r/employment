package com.example.demo.service;

import com.example.demo.client.MinimumWageClient;
import com.example.demo.dto.OvertimeEntryDTO;
import com.example.demo.dto.OvertimeSummaryDTO;
import com.example.demo.dto.SettlementResponseDTO;
import com.example.demo.entity.OvertimeEntry;
import com.example.demo.event.OvertimeSettledEvent;
import com.example.demo.exception.CannotSettleCurrentMonthException;
import com.example.demo.repository.OvertimeEntryRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OvertimeService {

    private final OvertimeEntryRepository overtimeEntryRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final MinimumWageClient minimumWageClient;
    private final OvertimeCalculationService overtimeCalculationService;

    public OvertimeSummaryDTO getSummary(UUID workerId, String monthStr) {
        YearMonth yearMonth = YearMonth.parse(monthStr);
        LocalDate startOfMonth = yearMonth.atDay(1);
        LocalDate endOfMonth = yearMonth.atEndOfMonth();

        BigDecimal externalRate = minimumWageClient.fetchMinimumWageRate();

        return overtimeCalculationService.calculateSummary(workerId, monthStr, startOfMonth, endOfMonth, externalRate);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SettlementResponseDTO settle(UUID workerId, String monthStr) {
        YearMonth yearMonth = YearMonth.parse(monthStr);
        YearMonth currentMonth = YearMonth.now();

        if (yearMonth.equals(currentMonth) || yearMonth.isAfter(currentMonth)) {
            throw new CannotSettleCurrentMonthException("Cannot settle overtime for current or future months");
        }

        LocalDate startOfMonth = yearMonth.atDay(1);
        LocalDate endOfMonth = yearMonth.atEndOfMonth();

        List<OvertimeEntry> pendingEntries = overtimeEntryRepository.findPendingByWorkerAndMonth(workerId, startOfMonth, endOfMonth);
        if (pendingEntries.isEmpty()) {
            throw new EntityNotFoundException("No pending overtime entries found for settlement");
        }

        LocalDateTime monthParam = startOfMonth.atStartOfDay();
        int updatedCount = overtimeEntryRepository.settleOvertimeEntries(workerId, monthParam, LocalDateTime.now());

        BigDecimal totalAmount = pendingEntries.stream()
                .map(OvertimeEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        eventPublisher.publishEvent(new OvertimeSettledEvent(workerId, monthStr, totalAmount));

        return new SettlementResponseDTO(workerId, monthStr, updatedCount, totalAmount);
    }
}
