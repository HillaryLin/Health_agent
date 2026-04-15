package com.example.healthagent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("health_daily_summary")
public class HealthDailySummary {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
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
    private Integer systolicBp;
    private Integer diastolicBp;
    private String source;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
