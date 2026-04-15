package com.example.healthagent.vo.health;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class HealthMetricRecordVO {

    private String metricType;
    private LocalDateTime recordTime;
    private BigDecimal metricValue;
}
