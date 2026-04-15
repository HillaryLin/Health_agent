DROP TABLE IF EXISTS knowledge_document;
DROP TABLE IF EXISTS long_term_memory;
DROP TABLE IF EXISTS reminder_task;
DROP TABLE IF EXISTS health_metric_record;
DROP TABLE IF EXISTS health_daily_summary;
DROP TABLE IF EXISTS user_health_profile;

CREATE TABLE user_health_profile (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    age INT,
    gender VARCHAR(32),
    height DECIMAL(6, 2),
    weight DECIMAL(6, 2),
    health_goal VARCHAR(255),
    chronic_tags VARCHAR(255),
    reminder_preference VARCHAR(255),
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL
);

CREATE TABLE health_daily_summary (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    record_date DATE NOT NULL,
    sleep_hours DECIMAL(4, 2),
    deep_sleep_hours DECIMAL(4, 2),
    steps INT,
    activity_minutes INT,
    resting_heart_rate INT,
    avg_heart_rate INT,
    max_heart_rate INT,
    min_heart_rate INT,
    avg_spo2 DECIMAL(4, 2),
    min_spo2 DECIMAL(4, 2),
    systolic_bp INT,
    diastolic_bp INT,
    source VARCHAR(32),
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL
);

CREATE TABLE health_metric_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    metric_type VARCHAR(32) NOT NULL,
    record_time DATETIME NOT NULL,
    metric_value DECIMAL(6, 2) NOT NULL,
    source VARCHAR(32),
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL
);

CREATE TABLE reminder_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    task_type VARCHAR(64) NOT NULL,
    content VARCHAR(255) NOT NULL,
    trigger_time DATETIME,
    repeat_rule VARCHAR(32),
    source VARCHAR(32),
    status VARCHAR(32),
    priority INT,
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL
);

CREATE TABLE long_term_memory (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    memory_type VARCHAR(64) NOT NULL,
    memory_key VARCHAR(128) NOT NULL,
    memory_value TEXT,
    source VARCHAR(32),
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL
);

CREATE TABLE knowledge_document (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(64) NOT NULL,
    content TEXT NOT NULL,
    source VARCHAR(128),
    status VARCHAR(32),
    create_time DATETIME NOT NULL,
    update_time DATETIME NOT NULL
);

INSERT INTO user_health_profile (
    user_id, age, gender, height, weight, health_goal, chronic_tags, reminder_preference, create_time, update_time
) VALUES (
    1, 29, 'male', 175.00, 70.50, '提升睡眠质量，增加每周活动量', '轻度焦虑倾向', '夜间提醒',
    '2026-04-01 08:00:00', '2026-04-14 08:00:00'
);

INSERT INTO health_daily_summary (
    user_id, record_date, sleep_hours, deep_sleep_hours, steps, activity_minutes,
    resting_heart_rate, avg_heart_rate, max_heart_rate, min_heart_rate,
    avg_spo2, min_spo2, systolic_bp, diastolic_bp, source, create_time, update_time
) VALUES
    (1, '2026-04-05', 7.40, 2.10, 9200, 62, 66, 79, 128, 58, 97.90, 96.40, 121, 79, 'device', '2026-04-05 23:30:00', '2026-04-05 23:30:00'),
    (1, '2026-04-06', 7.10, 2.00, 8700, 58, 67, 80, 130, 59, 97.80, 96.30, 120, 78, 'device', '2026-04-06 23:30:00', '2026-04-06 23:30:00'),
    (1, '2026-04-07', 6.90, 1.90, 8200, 55, 69, 82, 132, 60, 97.70, 96.10, 122, 80, 'device', '2026-04-07 23:30:00', '2026-04-07 23:30:00'),
    (1, '2026-04-08', 6.60, 1.70, 6400, 44, 72, 84, 136, 61, 97.40, 95.50, 123, 81, 'device', '2026-04-08 23:30:00', '2026-04-08 23:30:00'),
    (1, '2026-04-09', 6.30, 1.60, 5900, 40, 74, 86, 138, 62, 97.10, 95.00, 124, 82, 'device', '2026-04-09 23:30:00', '2026-04-09 23:30:00'),
    (1, '2026-04-10', 6.10, 1.50, 4800, 32, 76, 87, 140, 63, 96.80, 94.60, 125, 83, 'device', '2026-04-10 23:30:00', '2026-04-10 23:30:00'),
    (1, '2026-04-11', 5.90, 1.40, 4300, 30, 77, 88, 142, 64, 96.60, 94.30, 126, 83, 'device', '2026-04-11 23:30:00', '2026-04-11 23:30:00'),
    (1, '2026-04-12', 5.80, 1.30, 3900, 28, 79, 90, 145, 65, 96.20, 93.90, 127, 84, 'device', '2026-04-12 23:30:00', '2026-04-12 23:30:00'),
    (1, '2026-04-13', 5.70, 1.20, 3600, 24, 80, 91, 148, 66, 96.00, 93.70, 128, 85, 'device', '2026-04-13 23:30:00', '2026-04-13 23:30:00'),
    (1, '2026-04-14', 5.60, 1.10, 3400, 22, 81, 92, 150, 67, 95.80, 93.50, 129, 85, 'device', '2026-04-14 23:30:00', '2026-04-14 23:30:00');

INSERT INTO health_metric_record (
    user_id, metric_type, record_time, metric_value, source, create_time, update_time
)
WITH RECURSIVE seq AS (
    SELECT 0 AS n
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 95
)
SELECT
    1,
    'heart_rate',
    TIMESTAMP('2026-04-14 07:00:00') + INTERVAL (n * 10) MINUTE,
    ROUND(
        CASE
            WHEN n BETWEEN 0 AND 11 THEN 71 + MOD(n, 6) * 1.8
            WHEN n BETWEEN 12 AND 17 THEN 82 + (n - 12) * 3.2
            WHEN n BETWEEN 18 AND 23 THEN 98 - (n - 18) * 2.4
            WHEN n BETWEEN 24 AND 47 THEN 76 + MOD(n, 8) * 1.5
            WHEN n BETWEEN 48 AND 59 THEN 88 + (n - 48) * 1.9
            WHEN n BETWEEN 60 AND 71 THEN 109 - (n - 60) * 2.1
            WHEN n BETWEEN 72 AND 83 THEN 78 + MOD(n, 6) * 1.3
            ELSE 73 + MOD(n, 10) * 1.4
        END,
        2
    ),
    'device',
    TIMESTAMP('2026-04-14 07:00:00') + INTERVAL (n * 10) MINUTE,
    TIMESTAMP('2026-04-14 07:00:00') + INTERVAL (n * 10) MINUTE
FROM seq;

INSERT INTO health_metric_record (
    user_id, metric_type, record_time, metric_value, source, create_time, update_time
)
WITH RECURSIVE seq AS (
    SELECT 0 AS n
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 95
)
SELECT
    1,
    'spo2',
    TIMESTAMP('2026-04-14 07:00:00') + INTERVAL (n * 10) MINUTE,
    ROUND(
        CASE
            WHEN n IN (50, 51, 52) THEN 94.20
            WHEN n IN (78, 79) THEN 93.50
            WHEN n BETWEEN 0 AND 17 THEN 96.80 - MOD(n, 6) * 0.10
            WHEN n BETWEEN 18 AND 41 THEN 96.30 - MOD(n, 8) * 0.08
            WHEN n BETWEEN 42 AND 65 THEN 95.90 - MOD(n, 10) * 0.10
            ELSE 95.40 - MOD(n, 12) * 0.08
        END,
        2
    ),
    'device',
    TIMESTAMP('2026-04-14 07:00:00') + INTERVAL (n * 10) MINUTE,
    TIMESTAMP('2026-04-14 07:00:00') + INTERVAL (n * 10) MINUTE
FROM seq;

INSERT INTO reminder_task (
    user_id, task_type, content, trigger_time, repeat_rule, source, status, priority, create_time, update_time
) VALUES
    (1, 'sleep', '提醒我晚上11点准备休息', '2026-04-14 23:00:00', 'DAILY', 'user', 'PENDING', 1, '2026-04-14 08:00:00', '2026-04-14 08:00:00'),
    (1, 'report', '每周查看一次健康总结', '2026-04-19 09:00:00', 'WEEKLY', 'agent', 'PENDING', 2, '2026-04-14 08:05:00', '2026-04-14 08:05:00');

INSERT INTO long_term_memory (
    user_id, memory_type, memory_key, memory_value, source, create_time, update_time
) VALUES
    (1, 'goal', 'primary_goal', '提升睡眠质量，并逐步恢复稳定运动习惯', 'system', '2026-04-14 08:10:00', '2026-04-14 08:10:00'),
    (1, 'preference', 'preferred_summary_style', '偏好简洁、可执行的总结风格', 'agent', '2026-04-14 08:12:00', '2026-04-14 08:12:00');

INSERT INTO knowledge_document (
    title, category, content, source, status, create_time, update_time
) VALUES
    (
        '健康管理分析规则总览',
        'general',
        '本项目是个人健康管理 Agent，不是医疗诊断系统。第一版分析睡眠、心率、步数、活动时长和血氧。睡眠不足定义为 sleep_hours < 6；低活动定义为 steps < 5000；低血氧天数定义为 min_spo2 < 95 或 avg_spo2 < 95。趋势判断采用最近 N 条数据的前半段与后半段比较：睡眠阈值 0.5 小时，心率阈值 3 次/分，步数阈值 1000 步，血氧阈值 0.5。',
        'mvp_seed',
        'ACTIVE',
        '2026-04-14 08:20:00',
        '2026-04-14 08:20:00'
    ),
    (
        '产品边界与回答约束',
        'general',
        '本系统只做健康管理辅助，不做医疗诊断，不做症状问诊，不提供处方建议，也不处理挂号、医生、科室、排班相关业务。血氧偏低时只能给出关注建议和复测建议，不能直接下医学结论。血压字段当前仅预留，第一版不分析血压。',
        'mvp_seed',
        'ACTIVE',
        '2026-04-14 08:22:00',
        '2026-04-14 08:22:00'
    ),
    (
        '睡眠改善建议模板',
        'sleep',
        '当最近 7 天平均睡眠偏低、睡眠不足天数较多或睡眠趋势下降时，回答应优先给出可执行建议：固定入睡和起床时间；睡前 1 小时减少屏幕刺激；减少下午和晚间咖啡因摄入；如果最近连续多天睡眠不足，可以先从每天提前 20 到 30 分钟上床开始调整。可推荐提醒模板：提醒我每天晚上 11 点准备休息。',
        'mvp_seed',
        'ACTIVE',
        '2026-04-14 08:24:00',
        '2026-04-14 08:24:00'
    ),
    (
        '活动量不足建议模板',
        'exercise',
        '当最近平均步数偏低、低活动天数较多或活动趋势下降时，建议应强调渐进增加：先从每天多走 1000 到 2000 步开始；每工作一段时间后起身活动 3 到 5 分钟；饭后安排短时间散步；先建立稳定活动频率，再逐步增加时长和步数。可推荐提醒模板：提醒我每天晚上 7 点运动。',
        'mvp_seed',
        'ACTIVE',
        '2026-04-14 08:26:00',
        '2026-04-14 08:26:00'
    ),
    (
        '血氧偏低关注建议模板',
        'spo2',
        '当 min_spo2 < 95、avg_spo2 < 95，或者用户问血氧偏低要注意什么时，回答应优先提醒用户复测并确认设备佩戴是否准确，再结合疲劳、睡姿、休息状态和呼吸是否顺畅一起观察。如果是偶发偏低，可以建议继续关注趋势；如果连续多次偏低或伴随胸闷、气短、明显不适，应建议及时就医。禁止直接下肺部疾病或心脏疾病结论。',
        'mvp_seed',
        'ACTIVE',
        '2026-04-14 08:28:00',
        '2026-04-14 08:28:00'
    ),
    (
        '静息心率与平均心率解释',
        'heart_rate',
        'resting_heart_rate 表示静息状态下的心率，更适合观察恢复情况、压力状态和作息变化；avg_heart_rate 表示全天平均心率，更容易受到活动量、情绪和工作节奏影响；max_heart_rate 主要用于展示，不作为诊断依据。用户问最近心率是不是偏高时，应优先结合静息心率趋势回答；问平均心率和静息心率区别时，应明确说明静息心率更能反映基础状态。',
        'mvp_seed',
        'ACTIVE',
        '2026-04-14 08:30:00',
        '2026-04-14 08:30:00'
    );
