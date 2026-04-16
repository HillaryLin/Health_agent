package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.ReminderHandler;
import com.example.healthagent.agent.tool.ReminderTaskToolImpl;
import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.task.ReminderTaskVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReminderHandlerTests {

    @Mock
    private ReminderTaskService reminderTaskService;

    private ReminderHandler reminderHandler;

    @BeforeEach
    void setUp() {
        reminderHandler = new ReminderHandler(new ReminderTaskToolImpl(reminderTaskService));
    }

    @Test
    void shouldCreateDailySleepReminderFromNaturalLanguage() {
        ReminderTaskVO task = new ReminderTaskVO();
        task.setTaskId(1L);
        task.setTaskType("SLEEP");
        task.setContent("睡眠提醒");
        task.setTriggerTime("23:00");
        task.setRepeatRule("DAILY");
        task.setSource("AGENT");
        task.setStatus("PENDING");
        task.setPriority(1);
        when(reminderTaskService.createTask(any(ReminderTaskCreateRequest.class))).thenReturn(task);

        AgentChatResponseVO response = reminderHandler.handle(1L, "session-1", "提醒我每天晚上11点睡觉");

        ArgumentCaptor<ReminderTaskCreateRequest> captor = ArgumentCaptor.forClass(ReminderTaskCreateRequest.class);
        verify(reminderTaskService).createTask(captor.capture());
        ReminderTaskCreateRequest request = captor.getValue();
        assertThat(request.getUserId()).isEqualTo(1L);
        assertThat(request.getTaskType()).isEqualTo("SLEEP");
        assertThat(request.getTriggerTime()).isEqualTo("23:00");
        assertThat(request.getRepeatRule()).isEqualTo("DAILY");
        assertThat(request.getSource()).isEqualTo("AGENT");
        assertThat(response.getIntent()).isEqualTo("reminder_create");
        assertThat(response.getUsedTools()).containsExactly("createReminderTask");
        assertThat(response.getReply()).contains("已为你创建提醒：DAILY 23:00");
        assertThat(response.getTask()).isNotNull();
        assertThat(response.getRecommendedTaskDraft()).isNull();
    }
}
