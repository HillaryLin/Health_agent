package com.example.healthagent.dto.health;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class HealthMetricQueryRequest {

    @NotNull(message = "userId cannot be null")
    private Long userId;
    private String metricType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
