package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OvertimeEntryDTO(
    LocalDate date,
    BigDecimal overtimeHours,
    BigDecimal rate,
    BigDecimal amount,
    String status
) {}
