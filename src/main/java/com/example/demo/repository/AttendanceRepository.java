package com.example.demo.repository;

import com.example.demo.entity.AttendanceLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttendanceRepository extends JpaRepository<AttendanceLog, UUID> {
    
    Optional<AttendanceLog> findFirstByWorkerIdAndClockOutIsNullOrderByClockInDesc(UUID workerId);

    @Query("SELECT a FROM AttendanceLog a JOIN FETCH a.worker w JOIN FETCH a.site s WHERE w.id = :workerId AND a.clockIn >= :from AND a.clockIn <= :to")
    Page<AttendanceLog> findByWorkerAndDateRange(@Param("workerId") UUID workerId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);
}
