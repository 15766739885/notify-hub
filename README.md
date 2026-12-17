# notify-hub

统一消息推送平台：为业务系统提供统一的消息发送入口，通过 RabbitMQ 异步分发到不同渠道，支持幂等、失败重试、死信兜底与投递状态追踪。

本项目为个人学习/实习项目，独立仓库、独立部署：自带 MySQL、Redis、RabbitMQ，不依赖任何外部项目或共用中间件，一条 `docker compose up -d` 即可从零跑起来。

## 技术栈

- JDK 17 + Spring Boot 3.2.x
- MySQL 8 + MyBatis-Plus
- Redis 7（幂等标记、频率限制）
- RabbitMQ 3 + Spring AMQP（异步投递、延迟重试、死信队列）
- Knife4j 接口文档
- JMeter 压测
- Docker Compose 部署

## 核心能力（MVP）

- 统一发送接口：业务系统只需调用一次，传入渠道、接收人、内容即可
- 应用级鉴权：配置中为每个业务系统维护独立 Token，服务端由 Token 解析 `bizSystem`，不信任请求体自报身份；幂等键按 `(biz_system, message_id)` 联合唯一
- 极简控制台：单个 HTML 页面（管理员登录、发送测试、消息列表、详情、死信重放），CDN 版 Vue3 + Element Plus，无前端构建
- 异步投递：先落库再投递 MQ，接口快速返回
- 幂等去重：`(biz_system, message_id)` 联合唯一索引，同系统内重复请求不重复发送
- 失败重试：失败消息进入延迟队列重试，达到上限进入死信队列
- 状态追踪：待发送 / 发送中 / 成功 / 失败待重试 / 死信，每次尝试有记录
- 渠道可扩展：站内信、邮件（真实），短信、企业微信（mock），策略模式按渠道分发
- 频率限制：Redis Lua 滑动窗口，防止调用方打爆入口

## 独立部署

项目自带完整运行依赖，不需要外部数据库、缓存或消息队列：

| 服务 | 镜像 | 端口 |
|---|---|---|
| app | 本地 Dockerfile 构建 | 8082（唯一对外） |
| mysql | mysql:8 | 内网 3306 |
| redis | redis:7-alpine | 内网 6379 |
| rabbitmq | rabbitmq:3-management | 内网 5672，管理台 15672 |

```bash
cp deploy/.env.example deploy/.env   # 修改密码与 token
cd deploy && docker compose up -d --build
```

- 数据库名 `notify_hub`，MySQL 首次启动自动执行 `sql/init.sql`
- MySQL / Redis / RabbitMQ 不暴露公网，只在 compose 内网互通
- 所有密码、Internal Token 走环境变量，不写死在配置里
- 压测与控制台页面都由本项目自身提供，不依赖其他系统

## 目录结构

```text
notify-hub/
├── docs/
│   └── RFC.md          # 设计文档：架构、数据模型、MQ、接口、压测、里程碑
├── README.md
├── sql/                # 建表脚本（待实现）
├── jmeter/             # 压测脚本（待实现）
├── deploy/             # docker-compose.yml + .env.example（待实现）
└── src/                # Spring Boot 源码（待实现，含 resources/static 控制台单页）
```

## 当前状态

设计阶段，详见 [docs/RFC.md](docs/RFC.md)。
