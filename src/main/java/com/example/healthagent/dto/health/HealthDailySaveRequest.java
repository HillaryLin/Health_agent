package com.example.healthagent.dto.health;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class HealthDailySaveRequest {

    @NotNull(message = "userId cannot be null")
    private Long userId;
    @NotNull(message = "recordDate cannot be null")
    private LocalDate recordDate;
    @DecimalMin(value = "0.0", message = "sleepHours cannot be negative")
    private BigDecimal sleepHours;
    @DecimalMin(value = "0.0", message = "deepSleepHours cannot be negative")
    private BigDecimal deepSleepHours;
    @Min(value = 0, message = "steps cannot be negative")
    private Integer steps;
    @Min(value = 0, message = "activityMinutes cannot be negative")
    private Integer activityMinutes;
    @Min(value = 0, message = "restingHeartRate cannot be negative")
    private Integer restingHeartRate;
    @Min(value = 0, message = "avgHeartRate cannot be negative")
    private Integer avgHeartRate;
    @Min(value = 0, message = "maxHeartRate cannot be negative")
    private Integer maxHeartRate;
    @Min(value = 0, message = "minHeartRate cannot be negative")
    private Integer minHeartRate;
    @DecimalMin(value = "0.0", message = "avgSpo2 cannot be negative")
    private BigDecimal avgSpo2;
    @DecimalMin(value = "0.0", message = "minSpo2 cannot be negative")
    private BigDecimal minSpo2;
    @Min(value = 0, message = "systolicBp cannot be negative")
    private Integer systolicBp;
    @Min(value = 0, message = "diastolicBp cannot be negative")
    private Integer diastolicBp;
    private String source;
}
