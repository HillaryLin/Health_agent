package com.example.healthagent.service;

import com.example.healthagent.dto.health.HealthDailyImportRequest;
import com.example.healthagent.dto.health.HealthDailySaveRequest;
import com.example.healthagent.vo.health.HealthDailyDetailVO;
import com.example.healthagent.vo.health.HealthDailySummaryVO;
import java.time.LocalDate;
import java.util.List;

public interface HealthDailyService {

    HealthDailySummaryVO saveDailyRecord(HealthDailySaveRequest request);

    List<HealthDailySummaryVO> importDailyRecords(HealthDailyImportRequest request);

    List<HealthDailySummaryVO> listDailyRecords(Long userId, LocalDate startDate, LocalDate endDate);

    HealthDailySummaryVO getLatestDailyRecord(Long userId);

    HealthDailyDetailVO getDailyDetail(Long userId, LocalDate recordDate);
}
