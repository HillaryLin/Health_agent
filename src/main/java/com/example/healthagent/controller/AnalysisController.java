package com.example.healthagent.controller;

import com.example.healthagent.common.result.Result;
import com.example.healthagent.dto.analysis.TrendAnalysisQueryRequest;
import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/analysis")
@RequiredArgsConstructor
@Tag(name = "趋势分析")
public class AnalysisController {

    private final TrendAnalysisService trendAnalysisService;

    @GetMapping("/trend")
    @Operation(summary = "趋势分析", description = "按指标和天数进行趋势分析")
    public Result<TrendAnalysisVO> analyzeTrend(
        @RequestParam @NotNull(message = "userId cannot be null") Long userId,
        @RequestParam @NotBlank(message = "metric cannot be blank") String metric,
        @RequestParam(defaultValue = "7") @Min(value = 1, message = "days must be between 1 and 30")
        @Max(value = 30, message = "days must be between 1 and 30") Integer days
    ) {
        TrendAnalysisQueryRequest request = new TrendAnalysisQueryRequest();
        request.setUserId(userId);
        request.setMetric(metric);
        request.setDays(days);
        return Result.success(trendAnalysisService.analyzeTrend(request));
    }
}
