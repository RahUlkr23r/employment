package com.example.demo.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SettlementResponseDTO(
    UUID workerId,
    String month,
    int settledEntries,
    BigDecimal totalAmount
) {}
