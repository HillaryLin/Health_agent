package com.example.healthagent.service;

import com.example.healthagent.dto.health.HealthMetricImportRequest;
import com.example.healthagent.dto.health.HealthMetricQueryRequest;
import com.example.healthagent.dto.health.HealthMetricSaveRequest;
import com.example.healthagent.vo.health.HealthMetricRecordVO;
import java.util.List;

public interface HealthMetricService {

    HealthMetricRecordVO saveMetricRecord(HealthMetricSaveRequest request);

    List<HealthMetricRecordVO> importMetricRecords(HealthMetricImportRequest request);

    List<HealthMetricRecordVO> listMetricRecords(HealthMetricQueryRequest request);
}
