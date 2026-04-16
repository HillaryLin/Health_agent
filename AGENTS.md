# AGENTS.md

## 项目简介
这是一个个人健康管理 Agent 后端项目，面向智能穿戴数据场景。
系统基于用户的睡眠、步数、心率、血氧等健康数据，提供健康数据查询、趋势分析、异常识别、提醒任务管理和智能问答能力。
项目定位为健康管理辅助系统，不做医疗诊断。

## 技术栈
- Java 17
- Spring Boot
- MyBatis-Plus
- MySQL
- Redis
- LangChain4j

## 工作规则
- 每一步先输出实现方案总结，预估推理强度，等我确认后再改代码。
- 每一步完成后，更新 `docs/HANDOFF.md`。
- 完成每个阶段后，同步更新 `docs/HANDOFF.md`。
- 后续按“学习项目”的方式推进，不只说明改哪里，还要说明为什么这样设计，并指出当前步骤的技术重点与学习重点。
- 每次讲清楚一个“项目重点”或“面试高频问题”后，同步更新 `docs/project-highlights.md`。
- 当模块结构、表结构、接口或部署方式发生变化时，同步更新：
  - `docs/architecture.md`
  - `docs/database.md`
  - `docs/api.md`
  - `docs/deploy.md`
- 基础 CRUD 优先使用 MyBatis-Plus。
- 复杂统计查询使用自定义 SQL。
- 不要修改未确认的模块。

## 当前文档约定
- 当前阶段先统一使用一个总的交接文档：`docs/HANDOFF.md`。
- 当前项目文档分为：
  - `docs/HANDOFF.md`：开发进度与交接
  - `docs/architecture.md`：系统架构、模块职责、调用链
  - `docs/agent.md`：Agent 学习主线、Orchestrator / Skill / Tool / Memory / RAG 演进设计
  - `docs/project-highlights.md`：项目亮点、面试表达、重点模块讲解与常见问答
  - `docs/database.md`：表设计、字段含义、表关系
  - `docs/api.md`：接口地址、入参、出参、功能说明
  - `docs/deploy.md`：本地启动、环境变量、数据库初始化、部署步骤
