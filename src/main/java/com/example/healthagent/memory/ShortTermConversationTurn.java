package com.example.healthagent.memory;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ShortTermConversationTurn {

    private String role;
    private String intent;
    private String topic;
    private String content;
    private LocalDateTime timestamp;
}
