package com.example.healthagent.service;

import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.dto.task.ReminderTaskStatusUpdateRequest;
import com.example.healthagent.vo.task.ReminderTaskVO;
import java.util.List;

public interface ReminderTaskService {

    ReminderTaskVO createTask(ReminderTaskCreateRequest request);

    List<ReminderTaskVO> listTasks(Long userId);

    void updateTaskStatus(Long taskId, ReminderTaskStatusUpdateRequest request);

    void deleteTask(Long taskId);
}
