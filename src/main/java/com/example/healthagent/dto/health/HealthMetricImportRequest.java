package com.example.healthagent.dto.health;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Data;

@Data
public class HealthMetricImportRequest {

    @NotNull(message = "userId cannot be null")
    private Long userId;
    @Valid
    @NotEmpty(message = "records cannot be empty")
    private List<HealthMetricSaveRequest> records;
}
