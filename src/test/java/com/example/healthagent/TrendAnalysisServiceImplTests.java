package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.example.healthagent.entity.HealthDailySummary;
import com.example.healthagent.entity.HealthMetricRecord;
import com.example.healthagent.mapper.HealthDailySummaryMapper;
import com.example.healthagent.mapper.HealthMetricRecordMapper;
import com.example.healthagent.service.impl.TrendAnalysisServiceImpl;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TrendAnalysisServiceImplTests {

    @Mock
    private HealthDailySummaryMapper healthDailySummaryMapper;

    @Mock
    private HealthMetricRecordMapper healthMetricRecordMapper;

    @InjectMocks
    private TrendAnalysisServiceImpl trendAnalysisService;

    @Test
    void shouldAnalyzeDailySpo2DetailTrendFromMetricRecords() {
        HealthDailySummary latestSummary = new HealthDailySummary();
        latestSummary.setUserId(1L);
        latestSummary.setRecordDate(LocalDate.of(2026, 4, 14));

        when(healthDailySummaryMapper.selectOne(any())).thenReturn(latestSummary);
        when(healthMetricRecordMapper.selectList(any())).thenReturn(List.of(
            metricRecord(1L, "spo2", LocalDateTime.of(2026, 4, 14, 8, 0), "96.0"),
            metricRecord(1L, "spo2", LocalDateTime.of(2026, 4, 14, 12, 0), "95.0"),
            metricRecord(1L, "spo2", LocalDateTime.of(2026, 4, 14, 16, 0), "94.0"),
            metricRecord(1L, "spo2", LocalDateTime.of(2026, 4, 14, 20, 0), "93.0")
        ));

        TrendAnalysisVO result = trendAnalysisService.analyzeDailySpo2DetailTrend(1L);

        assertThat(result.getMetric()).isEqualTo("spo2");
        assertThat(result.getDays()).isEqualTo(1);
        assertThat(result.getAverageSpo2()).isEqualByComparingTo("94.50");
        assertThat(result.getMinSpo2()).isEqualByComparingTo("93.00");
        assertThat(result.getLowSpo2Days()).isEqualTo(2);
        assertThat(result.getTrend()).isEqualTo("down");
        assertThat(result.getSummary()).contains("今天共记录4条血氧明细");
    }

    private HealthMetricRecord metricRecord(Long userId, String metricType, LocalDateTime recordTime, String value) {
        HealthMetricRecord record = new HealthMetricRecord();
        record.setUserId(userId);
        record.setMetricType(metricType);
        record.setRecordTime(recordTime);
        record.setMetricValue(new BigDecimal(value));
        return record;
    }
}
