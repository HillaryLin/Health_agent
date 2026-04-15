package com.example.healthagent.dto.health;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class HealthMetricSaveRequest {

    @NotNull(message = "userId cannot be null")
    private Long userId;
    @NotBlank(message = "metricType cannot be blank")
    private String metricType;
    @NotNull(message = "recordTime cannot be null")
    private LocalDateTime recordTime;
    @NotNull(message = "metricValue cannot be null")
    @DecimalMin(value = "0.0", message = "metricValue cannot be negative")
    private BigDecimal metricValue;
    private String source;
}
