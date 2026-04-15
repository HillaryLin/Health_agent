package com.example.healthagent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.common.exception.BusinessException;
import com.example.healthagent.common.result.ResultCode;
import com.example.healthagent.dto.analysis.TrendAnalysisQueryRequest;
import com.example.healthagent.entity.HealthDailySummary;
import com.example.healthagent.entity.HealthMetricRecord;
import com.example.healthagent.mapper.HealthDailySummaryMapper;
import com.example.healthagent.mapper.HealthMetricRecordMapper;
import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TrendAnalysisServiceImpl implements TrendAnalysisService {

    private static final BigDecimal SLEEP_TREND_THRESHOLD = new BigDecimal("0.5");
    private static final BigDecimal HEART_RATE_TREND_THRESHOLD = new BigDecimal("3");
    private static final BigDecimal ACTIVITY_TREND_THRESHOLD = new BigDecimal("1000");
    private static final BigDecimal SPO2_TREND_THRESHOLD = new BigDecimal("0.5");
    private static final BigDecimal DAILY_HEART_RATE_WAVE_THRESHOLD = new BigDecimal("15");
    private static final BigDecimal DAILY_SPO2_WAVE_THRESHOLD = new BigDecimal("1");
    private static final BigDecimal SLEEP_INSUFFICIENT_THRESHOLD = new BigDecimal("6");
    private static final BigDecimal SPO2_LOW_THRESHOLD = new BigDecimal("95");
    private static final int HEART_RATE_ABNORMAL_THRESHOLD = 75;
    private static final int LOW_ACTIVITY_THRESHOLD = 5000;

    private final HealthDailySummaryMapper healthDailySummaryMapper;
    private final HealthMetricRecordMapper healthMetricRecordMapper;

    @Override
    public TrendAnalysisVO analyzeTrend(TrendAnalysisQueryRequest request) {
        String metric = normalizeMetric(request.getMetric());
        Integer days = normalizeDays(request.getDays());

        return switch (metric) {
            case "sleep" -> analyzeSleepTrend(request.getUserId(), days);
            case "heart_rate" -> analyzeHeartRateTrend(request.getUserId(), days);
            case "activity" -> analyzeActivityTrend(request.getUserId(), days);
            case "spo2" -> analyzeSpo2Trend(request.getUserId(), days);
            default -> throw new BusinessException(ResultCode.UNSUPPORTED_METRIC,
                "Unsupported trend metric: " + request.getMetric());
        };
    }

    @Override
    public TrendAnalysisVO analyzeSleepTrend(Long userId, Integer days) {
        Integer normalizedDays = normalizeDays(days);
        List<HealthDailySummary> records = queryRecentDailySummaries(userId, normalizedDays);
        TrendAnalysisVO vo = createBaseVo("sleep", normalizedDays);

        if (records.isEmpty()) {
            vo.setSummary("最近" + normalizedDays + "天暂无睡眠数据，暂时无法完成趋势分析。");
            return vo;
        }

        BigDecimal averageSleepHours = averageDecimal(records, HealthDailySummary::getSleepHours, 2);
        BigDecimal averageDeepSleepHours = averageDecimal(records, HealthDailySummary::getDeepSleepHours, 2);
        int insufficientSleepDays = count(records,
            record -> lessThan(record.getSleepHours(), SLEEP_INSUFFICIENT_THRESHOLD));
        String trend = determineTrend(records, HealthDailySummary::getSleepHours, SLEEP_TREND_THRESHOLD);

        vo.setAverageSleepHours(averageSleepHours);
        vo.setAverageDeepSleepHours(averageDeepSleepHours);
        vo.setInsufficientSleepDays(insufficientSleepDays);
        vo.setTrend(trend);
        vo.setSummary(String.format(
            Locale.ROOT,
            "最近%d天平均睡眠时长%s小时，平均深睡%s小时，存在%d天睡眠不足，整体呈%s趋势。",
            normalizedDays,
            formatDecimal(averageSleepHours),
            formatDecimal(averageDeepSleepHours),
            insufficientSleepDays,
            trendToChinese(trend)
        ));
        return vo;
    }

    @Override
    public TrendAnalysisVO analyzeHeartRateTrend(Long userId, Integer days) {
        Integer normalizedDays = normalizeDays(days);
        List<HealthDailySummary> records = queryRecentDailySummaries(userId, normalizedDays);
        TrendAnalysisVO vo = createBaseVo("heart_rate", normalizedDays);

        if (records.isEmpty()) {
            vo.setSummary("最近" + normalizedDays + "天暂无心率数据，暂时无法完成趋势分析。");
            return vo;
        }

        Integer averageRestingHeartRate = averageInteger(records, HealthDailySummary::getRestingHeartRate);
        Integer averageHeartRate = averageInteger(records, HealthDailySummary::getAvgHeartRate);
        Integer maxHeartRate = maxInteger(records, HealthDailySummary::getMaxHeartRate);
        int abnormalDays = count(records, record ->
            record.getRestingHeartRate() != null && record.getRestingHeartRate() > HEART_RATE_ABNORMAL_THRESHOLD);
        String trend = determineTrend(records,
            record -> toBigDecimal(record.getRestingHeartRate()),
            HEART_RATE_TREND_THRESHOLD);

        vo.setAverageRestingHeartRate(averageRestingHeartRate);
        vo.setAverageHeartRate(averageHeartRate);
        vo.setMaxHeartRate(maxHeartRate);
        vo.setAbnormalDays(abnormalDays);
        vo.setTrend(trend);
        vo.setSummary(String.format(
            Locale.ROOT,
            "最近%d天平均静息心率%d次/分，平均心率%d次/分，最高心率%d次/分，存在%d天静息心率偏高，整体呈%s趋势。",
            normalizedDays,
            valueOrZero(averageRestingHeartRate),
            valueOrZero(averageHeartRate),
            valueOrZero(maxHeartRate),
            abnormalDays,
            trendToChinese(trend)
        ));
        return vo;
    }

    @Override
    public TrendAnalysisVO analyzeActivityTrend(Long userId, Integer days) {
        Integer normalizedDays = normalizeDays(days);
        List<HealthDailySummary> records = queryRecentDailySummaries(userId, normalizedDays);
        TrendAnalysisVO vo = createBaseVo("activity", normalizedDays);

        if (records.isEmpty()) {
            vo.setSummary("最近" + normalizedDays + "天暂无活动数据，暂时无法完成趋势分析。");
            return vo;
        }

        Integer averageSteps = averageInteger(records, HealthDailySummary::getSteps);
        Integer averageActivityMinutes = averageInteger(records, HealthDailySummary::getActivityMinutes);
        int lowActivityDays = count(records,
            record -> record.getSteps() != null && record.getSteps() < LOW_ACTIVITY_THRESHOLD);
        String trend = determineTrend(records,
            record -> toBigDecimal(record.getSteps()),
            ACTIVITY_TREND_THRESHOLD);

        vo.setAverageSteps(averageSteps);
        vo.setAverageActivityMinutes(averageActivityMinutes);
        vo.setLowActivityDays(lowActivityDays);
        vo.setTrend(trend);
        vo.setSummary(String.format(
            Locale.ROOT,
            "最近%d天平均步数%d步，平均活动时长%d分钟，存在%d天活动量偏低，整体呈%s趋势。",
            normalizedDays,
            valueOrZero(averageSteps),
            valueOrZero(averageActivityMinutes),
            lowActivityDays,
            trendToChinese(trend)
        ));
        return vo;
    }

    @Override
    public TrendAnalysisVO analyzeSpo2Trend(Long userId, Integer days) {
        Integer normalizedDays = normalizeDays(days);
        List<HealthDailySummary> records = queryRecentDailySummaries(userId, normalizedDays);
        TrendAnalysisVO vo = createBaseVo("spo2", normalizedDays);

        if (records.isEmpty()) {
            vo.setSummary("最近" + normalizedDays + "天暂无血氧数据，暂时无法完成趋势分析。");
            return vo;
        }

        BigDecimal averageSpo2 = averageDecimal(records, HealthDailySummary::getAvgSpo2, 2);
        BigDecimal minSpo2 = minDecimal(records, HealthDailySummary::getMinSpo2, 2);
        int lowSpo2Days = count(records, record ->
            lessThan(record.getMinSpo2(), SPO2_LOW_THRESHOLD) || lessThan(record.getAvgSpo2(), SPO2_LOW_THRESHOLD));
        String trend = determineTrend(records, HealthDailySummary::getAvgSpo2, SPO2_TREND_THRESHOLD);

        vo.setAverageSpo2(averageSpo2);
        vo.setMinSpo2(minSpo2);
        vo.setLowSpo2Days(lowSpo2Days);
        vo.setTrend(trend);
        vo.setSummary(String.format(
            Locale.ROOT,
            "最近%d天平均血氧%s%%，最低血氧%s%%，存在%d天血氧偏低，整体呈%s趋势。",
            normalizedDays,
            formatDecimal(averageSpo2),
            formatDecimal(minSpo2),
            lowSpo2Days,
            trendToChinese(trend)
        ));
        return vo;
    }

    @Override
    public TrendAnalysisVO analyzeDailyHeartRateDetailTrend(Long userId) {
        List<HealthMetricRecord> records = queryTodayMetricRecords(userId, "heart_rate");
        TrendAnalysisVO vo = createBaseVo("heart_rate", 1);

        if (records.isEmpty()) {
            vo.setSummary("今天暂无心率明细数据，暂时无法完成日内趋势分析。");
            return vo;
        }

        Integer averageHeartRate = averageMetricInteger(records);
        Integer maxHeartRate = records.stream()
            .map(HealthMetricRecord::getMetricValue)
            .filter(Objects::nonNull)
            .map(BigDecimal::intValue)
            .max(Integer::compareTo)
            .orElse(null);
        Integer minHeartRate = records.stream()
            .map(HealthMetricRecord::getMetricValue)
            .filter(Objects::nonNull)
            .map(BigDecimal::intValue)
            .min(Integer::compareTo)
            .orElse(null);
        int abnormalCount = (int) records.stream()
            .filter(record -> record.getMetricValue() != null
                && record.getMetricValue().compareTo(BigDecimal.valueOf(HEART_RATE_ABNORMAL_THRESHOLD)) > 0)
            .count();
        String trend = determineMetricRecordTrend(records, DAILY_HEART_RATE_WAVE_THRESHOLD);

        vo.setAverageHeartRate(averageHeartRate);
        vo.setMaxHeartRate(maxHeartRate);
        vo.setAbnormalDays(abnormalCount);
        vo.setTrend(trend);
        vo.setSummary(String.format(
            Locale.ROOT,
            "今天共记录%d条心率明细，平均心率%d次/分，最高心率%d次/分，最低心率%d次/分，存在%d次偏高记录，日内整体呈%s趋势。",
            records.size(),
            valueOrZero(averageHeartRate),
            valueOrZero(maxHeartRate),
            valueOrZero(minHeartRate),
            abnormalCount,
            trendToChinese(trend)
        ));
        return vo;
    }

    @Override
    public TrendAnalysisVO analyzeDailySpo2DetailTrend(Long userId) {
        List<HealthMetricRecord> records = queryTodayMetricRecords(userId, "spo2");
        TrendAnalysisVO vo = createBaseVo("spo2", 1);

        if (records.isEmpty()) {
            vo.setSummary("今天暂无血氧明细数据，暂时无法完成日内趋势分析。");
            return vo;
        }

        BigDecimal averageSpo2 = averageMetricDecimal(records, 2);
        BigDecimal minSpo2 = records.stream()
            .map(HealthMetricRecord::getMetricValue)
            .filter(Objects::nonNull)
            .min(BigDecimal::compareTo)
            .map(value -> value.setScale(2, RoundingMode.HALF_UP))
            .orElse(null);
        int lowSpo2Count = (int) records.stream()
            .filter(record -> record.getMetricValue() != null
                && record.getMetricValue().compareTo(SPO2_LOW_THRESHOLD) < 0)
            .count();
        String trend = determineMetricRecordTrend(records, DAILY_SPO2_WAVE_THRESHOLD);

        vo.setAverageSpo2(averageSpo2);
        vo.setMinSpo2(minSpo2);
        vo.setLowSpo2Days(lowSpo2Count);
        vo.setTrend(trend);
        vo.setSummary(String.format(
            Locale.ROOT,
            "今天共记录%d条血氧明细，平均血氧%s%%，最低血氧%s%%，存在%d次偏低记录，日内整体呈%s趋势。",
            records.size(),
            formatDecimal(averageSpo2),
            formatDecimal(minSpo2),
            lowSpo2Count,
            trendToChinese(trend)
        ));
        return vo;
    }

    private List<HealthDailySummary> queryRecentDailySummaries(Long userId, Integer days) {
        if (userId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "userId cannot be null");
        }
        LambdaQueryWrapper<HealthDailySummary> queryWrapper = new LambdaQueryWrapper<HealthDailySummary>()
            .eq(HealthDailySummary::getUserId, userId)
            .orderByDesc(HealthDailySummary::getRecordDate)
            .last("limit " + days);
        List<HealthDailySummary> records = healthDailySummaryMapper.selectList(queryWrapper);
        Collections.reverse(records);
        return records;
    }

    private List<HealthMetricRecord> queryTodayMetricRecords(Long userId, String metricType) {
        if (userId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "userId cannot be null");
        }
        HealthDailySummary latestSummary = healthDailySummaryMapper.selectOne(
            new LambdaQueryWrapper<HealthDailySummary>()
                .eq(HealthDailySummary::getUserId, userId)
                .orderByDesc(HealthDailySummary::getRecordDate)
                .last("limit 1")
        );
        if (latestSummary == null || latestSummary.getRecordDate() == null) {
            return List.of();
        }

        LocalDate analysisDate = latestSummary.getRecordDate();
        return healthMetricRecordMapper.selectList(
            new LambdaQueryWrapper<HealthMetricRecord>()
                .eq(HealthMetricRecord::getUserId, userId)
                .eq(HealthMetricRecord::getMetricType, metricType)
                .ge(HealthMetricRecord::getRecordTime, analysisDate.atStartOfDay())
                .lt(HealthMetricRecord::getRecordTime, analysisDate.plusDays(1).atStartOfDay())
                .orderByAsc(HealthMetricRecord::getRecordTime)
        );
    }

    private TrendAnalysisVO createBaseVo(String metric, Integer days) {
        TrendAnalysisVO vo = new TrendAnalysisVO();
        vo.setMetric(metric);
        vo.setDays(days);
        vo.setTrend("stable");
        return vo;
    }

    private Integer normalizeDays(Integer days) {
        if (days == null || days <= 0) {
            return 7;
        }
        return days;
    }

    private String normalizeMetric(String metric) {
        return metric == null ? "" : metric.trim().toLowerCase(Locale.ROOT);
    }

    private BigDecimal averageDecimal(
        List<HealthDailySummary> records,
        Function<HealthDailySummary, BigDecimal> extractor,
        int scale
    ) {
        List<BigDecimal> values = extractDecimalValues(records, extractor);
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), scale, RoundingMode.HALF_UP);
    }

    private Integer averageInteger(
        List<HealthDailySummary> records,
        Function<HealthDailySummary, Integer> extractor
    ) {
        List<BigDecimal> values = new ArrayList<>();
        for (HealthDailySummary record : records) {
            BigDecimal value = toBigDecimal(extractor.apply(record));
            if (value != null) {
                values.add(value);
            }
        }
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 0, RoundingMode.HALF_UP).intValue();
    }

    private Integer averageMetricInteger(List<HealthMetricRecord> records) {
        List<BigDecimal> values = records.stream()
            .map(HealthMetricRecord::getMetricValue)
            .filter(Objects::nonNull)
            .toList();
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 0, RoundingMode.HALF_UP).intValue();
    }

    private BigDecimal averageMetricDecimal(List<HealthMetricRecord> records, int scale) {
        List<BigDecimal> values = records.stream()
            .map(HealthMetricRecord::getMetricValue)
            .filter(Objects::nonNull)
            .toList();
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), scale, RoundingMode.HALF_UP);
    }

    private Integer maxInteger(
        List<HealthDailySummary> records,
        Function<HealthDailySummary, Integer> extractor
    ) {
        return records.stream()
            .map(extractor)
            .filter(Objects::nonNull)
            .max(Integer::compareTo)
            .orElse(null);
    }

    private BigDecimal minDecimal(
        List<HealthDailySummary> records,
        Function<HealthDailySummary, BigDecimal> extractor,
        int scale
    ) {
        return records.stream()
            .map(extractor)
            .filter(Objects::nonNull)
            .min(BigDecimal::compareTo)
            .map(value -> value.setScale(scale, RoundingMode.HALF_UP))
            .orElse(null);
    }

    private int count(List<HealthDailySummary> records, Predicate<HealthDailySummary> predicate) {
        return (int) records.stream().filter(predicate).count();
    }

    private String determineTrend(
        List<HealthDailySummary> records,
        Function<HealthDailySummary, BigDecimal> extractor,
        BigDecimal threshold
    ) {
        List<BigDecimal> values = extractDecimalValues(records, extractor);
        int halfSize = values.size() / 2;
        if (halfSize == 0) {
            return "stable";
        }

        List<BigDecimal> firstHalf = values.subList(0, halfSize);
        List<BigDecimal> secondHalf = values.subList(values.size() - halfSize, values.size());
        BigDecimal firstAvg = average(firstHalf, 4);
        BigDecimal secondAvg = average(secondHalf, 4);

        if (firstAvg == null || secondAvg == null) {
            return "stable";
        }

        BigDecimal diff = secondAvg.subtract(firstAvg);
        if (diff.compareTo(threshold) >= 0) {
            return "up";
        }
        if (diff.compareTo(threshold.negate()) <= 0) {
            return "down";
        }
        return "stable";
    }

    private String determineMetricRecordTrend(List<HealthMetricRecord> records, BigDecimal threshold) {
        List<BigDecimal> values = records.stream()
            .map(HealthMetricRecord::getMetricValue)
            .filter(Objects::nonNull)
            .toList();
        int halfSize = values.size() / 2;
        if (halfSize == 0) {
            return "stable";
        }

        BigDecimal firstAvg = average(values.subList(0, halfSize), 4);
        BigDecimal secondAvg = average(values.subList(values.size() - halfSize, values.size()), 4);
        if (firstAvg == null || secondAvg == null) {
            return "stable";
        }

        BigDecimal diff = secondAvg.subtract(firstAvg);
        if (diff.compareTo(threshold) >= 0) {
            return "up";
        }
        if (diff.compareTo(threshold.negate()) <= 0) {
            return "down";
        }
        return "stable";
    }

    private List<BigDecimal> extractDecimalValues(
        List<HealthDailySummary> records,
        Function<HealthDailySummary, BigDecimal> extractor
    ) {
        List<BigDecimal> values = new ArrayList<>();
        for (HealthDailySummary record : records) {
            BigDecimal value = extractor.apply(record);
            if (value != null) {
                values.add(value);
            }
        }
        return values;
    }

    private BigDecimal average(List<BigDecimal> values, int scale) {
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), scale, RoundingMode.HALF_UP);
    }

    private BigDecimal toBigDecimal(Integer value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private boolean lessThan(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) < 0;
    }

    private String trendToChinese(String trend) {
        return switch (trend) {
            case "up" -> "上升";
            case "down" -> "下降";
            default -> "稳定";
        };
    }

    private String formatDecimal(BigDecimal value) {
        return value == null ? "0.00" : value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
