package com.example.healthagent.vo.agent;

import com.example.healthagent.vo.task.ReminderTaskVO;
import com.example.healthagent.vo.task.ReminderTaskDraftVO;
import java.util.List;
import lombok.Data;

@Data
public class AgentChatResponseVO {

    private String sessionId;
    private String intent;
    private String reply;
    private List<String> usedTools;
    private List<String> suggestions;
    private ReminderTaskVO task;
    private ReminderTaskDraftVO recommendedTaskDraft;
}
