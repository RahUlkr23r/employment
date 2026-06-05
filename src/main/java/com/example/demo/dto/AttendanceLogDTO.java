package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AttendanceLogDTO(
    UUID id,
    UUID workerId,
    String workerName,
    UUID siteId,
    String siteName,
    LocalDateTime clockIn,
    LocalDateTime clockOut,
    BigDecimal totalHoursWorked,
    BigDecimal overtimeHours,
    boolean flagged
) {}
