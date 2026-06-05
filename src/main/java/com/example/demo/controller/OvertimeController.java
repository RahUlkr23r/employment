package com.example.demo.controller;

import com.example.demo.dto.OvertimeSummaryDTO;
import com.example.demo.dto.SettlementResponseDTO;
import com.example.demo.service.OvertimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/overtime")
@RequiredArgsConstructor
public class OvertimeController {

    private final OvertimeService overtimeService;

    @GetMapping("/summary/{workerId}")
    public ResponseEntity<OvertimeSummaryDTO> getSummary(
            @PathVariable UUID workerId,
            @RequestParam String month) {
        return ResponseEntity.ok(overtimeService.getSummary(workerId, month));
    }

    @PostMapping("/settle/{workerId}")
    public ResponseEntity<SettlementResponseDTO> settle(
            @PathVariable UUID workerId,
            @RequestParam String month) {
        return ResponseEntity.ok(overtimeService.settle(workerId, month));
    }
}
