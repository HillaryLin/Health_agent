package com.example.healthagent.agent.tool;

import com.example.healthagent.dto.health.HealthMetricQueryRequest;
import com.example.healthagent.service.HealthDailyService;
import com.example.healthagent.service.HealthMetricService;
import com.example.healthagent.vo.health.HealthDailyDetailVO;
import com.example.healthagent.vo.health.HealthDailySummaryVO;
import com.example.healthagent.vo.health.HealthMetricRecordVO;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HealthDataToolImpl implements HealthDataTool {

    private final HealthDailyService healthDailyService;
    private final HealthMetricService healthMetricService;

    @Override
    public List<HealthDailySummaryVO> queryDailyRecords(Long userId, LocalDate startDate, LocalDate endDate) {
        return healthDailyService.listDailyRecords(userId, startDate, endDate);
    }

    @Override
    public HealthDailySummaryVO queryLatestDailyRecord(Long userId) {
        return healthDailyService.getLatestDailyRecord(userId);
    }

    @Override
    public HealthDailyDetailVO queryDailyDetail(Long userId, LocalDate recordDate) {
        return healthDailyService.getDailyDetail(userId, recordDate);
    }

    @Override
    public List<HealthMetricRecordVO> queryMetricRecords(HealthMetricQueryRequest request) {
        return healthMetricService.listMetricRecords(request);
    }
}
