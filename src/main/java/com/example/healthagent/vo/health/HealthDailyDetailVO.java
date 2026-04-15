package com.example.healthagent.vo.health;

import java.util.List;
import lombok.Data;

@Data
public class HealthDailyDetailVO {

    private HealthDailySummaryVO summary;
    private List<HealthMetricRecordVO> heartRateRecords;
    private List<HealthMetricRecordVO> spo2Records;
}
