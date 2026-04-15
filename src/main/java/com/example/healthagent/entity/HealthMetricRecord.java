package com.example.healthagent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("health_metric_record")
public class HealthMetricRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String metricType;
    private LocalDateTime recordTime;
    private BigDecimal metricValue;
    private String source;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
