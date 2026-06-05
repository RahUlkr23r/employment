package com.example.demo.repository;

import com.example.demo.entity.OvertimeEntry;
import com.example.demo.entity.SettlementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface OvertimeEntryRepository extends JpaRepository<OvertimeEntry, UUID> {
    
    @Query("SELECT COALESCE(SUM(o.overtimeHours), 0) FROM OvertimeEntry o WHERE o.worker.id = :workerId AND o.date >= :startOfMonth AND o.date <= :endOfMonth")
    java.math.BigDecimal sumOvertimeHoursByWorkerAndMonth(@Param("workerId") UUID workerId, @Param("startOfMonth") LocalDate startOfMonth, @Param("endOfMonth") LocalDate endOfMonth);

    @Query("SELECT o FROM OvertimeEntry o JOIN FETCH o.worker JOIN FETCH o.attendanceLog WHERE o.worker.id = :workerId AND o.date >= :startOfMonth AND o.date <= :endOfMonth")
    List<OvertimeEntry> findByWorkerAndMonthWithFetch(@Param("workerId") UUID workerId, @Param("startOfMonth") LocalDate startOfMonth, @Param("endOfMonth") LocalDate endOfMonth);

    @Query("SELECT o FROM OvertimeEntry o WHERE o.worker.id = :workerId AND o.date >= :startOfMonth AND o.date <= :endOfMonth AND o.settlementStatus = 'PENDING'")
    List<OvertimeEntry> findPendingByWorkerAndMonth(@Param("workerId") UUID workerId, @Param("startOfMonth") LocalDate startOfMonth, @Param("endOfMonth") LocalDate endOfMonth);

    @Modifying
    @Query("UPDATE OvertimeEntry o SET o.settlementStatus = 'SETTLED', o.settledAt = :now WHERE o.worker.id = :workerId AND FUNCTION('date_trunc','month',o.date) = :month AND o.settlementStatus = 'PENDING'")
    int settleOvertimeEntries(@Param("workerId") UUID workerId, @Param("month") LocalDateTime month, @Param("now") LocalDateTime now);
}
