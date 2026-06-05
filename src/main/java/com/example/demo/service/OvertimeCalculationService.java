package com.example.demo.service;

import com.example.demo.dto.OvertimeEntryDTO;
import com.example.demo.dto.OvertimeSummaryDTO;
import com.example.demo.entity.OvertimeEntry;
import com.example.demo.entity.SettlementStatus;
import com.example.demo.repository.OvertimeEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OvertimeCalculationService {

    private final OvertimeEntryRepository overtimeEntryRepository;

    @Transactional(readOnly = true)
    public OvertimeSummaryDTO calculateSummary(UUID workerId, String monthStr, LocalDate startOfMonth, LocalDate endOfMonth, BigDecimal externalRate) {
        List<OvertimeEntry> entries = overtimeEntryRepository.findByWorkerAndMonthWithFetch(workerId, startOfMonth, endOfMonth);

        BigDecimal totalHours = entries.stream()
                .map(OvertimeEntry::getOvertimeHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalAmount = entries.stream()
                .map(OvertimeEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String overallStatus = "PENDING";
        if (!entries.isEmpty()) {
            boolean allSettled = entries.stream().allMatch(e -> e.getSettlementStatus() == SettlementStatus.SETTLED);
            boolean anySettled = entries.stream().anyMatch(e -> e.getSettlementStatus() == SettlementStatus.SETTLED);
            if (allSettled) {
                overallStatus = "SETTLED";
            } else if (anySettled) {
                overallStatus = "PARTIAL";
            }
        }

        List<OvertimeEntryDTO> breakdown = entries.stream()
                .map(e -> new OvertimeEntryDTO(
                        e.getDate(),
                        e.getOvertimeHours(),
                        e.getOvertimeRate(),
                        e.getAmount(),
                        e.getSettlementStatus().name()
                ))
                .collect(Collectors.toList());

        return new OvertimeSummaryDTO(workerId, monthStr, totalHours, totalAmount, overallStatus, breakdown);
    }
}
