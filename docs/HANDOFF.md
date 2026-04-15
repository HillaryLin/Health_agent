# HANDOFF

## 项目状态
- 项目已完成 Spring Boot + MyBatis-Plus + MySQL + Redis + LangChain4j 的可运行后端骨架。
- 当前定位是“个人健康管理 Agent 后端”，明确不做医疗诊断。
- Java 版本固定为 17，Maven Wrapper 已可用。
- 当前已建立项目文档体系：
  - `docs/HANDOFF.md`
  - `docs/architecture.md`
  - `docs/database.md`
  - `docs/api.md`
  - `docs/deploy.md`

## 已完成模块
- 通用层
  - 统一返回体 `Result`
  - 统一异常处理 `GlobalExceptionHandler`
  - 基础枚举与业务错误码
- 数据模型与持久层
  - `user_health_profile`
  - `health_daily_summary`
  - `health_metric_record`
  - `reminder_task`
  - `long_term_memory`
  - `knowledge_document`
- P0 接口
  - 健康档案
  - 每日健康汇总
  - 健康指标明细
  - 趋势分析
  - 提醒任务
  - Agent Chat
- 趋势分析
  - `sleep`
  - `heart_rate`
  - `activity`
  - `spo2`
- Agent 能力
  - 规则路由
  - Qwen 兼容模型接入
  - 最小 RAG
  - Redis 短期记忆
  - 追问句继承上一轮主题的轻量规则

## 当前约定
- 每一步先给实现方案总结和预估推理强度，等待用户确认后再改代码。
- 每次执行代码操作后，都要同步更新本文件。
- 完成每个阶段后，同步更新本文件。
- 当模块结构、表结构、接口或部署方式发生变化时，同步更新：
  - `docs/architecture.md`
  - `docs/database.md`
  - `docs/api.md`
  - `docs/deploy.md`
- 基础 CRUD 优先使用 MyBatis-Plus。
- 复杂统计查询优先使用自定义 SQL。
- 未经确认，不修改未确认模块。

## 当前目录约定
- 当前以根级技术层分包为主：
  - `common`
  - `config`
  - `controller`
  - `dto`
  - `entity`
  - `mapper`
  - `memory`
  - `service`
  - `service/impl`
  - `vo`

## 最近完成
- 新增并完善项目文档体系：
  - `docs/architecture.md`
  - `docs/database.md`
  - `docs/api.md`
  - `docs/deploy.md`
- 接入 OpenAPI 3 / Swagger UI，可通过 `/v3/api-docs` 和 `/swagger-ui/index.html` 访问接口文档与在线调试页面。
- 新增 `HealthDailyDetailVO` 和 `/api/health/daily/detail`，用于返回某天汇总数据与当天心率/血氧明细列表。
- 已补齐“今天一天的心率/血氧趋势”链路：
  - Agent 识别“今天/今天一天 + 心率或血氧 + 趋势/波动/变化”类问句
  - 心率/血氧日内趋势改为读取 `health_metric_record`
  - 不再错误回退到最近 7 天 `health_daily_summary`
- 已将演示明细数据更新为更贴近穿戴设备场景的频率：
  - `2026-04-14` 的 `heart_rate` 与 `spo2`
  - 从 `07:00` 到 `22:50`
  - 每 `10 分钟` 1 条
- 长期记忆已正式接入 Agent 主链路：
  - 一般问答 / 健康问答会读取长期目标、总结风格、关注指标和相关主题的最近结论
  - 趋势分析回答后会沉淀 `last_conclusion_<topic>`
  - 用户表达“更关注睡眠/血氧/心率/活动量”时会沉淀 `focus_metric`
  - 如果档案里存在 `healthGoal` 且长期记忆缺少 `primary_goal`，会自动同步
- Agent 已支持返回结构化提醒草案 `recommendedTaskDraft`：
  - 不静默自动建任务
  - 先给前端或用户一个可确认的标准任务草案
  - 当前会在睡眠、活动、心率、血氧相关回答中按主题生成
- 已收敛接口职责文档：
  - `/api/agent/chat` 作为用户自然语言统一入口
  - `/api/analysis/trend` 等结构化接口主要服务前端页面、图表和卡片
- Agent 对话已支持基于 Redis 的短期记忆。
- Agent 追问句（如“那我该怎么改善？”）已能结合上一轮主题继续回答。
- 短期记忆已增加结构化 `topic` 字段，追问承接优先使用最近主题，而不是只依赖文本回溯。
- 已验证 Redis 可连接，真实 `/api/agent/chat` 多轮对话会写入 Redis。
- 已补充“日内趋势”相关单测，`./mvnw test` 当前通过。
- 已真实验证：
  - `POST /api/agent/chat`
  - `message = "我今天一天的血氧趋势是什么样的"`
  - 返回 `usedTools = ["analyzeDailySpo2DetailTrend"]`
  - 回复基于当天血氧明细，而不是最近 7 天汇总
- 已真实验证：
  - `POST /api/agent/chat`
  - `message = "我最近睡眠怎么样"`
  - 回答后 `long_term_memory` 会写入 `last_conclusion_sleep`

## 当前风险 / 注意点
- 短期记忆虽然已经有结构化 `topic`，但当前主题识别规则仍是轻量规则，不是完整意图状态机。
- 当前 RAG 为关键词/规则检索，不是向量检索。
- 血压字段已建模入库，但第一版不参与分析。
- 长期记忆实体和基础服务已存在，但还没有接进 Agent 主链路。
- 当前“今天/今天一天”的日内趋势，出于演示稳定性，会按用户最近一个有数据的健康日期去查当天明细，而不是强依赖系统自然日。
- 当前 `health_daily_summary` 与 `health_metric_record` 的演示均为同一业务日期 `2026-04-14`，但汇总值与明细值仍是演示数据，不保证逐字段严格反算一致。
- 当前长期记忆写入规则仍是轻量规则，不是复杂的用户画像抽取或记忆评分系统。
- 当前代码层面仍同时保留结构化趋势接口和 Agent 趋势路由，两者职责已经在文档中区分清楚。
- 当前 `recommendedTaskDraft` 只是推荐草案，不会替代真正的任务创建接口。

## 下一步建议
- 如需方便 Apifox 调试，可直接基于 `/v3/api-docs` 导入项目接口。
- 继续扩展日内趋势场景，例如：
  - 今天白天血氧波动大吗
  - 今天心率变化大吗
  - 某个具体日期的日内趋势
- 继续增强 follow-up 场景，例如：
  - 那要注意什么？
  - 这个正常吗？
  - 为什么会这样？
- 继续把长期记忆扩展到更多场景：
  - 提醒偏好
  - 建议模板偏好
  - 更细的用户关注主题
- 让趋势分析、提醒创建、知识问答都能更统一地写入结构化主题。
- 继续补项目文档与代码的一致性，确保后续每次改动同步更新。
