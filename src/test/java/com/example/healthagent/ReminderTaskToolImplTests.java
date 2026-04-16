package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.tool.ReminderTaskToolImpl;
import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.dto.task.ReminderTaskStatusUpdateRequest;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.vo.task.ReminderTaskVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReminderTaskToolImplTests {

    @Mock
    private ReminderTaskService reminderTaskService;

    private ReminderTaskToolImpl reminderTaskTool;

    @BeforeEach
    void setUp() {
        reminderTaskTool = new ReminderTaskToolImpl(reminderTaskService);
    }

    @Test
    void shouldDelegateCreateReminderToReminderTaskService() {
        ReminderTaskCreateRequest request = new ReminderTaskCreateRequest();
        ReminderTaskVO expected = new ReminderTaskVO();
        when(reminderTaskService.createTask(request)).thenReturn(expected);

        ReminderTaskVO actual = reminderTaskTool.createReminder(request);

        assertThat(actual).isSameAs(expected);
        verify(reminderTaskService).createTask(request);
    }

    @Test
    void shouldDelegateQueryRemindersToReminderTaskService() {
        when(reminderTaskService.listTasks(1L)).thenReturn(List.of(new ReminderTaskVO()));

        List<ReminderTaskVO> actual = reminderTaskTool.queryReminders(1L);

        assertThat(actual).hasSize(1);
        verify(reminderTaskService).listTasks(1L);
    }

    @Test
    void shouldDelegateUpdateReminderStatusToReminderTaskService() {
        ReminderTaskStatusUpdateRequest request = new ReminderTaskStatusUpdateRequest();

        reminderTaskTool.updateReminderStatus(1L, request);

        verify(reminderTaskService).updateTaskStatus(1L, request);
    }
}
