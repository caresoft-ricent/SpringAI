# AI Gateway（Spring Boot 3 / Java 17）

本项目是一个最小可运行的“AI Gateway”，用于对前端传入的 **DashboardSnapshot（看板聚合数据快照）**做 AI 解读。

## 严格边界（已落实）

- 不连接业务数据库、不二次取数：仅接收前端传入的 `DashboardSnapshot`。
- 不做派单/督办落库：本阶段只输出解读结果 JSON。
- 必选：同步接口 `/ai/board/explain`。
- 可选：SSE 接口 `/ai/board/chat/stream`（占位实现：以 SSE 发送一次 JSON，避免引入 WebFlux）。
- 必做：鉴权占位、审计日志、限流占位。
- 必做：固定结构输出 `BoardExplainResult`（通过 Spring AI structured output 引导）。

## 本地运行

### 前置

- Java 17
- Maven（已带 `./mvnw`）

### 启动

```bash
./mvnw spring-boot:run
```

默认配置：
- `gateway.auth.mode=mock`：不校验 token，本地可跑通（tenant/user 可从 header 取，缺省为 demo）。
- `gateway.ai.mode=mock`：不调用大模型，返回 Mock 结构化结果。

如需调用本地 Ollama：
1. 安装并启动 Ollama（默认 `http://localhost:11434`）
2. 修改配置：`gateway.ai.mode=ollama`

## 示例请求

示例快照见 [examples/dashboard-snapshot.json](examples/dashboard-snapshot.json)

### 同步解读（必选）

```bash
curl -s http://localhost:8080/ai/board/explain \
  -H 'Content-Type: application/json' \
  -H 'X-Tenant-Id: tenant_001' \
  -H 'X-User-Id: user_001' \
  -H 'X-Auth-Token: dev-token' \
  --data-binary @examples/dashboard-snapshot.json
```

### SSE（可选）

```bash
curl -N http://localhost:8080/ai/board/chat/stream \
  -H 'Content-Type: application/json' \
  -H 'X-Tenant-Id: tenant_001' \
  -H 'X-User-Id: user_001' \
  -H 'X-Auth-Token: dev-token' \
  --data-binary @examples/dashboard-snapshot.json
```

## 审计日志与限流

本项目将 **鉴权/审计/限流** 做成可插拔（均有配置开关）。

### 鉴权（可插拔）

- 开关：`gateway.auth.enabled=true|false`
- 模式：`gateway.auth.mode=DEV|PROD`

DEV（本地联调）
- 支持调试头模拟登录：`X-Debug-User` / `X-Debug-Tenant`
- 也兼容 `X-User-Id` / `X-Tenant-Id`（未提供调试头时）

PROD（预留 JWT 解析）
- 期望 `Authorization: Bearer <jwt>`
- 解析 claim 映射可配：
  - `gateway.auth.prod.tenant-claim`（默认 `tenantId`）
  - `gateway.auth.prod.user-claim`（默认 `sub`）
- 注意：当前实现默认仅解析 claims（不强依赖 JWKS），用于占位与联调；真正生产需接入签名校验与受信任 JWKS。

### 审计（可插拔）

- 开关：`gateway.audit.enabled=true|false`
- 输出：Logger 名称 `AUDIT`，每次请求输出一行 JSON，字段包含：
  - `requestId` `tenantId` `userId` `boardId` `snapshotHash` `latencyMs` `model` `success` `errorType`

### 限流（可插拔）

- 开关：`gateway.ratelimit.enabled=true|false`
- 默认：`gateway.ratelimit.per-user-per-minute=60`
- 粒度：按 `tenantId + userId`（内存固定窗口计数）。生产建议替换为分布式限流。

## Prompt 主题（示例问法）

Gateway 内置三种 prompt 主题（QUALITY/SAFETY/PROGRESS），用于控制解读侧重点。

### QUALITY（高质量经营解读）——管理者常问 5 条

1. 这周（或本周期）最关键的结论是什么？
2. 哪些指标变化最值得关注？变化幅度与贡献来自哪里？
3. 最主要的风险点是什么？证据是什么？
4. 如果只能做三件事，优先做什么、为什么？
5. 你还需要哪些补充数据才能更确定地判断？

### SAFETY（保守与合规优先）——管理者常问 5 条

1. 目前有哪些结论是“不能下判断”的？原因是什么？
2. 哪些风险最可能是口径/版本/采样变化造成的？证据是什么？
3. 哪些异常需要先验证再行动？验证路径是什么？
4. 为了降低误判，你建议补充哪些数据字段或维度拆解？
5. 现有数据能支持的“最保守结论”是什么？

### PROGRESS（进展/复盘导向）——管理者常问 5 条

1. 与上期相比，核心 KPI 的进展与偏离分别是什么？
2. 趋势上有哪些拐点/异常点？可能原因与验证方式是什么？
3. 哪些行动项最能推动下周/下周期目标？
4. 每个行动项建议谁负责、什么时间节点完成、怎么跳转查看？
5. 复盘视角下，下次快照需要补充哪些字段，才能更好衡量进展？
