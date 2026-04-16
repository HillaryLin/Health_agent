package com.example.healthagent.agent.tool;

import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.dto.task.ReminderTaskStatusUpdateRequest;
import com.example.healthagent.vo.task.ReminderTaskVO;
import java.util.List;

public interface ReminderTaskTool {

    ReminderTaskVO createReminder(ReminderTaskCreateRequest request);

    List<ReminderTaskVO> queryReminders(Long userId);

    void updateReminderStatus(Long taskId, ReminderTaskStatusUpdateRequest request);
}
