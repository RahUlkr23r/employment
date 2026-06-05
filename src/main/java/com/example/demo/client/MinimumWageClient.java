package com.example.demo.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Duration;

@Component
@Slf4j
public class MinimumWageClient {

    private final RestTemplate restTemplate;

    public MinimumWageClient(RestTemplateBuilder restTemplateBuilder) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(3))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
    }

    public BigDecimal fetchMinimumWageRate() {
        try {
            // Stubbed API URL for external minimum wage check
            String url = "https://api.example.com/minimum-wage";
            // return restTemplate.getForObject(url, BigDecimal.class);
            return BigDecimal.valueOf(500.00); // hardcoded for stub
        } catch (Exception e) {
            log.warn("Failed to fetch minimum wage from external API, using fallback", e);
            return BigDecimal.valueOf(500.00);
        }
    }
}
