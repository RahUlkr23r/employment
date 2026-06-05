package com.example.demo.service;

import com.example.demo.entity.Worker;
import com.example.demo.repository.WorkerRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkerService {

    private final WorkerRepository workerRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final String ACTIVE_WORKERS_KEY = "active_workers";

    @Transactional
    public Worker updateWorker(UUID id, Worker updatedWorker) {
        Worker worker = workerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Worker not found"));
        
        worker.setName(updatedWorker.getName());
        worker.setDesignation(updatedWorker.getDesignation());
        worker.setDailyWageRate(updatedWorker.getDailyWageRate());
        
        Worker savedWorker = workerRepository.save(worker);
        
        // Evict from active workers cache if present
        try {
            redisTemplate.opsForHash().delete(ACTIVE_WORKERS_KEY, id.toString());
        } catch (Exception e) {
            log.warn("Redis unavailable during updateWorker cache eviction: {}", e.getMessage());
        }
        
        return savedWorker;
    }
}
