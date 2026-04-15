package com.example.healthagent.controller;

import com.example.healthagent.common.result.Result;
import com.example.healthagent.dto.health.HealthDailyImportRequest;
import com.example.healthagent.dto.health.HealthDailySaveRequest;
import com.example.healthagent.service.HealthDailyService;
import com.example.healthagent.vo.health.HealthDailyDetailVO;
import com.example.healthagent.vo.health.HealthDailySummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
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
@RequestMapping("/api/health/daily")
@RequiredArgsConstructor
@Tag(name = "每日健康汇总")
public class HealthDailyController {

    private final HealthDailyService healthDailyService;

    @PostMapping
    @Operation(summary = "新增单条每日健康汇总")
    public Result<HealthDailySummaryVO> saveDailyRecord(@Valid @RequestBody HealthDailySaveRequest request) {
        return Result.success(healthDailyService.saveDailyRecord(request));
    }

    @PostMapping("/import")
    @Operation(summary = "批量导入每日健康汇总")
    public Result<List<HealthDailySummaryVO>> importDailyRecords(@Valid @RequestBody HealthDailyImportRequest request) {
        return Result.success(healthDailyService.importDailyRecords(request));
    }

    @GetMapping
    @Operation(summary = "查询每日健康汇总列表")
    public Result<List<HealthDailySummaryVO>> listDailyRecords(
        @RequestParam @NotNull(message = "userId cannot be null") Long userId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return Result.success(healthDailyService.listDailyRecords(userId, startDate, endDate));
    }

    @GetMapping("/latest")
    @Operation(summary = "查询最新每日健康汇总")
    public Result<HealthDailySummaryVO> getLatestDailyRecord(
        @RequestParam @NotNull(message = "userId cannot be null") Long userId
    ) {
        return Result.success(healthDailyService.getLatestDailyRecord(userId));
    }

    @GetMapping("/detail")
    @Operation(summary = "查询某天健康详情", description = "返回某天汇总数据以及当日心率、血氧明细列表")
    public Result<HealthDailyDetailVO> getDailyDetail(
        @RequestParam @NotNull(message = "userId cannot be null") Long userId,
        @RequestParam @NotNull(message = "recordDate cannot be null")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate recordDate
    ) {
        return Result.success(healthDailyService.getDailyDetail(userId, recordDate));
    }
}
