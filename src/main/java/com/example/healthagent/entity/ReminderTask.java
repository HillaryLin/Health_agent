package com.example.healthagent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("reminder_task")
public class ReminderTask {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String taskType;
    private String content;
    private LocalDateTime triggerTime;
    private String repeatRule;
    private String source;
    private String status;
    private Integer priority;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
