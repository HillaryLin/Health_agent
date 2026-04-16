package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.tool.HealthDataToolImpl;
import com.example.healthagent.dto.health.HealthMetricQueryRequest;
import com.example.healthagent.service.HealthDailyService;
import com.example.healthagent.service.HealthMetricService;
import com.example.healthagent.vo.health.HealthDailySummaryVO;
import com.example.healthagent.vo.health.HealthMetricRecordVO;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HealthDataToolImplTests {

    @Mock
    private HealthDailyService healthDailyService;

    @Mock
    private HealthMetricService healthMetricService;

    private HealthDataToolImpl healthDataTool;

    @BeforeEach
    void setUp() {
        healthDataTool = new HealthDataToolImpl(healthDailyService, healthMetricService);
    }

    @Test
    void shouldDelegateQueryDailyRecordsToHealthDailyService() {
        LocalDate start = LocalDate.of(2026, 4, 1);
        LocalDate end = LocalDate.of(2026, 4, 7);
        when(healthDailyService.listDailyRecords(1L, start, end)).thenReturn(List.of(new HealthDailySummaryVO()));

        List<HealthDailySummaryVO> actual = healthDataTool.queryDailyRecords(1L, start, end);

        assertThat(actual).hasSize(1);
        verify(healthDailyService).listDailyRecords(1L, start, end);
    }

    @Test
    void shouldDelegateQueryMetricRecordsToHealthMetricService() {
        HealthMetricQueryRequest request = new HealthMetricQueryRequest();
        when(healthMetricService.listMetricRecords(request)).thenReturn(List.of(new HealthMetricRecordVO()));

        List<HealthMetricRecordVO> actual = healthDataTool.queryMetricRecords(request);

        assertThat(actual).hasSize(1);
        verify(healthMetricService).listMetricRecords(request);
    }
}
