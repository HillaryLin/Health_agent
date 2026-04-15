package com.example.healthagent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.healthagent.entity.HealthDailySummary;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface HealthDailySummaryMapper extends BaseMapper<HealthDailySummary> {
}
