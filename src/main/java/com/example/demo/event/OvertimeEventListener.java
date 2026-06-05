package com.example.demo.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class OvertimeEventListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleOvertimeSettledEvent(OvertimeSettledEvent event) {
        try {
            log.info("SMS sent to worker {}: Your {} overtime of ₹{} has been settled", 
                     event.workerId(), event.month(), event.totalAmount());
        } catch (Exception e) {
            log.error("Failed to send SMS for worker {}", event.workerId(), e);
        }
    }
}
