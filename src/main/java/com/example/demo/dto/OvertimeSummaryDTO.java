package com.example.demo.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OvertimeSummaryDTO(
    UUID workerId,
    String month,
    BigDecimal totalOvertimeHours,
    BigDecimal totalPayoutAmount,
    String settlementStatus,
    List<OvertimeEntryDTO> breakdown
) {}
