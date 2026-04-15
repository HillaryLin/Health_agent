# Architecture

## 系统定位
本项目是一个面向智能穿戴数据场景的个人健康管理 Agent 后端。
系统围绕睡眠、步数、活动时长、心率、血氧等健康数据，提供数据录入、查询、趋势分析、提醒任务管理和智能问答能力。
项目只做健康管理辅助，不做医疗诊断。

## 当前技术架构
- Java 17
- Spring Boot 3.5
- MyBatis-Plus
- MySQL
- Redis
- LangChain4j
- Qwen（通过 DashScope OpenAI 兼容接口接入）

## 当前模块结构
- `common`
  - 统一返回体、异常处理、枚举
- `config`
  - MyBatis-Plus 配置
  - LangChain4j / Qwen 配置
- `controller`
  - 对外 HTTP 接口
- `dto`
  - 接口入参对象
- `entity`
  - 数据库实体
- `mapper`
  - MyBatis-Plus `BaseMapper`
- `service`
  - 业务服务接口
- `service/impl`
  - 业务服务实现
- `memory`
  - 短期对话记忆对象
- `vo`
  - 接口出参对象

## 主要模块职责

### 1. 健康档案模块
- 负责用户健康档案保存、更新、查询
- 主要对象：
  - `UserHealthProfile`
  - `ProfileService`
  - `ProfileController`

### 2. 每日健康汇总模块
- 负责按天存储健康汇总数据
- 支持单条录入、批量导入、时间范围查询、最新记录查询、某天详情查询
- 主要对象：
  - `HealthDailySummary`
  - `HealthDailyService`
  - `HealthDailyController`
  - `HealthDailyDetailVO`

### 3. 健康指标明细模块
- 负责心率、血氧等细粒度指标明细
- 支持单条录入、批量导入、按时间区间查询
- 也作为“某天详情”接口中的明细数据来源
- 主要对象：
  - `HealthMetricRecord`
  - `HealthMetricService`
  - `HealthMetricController`

### 4. 趋势分析模块
- 基于 `health_daily_summary` 做近 N 条有效日数据分析
- 对 `heart_rate` 和 `spo2`，已额外支持基于 `health_metric_record` 的日内趋势分析
- 当前更偏底层能力层，主要被 Agent 和前端结构化可视化接口复用
- 当前支持：
  - 睡眠趋势
  - 心率趋势
  - 活动量趋势
  - 血氧趋势
  - 心率日内趋势
  - 血氧日内趋势
- 当前规则为：
  - 指标聚合
  - 前半段 vs 后半段趋势判断
  - 中文 summary 生成
- 主要对象：
  - `TrendAnalysisService`
  - `TrendAnalysisServiceImpl`
  - `AnalysisController`

### 5. 提醒任务模块
- 负责提醒任务创建、查询、状态更新、删除
- 当前支持：
  - `ONCE`
  - `DAILY`
  - `WEEKLY`
- 主要对象：
  - `ReminderTask`
  - `ReminderTaskService`
  - `ReminderTaskController`

### 6. Agent Chat 模块
- 负责用户自然语言统一入口
- 当前能力：
  - 趋势分析请求路由
  - 提醒创建请求路由
  - 提醒任务草案推荐
  - 健康问答与建议问答
  - 基于短期记忆的追问承接
  - 基于长期记忆的个性化上下文增强
- 当前职责定位：
  - 面向用户会话场景的主入口
  - 用户自然语言问题优先走 `/api/agent/chat`
  - 再由 Agent 内部路由到趋势分析、提醒任务、RAG、模型回答等能力
- 主要对象：
  - `AgentChatService`
  - `AgentChatServiceImpl`
  - `AgentController`

### 7. RAG 模块
- 当前为最小实现，不是向量检索
- 通过 `knowledge_document` 做规则/关键词召回
- 将召回内容拼接进模型上下文
- 主要对象：
  - `RagService`
  - `RagServiceImpl`

### 8. 短期记忆模块
- 基于 Redis 存储最近多轮对话
- 以 `sessionId` 作为 key
- 当前存储内容：
  - `role`
  - `intent`
  - `topic`
  - `content`
  - `timestamp`
- 主要对象：
  - `ShortTermConversationTurn`
  - `ShortTermMemoryService`
  - `ShortTermMemoryServiceImpl`

### 9. 长期记忆模块
- 基于 MySQL 的 `long_term_memory`
- 当前已接入 Agent 主链路
- 当前读取的关键记忆包括：
  - `primary_goal`
  - `preferred_summary_style`
  - `focus_metric`
  - `last_conclusion_<topic>`
- 当前写入规则包括：
  - 趋势分析后沉淀最近结论
  - 用户明确表达关注某类指标时沉淀关注点
  - 档案目标可同步为长期目标
- 主要对象：
  - `LongTermMemoryService`
  - `LongTermMemoryServiceImpl`

### 10. 接口文档模块
- 当前已接入 OpenAPI 3 / Swagger UI
- 可通过 `/v3/api-docs` 生成标准 OpenAPI 文档
- 可通过 `/swagger-ui/index.html` 进行在线接口调试
- 主要对象：
  - `OpenApiConfig`

## 当前调用链

### 结构化趋势接口调用链
`AnalysisController`
-> `TrendAnalysisService`
-> `TrendAnalysisServiceImpl`
-> `HealthDailySummaryMapper`
-> MySQL

说明：
- 该链路主要服务前端页面、图表、卡片等结构化数据展示。
- 当前 `/api/analysis/trend` 更适合可视化场景，不是用户自然语言主入口。

### Agent 趋势分析调用链
`AgentController`
-> `AgentChatService`
-> `AgentChatServiceImpl`
-> `TrendAnalysisService`
-> `TrendAnalysisServiceImpl`
-> 分流：
  - 近 N 天趋势 -> `HealthDailySummaryMapper`
  - 日内趋势 -> `HealthMetricRecordMapper`
-> MySQL

说明：
- 用户关于趋势的自然语言提问，统一先走该链路。
- Agent 负责识别是“最近 7 天趋势”还是“今天一天日内趋势”，再决定使用哪个数据源。

### 提醒任务调用链
`ReminderTaskController`
-> `ReminderTaskService`
-> `ReminderTaskServiceImpl`
-> `ReminderTaskMapper`
-> MySQL

### Agent Chat 调用链
`AgentController`
-> `AgentChatService`
-> `AgentChatServiceImpl`
-> 分流：
  - 趋势分析 -> `TrendAnalysisService`
  - 提醒创建 -> `ReminderTaskService`
  - 健康问答 -> `RagService` + `generalChatModel`
-> 短期记忆读写 -> `ShortTermMemoryService`
-> 长期记忆读写 -> `LongTermMemoryService`
-> Redis

说明：
- 这是用户自然语言主入口调用链。
- 趋势分析、提醒创建、知识问答、追问承接都从这里统一进入。

## 当前 Agent 路由逻辑
- 用户自然语言问题默认优先走 `/api/agent/chat`
- 提醒类问题优先识别
- 趋势分析类问题优先识别
- 对“今天/今天一天 + 心率或血氧 + 趋势/波动/变化”类问句，优先走日内趋势分析
- 对“建议/改善/怎么办/注意什么/为什么/规则/定义/支持吗”等问题走 `general` 或 `health_qa`
- 对“那我该怎么改善？”这类追问句，会优先从短期记忆中的最近 `topic` 继承主题
- 如果最近记忆里没有结构化 `topic`，才退回到文本内容的轻量回溯
- 在 `general / health_qa / follow_up` 场景下，会把长期目标、偏好风格、关注指标和相关主题最近结论拼进模型上下文
- 在适合提醒的场景下，会返回结构化 `recommendedTaskDraft`，供前端或用户确认后创建任务

## 当前非目标 / 未完成部分
- 不做医疗诊断
- 不做挂号、医生、科室、排班
- 不做真正向量数据库 RAG
- 不做复杂 Agent tool-calling 编排
- 不做推送闭环
