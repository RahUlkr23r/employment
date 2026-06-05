package com.example.demo.event;

import java.math.BigDecimal;
import java.util.UUID;

public record OvertimeSettledEvent(UUID workerId, String month, BigDecimal totalAmount) {}
