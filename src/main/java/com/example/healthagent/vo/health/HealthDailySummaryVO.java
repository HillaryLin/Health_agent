package com.example.healthagent.vo.health;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Data;

@Data
public class HealthDailySummaryVO {

    private LocalDate recordDate;
    private BigDecimal sleepHours;
    private BigDecimal deepSleepHours;
    private Integer steps;
    private Integer activityMinutes;
    private Integer restingHeartRate;
    private Integer avgHeartRate;
    private Integer maxHeartRate;
    private Integer minHeartRate;
    private BigDecimal avgSpo2;
    private BigDecimal minSpo2;
}
