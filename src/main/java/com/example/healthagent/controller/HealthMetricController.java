package com.example.healthagent.controller;

import com.example.healthagent.common.result.Result;
import com.example.healthagent.dto.health.HealthMetricImportRequest;
import com.example.healthagent.dto.health.HealthMetricQueryRequest;
import com.example.healthagent.dto.health.HealthMetricSaveRequest;
import com.example.healthagent.service.HealthMetricService;
import com.example.healthagent.vo.health.HealthMetricRecordVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/health/metric")
@RequiredArgsConstructor
@Tag(name = "健康指标明细")
public class HealthMetricController {

    private final HealthMetricService healthMetricService;

    @PostMapping
    @Operation(summary = "新增单条健康指标明细")
    public Result<HealthMetricRecordVO> saveMetricRecord(@Valid @RequestBody HealthMetricSaveRequest request) {
        return Result.success(healthMetricService.saveMetricRecord(request));
    }

    @PostMapping("/import")
    @Operation(summary = "批量导入健康指标明细")
    public Result<List<HealthMetricRecordVO>> importMetricRecords(
        @Valid @RequestBody HealthMetricImportRequest request
    ) {
        return Result.success(healthMetricService.importMetricRecords(request));
    }

    @GetMapping
    @Operation(summary = "查询健康指标明细")
    public Result<List<HealthMetricRecordVO>> listMetricRecords(
        @RequestParam @NotNull(message = "userId cannot be null") Long userId,
        @RequestParam(required = false) String metricType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime
    ) {
        HealthMetricQueryRequest request = new HealthMetricQueryRequest();
        request.setUserId(userId);
        request.setMetricType(metricType);
        request.setStartTime(startTime);
        request.setEndTime(endTime);
        return Result.success(healthMetricService.listMetricRecords(request));
    }
}
