package com.example.healthagent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("user_health_profile")
public class UserHealthProfile {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer age;
    private String gender;
    private BigDecimal height;
    private BigDecimal weight;
    private String healthGoal;
    private String chronicTags;
    private String reminderPreference;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
