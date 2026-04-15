package com.example.healthagent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.healthagent.entity.UserHealthProfile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserHealthProfileMapper extends BaseMapper<UserHealthProfile> {
}
