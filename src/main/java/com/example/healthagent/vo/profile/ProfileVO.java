package com.example.healthagent.vo.profile;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class ProfileVO {

    private Long userId;
    private Integer age;
    private String gender;
    private BigDecimal height;
    private BigDecimal weight;
    private String healthGoal;
    private String chronicTags;
    private String reminderPreference;
}
