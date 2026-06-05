package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;
import java.util.UUID;

public record ActiveWorkerDTO(
    UUID workerId,
    String workerName,
    UUID siteId,
    String siteName,
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    LocalDateTime clockIn,
    String designation
) {}
