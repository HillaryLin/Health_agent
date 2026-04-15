package com.example.healthagent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.healthagent.entity.HealthMetricRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface HealthMetricRecordMapper extends BaseMapper<HealthMetricRecord> {
}
