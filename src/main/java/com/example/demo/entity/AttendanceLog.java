package com.example.demo.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "attendance_logs", indexes = {
        @Index(name = "idx_attendance_worker_clockin", columnList = "worker_id, clock_in"),
        @Index(name = "idx_attendance_clockout", columnList = "clock_out")
})
@Check(constraints = "clock_out IS NULL OR clock_out > clock_in")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id", nullable = false)
    private Worker worker;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = false)
    private Site site;

    @NotNull
    @Column(name = "clock_in", nullable = false)
    private LocalDateTime clockIn;

    @Column(name = "clock_out")
    private LocalDateTime clockOut;

    @Column(precision = 5, scale = 2)
    private BigDecimal totalHoursWorked;

    @Column(precision = 5, scale = 2)
    private BigDecimal overtimeHours;

    @Column(nullable = false)
    @Builder.Default
    private boolean flagged = false;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
