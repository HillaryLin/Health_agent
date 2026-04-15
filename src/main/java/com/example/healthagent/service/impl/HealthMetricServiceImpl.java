package com.example.healthagent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.dto.health.HealthMetricImportRequest;
import com.example.healthagent.dto.health.HealthMetricQueryRequest;
import com.example.healthagent.dto.health.HealthMetricSaveRequest;
import com.example.healthagent.entity.HealthMetricRecord;
import com.example.healthagent.mapper.HealthMetricRecordMapper;
import com.example.healthagent.service.HealthMetricService;
import com.example.healthagent.vo.health.HealthMetricRecordVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class HealthMetricServiceImpl implements HealthMetricService {

    private final HealthMetricRecordMapper healthMetricRecordMapper;

    @Override
    public HealthMetricRecordVO saveMetricRecord(HealthMetricSaveRequest request) {
        HealthMetricRecord entity = new HealthMetricRecord();
        BeanUtils.copyProperties(request, entity);
        LocalDateTime now = LocalDateTime.now();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        healthMetricRecordMapper.insert(entity);
        return toVO(entity);
    }

    @Override
    public List<HealthMetricRecordVO> importMetricRecords(HealthMetricImportRequest request) {
        List<HealthMetricRecordVO> results = new ArrayList<>();
        if (request == null || request.getRecords() == null) {
            return results;
        }
        for (HealthMetricSaveRequest record : request.getRecords()) {
            if (record.getUserId() == null) {
                record.setUserId(request.getUserId());
            }
            results.add(saveMetricRecord(record));
        }
        return results;
    }

    @Override
    public List<HealthMetricRecordVO> listMetricRecords(HealthMetricQueryRequest request) {
        LambdaQueryWrapper<HealthMetricRecord> wrapper = new LambdaQueryWrapper<HealthMetricRecord>()
            .eq(HealthMetricRecord::getUserId, request.getUserId())
            .orderByDesc(HealthMetricRecord::getRecordTime);
        if (request.getMetricType() != null) {
            wrapper.eq(HealthMetricRecord::getMetricType, request.getMetricType());
        }
        if (request.getStartTime() != null) {
            wrapper.ge(HealthMetricRecord::getRecordTime, request.getStartTime());
        }
        if (request.getEndTime() != null) {
            wrapper.le(HealthMetricRecord::getRecordTime, request.getEndTime());
        }
        return healthMetricRecordMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    private HealthMetricRecordVO toVO(HealthMetricRecord entity) {
        if (entity == null) {
            return null;
        }
        HealthMetricRecordVO vo = new HealthMetricRecordVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
