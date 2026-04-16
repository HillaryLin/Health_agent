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
- `agent`
  - Agent 编排辅助对象与轻量组件
  - Tool / Skill / 处理器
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
- `rag`
  - 文档切分、本地 embedding、内存向量库、检索器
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
  - `TrendAnalysisTool`
  - `TrendAnalysisToolImpl`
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
  - `ReminderTaskTool`
  - `ReminderTaskToolImpl`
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
  - 基于多 tool 编排的健康教练建议
- 当前职责定位：
  - 面向用户会话场景的主入口
  - 用户自然语言问题优先走 `/api/agent/chat`
  - 再由 Agent 内部路由到趋势分析、提醒任务、RAG、模型回答等能力
- 当前已完成第一刀轻量重构：
  - `IntentClassifier`：负责意图、主题、指标、天数、follow-up 的轻量识别
  - `TaskDraftFactory`：负责建议项与结构化提醒草案生成
  - `AgentChatServiceImpl` 开始从“大而全实现类”收敛为编排入口
- 当前已完成第二刀重构：
  - `TrendQueryHandler`：负责趋势分析分支的完整处理
  - 包括近 N 天趋势、日内趋势、趋势类响应组装与趋势场景提醒草案推荐
- 当前已完成第三刀重构：
  - `ReminderHandler`：负责提醒创建分支的完整处理
  - 包括任务类型识别、重复规则解析、时间解析、提醒创建与提醒类响应组装
- 当前已完成第四刀重构：
  - `HealthQaHandler`：负责一般问答、健康问答与 follow-up 分支的完整处理
  - 包括 RAG 检索、Qwen 调用、长期记忆上下文拼装、静态兜底回复与 follow-up 提示增强
- 当前已完成第 5 刀整理：
  - `MemoryContextBuilder`：负责长期记忆筛选、知识上下文拼装、最近对话上下文拼装以及通用 prompt 组装
  - `HealthQaHandler` 进一步收敛为问答编排与模型调用入口
- 当前已完成 Orchestrator 轻量重构：
  - `AgentOrchestrator`：负责意图识别、主分支路由、handler 调用和响应主题解析
  - `AgentExecutionResult`：负责封装本轮意图上下文、响应对象和落记忆所需主题
  - `AgentChatServiceImpl` 进一步收敛为 session 管理、短期记忆落盘、长期记忆沉淀的 service 边界
- 当前已开始进入 Skill 阶段：
  - `PersonalHealthCoachSkill`：第一条复杂 Skill
  - 负责在建议型问答和改善型 follow-up 场景中编排 `TrendAnalysisTool + RagTool + MemoryTool + Qwen + TaskDraftFactory`
  - `SkillRegistry`：作为后续多 Skill 扩展入口，当前先注册已有复杂 Skill
  - 当前先支持：
    - `sleep`
    - `heart_rate`
    - `activity`
    - `spo2`
    - `fatigue`
  - 设计上已预留未来扩展：
    - `diet`
    - `weight`
    - 其他健康主题
- 主要对象：
  - `AgentChatService`
  - `AgentChatServiceImpl`
  - `AgentController`
  - `AgentOrchestrator`
  - `AgentExecutionResult`
  - `IntentClassifier`
  - `TaskDraftFactory`
  - `TrendQueryHandler`
  - `ReminderHandler`
  - `HealthQaHandler`
  - `MemoryContextBuilder`
  - `SkillRegistry`
  - `PersonalHealthCoachSkill`

### 7. RAG 模块
- 当前已升级为本地向量检索 MVP
- 通过 `knowledge_document` 读取启用文档
- 通过 `DocumentSplitter` 将长文档切成 chunk
- 通过 `DeterministicEmbeddingService` 生成本地确定性向量
- 通过 `InMemoryVectorStoreService` 做内存向量召回
- 通过 `RagRetriever` 输出与原 `RagService` 兼容的知识片段
- `RagServiceImpl` 优先走向量召回，向量结果为空或异常时回退关键词/规则召回
- 当前不是生产级向量数据库方案，重点是跑通标准 RAG 管线
- 主要对象：
  - `RagService`
  - `RagServiceImpl`
  - `RagTool`
  - `RagToolImpl`
  - `DocumentChunk`
  - `DocumentSplitter`
  - `DeterministicEmbeddingService`
  - `InMemoryVectorStoreService`
  - `RagRetriever`

### 8. 短期记忆模块
- 基于 Redis 存储最近多轮对话
- 以 `sessionId` 作为 key
- 当前已升级成：
  - 最近窗口对话
  - 历史会话摘要
  - 当前主题摘要
- 最近窗口中的 turn 结构包括：
  - `role`
  - `intent`
  - `topic`
  - `content`
  - `timestamp`
- 当前摘要内容包括：
  - 最近讨论主题
  - 已形成的关键结论
  - 已给出的建议或任务
  - 按 topic 维护的简短历史摘要
- 当前压缩策略：
  - 已支持规则型压缩与模型型压缩
  - 通过 `health-agent.memory.short-term.compression-mode` 切换
  - 模型不可用或模型输出不可解析时自动回退到规则压缩
  - 超出窗口后自动把旧对话压进摘要
- 主要对象：
  - `ShortTermConversationTurn`
  - `SessionMemorySummary`
  - `ConversationMemoryCompressor`
  - `ConversationCompressor`
  - `ModelBasedConversationCompressor`
  - `ShortTermMemoryService`
  - `ShortTermMemoryServiceImpl`
  - `MemoryTool`
  - `MemoryToolImpl`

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
  - `MemoryTool`
  - `MemoryToolImpl`

### 10. 健康数据 Tool 模块
- 当前作为 Agent 学习主线中的数据访问型 Tool
- 负责对每日汇总、某天详情和指标明细查询能力做统一包装
- 主要对象：
  - `HealthDataTool`
  - `HealthDataToolImpl`

### 11. ToolRegistry 模块
- 当前作为模型 Tool Calling 的前置能力
- 负责集中管理：
  - 工具名称
  - 工具描述
  - 参数元信息
  - 动态执行映射
- 当前不是模型自动调用工具，只是先打通“动态 tool call -> 强类型 Tool”的桥
- 主要对象：
  - `AgentToolDefinition`
  - `AgentToolParameter`
  - `AgentToolCall`
  - `AgentToolResult`
  - `ToolRegistry`
  - `DefaultToolRegistry`

### 12. 模型 Tool Calling 模块
- 当前已升级为可切换策略结构
- 默认策略仍为 JSON Tool Calling MVP
- 已预留 LangChain4j 原生 Tool Calling 策略入口
- 当前只开放只读工具，避免模型直接执行有副作用操作
- 主要对象：
  - `ModelToolPlan`
  - `ModelToolCallPlanner`
  - `ModelToolCallingHandler`
  - `ToolCallingRequest`
  - `ToolCallingStrategy`
  - `JsonToolCallingStrategy`
  - `LangChain4jToolCallingStrategy`
  - `ToolCallingStrategyRouter`

### 13. 接口文档模块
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
-> `TrendQueryHandler`
-> `TrendAnalysisTool`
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
-> 读取短期记忆
-> `AgentOrchestrator`
-> `IntentClassifier`
-> 分流：
  - 趋势分析 -> `TrendQueryHandler`
  - 提醒创建 -> `ReminderHandler`
  - 一般问答 / 健康问答 / follow-up -> `HealthQaHandler`
    - 建议型问答 / 改善型 follow-up -> `PersonalHealthCoachSkill`
-> `TrendAnalysisTool / ReminderTaskTool / RagTool / MemoryTool`
-> `MemoryContextBuilder`
-> `AgentExecutionResult`
-> 短期记忆写入 -> `ShortTermMemoryService`
-> 长期记忆写入 -> `LongTermMemoryService`
-> Redis / MySQL

说明：
- 这是用户自然语言主入口调用链。
- 趋势分析、提醒创建、知识问答、追问承接都从这里统一进入。
- 建议型问答已经开始通过 `PersonalHealthCoachSkill` 进行多 tool 编排，而不再只是单一能力调用。
- 当前进入模型前的上下文，已从“只拼最近几轮对话”升级成“历史会话摘要 + 最近窗口原文”。
- 当前进一步升级为“历史会话摘要 + 当前主题摘要 + 最近窗口原文”。
- 当前 `AgentChatServiceImpl` 不再直接负责主分支 if/else 路由，主路由已迁移到 `AgentOrchestrator`。

### ToolRegistry 调用链
`AgentToolCall`
-> `ToolRegistry`
-> `DefaultToolRegistry`
-> 分流：
  - 趋势分析工具 -> `TrendAnalysisTool`
  - 提醒任务工具 -> `ReminderTaskTool`
  - RAG 检索工具 -> `RagTool`
  - 记忆查询工具 -> `MemoryTool`
-> 底层业务 service

说明：
- 当前这条链路主要用于验证动态工具调用能力。
- 后续模型 Tool Calling 会先让模型选择工具并生成参数，再通过这条链路执行。

### 模型 Tool Calling 调用链
`HealthQaHandler`
-> `ModelToolCallingHandler`
-> `ToolCallingStrategyRouter`
-> 默认 `JsonToolCallingStrategy`
-> `ModelToolCallPlanner`
-> Qwen 生成 `ModelToolPlan`
-> `ToolRegistry.execute(...)`
-> 对应强类型 Tool
-> 底层业务 service
-> 工具结果回填给 Qwen
-> 最终自然语言回答

说明：
- 这条链路当前只作为健康问答 / 复杂问法的增强路径。
- 规则能稳定识别的趋势分析和提醒创建，仍然优先走原有规则链路。
- 第一版不开放创建提醒、更新状态等写操作工具。
- 当前可通过 `health-agent.agent.tool-calling.mode` 切换策略。
- `langchain4j` 策略当前为预留骨架，如果未产生结果会回退到 JSON 策略。

### RAG 向量检索调用链
`HealthQaHandler / PersonalHealthCoachSkill / ModelToolCallingHandler`
-> `RagTool`
-> `RagService`
-> `RagServiceImpl`
-> 优先：
  - `RagRetriever`
  - `KnowledgeDocumentMapper`
  - `DocumentSplitter`
  - `DeterministicEmbeddingService`
  - `InMemoryVectorStoreService`
-> 回退：
  - `KnowledgeDocumentMapper`
  - 关键词/分类规则排序
-> `knowledge_document`

说明：
- 当前向量索引为懒加载内存索引，首次检索时从 MySQL 读取 `ACTIVE` 文档并构建。
- 当前 embedding 是本地确定性实现，便于学习、测试和离线运行。
- 后续替换成真实 embedding 模型和 Milvus / Elasticsearch / pgvector 时，优先替换 `EmbeddingService` 与 `VectorStoreService`，上层 `RagTool` 和 Agent 调用链可以保持稳定。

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
- 不做生产级向量数据库 RAG
- 不做复杂多工具链式 tool-calling 编排
- 不做推送闭环
