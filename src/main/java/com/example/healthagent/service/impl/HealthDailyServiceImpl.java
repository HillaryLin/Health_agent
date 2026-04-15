package com.example.healthagent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.common.exception.BusinessException;
import com.example.healthagent.common.result.ResultCode;
import com.example.healthagent.dto.health.HealthDailyImportRequest;
import com.example.healthagent.dto.health.HealthDailySaveRequest;
import com.example.healthagent.entity.HealthDailySummary;
import com.example.healthagent.entity.HealthMetricRecord;
import com.example.healthagent.mapper.HealthDailySummaryMapper;
import com.example.healthagent.mapper.HealthMetricRecordMapper;
import com.example.healthagent.service.HealthDailyService;
import com.example.healthagent.vo.health.HealthDailyDetailVO;
import com.example.healthagent.vo.health.HealthMetricRecordVO;
import com.example.healthagent.vo.health.HealthDailySummaryVO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class HealthDailyServiceImpl implements HealthDailyService {

    private final HealthDailySummaryMapper healthDailySummaryMapper;
    private final HealthMetricRecordMapper healthMetricRecordMapper;

    @Override
    public HealthDailySummaryVO saveDailyRecord(HealthDailySaveRequest request) {
        HealthDailySummary entity = new HealthDailySummary();
        BeanUtils.copyProperties(request, entity);
        LocalDateTime now = LocalDateTime.now();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        healthDailySummaryMapper.insert(entity);
        return toVO(entity);
    }

    @Override
    public List<HealthDailySummaryVO> importDailyRecords(HealthDailyImportRequest request) {
        List<HealthDailySummaryVO> results = new ArrayList<>();
        if (request == null || request.getRecords() == null) {
            return results;
        }
        for (HealthDailySaveRequest record : request.getRecords()) {
            if (record.getUserId() == null) {
                record.setUserId(request.getUserId());
            }
            results.add(saveDailyRecord(record));
        }
        return results;
    }

    @Override
    public List<HealthDailySummaryVO> listDailyRecords(Long userId, LocalDate startDate, LocalDate endDate) {
        LambdaQueryWrapper<HealthDailySummary> wrapper = new LambdaQueryWrapper<HealthDailySummary>()
            .eq(HealthDailySummary::getUserId, userId)
            .orderByDesc(HealthDailySummary::getRecordDate);
        if (startDate != null) {
            wrapper.ge(HealthDailySummary::getRecordDate, startDate);
        }
        if (endDate != null) {
            wrapper.le(HealthDailySummary::getRecordDate, endDate);
        }
        return healthDailySummaryMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    @Override
    public HealthDailySummaryVO getLatestDailyRecord(Long userId) {
        List<HealthDailySummary> records = healthDailySummaryMapper.selectList(
            new LambdaQueryWrapper<HealthDailySummary>()
                .eq(HealthDailySummary::getUserId, userId)
                .orderByDesc(HealthDailySummary::getRecordDate)
                .last("limit 1")
        );
        return records.isEmpty() ? null : toVO(records.get(0));
    }

    @Override
    public HealthDailyDetailVO getDailyDetail(Long userId, LocalDate recordDate) {
        if (userId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "userId cannot be null");
        }
        if (recordDate == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "recordDate cannot be null");
        }

        HealthDailySummary summary = healthDailySummaryMapper.selectOne(
            new LambdaQueryWrapper<HealthDailySummary>()
                .eq(HealthDailySummary::getUserId, userId)
                .eq(HealthDailySummary::getRecordDate, recordDate)
                .last("limit 1")
        );

        LocalDateTime startTime = recordDate.atStartOfDay();
        LocalDateTime endTime = recordDate.plusDays(1).atStartOfDay();

        List<HealthMetricRecord> metricRecords = healthMetricRecordMapper.selectList(
            new LambdaQueryWrapper<HealthMetricRecord>()
                .eq(HealthMetricRecord::getUserId, userId)
                .ge(HealthMetricRecord::getRecordTime, startTime)
                .lt(HealthMetricRecord::getRecordTime, endTime)
                .orderByAsc(HealthMetricRecord::getRecordTime)
        );

        HealthDailyDetailVO detailVO = new HealthDailyDetailVO();
        detailVO.setSummary(toVO(summary));
        detailVO.setHeartRateRecords(metricRecords.stream()
            .filter(record -> "heart_rate".equalsIgnoreCase(record.getMetricType()))
            .map(this::toMetricVO)
            .toList());
        detailVO.setSpo2Records(metricRecords.stream()
            .filter(record -> "spo2".equalsIgnoreCase(record.getMetricType()))
            .map(this::toMetricVO)
            .toList());
        return detailVO;
    }

    private HealthDailySummaryVO toVO(HealthDailySummary entity) {
        if (entity == null) {
            return null;
        }
        HealthDailySummaryVO vo = new HealthDailySummaryVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    private HealthMetricRecordVO toMetricVO(HealthMetricRecord entity) {
        if (entity == null) {
            return null;
        }
        HealthMetricRecordVO vo = new HealthMetricRecordVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
