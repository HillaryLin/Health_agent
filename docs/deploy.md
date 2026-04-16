# Deploy

## 本地运行要求
- Java 17
- MySQL 8+
- Redis
- Maven Wrapper（仓库已包含 `mvnw`）

## 关键配置
配置文件：
- `src/main/resources/application.yml`

### MySQL
- `MYSQL_URL`
- `MYSQL_USERNAME`
- `MYSQL_PASSWORD`

默认值：
- URL：`jdbc:mysql://localhost:3306/health_agent?...`
- 用户名：`root`

### Redis
- `REDIS_HOST`
- `REDIS_PORT`
- `REDIS_DATABASE`

默认值：
- Host：`127.0.0.1`
- Port：`6379`
- Database：`0`

### 服务端口
- `SERVER_PORT`
- 默认：`8080`

### AI 模型配置
- `HEALTH_AGENT_AI_ENABLED`
- `HEALTH_AGENT_AI_BASE_URL`
- `HEALTH_AGENT_AI_MODEL_NAME`
- `OPENAI_API_KEY`
- `HEALTH_AGENT_AI_TEMPERATURE`
- `HEALTH_AGENT_TOOL_CALLING_MODE`

当前默认模型配置：
- Base URL：`https://dashscope.aliyuncs.com/compatible-mode/v1`
- Model：`qwen3-max-2026-01-23`
- API Key：从 `OPENAI_API_KEY` 读取
- Tool Calling Mode：`json`

说明：
- `HEALTH_AGENT_TOOL_CALLING_MODE=json` 为当前默认稳定策略。
- `HEALTH_AGENT_TOOL_CALLING_MODE=langchain4j` 当前为预留策略，会在未产出结果时回退 JSON 策略。

### 短期记忆配置
- `HEALTH_AGENT_MEMORY_SHORT_TERM_MAX_TURNS`
- `HEALTH_AGENT_MEMORY_SHORT_TERM_TTL_HOURS`

默认值：
- `max-turns=8`
- `ttl-hours=24`

## 本地启动步骤

### 1. 准备 Java 17
确认：
```bash
java -version
```

### 2. 准备 MySQL 数据库
创建数据库：
```sql
CREATE DATABASE IF NOT EXISTS health_agent DEFAULT CHARACTER SET utf8mb4;
```

### 3. 初始化数据库
执行：
```bash
mysql -u root -p health_agent < src/main/resources/sql/init_health_agent_mvp.sql
```

如果只想更新知识文档演示数据：
```bash
mysql -u root -p health_agent < src/main/resources/sql/update_rag_seed_documents.sql
```

### 4. 启动 Redis
确保 Redis 可访问：
- `127.0.0.1:6379`

### 5. 配置模型密钥
如果需要启用 Qwen 问答：
```bash
export OPENAI_API_KEY=你的密钥
```

如果暂时不需要模型：
```bash
export HEALTH_AGENT_AI_ENABLED=false
```

### 6. 启动项目
```bash
./mvnw spring-boot:run
```

或指定端口：
```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

### 7. 打开 Swagger UI
启动成功后可直接访问：
```text
http://127.0.0.1:8080/swagger-ui/index.html
```

OpenAPI 文档地址：
```text
http://127.0.0.1:8080/v3/api-docs
```

如果你在 Apifox 中导入当前项目接口，推荐直接使用 `/v3/api-docs`。

## 测试运行
```bash
./mvnw test
```

说明：
- 仓库里已补充 Mockito 测试配置，避免某些 JDK 17 环境下 inline mock maker 报错。

## 启动后可直接调试的接口
- `GET /api/profile?userId=1`
- `GET /api/health/daily?userId=1`
- `GET /api/analysis/trend?userId=1&metric=sleep&days=7`
- `POST /api/agent/chat`
- `GET /v3/api-docs`
- `GET /swagger-ui/index.html`

## Agent / Redis / RAG 说明
- Agent Chat 会将同一 `sessionId` 的最近多轮对话写入 Redis。
- 当前最小 RAG 使用 MySQL 中的 `knowledge_document` 做关键词/规则召回。
- 当前不是向量数据库部署方式，不需要额外 embedding 服务。

## 当前部署形态说明
- 当前项目主要面向本地开发与演示。
- 暂未提供 Docker Compose、K8s、生产环境反向代理等部署脚本。
- 当前部署步骤以：
  - MySQL
  - Redis
  - Spring Boot 单体服务
为主。
