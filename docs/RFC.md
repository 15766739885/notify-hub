# notify-hub RFC

> 版本：v1.0（Draft）  
> 日期：2026-12-14  
> 状态：设计定稿，待实现

## 1. 背景与目标

各业务系统都有发送通知的需求（如预约成功通知、任务完成提醒、系统告警），但每个业务都自己写邮件/短信/站内信代码，重复且难维护。本项目提供统一的消息推送能力。

**目标**：做一个独立的消息推送服务，其他业务系统只需调用一个接口，就能把消息可靠地投递到指定渠道。

**量化目标**：

1. 消息接收接口 P99 ≤ 50ms（异步发送，不等渠道耗时）
2. 失败消息自动重试，达到上限进入死信队列，不丢消息
3. 重复请求只发送一次（幂等）
4. 每次投递有记录，支持按 messageId 查状态

## 2. 范围

### MVP（必做）

- 统一发送接口（HTTP + `X-Internal-Token`）
- 极简控制台单页：管理员登录、发送测试、消息列表、详情与死信重放（单 HTML + CDN，无前端构建）
- 两个真实渠道：站内信、邮件（SMTP）；两个 mock 渠道：短信、企业微信
- RabbitMQ 异步投递 + 失败重试 + 死信队列
- 幂等去重（`(biz_system, message_id)` 联合唯一索引）
- 投递状态与尝试记录
- Redis 滑动窗口限流

### 不做（明确砍掉）

- 完整 RBAC 权限体系（只保留管理员登录，不做角色/菜单/权限点）
- 应用管理后台（AppKey 动态生成/重置、应用权限控制、调用量统计；MVP 只做配置级多 Token）
- 前端工程化（不引入 Node 构建，单 HTML + CDN 即可）
- 微服务拆分（Nacos / Gateway / OpenFeign 都不做）
- 真实短信/微信通道（需要资质与费用，用 mock）
- 模板管理、多渠道降级路由（留作扩展）

### 部署形态（硬约束）

- **完全独立**：独立仓库、独立数据库 `notify_hub`、独立 MySQL / Redis / RabbitMQ，不与任何其他项目共用实例或数据
- 自带 `docker-compose.yml`：`app` + `mysql:8` + `redis:7-alpine` + `rabbitmq:3-management`
- 一条 `docker compose up -d --build` 从零起全栈；MySQL 首次启动自动执行 `sql/init.sql`
- 仅 `app` 的 8082 端口对外；MySQL / Redis / RabbitMQ 只在 compose 内网可达
- 凭据全部走 `.env` / 环境变量（提供 `.env.example`），不写死密码

## 3. 总体架构

```text
调用方（业务系统 / JMeter）              控制台（管理员 Sa-Token）
        │ POST /api/v1/messages/send              │ /api/v1/admin/*
        │ X-Internal-Token → 解析 bizSystem         │
        ▼                                          ▼
┌──────────────────────── notify-hub ────────────────────────┐
│  接入层：参数校验 → 鉴权/限流(Redis Lua) → 幂等(bizSystem+messageId) │
│        → 落库 status=0（待发送）                              │
│        → 投递 MQ (notify.exchange / rk=notify.send)          │
│                                                              │
│  消费层（@RabbitListener，手动 ack）：                        │
│        → 状态机 CAS 置为"发送中"                               │
│        → 渠道策略分发（Email / InApp / SmsMock / WeComMock）   │
│        → 成功：status=2；失败：重试或死信                      │
└──────────────────────────────────────────────────────────────┘
        │                          │
        ▼                          ▼
      MySQL（消息/尝试记录）     RabbitMQ（发送/重试/死信队列）
```

**关键原则：先落库，再投递 MQ。** 即使 MQ 投递瞬间失败，数据库里还有一条待发送记录，可由定时补偿任务重新投递，保证消息不丢。

## 4. 数据模型

### 4.1 `notify_message` 消息主表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint PK | 自增主键 |
| message_id | varchar(64) | 业务幂等键，调用方传入或服务生成（同一 biz_system 内唯一） |
| biz_system | varchar(32) | 来源系统，如 `demo-system` |
| biz_type | varchar(32) | 业务类型，如 `CONTACT_MESSAGE` |
| channel | varchar(16) | `EMAIL` / `IN_APP` / `SMS` / `WECOM` |
| receiver | varchar(128) | 接收人（邮箱/用户ID/手机号） |
| title | varchar(128) | 标题 |
| content | text | 内容 |
| status | tinyint | 0待发送 1发送中 2成功 3失败待重试 4死信 |
| retry_count | int | 已重试次数，默认 0 |
| max_retry | int | 最大重试次数，默认 3 |
| last_error | varchar(512) | 最近一次失败原因 |
| create_time / update_time | datetime | 创建/更新时间 |

索引：`uk_biz_message (biz_system, message_id)`、`idx_status_time (status, update_time)`、`idx_biz (biz_system, biz_type, create_time)`

### 4.2 `notify_attempt` 投递尝试记录

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint PK | 自增主键 |
| message_pk | bigint | 关联 `notify_message.id` |
| attempt_no | int | 第几次尝试（从 1 开始） |
| channel | varchar(16) | 渠道 |
| success | tinyint | 是否成功 |
| error_msg | varchar(512) | 失败原因 |
| cost_ms | int | 渠道耗时（毫秒） |
| create_time | datetime | 时间 |

索引：`idx_message_pk (message_pk)`

## 5. 核心链路与状态机

### 5.1 状态机

```text
0 待发送 ──消费开始──▶ 1 发送中 ──成功──▶ 2 成功
                          │
                          └─失败，或发送中超过 2 分钟未更新
                            且 retry_count < max_retry──▶ 3 失败待重试
                                                          │
                                                          ├─ 延迟到期重新消费 → 1 发送中
                                                          └─ 达到上限 → 4 死信
```

状态变更全部用 **CAS 更新**（`UPDATE ... WHERE id = ? AND status = ?`），影响行数为 0 说明已被其他消费者处理，直接跳过。

**发送中超时恢复**：补偿任务除扫描 0/3 外，还要扫描 `status=1` 且 `update_time` 超过 2 分钟未更新的记录（消费者置为「发送中」后宕机），CAS `1 → 3`、`retry_count + 1`，投递重试队列；超过上限转死信。避免消息永远卡在「发送中」。

### 5.2 发送链路

1. 校验 `X-Internal-Token` 并解析调用方 `bizSystem`（与请求体不一致返回 403）、参数、渠道合法性
2. Redis Lua 滑动窗口限流（按解析出的 `biz_system` 维度）
3. 插入 `notify_message`（status=0）；`(biz_system, message_id)` 冲突则返回已存在记录（幂等）
4. 投递 `notify.exchange`，routing key `notify.send`
5. 返回 `messageId` 与当前状态

### 5.3 消费链路

1. 收到消息，CAS 把 status 从 0/3 改为 1；改不动时查当前状态：2 已成功直接 ack；1 视为其他消费者处理中（若其宕机由发送中超时恢复兜底），也 ack
2. 按 channel 取出策略实现，执行发送
3. 成功：status=2，写 `notify_attempt(message_pk, success=1)`
4. 失败：写入 `notify_attempt(message_pk, success=0)`，`retry_count + 1`：
   - 未超上限：status=3，publish 到 `notify.exchange`，rk=`notify.retry`（30s 后经 DLX 回到发送队列）
   - 超过上限：status=4，publish 到 `notify.exchange`，rk=`notify.dead`
5. 手动 ack

## 6. MQ 设计

| 组件 | 名称 | 绑定 / 路由 | 说明 |
|---|---|---|---|
| 交换机 | `notify.exchange` | direct，durable | 所有队列共用这一个交换机 |
| 发送队列 | `notify.send.queue` | 绑定 rk=`notify.send` | 消费者手动 ack，失败不 requeue |
| 重试队列 | `notify.retry.queue` | 绑定 rk=`notify.retry` | 无消费者；`x-message-ttl=30000`，`x-dead-letter-exchange=notify.exchange`，`x-dead-letter-routing-key=notify.send` |
| 死信队列 | `notify.dead.queue` | 绑定 rk=`notify.dead` | 存超过重试上限的消息 |

**路由说明**：消费失败时 publish 到 `notify.exchange`、rk=`notify.retry` 进入重试队列；TTL 30 秒到期后由 DLX 按 rk=`notify.send` 回到发送队列；超过重试上限 publish 到 rk=`notify.dead`。

**可靠性设计：**

- **不丢**：先写库后投递；消费端手动 ack；定时补偿任务扫描 status=0/3 且超时的记录重新投递
- **发送中超时恢复**：补偿任务扫描 `status=1` 且 `update_time` 超过 2 分钟的记录，CAS `1 → 3` 后投递重试队列，避免消费者宕机导致消息永久卡在「发送中」
- **不重**：至少一次投递语义 + 消费幂等（状态 CAS + `(biz_system, message_id)` 唯一索引）
- **不堆积**：消费端 prefetch=1，并发可调；压测时观察队列深度
- **重试不风暴**：固定延迟 30s，最多 3 次，超限进死信，避免无限重入队
- **可恢复**：死信消息支持手动重放（status 4 → 0 重新投递）

## 7. 幂等设计

| 层级 | 手段 |
|---|---|
| 入口 | `(biz_system, message_id)` 联合唯一索引：同系统内重复请求插入冲突，返回已有记录；不同系统可用相同 `message_id` |
| 消费 | 状态 CAS（只允许 0/3 → 1）；重复消息影响行数为 0，直接 ack |
| 渠道 | `notify_attempt` 记录每次尝试，排查重复发送 |

调用方可不传 `message_id`，此时由服务生成 UUID；传了就用调用方的，实现端到端幂等。幂等键的作用域是「调用方 + message_id」，不同调用方互不影响。

## 8. 渠道抽象（策略模式）

```java
public interface MessageChannel {
    ChannelType type();
    void send(NotifyMessage message);   // 失败抛异常，由消费者统一处理重试
}
```

| 渠道 | MVP 实现 | 说明 |
|---|---|---|
| EMAIL | 真实 | Spring Mail，SMTP（QQ 邮箱等），配置走环境变量 |
| IN_APP | 真实 | 写站内信表/日志，最小实现 |
| SMS | mock | 打日志模拟发送，预留接口 |
| WECOM | mock | 模拟企业微信机器人 webhook，预留接口 |

新增渠道 = 新增一个实现类 + 注册到 Spring，不动消费者代码。

## 9. 调用方鉴权与限流

### 9.1 应用级鉴权（MVP）

- 配置文件维护多个业务系统的 `token → bizSystem` 映射，token 走环境变量（如 `NOTIFY_CLIENT_DEMO_TOKEN`）
- 请求头 `X-Internal-Token` 解析出调用方 `bizSystem`；请求体里的 `bizSystem` 只做一致性校验，不一致返回 403，服务端不信任请求体自报身份
- 未知或缺失 token 返回 401；限流按解析出的 `bizSystem` 计数
- 控制台发送测试走 `/api/v1/admin/messages/send`（Sa-Token），浏览器不接触内部 Token

**后续扩展（本期不做）**：应用注册与管理、AppKey 动态生成与重置、应用独立限流配置、渠道使用权限控制、应用调用量统计。

### 9.2 限流

- 接入层：Redis Lua 滑动窗口，key `rate:notify:{bizSystem}`，默认 200 次/秒，超限返回 429
- 渠道层：同一 receiver + channel 每分钟最多 1 条（可选，MVP 先不做）

## 10. 接口设计

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/messages/send` | 发送消息（业务系统调用，X-Internal-Token） |
| POST | `/api/v1/admin/messages/send` | 控制台发送测试（管理员 Sa-Token，浏览器不持有内部 Token） |
| POST | `/api/v1/admin/login` | 管理员登录（Sa-Token） |
| POST | `/api/v1/admin/logout` | 管理员退出 |
| GET | `/api/v1/admin/messages` | 消息分页查询（按状态/系统过滤） |
| GET | `/api/v1/admin/messages/{id}` | 消息详情 + 尝试记录（按内部主键 id） |
| POST | `/api/v1/admin/messages/{id}/retry` | 死信手动重放 |
| GET | `/health` | 健康检查 |

**发送请求示例：**

```json
{
  "bizSystem": "demo-system",
  "bizType": "TEST_MESSAGE",
  "messageId": "demo:10001",
  "channel": "EMAIL",
  "receiver": "admin@example.com",
  "title": "测试消息",
  "content": "这是一条测试消息。"
}
```

鉴权分两类：业务发送接口使用请求头 `X-Internal-Token`（服务端按配置解析出 `bizSystem`，与请求体不一致返回 403）；控制台管理接口使用 Sa-Token 登录态（`/api/v1/admin/login` 登录后携带），控制台发送测试走 `/api/v1/admin/messages/send`，浏览器不接触内部 Token。控制台页面由 Spring Boot 静态资源托管（`src/main/resources/static/index.html`），不单独起前端服务。

## 11. 压测方案

**场景 A：同步直发（V0 基线）**
- Controller 直接调渠道（mock 渠道耗时 50ms）
- JMeter 100 / 300 / 500 并发，持续 30s
- 记录：入口 QPS、P99、错误率

**场景 B：MQ 异步（V1）**
- 入口落库后立即返回，消费端异步发
- 同并发梯度
- 记录：入口 QPS、P99、消费 TPS、队列积压、成功率、重试数、死信数

**限流两种模式（分开测，避免数据混淆）**
- 限流验证：保持默认 200 QPS，逐步加压至超过阈值，记录 429 比例、限流准确性、被限流请求是否未进入 MQ
- 吞吐测试：临时放宽或关闭限流（配置 `notify.rate-limit.enabled=false`），测系统实际吞吐与瓶颈

**对比结论**：异步后入口 P99 应显著下降，入口吞吐上去，代价是端到端延迟增加、需要监控队列深度。

压测期间渠道用 mock，避免真实 SMTP 限流。数据写入 `docs/benchmark.md`。

## 12. 里程碑

| 阶段 | 内容 | 预计 |
|---|---|---|
| M0 | 文档（本 RFC + README） | 已完成 |
| M1 | 工程骨架 + 建表 + 应用级 Token 鉴权 + 发送接口 + 同步直发（V0） | 1 天 |
| M2 | 接入 RabbitMQ：发送/重试/死信队列 + 状态机 + 手动 ack | 1-2 天 |
| M3 | 幂等 + 限流 + 控制台接口（登录/查询/重放）+ 极简控制台单页 | 1-2 天 |
| M4 | 渠道实现（站内信/邮件真实，短信/企微 mock） | 1 天 |
| M5 | JMeter 压测对比 + benchmark 报告 | 1 天 |
| P2 | 动态线程池、模板管理、微服务演进 | 有余力 |

## 13. 取舍与风险

- **至少一次投递**：不追求 exactly-once，靠幂等保证业务不重复
- **邮件压测**：SMTP 有频率限制，压测走 mock 渠道
- **重试延迟固定 30s**：简单够用；生产可换延迟插件或分级退避
- **不发 MQ 事务消息**：本地消息表 + 定时补偿是更轻的替代
- **不做微服务**：单服务 + HTTP 内部接口足够，避免过早拆分

## 14. 面试可讲点

- 为什么用 MQ 异步：接口快、削峰、失败重试、解耦
- 消息怎么不丢：先落库再投递 + 手动 ack + 定时补偿
- 怎么防重复：幂等键唯一索引 + 状态 CAS
- 重试怎么设计：TTL + DLX 延迟队列，上限后进死信
- 堆积怎么办：prefetch、消费并发、监控队列深度
- 渠道怎么扩展：策略模式
- 后续扩展：可演进为微服务但不强行上
