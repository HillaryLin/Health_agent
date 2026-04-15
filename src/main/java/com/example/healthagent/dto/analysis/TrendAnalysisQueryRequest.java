package com.example.healthagent.dto.analysis;

import lombok.Data;

@Data
public class TrendAnalysisQueryRequest {

    private Long userId;
    private String metric;
    private Integer days;
}
