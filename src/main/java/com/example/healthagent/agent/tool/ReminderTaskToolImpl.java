package com.example.healthagent.agent.tool;

import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.dto.task.ReminderTaskStatusUpdateRequest;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.vo.task.ReminderTaskVO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReminderTaskToolImpl implements ReminderTaskTool {

    private final ReminderTaskService reminderTaskService;

    @Override
    public ReminderTaskVO createReminder(ReminderTaskCreateRequest request) {
        return reminderTaskService.createTask(request);
    }

    @Override
    public List<ReminderTaskVO> queryReminders(Long userId) {
        return reminderTaskService.listTasks(userId);
    }

    @Override
    public void updateReminderStatus(Long taskId, ReminderTaskStatusUpdateRequest request) {
        reminderTaskService.updateTaskStatus(taskId, request);
    }
}
