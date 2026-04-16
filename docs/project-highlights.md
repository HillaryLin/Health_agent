# Project Highlights

## 文档定位
这份文档用于沉淀“这个项目该怎么讲”。

它重点服务两个场景：
- 项目复盘
- 面试表达

每当一个重点模块被讲清楚，或一个典型问题被梳理清楚后，都应该把结论沉淀到这里。

## 30 秒项目介绍
这是一个面向智能穿戴数据场景的个人健康管理 Agent 后端项目。
系统基于用户的睡眠、步数、心率、血氧等数据，提供趋势分析、异常识别、提醒任务管理、RAG 增强问答以及短期/长期记忆能力。
项目定位是健康管理辅助，不做医疗诊断。  
从工程实现上，我重点把它做成了一个适合学习 Agent 的后端：业务能力先稳定，再逐步抽象出 Agent 的路由、趋势分析处理器、提醒处理器、问答处理器和记忆上下文构建器，方便后续继续往 Tool、Skill、滑动窗口记忆、向量化 RAG 和 Tool Calling 方向演进。

## 当前项目亮点

### 1. 用户自然语言统一走 Agent
- 用户问题统一从 `/api/agent/chat` 进入
- 结构化接口继续保留给前端页面、图表、卡片使用
- 这样做的好处是：
  - 用户入口统一
  - 前端结构化能力也不受影响
  - 后续接 Skill / Tool Calling 更自然

### 2. 趋势分析分成日级趋势和日内趋势
- 最近 N 天趋势主要基于 `health_daily_summary`
- 今天一天的心率/血氧趋势基于 `health_metric_record`
- 这样避免了把不同粒度的数据硬塞进同一条逻辑

### 3. Agent 逐步从“大类”重构成可学习的结构
当前已经做了多轮重构：
- `IntentClassifier`
- `TrendQueryHandler`
- `ReminderHandler`
- `HealthQaHandler`
- `MemoryContextBuilder`

这使得项目不只是“能跑”，而是开始具备了继续学习 Agent 技术的结构基础。

### 4. 记忆分成短期和长期两类
- 短期记忆：
  - 基于 Redis
  - 保持最近几轮对话
  - 记录结构化 `topic`
- 长期记忆：
  - 基于 MySQL
  - 保存用户目标、偏好、关注指标、历史结论

这让 Agent 开始具备连续对话和轻量个性化能力。

### 5. RAG 重点不是医学百科，而是项目规则受控
- 当前知识库重点放在：
  - 健康管理规则
  - 回答边界
  - 建议模板
  - 少量专题知识
- 这样做能让回答更贴项目规则，而不是让模型自由发挥

### 6. 已开始把业务能力提升成 Tool 层
- 当前已经落地第一条 Tool 样板：`TrendAnalysisTool`
- 它不是重写趋势分析逻辑，而是把现有稳定的 `TrendAnalysisService` 包装成 Agent 可调用能力
- 这样做的好处是：
  - 不复制业务逻辑
  - 先建立 Tool 和 Service 的边界
  - 为后续 Skill、Tool Calling、滑动窗口记忆编排打基础

### 7. 第一批 Tool 体系已经成型
- 当前已经补齐：
  - `TrendAnalysisTool`
  - `ReminderTaskTool`
  - `RagTool`
  - `MemoryTool`
  - `HealthDataTool`
- 这意味着项目开始从“有很多 service”演进到“有一层明确的 Agent 能力边界”
- 这是后面继续做 Skill、Tool Calling、滑动窗口记忆时非常关键的一步

### 8. 已有第一条复杂 Skill，而不是只做单 Tool 包装
- 当前已经新增 `PersonalHealthCoachSkill`
- 它不是简单调用一个 tool，而是会编排：
  - `TrendAnalysisTool`
  - `RagTool`
  - `MemoryTool`
  - `Qwen`
  - `TaskDraftFactory`
- 这让项目开始从“有 Tool”进化到“真正有 Agent 任务编排”
- 这个 skill 还能自然往未来的：
  - `diet`
  - `weight`
  - 更多健康主题
  继续扩展

### 9. 短期记忆已经从“最近几轮”升级成“滑动窗口 + 自动压缩”
- 当前短期记忆不再只保存最近 N 条 turn
- 已经升级成：
  - `最近窗口原文`
  - `历史会话摘要`
- 第一版先用规则压缩，不依赖大模型
- 这一步很适合面试讲，因为它体现了 Agent 项目里真正的上下文治理能力

### 10. 摘要压缩已经升级成“可切换策略”，而不是写死实现
- 当前已经把摘要生成方式抽象成统一接口
- 支持：
  - 规则版压缩
  - 模型版压缩
- 并且模型版不是单点依赖：
  - 模型不可用时会自动回退到规则版
- 这一步很适合讲“怎么把模型能力接成系统组件，而不是散落在业务代码里”

### 11. 短期记忆支持分主题摘要
- 当前短期记忆不只维护一份 session 总摘要
- 还会按 `topic` 维护主题摘要
- 这让 Agent 在用户跨主题聊天时更稳：
  - 睡眠问题可以优先看睡眠摘要
  - 血氧问题可以优先看血氧摘要
  - 疲劳追问可以接上疲劳相关上下文
- 这也为未来扩展饮食、体重等主题打好了记忆结构基础

### 12. ToolRegistry 已经打通强类型 Tool 和动态调用之间的桥
- 当前项目里的 Tool 仍然是强类型 Java 接口
- `ToolRegistry` 负责给这些 Tool 补上：
  - 工具名称
  - 工具描述
  - 参数元信息
  - 动态执行入口
- 这一步不是完整 Tool Calling，但它是模型 Tool Calling 的关键前置层
- 后续模型只要输出工具名和参数，Java 侧就能通过 Registry 调用对应 Tool

### 13. 已完成模型 Tool Calling MVP
- 当前已经让模型参与工具选择
- 当前已经升级成可切换策略：
  - 默认 `JsonToolCallingStrategy`
  - 预留 `LangChain4jToolCallingStrategy`
- JSON 策略流程：
  - 模型输出工具调用计划
  - Java 解析 JSON
  - 通过 `ToolRegistry` 执行工具
  - 工具结果再回填给模型生成最终回答
- 第一版只开放只读工具，不开放创建提醒等副作用工具
- 这体现了健康场景里“智能”和“可控”的平衡

### 14. RAG 已从关键词检索升级为本地向量检索 MVP
- 当前 RAG 已具备标准链路：
  - 文档切分
  - 本地 embedding
  - 内存向量库
  - retriever
  - 关键词兜底
- 第一版没有直接上外部向量库，而是用确定性 embedding 跑通工程边界
- 这样既能清楚学习 RAG 管线，也方便后续替换成真实 embedding 模型和 Milvus / Elasticsearch / pgvector

### 15. Agent 主链路已抽出轻量 Orchestrator
- 当前新增 `AgentOrchestrator` 承接意图识别、主分支路由和响应主题解析
- `AgentChatServiceImpl` 不再直接负责 handler if/else 分发，而是收敛为 session、短期记忆、长期记忆的 service 边界
- 同时新增 `AgentSkill / SkillRegistry`，先不强行增加薄 Skill，只为后续真正有不同编排策略的 Skill 留入口
- 这一步让项目更接近标准 Agent 分层：
  - Service 边界
  - Orchestrator 编排
  - Handler / Skill 任务处理
  - Tool 能力执行

## 面试高频问题

### 问题 1：这个项目为什么不直接用大模型回答，为什么还要做趋势分析服务？
**推荐回答：**
因为这个项目里有一部分问题本质上是结构化数据分析问题，比如“最近 7 天睡眠趋势怎么样”“今天一天血氧波动大吗”。  
这类问题如果完全交给大模型，结果会不稳定，也不好验证。  
所以我把它拆成两层：
- 结构化分析交给本地规则和服务完成
- 大模型负责自然语言理解、知识问答和回复增强

这样可控性更强，也更符合健康场景对稳定性的要求。

### 问题 2：为什么要把日级趋势和日内趋势分开？
**推荐回答：**
因为它们的数据粒度完全不同：
- 日级趋势看的是按天汇总后的变化
- 日内趋势看的是某一天内部的时序波动

如果混在一起，一个接口和一个数据模型会越来越混乱。  
所以我让最近 N 天趋势走 `health_daily_summary`，让今天一天的心率/血氧趋势走 `health_metric_record`，这样逻辑更清晰，也更利于前端展示。

### 问题 3：为什么这个项目里要做短期记忆和长期记忆？
**推荐回答：**
因为 Agent 项目如果没有记忆，每一轮都像重新开始，对话就很割裂。  
我把记忆拆成两类：
- 短期记忆解决“当前会话连续性”
- 长期记忆解决“用户长期偏好和历史结论积累”

这样设计也方便后续继续往滑动窗口、自动压缩、用户画像沉淀方向演进。

### 问题 4：为什么 RAG 第一版先做本地向量检索 MVP，而不是直接上生产级向量库？
**推荐回答：**
因为这是一个学习项目，我更关注先把 RAG 的工程链路拆清楚。  
现在已经把 RAG 拆成了 `DocumentSplitter / EmbeddingService / VectorStoreService / RagRetriever`，用本地确定性 embedding 和内存向量库先跑通 chunk、向量化、相似度检索、上下文回填这条链。  
这样后续替换成真实 embedding 模型和生产级向量库时，上层 Agent、Tool、Skill 调用方式都可以保持稳定。

### 问题 5：为什么要继续做 Tool / Skill 抽象？
**推荐回答：**
因为当业务能力变多后，如果所有逻辑都堆在 AgentService 里，会越来越难维护。  
Tool 更适合表达“可执行能力”，Skill 更适合表达“完成某类任务的编排策略”。  
所以后面我准备把趋势分析、提醒、记忆、RAG 逐步抽成 Tool，再让 Skill 负责调度这些 Tool，这样后续做 Tool Calling、滑动窗口记忆、向量化 RAG 都更顺。

### 问题 6：为什么 `TrendAnalysisTool` 第一版没有直接重写趋势逻辑，而是复用 `TrendAnalysisService`？
**推荐回答：**
因为 Tool 的目标不是重新实现业务，而是把已有稳定能力包装成 Agent 可调用接口。  
如果第一版 Tool 直接查 mapper 或重写一套趋势逻辑，就会导致 Service 和 Tool 两边重复实现，后面规则一改很容易不一致。  
所以我让第一版 `TrendAnalysisTool` 先作为一层适配与边界，底层仍然复用 `TrendAnalysisService`。这样既保留了已有稳定逻辑，也为后续 Skill 和 Tool Calling 打下了清晰边界。

### 问题 7：为什么这一步要一次性把第一批 Tool 补齐，而不是只做一个？
**推荐回答：**
因为学习 Agent 时，真正重要的不只是某一个 Tool，而是“Tool 体系”本身怎么形成。  
如果只做一个 Tool，很容易把它理解成普通代码重构；但当趋势分析、提醒、RAG、记忆、健康数据都一起进入 Tool 层后，Tool 和 Service 的边界、不同 Tool 类型的差异、以及后续 Skill 怎么编排这些 Tool，就会更清楚。

### 问题 8：为什么不急着把所有 Handler 都直接改名成 Skill？
**推荐回答：**
因为如果一个“Skill”内部只是调用一个 tool，再把结果返回，那它本质上和 handler 差异不大，学习价值有限。  
所以我先做了一条真正的复杂 skill：`PersonalHealthCoachSkill`。  
它会同时结合趋势分析、长期记忆、最近对话、知识检索和建议草案生成，这样 Skill 的价值才真正体现出来，也更适合后续继续扩展到饮食、体重等新主题。

### 问题 9：为什么短期记忆没有直接用模型做摘要，而是先做规则压缩？
**推荐回答：**
因为这是一个学习项目，我希望先把“记忆到底保留什么”这件事设计清楚，而不是一开始就把问题交给模型。  
规则型压缩更容易看懂、可测试、可控，也更方便验证摘要里到底留下了哪些主题、结论和行动项。  
等这层结构稳定后，再把压缩器升级成模型摘要，会更容易比较两种方案的优缺点。

### 问题 10：为什么模型摘要压缩要做成可切换策略，而不是直接替换规则实现？
**推荐回答：**
因为在 Agent 系统里，“记忆结构”应该尽量稳定，而“摘要生成方式”应该是可替换能力。  
如果直接把模型逻辑写死在短期记忆服务里，会导致：
- 调试困难
- 回退困难
- 测试困难

所以我把它抽成统一压缩器接口，让规则版和模型版都实现同一套协议。这样既能继续保留稳定兜底，也能逐步评估模型摘要是否真的比规则摘要更好。

### 问题 11：为什么要做分主题摘要，而不是只保留一份会话总摘要？
**推荐回答：**
因为用户在健康管理对话里经常会跨主题切换，比如前几轮聊睡眠，后几轮聊血氧，再回头问“那这个要注意什么”。  
如果只有一份总摘要，内容会越来越杂；而分主题摘要可以让 Agent 在当前主题下优先拿到相关历史。  
所以我保留了三层上下文：
- 总摘要：保留会话整体历史
- 当前主题摘要：保留当前 topic 的历史重点
- 最近窗口：保留最近原文细节

这样比只存最近几轮更稳定，也比只存一份总摘要更精确。

### 问题 12：ToolRegistry 和 Tool Calling 有什么区别？
**推荐回答：**
ToolRegistry 不是模型 Tool Calling 本身，它更像工具目录和执行映射层。  
我先把系统里已有的强类型 Tool 注册成可查询、可动态执行的工具，包括工具名、描述、参数和 executor。  
这样后续接模型 Tool Calling 时，模型只需要选择工具并生成参数，Java 侧就能通过 Registry 找到并执行对应 Tool。  
所以 ToolRegistry 是从“代码知道有哪些工具”到“模型也能理解并调用工具”的中间桥梁。

### 问题 13：为什么第一版 Tool Calling 用 JSON，而不是直接用框架原生 Tool Calling？
**推荐回答：**
因为这是一个学习项目，我希望先把 Tool Calling 的完整链路看清楚。  
JSON 方案虽然朴素，但能清楚展示：
- 模型如何选择工具
- 模型如何生成参数
- Java 如何校验和解析
- Registry 如何执行工具
- 工具结果如何回填给模型

现在我进一步把 Tool Calling 抽成了可切换策略，默认保留 JSON，预留 LangChain4j 原生策略。这样不是一次性替换，而是让两种实现可以共存和对比，更适合学习和演进。

### 问题 14：为什么 Tool Calling 第一版不开放创建提醒任务？
**推荐回答：**
因为创建提醒属于有副作用的写操作。  
健康管理场景里，模型可以辅助分析和建议，但不能轻易替用户执行写入类动作。  
所以第一版只开放趋势分析、知识检索、记忆查询这类只读工具；提醒创建仍然保留在明确用户意图和规则链路里。  
后续如果要开放写操作，需要增加用户确认机制。

### 问题 15：为什么要抽 `AgentOrchestrator`，而不是继续让 `AgentChatServiceImpl` 分发？
**推荐回答：**
因为 `AgentChatServiceImpl` 本质上是 Spring service 边界，更适合处理 session、记忆读写和事务类收口。  
而意图识别、路由、handler/skill 编排属于 Agent 主流程，如果继续放在 service 里，后续加 Skill、Tool Calling 或多步规划时会再次膨胀。  
所以我抽了轻量 `AgentOrchestrator`，先不改变业务行为，只把“服务入口”和“Agent 编排”分开，让后续演进有更稳定的入口。

## 当前已经可以重点讲的模块

### 1. TrendAnalysisService
可以重点讲：
- 日级趋势 vs 日内趋势
- 指标聚合
- 趋势判断
- 为什么先用规则分析而不是全交给大模型

### 2. AgentChatServiceImpl 的重构过程
可以重点讲：
- 为什么最开始会“一个类什么都做”
- 为什么逐步拆成 `IntentClassifier / Handler / ContextBuilder`
- 为什么进一步抽出 `AgentOrchestrator`
- 为什么 `AgentChatServiceImpl` 现在更像 service 边界，而不是 Agent 大脑
- 这对后续 Tool / Skill 演进有什么价值

### 3. Short-term / Long-term Memory
可以重点讲：
- 短期记忆解决会话连续性
- 长期记忆解决个性化
- 为什么 topic 要结构化保存

### 4. RAG 的项目化定位
可以重点讲：
- 不是做泛医学百科
- 而是做规则库、模板库、边界库、少量专题知识

### 5. TrendAnalysisTool
可以重点讲：
- 为什么它适合作为第一条 Tool 样板
- Tool 和 Service 的边界怎么划分
- 为什么第一版先复用 `TrendAnalysisService`
- 它未来如何自然过渡到 `Skill` 和 `Tool Calling`

### 6. 第一批 Tool 体系
可以重点讲：
- 为什么要一次性补齐多类 Tool
- 计算型 Tool、执行型 Tool、检索型 Tool、记忆型 Tool、数据型 Tool 的区别
- 为什么 Tool 先不直接碰数据库，而是先复用 service

### 7. PersonalHealthCoachSkill
可以重点讲：
- 为什么它比“单 tool skill”更像 Agent
- 它如何同时编排趋势分析、RAG、记忆和提醒草案
- 为什么它的 topic 设计要为未来的饮食、体重扩展留空间

### 8. 滑动窗口记忆与自动压缩
可以重点讲：
- 为什么不能把所有历史原文一直喂给模型
- 为什么“摘要 + 最近窗口”是一个更实用的 Agent 记忆结构
- 为什么第一版先用规则压缩，再逐步升级到模型摘要

### 9. 模型摘要压缩的策略化设计
可以重点讲：
- 为什么“摘要结构”和“摘要生成方式”要解耦
- 为什么模型能力要做成可切换策略
- 为什么模型摘要必须保留规则版兜底

### 10. 分主题摘要
可以重点讲：
- 为什么跨主题对话会让总摘要变杂
- 为什么结构化 topic 是分主题记忆的基础
- 为什么这对后续扩展饮食、体重也有价值

### 11. ToolRegistry
可以重点讲：
- 为什么强类型 Tool 不能直接等同于模型 Tool Calling
- 为什么需要工具元信息和动态执行映射
- 为什么先做 Registry，再做模型自动调用更稳

### 12. 模型 Tool Calling MVP
可以重点讲：
- 为什么第一版用 JSON 协议更适合学习
- 为什么要抽成 `ToolCallingStrategy`
- 为什么默认保留 JSON，LangChain4j 原生先预留骨架
- 为什么只开放只读工具
- 为什么工具结果要回填给模型再生成最终回答
- 为什么规则路由和模型工具调用要共存

### 13. RAG 向量化 MVP
可以重点讲：
- 为什么 RAG 要拆成切分、embedding、向量库、retriever
- 为什么第一版用本地确定性 embedding 更适合学习和测试
- 为什么要保留关键词兜底
- 未来如何替换成真实 embedding 模型和生产级向量数据库

### 14. AgentOrchestrator 与 SkillRegistry
可以重点讲：
- 为什么 Orchestrator 和 Service 要分开
- 为什么第一版 SkillRegistry 只做扩展点，不急着加一堆薄 Skill
- 为什么 `AgentExecutionResult` 要带上 response、intentContext 和 responseTopic
- 后续如何接入更多真正有不同编排策略的 Skill

## 后续可继续沉淀的重点
- Tool 抽象的第一条样板链路
- Skill 编排设计
- Orchestrator 编排设计
- 滑动窗口记忆设计
- 自动压缩策略
- RAG 生产化升级方案
- Tool Calling 设计
