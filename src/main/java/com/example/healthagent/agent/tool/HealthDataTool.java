package com.example.healthagent.agent.tool;

import com.example.healthagent.dto.health.HealthMetricQueryRequest;
import com.example.healthagent.vo.health.HealthDailyDetailVO;
import com.example.healthagent.vo.health.HealthDailySummaryVO;
import com.example.healthagent.vo.health.HealthMetricRecordVO;
import java.time.LocalDate;
import java.util.List;

public interface HealthDataTool {

    List<HealthDailySummaryVO> queryDailyRecords(Long userId, LocalDate startDate, LocalDate endDate);

    HealthDailySummaryVO queryLatestDailyRecord(Long userId);

    HealthDailyDetailVO queryDailyDetail(Long userId, LocalDate recordDate);

    List<HealthMetricRecordVO> queryMetricRecords(HealthMetricQueryRequest request);
}
