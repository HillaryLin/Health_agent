package com.example.healthagent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("long_term_memory")
public class LongTermMemory {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String memoryType;
    private String memoryKey;
    private String memoryValue;
    private String source;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
