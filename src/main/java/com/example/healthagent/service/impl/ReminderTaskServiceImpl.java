package com.example.healthagent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.common.enums.DataSourceTypeEnum;
import com.example.healthagent.common.enums.ReminderRepeatRuleEnum;
import com.example.healthagent.common.enums.ReminderStatusEnum;
import com.example.healthagent.common.enums.ReminderTaskTypeEnum;
import com.example.healthagent.common.exception.BusinessException;
import com.example.healthagent.common.result.ResultCode;
import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.dto.task.ReminderTaskStatusUpdateRequest;
import com.example.healthagent.entity.ReminderTask;
import com.example.healthagent.mapper.ReminderTaskMapper;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.vo.task.ReminderTaskVO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ReminderTaskServiceImpl implements ReminderTaskService {

    private static final DateTimeFormatter DEFAULT_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_MINUTE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter TIME_ONLY_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final ReminderTaskMapper reminderTaskMapper;

    @Override
    public ReminderTaskVO createTask(ReminderTaskCreateRequest request) {
        ReminderTask entity = new ReminderTask();
        entity.setUserId(request.getUserId());
        entity.setTaskType(normalizeTaskType(request.getTaskType()));
        entity.setContent(request.getContent());
        entity.setTriggerTime(parseTriggerTime(request.getTriggerTime()));
        entity.setRepeatRule(normalizeRepeatRule(request.getRepeatRule()));
        entity.setSource(normalizeSource(request.getSource()));
        entity.setStatus(ReminderStatusEnum.PENDING.name());
        entity.setPriority(request.getPriority());
        LocalDateTime now = LocalDateTime.now();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        reminderTaskMapper.insert(entity);
        return toVO(entity);
    }

    @Override
    public List<ReminderTaskVO> listTasks(Long userId) {
        return reminderTaskMapper.selectList(
            new LambdaQueryWrapper<ReminderTask>()
                .eq(ReminderTask::getUserId, userId)
                .orderByDesc(ReminderTask::getTriggerTime)
        ).stream().map(this::toVO).toList();
    }

    @Override
    public void updateTaskStatus(Long taskId, ReminderTaskStatusUpdateRequest request) {
        ReminderTask task = reminderTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Reminder task not found");
        }
        task.setStatus(normalizeStatus(request.getStatus()));
        task.setUpdateTime(LocalDateTime.now());
        reminderTaskMapper.updateById(task);
    }

    @Override
    public void deleteTask(Long taskId) {
        ReminderTask task = reminderTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Reminder task not found");
        }
        reminderTaskMapper.deleteById(taskId);
    }

    private ReminderTaskVO toVO(ReminderTask entity) {
        ReminderTaskVO vo = new ReminderTaskVO();
        vo.setTaskId(entity.getId());
        vo.setTaskType(normalizeEnumDisplay(entity.getTaskType()));
        vo.setContent(entity.getContent());
        vo.setTriggerTime(formatTriggerTime(entity.getTriggerTime()));
        vo.setRepeatRule(normalizeEnumDisplay(entity.getRepeatRule()));
        vo.setSource(normalizeEnumDisplay(entity.getSource()));
        vo.setStatus(normalizeEnumDisplay(entity.getStatus()));
        vo.setPriority(entity.getPriority());
        return vo;
    }

    private LocalDateTime parseTriggerTime(String triggerTime) {
        if (!StringUtils.hasText(triggerTime)) {
            return null;
        }
        try {
            return LocalDateTime.parse(triggerTime);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDateTime.parse(triggerTime, DEFAULT_DATE_TIME_FORMATTER);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDateTime.parse(triggerTime, DATE_TIME_MINUTE_FORMATTER);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDateTime.of(LocalDate.now(), LocalTime.parse(triggerTime, TIME_ONLY_FORMATTER));
        } catch (DateTimeParseException ignored) {
        }
        throw new BusinessException(ResultCode.BAD_REQUEST, "Unsupported triggerTime format");
    }

    private String formatTriggerTime(LocalDateTime triggerTime) {
        if (triggerTime == null) {
            return null;
        }
        return triggerTime.format(DEFAULT_DATE_TIME_FORMATTER);
    }

    private String normalizeTaskType(String taskType) {
        return validateEnumValue(taskType, ReminderTaskTypeEnum.class, "Unsupported taskType");
    }

    private String normalizeRepeatRule(String repeatRule) {
        return validateEnumValue(repeatRule, ReminderRepeatRuleEnum.class, "Unsupported repeatRule");
    }

    private String normalizeSource(String source) {
        if (!StringUtils.hasText(source)) {
            return DataSourceTypeEnum.USER.name();
        }
        return validateEnumValue(source, DataSourceTypeEnum.class, "Unsupported source");
    }

    private String normalizeStatus(String status) {
        return validateEnumValue(status, ReminderStatusEnum.class, "Unsupported status");
    }

    private <E extends Enum<E>> String validateEnumValue(String rawValue, Class<E> enumClass, String errorMessage) {
        if (!StringUtils.hasText(rawValue)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, errorMessage);
        }
        String normalizedValue = rawValue.trim().toUpperCase(Locale.ROOT);
        try {
            return Enum.valueOf(enumClass, normalizedValue).name();
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ResultCode.BAD_REQUEST, errorMessage + ": " + rawValue);
        }
    }

    private String normalizeEnumDisplay(String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
