package com.example.healthagent.vo.analysis;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class TrendAnalysisVO {

    private String metric;
    private Integer days;
    private String trend;
    private String summary;
    private BigDecimal averageSleepHours;
    private BigDecimal averageDeepSleepHours;
    private Integer insufficientSleepDays;
    private Integer averageRestingHeartRate;
    private Integer averageHeartRate;
    private Integer maxHeartRate;
    private Integer abnormalDays;
    private Integer averageSteps;
    private Integer averageActivityMinutes;
    private Integer lowActivityDays;
    private BigDecimal averageSpo2;
    private BigDecimal minSpo2;
    private Integer lowSpo2Days;
}
