package com.example.healthagent.controller;

import com.example.healthagent.common.result.Result;
import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.dto.task.ReminderTaskStatusUpdateRequest;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.vo.task.ReminderTaskVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/task")
@RequiredArgsConstructor
@Tag(name = "提醒任务")
public class ReminderTaskController {

    private final ReminderTaskService reminderTaskService;

    @PostMapping
    @Operation(summary = "创建提醒任务")
    public Result<ReminderTaskVO> createTask(@Valid @RequestBody ReminderTaskCreateRequest request) {
        return Result.success(reminderTaskService.createTask(request));
    }

    @GetMapping
    @Operation(summary = "查询提醒任务列表")
    public Result<List<ReminderTaskVO>> listTasks(@RequestParam @NotNull(message = "userId cannot be null") Long userId) {
        return Result.success(reminderTaskService.listTasks(userId));
    }

    @PutMapping("/{taskId}/status")
    @Operation(summary = "更新提醒任务状态")
    public Result<Void> updateTaskStatus(
        @PathVariable @NotNull(message = "taskId cannot be null") Long taskId,
        @Valid @RequestBody ReminderTaskStatusUpdateRequest request
    ) {
        reminderTaskService.updateTaskStatus(taskId, request);
        return Result.success();
    }

    @DeleteMapping("/{taskId}")
    @Operation(summary = "删除提醒任务")
    public Result<Void> deleteTask(@PathVariable @NotNull(message = "taskId cannot be null") Long taskId) {
        reminderTaskService.deleteTask(taskId);
        return Result.success();
    }
}
