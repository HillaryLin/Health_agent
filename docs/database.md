# Database

## 数据库概览
当前项目使用 MySQL。
初始化 SQL 位于：
- `src/main/resources/sql/init_health_agent_mvp.sql`
- `src/main/resources/sql/update_rag_seed_documents.sql`

当前第一版核心表共 6 张：
- `user_health_profile`
- `health_daily_summary`
- `health_metric_record`
- `reminder_task`
- `long_term_memory`
- `knowledge_document`

## 1. user_health_profile
用户健康档案表。

### 字段
- `id`：主键
- `user_id`：用户 ID
- `age`：年龄
- `gender`：性别
- `height`：身高（cm）
- `weight`：体重（kg）
- `health_goal`：健康目标
- `chronic_tags`：慢病标签
- `reminder_preference`：提醒偏好
- `create_time`：创建时间
- `update_time`：更新时间

### 说明
- 当前系统没有独立 `user` 表，`user_id` 作为业务维度直接使用。

## 2. health_daily_summary
每日健康汇总表，是趋势分析的核心数据源。

### 字段
- `id`：主键
- `user_id`：用户 ID
- `record_date`：记录日期
- `sleep_hours`：睡眠时长
- `deep_sleep_hours`：深睡时长
- `steps`：步数
- `activity_minutes`：活动时长
- `resting_heart_rate`：静息心率
- `avg_heart_rate`：平均心率
- `max_heart_rate`：最高心率
- `min_heart_rate`：最低心率
- `avg_spo2`：平均血氧
- `min_spo2`：最低血氧
- `systolic_bp`：收缩压
- `diastolic_bp`：舒张压
- `source`：数据来源
- `create_time`：创建时间
- `update_time`：更新时间

### 说明
- 第一版趋势分析基于该表完成。
- 血压字段已预留，但当前第一版不参与分析。

## 3. health_metric_record
健康指标明细表，用于更细粒度的时序指标。

### 字段
- `id`：主键
- `user_id`：用户 ID
- `metric_type`：指标类型
- `record_time`：记录时间
- `metric_value`：指标值
- `source`：数据来源
- `create_time`：创建时间
- `update_time`：更新时间

### 当前支持的 `metric_type`
- `heart_rate`
- `spo2`

### 当前演示数据粒度
- 当前初始化演示数据中，`2026-04-14` 的 `heart_rate` 和 `spo2` 已按 `10 分钟一条` 生成。
- 时间范围为 `07:00` 到 `22:50`。
- 这批数据主要用于：
  - 日内趋势分析
  - 当天详情图表展示
  - Agent 对“今天一天的心率/血氧趋势”类问题的验证

## 4. reminder_task
提醒任务表。

### 字段
- `id`：主键
- `user_id`：用户 ID
- `task_type`：任务类型
- `content`：提醒内容
- `trigger_time`：触发时间
- `repeat_rule`：重复规则
- `source`：来源
- `status`：状态
- `priority`：优先级
- `create_time`：创建时间
- `update_time`：更新时间

### 当前主要业务值
- `task_type`
  - `SLEEP`
  - `EXERCISE`
  - `MEDICATION`
  - `REPORT`
- `repeat_rule`
  - `ONCE`
  - `DAILY`
  - `WEEKLY`
- `status`
  - `PENDING`
  - `COMPLETED`
  - `CANCELLED`

## 5. long_term_memory
长期记忆表。

### 字段
- `id`：主键
- `user_id`：用户 ID
- `memory_type`：记忆类型
- `memory_key`：记忆键
- `memory_value`：记忆值
- `source`：来源
- `create_time`：创建时间
- `update_time`：更新时间

### 说明
- 当前表和基础服务已存在，并已接入 Agent 主链路。
- 当前主要使用的记忆键包括：
  - `primary_goal`
  - `preferred_summary_style`
  - `focus_metric`
  - `last_conclusion_sleep`
  - `last_conclusion_heart_rate`
  - `last_conclusion_activity`
  - `last_conclusion_spo2`

## 6. knowledge_document
知识文档表，用于最小 RAG。

### 字段
- `id`：主键
- `title`：标题
- `category`：分类
- `content`：正文
- `source`：来源
- `status`：状态
- `create_time`：创建时间
- `update_time`：更新时间

### 当前知识内容类型
- 健康管理分析规则
- 产品边界与回答约束
- 睡眠改善建议模板
- 活动量不足建议模板
- 血氧偏低关注建议模板
- 静息心率与平均心率解释

## 表关系
- `user_health_profile.user_id`
  -> `health_daily_summary.user_id`
  -> `health_metric_record.user_id`
  -> `reminder_task.user_id`
  -> `long_term_memory.user_id`

说明：
- 当前没有显式外键约束。
- 关系是通过业务上的 `user_id` 维护的。

## 当前分析规则与表字段映射

### 睡眠
- 来源表：`health_daily_summary`
- 使用字段：
  - `sleep_hours`
  - `deep_sleep_hours`
- 当前规则：
  - `sleep_hours < 6` 记为睡眠不足

### 心率
- 来源表：`health_daily_summary`
- 使用字段：
  - `resting_heart_rate`
  - `avg_heart_rate`
  - `max_heart_rate`
- 当前规则：
  - `resting_heart_rate > 75` 记为异常天数

### 活动量
- 来源表：`health_daily_summary`
- 使用字段：
  - `steps`
  - `activity_minutes`
- 当前规则：
  - `steps < 5000` 记为低活动天数

### 血氧
- 来源表：`health_daily_summary`
- 使用字段：
  - `avg_spo2`
  - `min_spo2`
- 当前规则：
  - `min_spo2 < 95` 或 `avg_spo2 < 95` 记为低血氧天数

## 初始化数据说明
- 当前初始化 SQL 已包含：
  - 1 条用户健康档案
  - 10 天健康汇总数据
  - `2026-04-14` 当天按 10 分钟粒度生成的心率/血氧明细数据
  - 提醒任务样例
  - 长期记忆样例
  - 知识文档样例
- 初始化数据主要用于本地演示和趋势分析验证。
