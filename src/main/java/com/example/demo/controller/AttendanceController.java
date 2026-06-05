package com.example.demo.controller;

import com.example.demo.dto.AttendanceLogDTO;
import com.example.demo.dto.ClockInRequest;
import com.example.demo.dto.ClockOutRequest;
import com.example.demo.entity.AttendanceLog;
import com.example.demo.mapper.AttendanceMapper;
import com.example.demo.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AttendanceMapper attendanceMapper;

    @PostMapping("/clock-in")
    public ResponseEntity<AttendanceLogDTO> clockIn(@RequestBody ClockInRequest request) {
        AttendanceLog log = attendanceService.clockIn(request.workerId(), request.siteId());
        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceMapper.toDto(log));
    }

    @PostMapping("/clock-out")
    public ResponseEntity<AttendanceLogDTO> clockOut(@RequestBody ClockOutRequest request) {
        AttendanceLog log = attendanceService.clockOut(request.workerId());
        return ResponseEntity.ok(attendanceMapper.toDto(log));
    }

    @GetMapping("/active")
    public ResponseEntity<java.util.List<com.example.demo.dto.ActiveWorkerDTO>> getActiveWorkers() {
        return ResponseEntity.ok(attendanceService.getActiveWorkers());
    }

    @GetMapping("/log")
    public ResponseEntity<com.example.demo.dto.PagedResponse<AttendanceLogDTO>> getAttendanceLog(
            @RequestParam java.util.UUID workerId,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate from,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        int pageSize = Math.min(size, 100);
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, pageSize);
        org.springframework.data.domain.Page<AttendanceLog> logPage = attendanceService.getAttendanceLog(workerId, from, to, pageable);
        
        java.util.List<AttendanceLogDTO> content = logPage.getContent().stream()
                .map(attendanceMapper::toDto)
                .toList();
                
        com.example.demo.dto.PagedResponse<AttendanceLogDTO> response = new com.example.demo.dto.PagedResponse<>(
                content,
                logPage.getNumber(),
                logPage.getTotalPages(),
                logPage.getTotalElements(),
                logPage.getSize()
        );
        return ResponseEntity.ok(response);
    }
}
