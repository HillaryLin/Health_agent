package com.example.healthagent.dto.profile;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Data;

@Data
public class ProfileSaveRequest {

    @NotNull(message = "userId cannot be null")
    private Long userId;
    @Min(value = 1, message = "age must be greater than 0")
    @Max(value = 120, message = "age must be less than or equal to 120")
    private Integer age;
    @NotBlank(message = "gender cannot be blank")
    private String gender;
    @DecimalMin(value = "0.1", message = "height must be greater than 0")
    private BigDecimal height;
    @DecimalMin(value = "0.1", message = "weight must be greater than 0")
    private BigDecimal weight;
    private String healthGoal;
    private String chronicTags;
    private String reminderPreference;
}
