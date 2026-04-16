# Agent Design

## 文档定位
这份文档专门记录本项目中与 Agent 学习主线相关的设计，不和通用业务架构混在一起。

适合放在这里的内容包括：
- Agent 总体目标与边界
- Orchestrator / Skill / Tool / Memory / RAG 的职责分层
- 当前实现到目标架构的映射关系
- 重点技术模块与学习路线
- 后续优化方向

不适合放在这里的内容包括：
- 表结构明细
- 纯业务 CRUD 接口列表
- 部署步骤

## 当前项目定位
这是一个个人健康管理 Agent 学习项目。

当前业务能力已经足够支撑 Agent 学习主线：
- 健康档案
- 每日健康汇总
- 健康指标明细
- 趋势分析
- 提醒任务
- Agent Chat
- 最小 RAG
- 短期记忆
- 长期记忆

后续重点不再是继续扩 CRUD，而是围绕 Agent 能力继续演进：
- Tool 抽象
- Skill 编排
- 记忆滑动窗口
- 自动压缩
- RAG 向量化
- Tool Calling

## 当前实现映射
当前代码已经完成了一轮从“大而全 AgentService”到“轻量编排组件”的收敛。

### 当前核心组件
- `IntentClassifier`
  - 负责轻量意图识别、主题识别、follow-up 识别
- `TrendAnalysisTool`
  - 第一条正式 Tool 样板
  - 负责把趋势分析能力从业务 service 提升为 Agent 可调用能力
- `ReminderTaskTool`
  - 负责把提醒任务能力从业务 service 提升为 Agent 可调用能力
- `RagTool`
  - 负责把知识检索能力从业务 service 提升为 Agent 可调用能力
- `MemoryTool`
  - 负责把短期记忆与长期记忆查询/写入能力提升为 Agent 可调用能力
- `HealthDataTool`
  - 负责把日汇总、某天详情、指标明细查询能力提升为 Agent 可调用能力
- `AgentOrchestrator`
  - 负责意图识别、主分支路由、handler 调用和响应主题解析
- `AgentExecutionResult`
  - 负责把响应、意图上下文和落记忆主题一起返回给 service 边界
- `SkillRegistry`
  - 负责沉淀后续多 Skill 的注册和查询入口
- `TrendQueryHandler`
  - 负责趋势分析相关分支
- `ReminderHandler`
  - 负责提醒创建相关分支
- `HealthQaHandler`
  - 负责一般问答、健康问答、follow-up、RAG 与模型调用
- `MemoryContextBuilder`
  - 负责长期记忆、知识上下文、最近对话上下文与 prompt 拼装
- `AgentChatServiceImpl`
  - 当前主要负责：session 处理、读取短期记忆、调用 Orchestrator、统一落短期/长期记忆

### 当前调用链
`AgentController`
-> `AgentChatService`
-> `AgentChatServiceImpl`
-> `AgentOrchestrator`
-> `IntentClassifier`
-> 分流：
  - `TrendQueryHandler`
  - `ReminderHandler`
  - `HealthQaHandler`
-> `TrendAnalysisTool / ReminderTaskTool / RagTool / MemoryTool`
-> `MemoryContextBuilder`
-> 短期记忆 / 长期记忆

## 目标分层
后续建议逐步演进成以下 6 层：

### 1. Controller
- 继续提供 HTTP 入口
- 用户自然语言问题统一走 `/api/agent/chat`
- 结构化接口继续服务前端页面和图表

### 2. Orchestrator
- 当前已落地轻量编排入口：`AgentOrchestrator`
- 负责：
  - 调用 `IntentClassifier`
  - 路由到 `TrendQueryHandler / ReminderHandler / HealthQaHandler`
  - 解析本轮响应主题
  - 返回 `AgentExecutionResult`
- 当前不负责：
  - 直接写短期/长期记忆
  - 直接操作数据库
  - 替代具体 handler 或 skill 的业务处理

设计意义：
- `AgentChatServiceImpl` 保持 service 边界，不继续膨胀
- `AgentOrchestrator` 承接 Agent 主流程编排
- 后续要加更多 Skill 或更复杂 Tool Calling 时，有统一入口可以演进

### 3. Skill
- 面向用户意图的任务编排层
- 未来建议包括：
  - `SleepAnalysisSkill`
  - `HeartRateAnalysisSkill`
  - `ActivityAnalysisSkill`
  - `Spo2AnalysisSkill`
  - `ReminderTaskSkill`
  - `HealthQaSkill`

#### 当前已落地的第一条复杂 Skill
- `PersonalHealthCoachSkill`
  - 第一条真正体现“多 tool 编排”的 skill
  - 当前会编排：
    - `TrendAnalysisTool`
    - `RagTool`
    - `MemoryTool`
    - `TaskDraftFactory`
    - `Qwen`
  - 当前处理的问题类型：
    - `给我一些改善睡眠的建议`
    - `根据我最近情况给我一些建议`
    - `那我该怎么改善`
  - 当前主题范围：
    - `sleep`
    - `heart_rate`
    - `activity`
    - `spo2`
    - `fatigue`
  - 设计重点：
    - 不是简单把 handler 改名成 skill
    - 而是先做一条真正有多 tool 编排价值的 Skill 样板
    - 主题模型已为未来扩展 `diet / weight` 预留空间

#### 当前已落地的 SkillRegistry
- `AgentSkill`
  - Skill 的最小通用协议
  - 当前提供 `name()` 和 `supports(...)`
- `SkillRegistry`
  - 集中注册当前已有 Skill
  - 第一版不强行把所有 handler 都改成 skill
  - 主要作用是为后续 `HealthReviewSkill / MemoryReflectionSkill` 等真正有不同编排策略的 Skill 留扩展入口

### 4. Tool
- 面向“可执行能力”的工具层
- 建议从当前 service 能力平滑抽象：
  - `HealthDataTool`
  - `TrendAnalysisTool`
  - `ReminderTaskTool`
  - `MemoryTool`
  - `RagTool`

#### 当前已落地的 ToolRegistry
- `ToolRegistry` 不是模型 Tool Calling 本身
- 它负责把强类型 Java Tool 转换成可动态查询、可动态执行的工具目录
- 当前核心对象：
  - `AgentToolDefinition`
  - `AgentToolParameter`
  - `AgentToolCall`
  - `AgentToolResult`
  - `DefaultToolRegistry`
- 当前已注册的工具包括：
  - `analyze_sleep_trend`
  - `analyze_heart_rate_trend`
  - `analyze_activity_trend`
  - `analyze_spo2_trend`
  - `analyze_daily_heart_rate_trend`
  - `analyze_daily_spo2_trend`
  - `create_reminder_task`
  - `query_reminder_tasks`
  - `update_reminder_status`
  - `search_health_knowledge`
  - `query_long_term_memory`
  - `query_topic_summary`
- 设计意义：
  - Tool 仍保持强类型实现
  - Registry 负责动态元信息和执行映射
  - 后续模型 Tool Calling 可以复用同一套工具目录

#### 当前已落地的模型 Tool Calling MVP
- 当前已完成从“工具目录”到“模型参与工具选择”的第一版链路
- 当前核心对象：
  - `ModelToolPlan`
  - `ModelToolCallPlanner`
  - `ModelToolCallingHandler`
  - `ToolCallingRequest`
  - `ToolCallingStrategy`
  - `JsonToolCallingStrategy`
  - `LangChain4jToolCallingStrategy`
  - `ToolCallingStrategyRouter`
- 当前执行流程：
  1. `ModelToolCallingHandler` 组装 `ToolCallingRequest`
  2. `ToolCallingStrategyRouter` 根据配置选择策略
  3. 默认 `JsonToolCallingStrategy` 让模型读取安全工具目录
  4. 模型输出 JSON 格式的工具调用计划
  5. Java 解析为 `ModelToolPlan`
  6. Java 通过 `ToolRegistry.execute(...)` 执行工具
  7. 工具结果回填给模型
  8. 模型生成最终自然语言回答
- 当前安全边界：
  - 第一版只开放只读工具
  - 不开放 `create_reminder_task`
  - 不开放 `update_reminder_status`
  - 已稳定的规则趋势分析和提醒创建链路仍然保留
- 当前可切换配置：
  - `health-agent.agent.tool-calling.mode=json`
  - `health-agent.agent.tool-calling.mode=langchain4j`
- 当前 `langchain4j` 策略先作为预留骨架，未产出结果时回退 JSON 策略

### 5. Memory
- 短期记忆：
  - 最近窗口
  - 自动压缩摘要
- 长期记忆：
  - 目标
  - 偏好
  - 关注指标
  - 历史结论

#### 当前已完成的短期记忆升级
- 短期记忆不再只是“最近 N 条原文”
- 当前已升级成：
  - `最近窗口原文`
  - `历史会话摘要`
  - `当前主题摘要`
- 当前实现方式：
  - Redis 中按 `sessionId` 分开存储：
    - 最近对话窗口
    - 会话摘要
  - 超出窗口后，旧对话不会直接丢弃，而是压缩进摘要
- 当前 prompt 组织：
  - 历史会话总摘要
  - 当前 topic 摘要
  - 最近窗口原文
- 当前压缩方式：
  - 第一版先使用规则型压缩
  - 不依赖模型
  - 重点保留：
    - 最近讨论主题
    - 已形成的关键结论
    - 已给出的建议或任务

#### 当前已完成的压缩策略升级
- 摘要生成方式已经从“写死规则实现”升级成“可切换压缩策略”
- 当前结构：
  - `ConversationMemoryCompressor`：统一压缩器接口
  - `ConversationCompressor`：规则版压缩器
  - `ModelBasedConversationCompressor`：模型版压缩器
- 当前支持配置切换：
  - `health-agent.memory.short-term.compression-mode=rule|model`
- 当前策略：
  - 默认 `rule`
  - 如果使用 `model` 但模型不可用或返回不可解析结果，会自动回退到规则压缩

#### 当前已完成的分主题摘要
- `SessionMemorySummary` 已增加 `topicSummaries`
- 当前支持按 `topic` 保存短期摘要，例如：
  - `sleep`
  - `spo2`
  - `fatigue`
- `MemoryTool` 已提供 `getTopicSummary(sessionId, topic)`
- `MemoryContextBuilder` 已把“当前主题摘要”拼进模型上下文
- 设计意义：
  - 总摘要解决“这个会话整体聊过什么”
  - 主题摘要解决“当前主题之前聊到什么”
  - 最近窗口解决“最近几轮原文细节”

### 6. RAG
- 当前已完成本地向量化 MVP
- 当前链路：
  - `knowledge_document`
  - `DocumentSplitter`
  - `DeterministicEmbeddingService`
  - `InMemoryVectorStoreService`
  - `RagRetriever`
  - `RagService`
  - `RagTool`
- 当前设计重点：
  - RAG 不再只是关键词匹配
  - 已具备 chunk、embedding、vector store、retriever 四个标准环节
  - 第一版使用本地确定性 embedding，便于测试和理解
  - 向量检索为空或异常时，仍回退到关键词/规则召回
- 当前边界：
  - 不做知识库导入接口
  - 不接生产级向量数据库
  - 不把 RAG 做成泛医学百科
  - 优先服务项目规则、回答边界、建议模板和少量专题知识

## 推荐演进顺序
建议优先按下面顺序推进：

### 第一阶段：Tool 抽象
先把现有 service 能力抽成 tool。

推荐优先级：
1. `TrendAnalysisTool`
2. `ReminderTaskTool`
3. `RagTool`
4. `MemoryTool`
5. `HealthDataTool`

这是后面 Skill 和 Tool Calling 的共同基础。

#### 当前已落地的第一条 Tool 样板
- `TrendAnalysisTool`
  - 接口位置：`agent/tool/TrendAnalysisTool`
  - 实现位置：`agent/tool/TrendAnalysisToolImpl`
  - 当前策略：
    - 不直接重写趋势分析逻辑
    - 不直接操作 mapper
    - 先复用 `TrendAnalysisService`
  - 这样做的意义：
    - 建立 Tool 和 Service 的清晰边界
    - 避免复制趋势分析逻辑
    - 为后续 Skill / Tool Calling 打基础

#### 当前已补齐的第一批 Tool 体系
- `TrendAnalysisTool`
- `ReminderTaskTool`
- `RagTool`
- `MemoryTool`
- `HealthDataTool`

当前策略统一为：
- Tool 不直接操作数据库
- Tool 优先复用已有稳定 service
- Tool 作为 Agent 层和业务层之间的能力边界

当前已接入主链路的 Tool：
- `TrendAnalysisTool`
- `ReminderTaskTool`
- `RagTool`
- `MemoryTool`

当前已补齐但暂未深度接入编排链路的 Tool：
- `HealthDataTool`

### 第二阶段：Skill 编排
在 tool 体系稳定后，再把现有 handler 逐步抽象成 skill。

当前映射建议：
- `TrendQueryHandler` -> 趋势分析类 skill
- `ReminderHandler` -> `ReminderTaskSkill`
- `HealthQaHandler` -> `HealthQaSkill`

当前已开始落地的复杂 skill：
- `PersonalHealthCoachSkill`
  - 当前先由 `HealthQaHandler` 在建议型问答和 follow-up 场景中委派调用
  - 这是从“handler 思维”过渡到“skill 思维”的第一条样板链路

### 第三阶段：短期记忆升级
把当前“最近几轮对话”升级成：
- 滑动窗口
- 超长自动压缩
- recent turns + summary 共存

当前已完成第一版：
- 最近窗口原文 + 历史会话摘要共存
- 规则版 / 模型版压缩策略可切换
- 总摘要 + 当前主题摘要 + 最近窗口共存
- 后续可继续升级：
  - 记忆评分
  - 分主题摘要质量评估

### 第四阶段：RAG 向量化
当前已完成本地 MVP：
- 文档切分
- 本地 deterministic embedding
- 内存向量召回
- retriever 抽象
- 关键词兜底

后续可继续升级：
- 接真实 embedding 模型
- 接 Milvus / Elasticsearch / pgvector 等向量库
- 增加 chunk 重建策略
- 增加召回评分与引用来源展示

### 第五阶段：模型 Tool Calling
在 tool 和 skill 已稳定后，再考虑真正的模型 tool calling。

当前已完成前置步骤：
- `ToolRegistry MVP`
- `模型 Tool Calling MVP`
- `ToolCallingStrategy` 可切换策略结构
- 下一步可以继续做：
  - 更严格的 JSON Schema
  - 多工具链式调用
  - LangChain4j 原生 tool calling 实装
  - 带副作用工具的确认机制

## 当前重点技术模块
后续学习时，建议特别关注这些模块：

### 1. Tool 抽象
技术重点：
- 如何定义强类型工具接口
- 工具和 service 的边界
- 如何为未来 Tool Calling 预留空间

当前第一条样板的学习重点：
- 为什么 Tool 不是把 Service 简单改名
- 为什么第一版 Tool 应该优先复用稳定 Service
- 为什么学习阶段优先用强类型 Tool，而不是先做动态 `Map<String, Object>` 风格

### 2. Skill 编排
技术重点：
- Skill 和 Tool 的职责拆分
- 一个用户意图如何映射到多个工具调用
- 为什么复杂 skill 比“一个 handler 只包一个 tool”更能体现 Agent 价值
- 如何让 skill 面向可扩展主题，而不是写死当前表结构和指标集合

### 3. 短期记忆滑动窗口
技术重点：
- 如何平衡上下文完整度和 token 成本
- 什么时候做压缩
- 如何保留近期原文和历史摘要

当前第一版的学习重点：
- 为什么不能把所有历史原文持续塞给模型
- 为什么先做规则摘要比直接做模型摘要更适合学习项目
- 为什么“摘要 + 最近窗口”比“只保留最近几轮”更适合 Agent

当前第二版的学习重点：
- 为什么“记忆结构”和“摘要生成方式”要解耦
- 为什么模型能力更适合作为可切换策略，而不是写死在 service 里
- 为什么模型版压缩必须有规则版兜底

当前第三版的学习重点：
- 为什么总摘要和主题摘要要分开
- 为什么结构化 `topic` 是 Agent 记忆可控性的基础
- 为什么未来扩展 `diet / weight` 时，不应该重写记忆结构

### 4. 自动压缩
技术重点：
- 摘要触发时机
- 摘要粒度
- 摘要如何参与下一轮 prompt

### 5. RAG 向量化
技术重点：
- 文档切分策略
- embedding 与 retrieval 的职责边界
- 如何让 RAG 更贴项目规则而不是泛百科

当前 MVP 的学习重点：
- `DocumentSplitter` 负责“把知识变成可召回片段”
- `EmbeddingService` 负责“把文本变成向量”
- `VectorStoreService` 负责“存储向量并按相似度搜索”
- `RagRetriever` 负责“把底层检索结果转回 Agent 可使用的知识上下文”
- `RagServiceImpl` 保留关键词兜底，说明 RAG 系统需要降级路径，而不是单点依赖向量召回

### 6. Tool Calling
技术重点：
- 模型如何选择工具
- 工具入参如何结构化
- 工具返回结果如何再次喂回模型

当前已完成的前置重点：
- 强类型 Tool 到动态工具调用的桥已经建立
- 工具元信息和执行映射已经集中到 `ToolRegistry`
- 这能避免后续把模型调用逻辑直接散落在各个 handler 或 skill 中

当前已完成的 MVP 重点：
- 先使用 JSON Tool Calling，而不是直接依赖框架魔法
- 这样可以清楚看到：
  - 模型规划
  - JSON 解析
  - 工具白名单
  - Java 执行
  - 结果回填
- 这条链路更适合学习项目，也更容易测试和调试

当前已完成的策略化重点：
- `ModelToolCallingHandler` 不再绑定某一种实现
- `ToolCallingStrategyRouter` 根据配置选择策略
- JSON 策略保留为默认稳定实现
- LangChain4j 原生策略先预留骨架，避免一次性替换造成主链路风险

## 当前不优先的方向
当前阶段不建议优先把精力放在：
- 更多业务 CRUD 扩展
- 知识库导入管理后台
- 复杂前端页面
- 更多健康指标的铺量扩展

因为这些会分散 Agent 学习主线。

## 下一步建议
当前最推荐进入的下一条主线是：

`LangChain4j 原生 Tool Calling 实装` 或 `RAG 生产化增强`

原因：
- Tool / Skill / Memory / Tool Calling 策略化 / RAG 向量化都已经有 MVP 样板
- 下一步可以选择继续接框架原生能力，或把 RAG 从内存 MVP 升级成生产化组件

## 当前阶段结论
目前 Agent 学习主线已经完成多个 MVP 样板：
- Orchestrator 层：`AgentOrchestrator + AgentExecutionResult`
- Tool 层：`TrendAnalysisTool / ReminderTaskTool / RagTool / MemoryTool / HealthDataTool`
- Skill 层：`AgentSkill / SkillRegistry / PersonalHealthCoachSkill`
- Memory 层：滑动窗口、会话摘要、分主题摘要、规则/模型压缩策略
- Tool Calling 层：`ToolRegistry + ToolCallingStrategy + JSON Tool Calling MVP`
- RAG 层：本地 chunk + embedding + vector retrieval + keyword fallback

当前最重要的结论是：
- 上层 Agent 不直接关心底层是关键词 RAG 还是向量 RAG
- `RagTool / RagService` 作为稳定边界，让 RAG 内核可以逐步替换
- `AgentChatServiceImpl / AgentOrchestrator / Handler / Skill / Tool` 的职责已经进一步分开
- 这就是 Agent 工程里很关键的“能力边界稳定、内部实现可演进”
