package com.example.demo.dto;

import java.util.UUID;

public record ClockInRequest(UUID workerId, UUID siteId) {}
