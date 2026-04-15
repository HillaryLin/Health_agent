# API

## 统一说明
- 接口统一返回 `Result<T>`
- 返回结构：
  - `code`
  - `message`
  - `data`
- 当前服务默认本地地址：
  - `http://127.0.0.1:8080`
- 当前已接入 OpenAPI 3 / Swagger UI：
  - OpenAPI 文档：`/v3/api-docs`
  - Swagger UI：`/swagger-ui/index.html`
- 可用于：
  - 浏览器直接调试接口
  - Apifox 通过 OpenAPI URL 导入接口
- 接口职责建议：
  - `/api/agent/chat`：用户自然语言统一入口
  - `/api/analysis/trend`、`/api/health/daily/detail`、`/api/health/metric`：前端页面、图表、卡片等结构化数据接口

## 1. 健康档案接口

### GET `/api/profile`
查询用户健康档案。

#### 参数
- `userId`：Long，必填

#### 返回
- `ProfileVO`

### POST `/api/profile`
创建健康档案。

#### 入参
- `ProfileSaveRequest`
  - `userId`
  - `age`
  - `gender`
  - `height`
  - `weight`
  - `healthGoal`
  - `chronicTags`
  - `reminderPreference`

#### 返回
- `ProfileVO`

### PUT `/api/profile`
更新健康档案。

#### 入参
- `ProfileUpdateRequest`

#### 返回
- `ProfileVO`

## 2. 每日健康汇总接口

### POST `/api/health/daily`
新增单条每日健康汇总。

#### 入参
- `HealthDailySaveRequest`
  - `userId`
  - `recordDate`
  - `sleepHours`
  - `deepSleepHours`
  - `steps`
  - `activityMinutes`
  - `restingHeartRate`
  - `avgHeartRate`
  - `maxHeartRate`
  - `minHeartRate`
  - `avgSpo2`
  - `minSpo2`
  - `systolicBp`
  - `diastolicBp`
  - `source`

#### 返回
- `HealthDailySummaryVO`

### POST `/api/health/daily/import`
批量导入每日健康汇总。

#### 入参
- `HealthDailyImportRequest`
  - `userId`
  - `records`

#### 返回
- `List<HealthDailySummaryVO>`

### GET `/api/health/daily`
按用户和时间范围查询每日健康汇总。

#### 参数
- `userId`：Long，必填
- `startDate`：LocalDate，选填
- `endDate`：LocalDate，选填

#### 返回
- `List<HealthDailySummaryVO>`

### GET `/api/health/daily/latest`
查询最新一条每日健康汇总。

#### 参数
- `userId`：Long，必填

#### 返回
- `HealthDailySummaryVO`

### GET `/api/health/daily/detail`
查询某一天的健康详情。

#### 参数
- `userId`：Long，必填
- `recordDate`：LocalDate，必填

#### 返回
- `HealthDailyDetailVO`
  - `summary`
  - `heartRateRecords`
  - `spo2Records`

#### 说明
- 该接口用于返回某一天的汇总数据和当天的心率/血氧明细列表。
- 当前没有把明细列表直接塞进 `HealthDailySummaryVO`，而是通过独立详情对象返回。

## 3. 健康指标明细接口

### POST `/api/health/metric`
新增单条健康指标明细。

#### 入参
- `HealthMetricSaveRequest`
  - `userId`
  - `metricType`
  - `recordTime`
  - `metricValue`
  - `source`

#### 返回
- `HealthMetricRecordVO`

### POST `/api/health/metric/import`
批量导入健康指标明细。

#### 入参
- `HealthMetricImportRequest`
  - `userId`
  - `records`

#### 返回
- `List<HealthMetricRecordVO>`

### GET `/api/health/metric`
查询指标明细。

#### 参数
- `userId`：Long，必填
- `metricType`：String，选填
- `startTime`：LocalDateTime，选填
- `endTime`：LocalDateTime，选填

#### 返回
- `List<HealthMetricRecordVO>`

## 4. 趋势分析接口

### GET `/api/analysis/trend`
趋势分析接口。

#### 参数
- `userId`：Long，必填
- `metric`：String，必填
  - `sleep`
  - `heart_rate`
  - `activity`
  - `spo2`
- `days`：Integer，选填，默认 `7`
  - 当前校验范围：`1 ~ 30`

#### 返回
- `TrendAnalysisVO`
  - `metric`
  - `days`
  - `trend`
  - `summary`
  - 各指标分析字段

#### 说明
- 当前实现基于最近 N 条有效日数据，而不是严格按自然日倒推。
- 该接口更适合前端可视化、图表和结构化展示场景。
- 如果是用户直接用自然语言提问，建议优先走 `/api/agent/chat`。

## 5. 提醒任务接口

### POST `/api/task`
创建提醒任务。

#### 入参
- `ReminderTaskCreateRequest`
  - `userId`
  - `taskType`
  - `content`
  - `triggerTime`
  - `repeatRule`
  - `source`
  - `priority`

#### 返回
- `ReminderTaskVO`

### GET `/api/task`
查询用户提醒任务列表。

#### 参数
- `userId`：Long，必填

#### 返回
- `List<ReminderTaskVO>`

### PUT `/api/task/{taskId}/status`
更新任务状态。

#### 路径参数
- `taskId`

#### 入参
- `ReminderTaskStatusUpdateRequest`
  - `status`

#### 返回
- `Result<Void>`

### DELETE `/api/task/{taskId}`
删除提醒任务。

#### 路径参数
- `taskId`

#### 返回
- `Result<Void>`

## 6. Agent 对话接口

### POST `/api/agent/chat`
Agent 自然语言入口。

#### 定位
- 这是当前用户自然语言主入口。
- 用户关于趋势、建议、提醒、知识问答、追问等问题，优先从这里进入。
- Agent 内部再决定是否调用趋势分析、提醒任务、RAG 或模型回答能力。

#### 入参
- `AgentChatRequest`
  - `userId`
  - `sessionId`
  - `message`

#### 返回
- `AgentChatResponseVO`
  - `sessionId`
  - `intent`
  - `reply`
  - `usedTools`
  - `suggestions`
  - `task`
  - `recommendedTaskDraft`

#### `recommendedTaskDraft` 说明
- 当 Agent 认为当前回答很适合顺手生成提醒，但还不应该直接静默创建任务时，会返回一个结构化提醒草案。
- 字段包括：
  - `taskType`
  - `content`
  - `triggerTime`
  - `repeatRule`
  - `source`
  - `priority`
- 当前前端可将其作为“一键创建提醒”的候选对象展示给用户。
- 当前常见场景：
  - 睡眠建议 / 睡眠趋势下降 -> 推荐睡眠提醒
  - 活动量不足 -> 推荐运动提醒
  - 心率 / 血氧关注 -> 推荐记录或关注提醒

#### 当前已支持的典型问法
- 趋势分析
  - `我最近睡眠怎么样`
  - `我最近心率是不是偏高`
  - `我这周活动量够吗`
  - `我最近血氧正常吗`
- 日内趋势分析
  - `我今天一天的血氧趋势是什么样的`
  - `我今天心率波动大吗`
  - 说明：
    - 当识别为“今天/今天一天 + 心率或血氧 + 趋势/波动/变化”时，会优先使用 `health_metric_record`
    - 当前为演示稳定性，默认按用户最近一个有数据的健康日期查询当天明细
- 提醒创建
  - `提醒我每天晚上11点睡觉`
- 健康问答 / RAG
  - `血氧偏低一般要注意什么`
  - `这个项目里血压第一版支持分析吗`
  - `task`

#### 当前支持的主要能力
- 趋势分析问法
- 提醒创建问法
- 健康知识问答
- 基于 Redis 短期记忆的追问承接

## 当前主要 VO

### ProfileVO
- `userId`
- `age`
- `gender`
- `height`
- `weight`
- `healthGoal`
- `chronicTags`
- `reminderPreference`

### HealthDailySummaryVO
- `recordDate`
- `sleepHours`
- `deepSleepHours`
- `steps`
- `activityMinutes`
- `restingHeartRate`
- `avgHeartRate`
- `maxHeartRate`
- `minHeartRate`
- `avgSpo2`
- `minSpo2`

### HealthDailyDetailVO
- `summary`
- `heartRateRecords`
- `spo2Records`

### HealthMetricRecordVO
- `metricType`
- `recordTime`
- `metricValue`

### TrendAnalysisVO
- `metric`
- `days`
- `trend`
- `summary`
- `averageSleepHours`
- `averageDeepSleepHours`
- `insufficientSleepDays`
- `averageRestingHeartRate`
- `averageHeartRate`
- `maxHeartRate`
- `abnormalDays`
- `averageSteps`
- `averageActivityMinutes`
- `lowActivityDays`
- `averageSpo2`
- `minSpo2`
- `lowSpo2Days`

### ReminderTaskVO
- `taskId`
- `taskType`
- `content`
- `triggerTime`
- `repeatRule`
- `source`
- `status`
- `priority`

### AgentChatResponseVO
- `sessionId`
- `intent`
- `reply`
- `usedTools`
- `suggestions`
- `task`
