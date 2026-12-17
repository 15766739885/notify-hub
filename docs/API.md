# NotifyHub 接口文档

**API v1 · 本地开发 · 2026-12-16 · 设计稿**

本地服务地址为 `http://localhost:8082`。共 13 个接口，覆盖业务系统、管理端、站内信和健康检查。业务接口使用 UTF-8 JSON，时间按北京时间（UTC+08:00）展示。

> **实现进度**　内部 Token 校验、拦截器和统一异常处理已有代码。发送控制器只有类级映射，尚无处理方法。下表 01–12 的示例均为约定或建议的预期结果。13 说明已有 Actuator 与 RFC 路径的差异。本文不代表接口已上线或通过联调。

## 接口索引

| 编号 | 用途 | 方法 | 路径 | 凭据 |
| --- | --- | --- | --- | --- |
| 01 | [发送消息](#send) | POST | `/api/v1/messages/send` | 内部 Token |
| 02 | [查询投递状态](#status) | GET | `/api/v1/messages/{messageId}` | 内部 Token |
| 03 | [管理员登录](#login) | POST | `/api/v1/admin/login` | 账号、密码 |
| 04 | [管理员退出](#logout) | POST | `/api/v1/admin/logout` | 管理员会话 |
| 05 | [当前管理员](#info) | GET | `/api/v1/admin/info` | 管理员会话 |
| 06 | [消息分页与死信列表](#list) | GET | `/api/v1/admin/messages` | 管理员会话 |
| 07 | [消息详情与投递记录](#detail) | GET | `/api/v1/admin/messages/{id}` | 管理员会话 |
| 08 | [管理员测试发送](#test-send) | POST | `/api/v1/admin/messages/send` | 管理员会话 |
| 09 | [重放死信](#retry) | POST | `/api/v1/admin/messages/{id}/retry` | 管理员会话 |
| 10 | [数据概览](#stats) | GET | `/api/v1/admin/stats` | 管理员会话 |
| 11 | [站内信列表](#inbox) | GET | `/api/v1/inbox` | 业务后端代查，方案待确认 |
| 12 | [标记已读](#read) | PUT | `/api/v1/inbox/{id}/read` | 业务后端代办，方案待确认 |
| 13 | [健康检查](#health) | GET | `/health` | RFC 规划，当前用 `/actuator/health` |

**约定来源**　[项目 RFC](./RFC.md) 定义了 01、03、04、06–09、13 的用途。02、05、10–12 是本次补充的接口。RFC 未规定的字段、分页格式、会话请求头、统计和站内信方案均为开发建议。字段约束参考[建表脚本](../sql/init.sql)，错误码参考 [ResultCode](../notify-hub-server/src/main/java/com/junzhen/common/result/ResultCode.java)。

### 调用约定

- 有请求体时使用 `Content-Type: application/json`。无请求体的接口不需要发送 `{}`。示例中的尖括号内容均为占位符。
- 管理端登录后按响应中的 `tokenName` 和 `tokenValue` 构造请求头，本文以 `satoken: <管理员会话Token>` 为例。管理端浏览器不保存业务系统的内部 Token。
- 除健康检查外，成功示例均为 HTTP 200，外层为 `Result<T>`。`code` 是业务码，`message` 是提示，`data` 是业务结果。错误时按 HTTP 状态和业务码处理，通用错误见[错误码表](#errors)。
- `messageId` 是业务系统的字符串标识，作用域为一个 `bizSystem`。管理端消息 `id` 是 `notify_message.id`，站内信 `id` 是 `notify_inbox.id`。两类主键不可混用。建议 BIGINT 主键用十进制字符串返回，避免前端丢失精度。
- 分页统一用 `pageNo`（从 1 开始，默认 1）、`pageSize`（默认 10，范围 1–100），均为整数。返回 `total` 为全部匹配记录数，`records` 为本页数组。空页返回 `[]`。按 `createTime` 降序、`id` 降序排列。
- 时间格式为 `yyyy-MM-dd HH:mm:ss`。文中的时间范围均含起点、不含终点。异常示例省略内部堆栈、凭据及渠道原始报文。

> **实现前先核对路径**　[MessageController](../notify-hub-server/src/main/java/com/junzhen/controller/MessageController.java) 目前声明 `/api/v1/message`，而 [WebMvcConfig](../notify-hub-server/src/main/java/com/junzhen/config/WebMvcConfig.java) 注册的拦截范围为 `/api/v1/messages/**`。实现 01、02 时需统一为复数路径。站内信路径也需要显式接入鉴权。

<a id="send"></a>
## 01 · 发送消息

**`POST /api/v1/messages/send`**

每次请求指定一个渠道和一个接收人。业务系统使用服务端分配的内部 Token 调用。浏览器管理端使用[管理员测试发送](#test-send)。

### 请求示例

下面的请求表示演示系统给用户 `u-1001` 发送一封站内信。将 `<业务系统的内部Token>` 替换成分配给 `demo-system` 的真实值，直接传 Token，不加 `Bearer` 前缀。

```http
POST /api/v1/messages/send HTTP/1.1
Host: localhost:8082
Content-Type: application/json
X-Internal-Token: <业务系统的内部Token>

{
  "bizSystem": "demo-system",
  "bizType": "ORDER_PAID",
  "messageId": "order:10001:paid:inbox",
  "channel": "IN_APP",
  "receiver": "u-1001",
  "title": "支付成功",
  "content": "订单 10001 已支付成功。"
}
```

### 请求头

| 名称 | 必填 | 说明 |
| --- | :---: | --- |
| `Content-Type` | 是 | `application/json` |
| `X-Internal-Token` | 是 | 区分大小写。缺失、空白或无法匹配时返回 HTTP 401。演示系统对应环境变量 `NOTIFY_CLIENT_DEMO_TOKEN` |

### 请求体 · MessageSendDTO

| 字段 | 类型 | 必填 | 约束与含义 |
| --- | --- | :---: | --- |
| `bizSystem` | String | 待确认 | 最多 32 字符。建议可省略，传入时须与 Token 对应的系统一致 |
| `bizType` | String | 是 | 非空白，最多 32 字符。表示业务事件，如 `ORDER_PAID` |
| `messageId` | String | 否 | 最多 64 字符。同一业务系统内的幂等键，省略时由服务端生成 UUID |
| `channel` | String | 是 | 非空白，最多 16 字符。建议按下表发送大写编码 |
| `receiver` | String | 是 | 非空白，最多 128 字符。格式由渠道决定 |
| `title` | String | 否 | 消息标题，最多 128 字符 |
| `content` | String | 是 | 消息正文，不能为空白。数据库列为 `TEXT`，接口字符上限待确认 |

**身份规则**　服务端用 Token 解析出的系统标识进行落库、幂等判断和后续限流。请求体中的 `bizSystem` 只用于一致性检查。Token 属于 `demo-system`，请求体却填 `order-system` 时，返回 HTTP 403，且不创建消息。

**渠道约定**

| channel | receiver 示例 | 第一版投递方式 |
| --- | --- | --- |
| `EMAIL` | `user@example.com` | 通过 SMTP 发送邮件 |
| `IN_APP` | `u-1001` | 写入站内信表，按业务系统隔离接收人 |
| `SMS` | `13800000000` | 模拟短信，不实际发送 |
| `WECOM` | `ops_group`（建议） | 模拟企业微信，接收标识格式待确认 |

现有 `ChannelType.fromCode()` 忽略渠道编码大小写。不要对所有渠道统一使用邮箱格式校验。

### 发送响应 · MessageSendVO

**V0 同步投递成功**

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "messageId": "order:10001:paid:inbox",
    "status": 2
  }
}
```

**V1 异步受理，等待投递**

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "messageId": "order:10001:paid:inbox",
    "status": 0
  }
}
```

| 字段 | 类型 | 含义 |
| --- | --- | --- |
| `code` | Integer | 本次接口调用的业务结果码。成功为 200 |
| `message` | String | 调用结果提示，客户端按错误码判断业务分支 |
| `data` | Object 或 null | 成功时为 `MessageSendVO`，失败示例中为 null |
| `data.messageId` | String | 调用方提供或服务端生成的消息标识 |
| `data.status` | Integer | 返回时的消息投递状态，见下表 |

**判断是否投递成功要看 `data.status`。** HTTP 200 且 `code = 200` 表示接口处理成功。异步受理、返回已有记录时，消息可能仍在等待投递。模拟渠道的成功只表示模拟流程完成。

| status | MessageStatus | 含义 |
| ---: | --- | --- |
| 0 | `PENDING` | 待发送 |
| 1 | `SENDING` | 发送中 |
| 2 | `SUCCESS` | 发送成功 |
| 3 | `RETRYING` | 失败待重试 |
| 4 | `DEAD` | 已转为死信，可由管理员手动重放 |

### 幂等与重试

业务系统如果需要在超时后安全地重试，应在第一次请求前生成并保存 `messageId`。同一次投递的所有请求都复用该值。

| 请求情形 | 服务端预期行为 |
| --- | --- |
| 同一系统首次提交某个 `messageId` | 创建一条消息 |
| 同一系统重试相同 `messageId` | 返回已有消息及当前状态，不重复创建或触发新的投递 |
| 不同系统使用相同 `messageId` | 分别创建消息，互不影响 |
| 每次调用都省略 `messageId` | 每次生成新的 UUID，无法依靠服务端识别同一次调用重试 |
| 同一系统换渠道或接收人，但沿用相同 `messageId` | 仍命中原消息。新的投递意图要换新 ID |

例如同一订单既发邮件又发站内信，应分别使用 `order:10001:paid:email` 和 `order:10001:paid:inbox`。唯一键只包含 `biz_system` 和 `message_id`。

客户端请求重试与平台内部投递重试相互独立。V1 计划对失败投递每隔 30 秒重试一次，默认最多重试 3 次。重复调用发送接口不会重放死信。

<a id="errors"></a>
### 发送错误与公共错误码

以下示例表示请求头中的 Token 无效。HTTP 状态为 `401 Unauthorized`。

```json
{
  "code": 1003,
  "message": "Token无效",
  "data": null
}
```

| HTTP | code | ResultCode | 调用方处理 |
| ---: | ---: | --- | --- |
| 400 | 400 | `PARAM_ERROR` | 检查 JSON、必填项和长度。具体字段见返回提示 |
| 400 | 3001 | `CHANNEL_NOT_SUPPORTED` | 使用已支持的渠道编码 |
| 400 | 3002 | `RECEIVER_INVALID` | 按渠道检查接收人格式 |
| 401 | 1003 | `INVALID_TOKEN` | 检查请求头以及分配给当前系统的 Token |
| 403 | 1004 | `BIZ_SYSTEM_MISMATCH` | 核对请求体与 Token 归属，不得冒用其他系统 |
| 429 | 429 | `TOO_MANY_REQUESTS` | 降低请求频率，退避后用原消息 ID 重试。限流为后续功能 |
| 500 | 500 | `SYSTEM_ERROR` | 记录系统标识和消息 ID，排查服务异常。重试时复用原消息 ID |

**其他接口复用的错误**　返回结构同上。管理员登录错误和内部 Token 错误有独立业务码。

| HTTP | code | ResultCode | 适用场景 |
| ---: | ---: | --- | --- |
| 401 | 401 | `UNAUTHORIZED` | 管理员未登录或会话已失效 |
| 401 | 1001 | `LOGIN_FAILED` | 登录账号或密码错误 |
| 403 | 1002 | `ACCOUNT_DISABLED` | 管理员账号被禁用 |
| 404 | 404 | `NOT_FOUND` | 站内信不存在或当前身份不可见 |
| 404 | 2001 | `MESSAGE_NOT_FOUND` | 消息不存在或超出查询范围 |
| 409 | 2003 | `MESSAGE_RETRY_NOT_ALLOWED` | 当前消息状态不允许重放 |

后续限流按鉴权得到的业务系统独立计算，RFC 默认每个系统每秒 200 次。该数值是规划配置，尚未实测。

### 发送接口本地联调

发送接口实现后，在 PowerShell 当前进程中设置好 `NOTIFY_CLIENT_DEMO_TOKEN` 再运行。IDEA 运行配置中的环境变量只作用于它启动的进程。以下请求会向本地开发库写入站内信测试数据。

```powershell
if ([string]::IsNullOrWhiteSpace($env:NOTIFY_CLIENT_DEMO_TOKEN)) {
    throw '当前 PowerShell 未设置 NOTIFY_CLIENT_DEMO_TOKEN'
}

$headers = @{ 'X-Internal-Token' = $env:NOTIFY_CLIENT_DEMO_TOKEN }
$payload = @{
    bizSystem = 'demo-system'
    bizType   = 'ORDER_PAID'
    messageId = 'order:10001:paid:inbox'
    channel   = 'IN_APP'
    receiver  = 'u-1001'
    title     = '支付成功'
    content   = '订单 10001 已支付成功。'
} | ConvertTo-Json

Invoke-RestMethod -Method Post -Uri 'http://localhost:8082/api/v1/messages/send' `
    -Headers $headers -ContentType 'application/json; charset=utf-8' `
    -Body ([System.Text.Encoding]::UTF8.GetBytes($payload))
```

| 验收场景 | 预期 |
| --- | --- |
| 首次发送合法的站内信 | V0 同步成功时返回 200，状态为 2，新增一条站内信 |
| 原样重复提交同一个请求 | 返回相同消息 ID，消息主表和站内信表均不新增重复记录 |
| 删除 Token 请求头 | HTTP 401，业务码 1003 |
| 使用有效 Token，把 `bizSystem` 改为其他系统 | HTTP 403，业务码 1004 |
| 使用未知渠道 `FAX` | HTTP 400，业务码 3001 |
| 只将 `content` 改为空白 | HTTP 400，业务码 400 |
| 省略 `messageId` | 成功响应携带服务端生成的消息 ID |

<a id="status"></a>
## 02 · 查询投递状态

**`GET /api/v1/messages/{messageId}`** · 必须携带 `X-Internal-Token`。调用方可在异步受理或请求超时后查询结果。

路径参数 `messageId` 必填，String，1–64 字符，按单个 URL 路径段编码。建议发送时使用字母、数字、点、冒号、下划线和连字符，避开斜杠。无查询参数和请求体。

```http
GET /api/v1/messages/order:10001:paid:inbox HTTP/1.1
Host: localhost:8082
X-Internal-Token: <业务系统的内部Token>
```

```json
{
  "code": 200, "message": "ok",
  "data": {
    "messageId": "order:10001:paid:inbox",
    "channel": "IN_APP", "status": 2, "retryCount": 0,
    "createTime": "2026-12-16 10:00:00", "updateTime": "2026-12-16 10:00:01"
  }
}
```

服务端用鉴权取得的 `bizSystem` 和路径中的 `messageId` 联合查询。`channel` 为渠道编码，`status` 为当前状态，`retryCount` 为本轮已重试次数，不含首次发送。`createTime` 和 `updateTime` 分别为创建及最近更新时间。不返回正文、接收人或原始错误日志。

缺少或无效 Token 返回 401/1003。本系统查不到时统一返回以下 HTTP 404，避免泄露其他系统是否有同名消息。

```json
{"code":2001,"message":"消息不存在","data":null}
```

<a id="login"></a>
## 03 · 管理员登录

**`POST /api/v1/admin/login`** · 无需已有会话。使用管理员账号密码换取 Sa-Token 会话。

| 请求字段 | 类型 | 必填 | 约束 |
| --- | --- | :---: | --- |
| `username` | String | 是 | 非空白，最多 32 字符 |
| `password` | String | 是 | 登录密码，不能为空，不在客户端做截断或去空格 |

```http
POST /api/v1/admin/login HTTP/1.1
Host: localhost:8082
Content-Type: application/json

{"username":"operator","password":"<管理员密码>"}
```

```json
{
  "code": 200, "message": "ok",
  "data": {"tokenName":"satoken","tokenValue":"<管理员会话Token>","expiresIn":7200}
}
```

`tokenName` 和 `tokenValue` 分别为后续请求头的名称和值。`expiresIn` 表示剩余有效秒数，示例 7200 仅演示响应格式，实际以会话配置为准。建议无固定到期时间时返回 null。

服务端核对 `sys_admin` 中的密码哈希和启用状态。初始化脚本未预置账号，联调前需要可用的管理员记录。页面模拟登录凭据不适用于真实登录。

参数缺失返回 400/400，账号禁用返回 403/1002。账号不存在或密码错误统一返回 HTTP 401。

```json
{"code":1001,"message":"用户名或密码错误","data":null}
```

<a id="logout"></a>
## 04 · 管理员退出

**`POST /api/v1/admin/logout`** · 管理员会话必填，无请求体和查询参数。

```http
POST /api/v1/admin/logout HTTP/1.1
Host: localhost:8082
satoken: <管理员会话Token>
```

```json
{"code":200,"message":"ok","data":null}
```

建议只注销当前会话。成功后客户端清除登录信息，再使用该 Token 调用管理员接口应返回 HTTP 401。若退出时已失效，客户端同样清除本地会话。

```json
{"code":401,"message":"未认证或认证已失效","data":null}
```

<a id="info"></a>
## 05 · 查询当前管理员

**`GET /api/v1/admin/info`** · 管理员会话必填，无请求参数和请求体。页面刷新时可用它恢复登录状态。

```http
GET /api/v1/admin/info HTTP/1.1
Host: localhost:8082
satoken: <管理员会话Token>
```

```json
{
  "code": 200, "message": "ok",
  "data": {
    "id":"7","username":"operator","nickname":"值班管理员",
    "status":1,"lastLoginTime":"2026-12-16 09:00:00"
  }
}
```

身份从会话读取，不接受客户端指定管理员 ID。`id` 为管理员主键，`username` 为登录名，`nickname` 和 `lastLoginTime` 可为空，`status = 1` 表示已启用。禁止返回密码哈希。

会话失效返回 401/401。若登录后账号被禁用，建议撤销会话并返回 HTTP 403。

```json
{"code":1002,"message":"账号已被禁用","data":null}
```

<a id="list"></a>
## 06 · 消息分页与死信列表

**`GET /api/v1/admin/messages`** · 管理员会话必填，查询参数均可选，无请求体。

| 查询参数 | 类型 | 说明 |
| --- | --- | --- |
| `pageNo`、`pageSize` | Integer | 见调用约定。首页最近六条用 `pageNo=1&pageSize=6` |
| `bizSystem` | String | 来源系统精确匹配，最多 32 字符 |
| `bizType` | String | 业务类型精确匹配，最多 32 字符 |
| `channel` | String | 四种渠道编码之一 |
| `status` | Integer | 0–4。只看死信传 4，查询待发送传 0，留空时省略参数 |
| `keyword` | String | 对标题、消息标识、接收人做包含匹配，多个字段任一命中即可 |
| `hours` | Integer | 近 6、12 或 24 小时，按创建时间过滤。省略时不限时间 |

各筛选条件之间取交集。死信页复用本接口。若侧栏展示全部死信数，可查 `status=4&pageSize=1` 并读取 `total`，不叠加时间或渠道条件。

```http
GET /api/v1/admin/messages?status=4&channel=EMAIL&pageNo=1&pageSize=10 HTTP/1.1
Host: localhost:8082
satoken: <管理员会话Token>
```

```json
{
  "code": 200, "message": "ok",
  "data": {
    "pageNo": 1, "pageSize": 10, "total": 1,
    "records": [{
      "id":"102","messageId":"order:10002:paid:email","bizSystem":"demo-system",
      "bizType":"ORDER_PAID","channel":"EMAIL","receiver":"user@example.com",
      "title":"支付成功","status":4,"retryCount":3,"maxRetry":3,
      "lastError":"SMTP 连接超时","createTime":"2026-12-16 10:30:00",
      "updateTime":"2026-12-16 10:31:34"
    }]
  }
}
```

每项使用消息主表字段的驼峰命名。`maxRetry` 为重试上限，`lastError` 为最近一次失败摘要，可为 null。`title` 可为空。列表不返回正文和投递明细。

会话失效返回 401/401。页码、状态或时间范围不合法返回 HTTP 400，例如下方的分页错误。

```json
{"code":400,"message":"pageSize 必须在 1 到 100 之间","data":null}
```

<a id="detail"></a>
## 07 · 消息详情与投递记录

**`GET /api/v1/admin/messages/{id}`** · 管理员会话必填。路径 `id` 为必填正整数，对应列表中的消息主键。无请求体。

```http
GET /api/v1/admin/messages/102 HTTP/1.1
Host: localhost:8082
satoken: <管理员会话Token>
```

```json
{
  "code": 200, "message": "ok",
  "data": {
    "id":"102","messageId":"order:10002:paid:email","bizSystem":"demo-system",
    "bizType":"ORDER_PAID","channel":"EMAIL","receiver":"user@example.com",
    "title":"支付成功","content":"订单 10002 已支付成功。",
    "status":4,"retryCount":3,"maxRetry":3,"lastError":"SMTP 连接超时",
    "createTime":"2026-12-16 10:30:00","updateTime":"2026-12-16 10:31:34",
    "attempts":[
      {"attemptNo":1,"channel":"EMAIL","success":false,"errorMsg":"SMTP 连接超时","costMs":1000,"createTime":"2026-12-16 10:30:01"},
      {"attemptNo":2,"channel":"EMAIL","success":false,"errorMsg":"SMTP 连接超时","costMs":1000,"createTime":"2026-12-16 10:30:32"},
      {"attemptNo":3,"channel":"EMAIL","success":false,"errorMsg":"SMTP 连接超时","costMs":1000,"createTime":"2026-12-16 10:31:03"},
      {"attemptNo":4,"channel":"EMAIL","success":false,"errorMsg":"SMTP 连接超时","costMs":1000,"createTime":"2026-12-16 10:31:34"}
    ]
  }
}
```

在列表单项基础上追加 `content` 正文和 `attempts`。通过 `notify_attempt.message_pk = notify_message.id` 查询，按 `attemptNo` 升序返回，尚未投递时返回空数组。

| 尝试字段 | 类型 | 说明 |
| --- | --- | --- |
| `attemptNo` | Integer | 从 1 开始。首次失败加三次重试共有四条记录 |
| `channel` | String | 本次渠道 |
| `success` | Boolean | 建议将数据库 0、1 映射为 false、true |
| `errorMsg` | String 或 null | 脱敏失败摘要，成功时为 null |
| `costMs` | Integer | 该次渠道调用耗时，单位毫秒 |
| `createTime` | String | 记录创建时间 |

无效会话返回 401/401，非法主键返回 400/400，消息不存在返回 HTTP 404。

```json
{"code":2001,"message":"消息不存在","data":null}
```

<a id="test-send"></a>
## 08 · 管理员测试发送

**`POST /api/v1/admin/messages/send`** · 管理员会话必填。控制台不传 `X-Internal-Token`。

| 请求体字段 | 类型 | 必填 | 说明 |
| --- | --- | :---: | --- |
| `channel` | String | 是 | 同 01，最多 16 字符 |
| `receiver` | String | 是 | 非空白，最多 128 字符 |
| `title` | String | 是 | 建议与控制台表单一致，非空白且最多 128 字符 |
| `content` | String | 是 | 建议与控制台表单一致，非空白且最多 2,000 字符 |
| `messageId` | String | 否 | 最多 64 字符。同一点击的网络重试建议复用，省略则由服务端生成 |

```http
POST /api/v1/admin/messages/send HTTP/1.1
Host: localhost:8082
Content-Type: application/json
satoken: <管理员会话Token>

{
  "messageId":"test-console-103",
  "channel":"SMS","receiver":"13800000000",
  "title":"投递测试","content":"这是一条模拟短信。"
}
```

```json
{
  "code": 200, "message": "ok",
  "data": {"id":"103","messageId":"test-console-103","status":0}
}
```

建议服务端固定来源为 `console`、业务类型为 `TEST_MESSAGE`，与模拟页面一致。保留 `console` 供管理端使用，避免与外接业务系统混用。复用 01 的幂等与发送流程，返回值额外包含内部消息主键 `id`，便于打开详情。上例为异步受理。

**测试发送仍可能产生实际投递。** `EMAIL` 和 `IN_APP` 按渠道真实执行。真实接口不接收模拟失败选项。页面不应在请求失败后展示模拟成功。

会话失效返回 401/401，参数错误返回 400/400，不支持的渠道返回 400/3001。接收人格式错误返回 HTTP 400。

```json
{"code":3002,"message":"接收人格式错误","data":null}
```

<a id="retry"></a>
## 09 · 手动重放死信

**`POST /api/v1/admin/messages/{id}/retry`** · 管理员会话必填。路径 `id` 为必填的消息主键正整数，无请求体。

```http
POST /api/v1/admin/messages/102/retry HTTP/1.1
Host: localhost:8082
satoken: <管理员会话Token>
```

```json
{
  "code": 200, "message": "ok",
  "data": {"id":"102","messageId":"order:10002:paid:email","status":0,"retryCount":0}
}
```

1. 仅允许 `status = 4` 的消息重放。条件更新同时匹配主键与原状态，只有更新成功的请求可以触发重新投递。
2. 沿用原 `id` 和 `messageId`，状态从 4 回到 0。建议重置本轮 `retryCount` 为 0，清空 `lastError`，保留 `maxRetry` 和历史尝试。示例 07 的下一次投递序号为 5。
3. 返回受理时的状态。页面刷新列表和详情，按实际投递结果更新。请求超时时先查详情再决定是否重试，避免重复操作。渠道已接收但本地结果未保存时，手动重放仍有重复投递风险。

无效会话返回 401/401，主键不合法返回 400/400，记录不存在返回 404/2001。非死信或并发重放未取得更新权时返回 HTTP 409。

```json
{"code":2003,"message":"当前消息状态不允许重放","data":null}
```

<a id="stats"></a>
## 10 · 数据概览

**`GET /api/v1/admin/stats`** · 管理员会话必填。唯一查询参数 `hours` 为可选整数，取 6、12 或 24，默认 24。无请求体。

```http
GET /api/v1/admin/stats?hours=6 HTTP/1.1
Host: localhost:8082
satoken: <管理员会话Token>
```

```json
{
  "code": 200, "message": "ok",
  "data": {
    "hours":6,"bucketMinutes":15,
    "current":{
      "startTime":"2026-12-16 06:00:00","endTime":"2026-12-16 12:00:00",
      "total":4,"success":3,"successRate":75.00,"retries":2,"dead":1,
      "byChannel":{"EMAIL":2,"IN_APP":1,"SMS":1,"WECOM":0},
      "bins":[
        {"index":16,"total":2,"success":2,"retries":1,"dead":0},
        {"index":18,"total":1,"success":0,"retries":1,"dead":1},
        {"index":20,"total":1,"success":1,"retries":0,"dead":0}
      ]
    },
    "previous":{
      "startTime":"2026-12-16 00:00:00","endTime":"2026-12-16 06:00:00",
      "total":1,"success":1,"successRate":100.00,"retries":0,"dead":0,
      "byChannel":{"EMAIL":0,"IN_APP":1,"SMS":0,"WECOM":0},
      "bins":[{"index":8,"total":1,"success":1,"retries":0,"dead":0}]
    }
  }
}
```

| 响应字段 | 类型 | 统计口径 |
| --- | --- | --- |
| `current`、`previous` | Object | 截至服务端查询时刻的最近一段时间，以及紧邻的上一个等长时段 |
| `startTime`、`endTime` | String | 按消息创建时间归入时段，左闭右开 |
| `total` | Integer | 时段内创建的消息数，包含模拟渠道和控制台消息，每条只计一次 |
| `success`、`dead` | Integer | 上述消息中查询时状态分别为 2 和 4 的数量 |
| `successRate` | Number | `100 × success / total`，保留两位小数，总数为 0 时为 0 |
| `retries` | Integer | 按当前页面口径，统计 `retryCount > 0` 的消息数。一条消息重试三次也只算一条 |
| `byChannel` | Object | 各渠道消息数，四个渠道均返回，缺少时填 0 |
| `bucketMinutes` | Integer | 每个时段等分为 24 段，6、12、24 小时分别对应 15、30、60 分钟 |
| `bins` | Array | 非空时间段，`index` 从 0 到 23，按升序返回。第 i 段起点为 `startTime + i × bucketMinutes`。缺失段由前端补零，空时段返回 `[]` |

统计取全量匹配消息，不能用当前一页记录推算。成功率比较使用百分点。按当前状态统计意味着重放会改变历史时段的结果。最近六条消息另调 06。

未登录返回 401/401。`hours` 不合法时返回 HTTP 400。

```json
{"code":400,"message":"hours 仅支持 6、12、24","data":null}
```

<a id="inbox"></a>
## 11 · 站内信列表

**`GET /api/v1/inbox`** · 以下为待确认的业务后端代查方案。应用于 11 和 12。

**谁有权查询**　业务后端先校验终端用户的登录态，从会话取用户 ID，再向 NotifyHub 发送 `X-Internal-Token` 和 `X-Receiver-Id`。前者确定业务系统，后者为该系统内的接收用户标识（String，非空白，最多 128 字符）。两个头都必填。业务后端必须覆盖外部传入的同名头，不能直接转发浏览器指定的接收人。

该方案信任接入系统代表本系统用户操作。内部 Token 只能证明系统身份。若将来要求浏览器直连，需先设计独立的用户身份校验。当前内部拦截器尚未覆盖站内信，接入前不应开放这两个接口。

| 查询参数 | 类型 | 必填 | 说明 |
| --- | --- | :---: | --- |
| `pageNo`、`pageSize` | Integer | 否 | 同公共分页约定 |
| `isRead` | Boolean | 否 | `false` 只看未读，`true` 只看已读，省略返回全部 |

```http
GET /api/v1/inbox?isRead=false&pageNo=1&pageSize=10 HTTP/1.1
Host: localhost:8082
X-Internal-Token: <业务系统的内部Token>
X-Receiver-Id: u-1001
```

```json
{
  "code": 200, "message": "ok",
  "data": {
    "pageNo":1,"pageSize":10,"total":1,"unreadCount":1,
    "records":[{
      "id":"501","title":"支付成功","content":"订单 10001 已支付成功。",
      "isRead":false,"readTime":null,"createTime":"2026-12-16 10:00:01"
    }]
  }
}
```

仅查询同时匹配 `bizSystem` 和 `receiver` 的站内信。`total` 使用当前筛选，`unreadCount` 为此用户在本系统的全部未读数。`id` 为站内信主键，`title` 可为空，`content` 为正文，`isRead` 为布尔值，`readTime` 未读时为 null，`createTime` 为入箱时间。查询不会自动标记已读。

缺失或无效内部 Token 返回 401/1003，分页或筛选格式不合法返回 400/400。缺少用户标识返回 HTTP 400。

```json
{"code":400,"message":"接收用户标识不能为空","data":null}
```

<a id="read"></a>
## 12 · 标记站内信已读

**`PUT /api/v1/inbox/{id}/read`** · 复用 11 的两个必填请求头。路径 `id` 为必填的站内信主键正整数，取自 `records[].id`。无请求体。

```http
PUT /api/v1/inbox/501/read HTTP/1.1
Host: localhost:8082
X-Internal-Token: <业务系统的内部Token>
X-Receiver-Id: u-1001
```

```json
{
  "code": 200, "message": "ok",
  "data": {"id":"501","isRead":true,"readTime":"2026-12-16 10:05:00"}
}
```

更新条件同时限定站内信 ID、鉴权系统、接收用户和未读状态。首次成功记录服务端时间。重复请求返回 HTTP 200 和相同的首次 `readTime`，不重复扣减未读数。并发更新未命中时按同一身份范围重新查询，区分已读和不可见。

缺失或无效 Token 返回 401/1003，缺少接收人或主键非法返回 400/400。不存在、跨用户、跨系统统一返回 HTTP 404，且不修改任何记录。

```json
{"code":404,"message":"请求资源不存在","data":null}
```

<a id="health"></a>
## 13 · 健康检查

**`GET /health`** 为 RFC 约定路径。本地已有 Spring Boot Actuator，当前检查使用 **`GET /actuator/health`**。建议部署时选定一个对外路径，本文按同一项能力计数。不要假设 `/health` 已配置。

无路径参数、查询参数和请求体。本地探测不携带业务 Token 或管理员会话。建议只向探测方开放汇总状态。

```http
GET /actuator/health HTTP/1.1
Host: localhost:8082
Accept: application/json
```

正常示例（HTTP 200）：

```json
{"status":"UP"}
```

依赖异常示例（HTTP 503）：

```json
{"status":"DOWN"}
```

该接口直接返回 Actuator 的健康状态，字段 `status` 为字符串，不使用 `Result<T>` 或消息状态数字。探测方同时核对 HTTP 状态与 `UP`。若访问 `/health` 得到 404，先核对实际路径。健康检查通过不能替代发送、消费和落库的端到端测试。

## 跨接口联调清单

| 流程 | 调用顺序 | 通过条件 |
| --- | --- | --- |
| 登录与退出 | 03 → 05 → 04 → 05 | 取得本人信息，退出后相同会话返回 401 |
| 消息生命周期 | 01 → 02 → 06 → 07 | 相同业务系统和消息标识能对应到同一条主记录，详情展示真实投递历史 |
| 管理端测试 | 08 → 07 | 用返回的内部主键查询，来源为 `console`，前端无需内部 Token |
| 并发重放 | 06 筛选死信 → 对同一条并发调用 09 → 07 | 同一轮只有一次重放受理，历史尝试保留，后续序号接续递增 |
| 统计对账 | 10 → 06 | 相同时间范围内各渠道数量之和等于总量。核对时固定时间边界，避开新写入 |
| 站内信隔离 | 01 发送站内信 → 11 → 12 两次 → 11 | 首次已读时间保持不变，未读数只减少一次。更换用户或业务系统后不可读取或修改原站内信 |

## 实现前待确认

1. **发送字段**。RFC 规定身份冲突时返回 403。建议允许省略 `bizSystem`，传入时校验一致性。正文上限建议与模拟表单统一为 2,000 字符。`WECOM` 暂按成员或群组标识模拟。
2. **V0 投递失败**。尚未约定渠道调用失败后的 HTTP 状态、业务码和消息 ID 返回方式。错误表的 500 仅覆盖系统异常，不能据此认定消息一定未落库。
3. **控制台**。建议采用本文的会话请求头、分页结构、统计口径和重放计数重置方式。首次联调时核对实际 Sa-Token 配置及前端代理。
4. **站内信与健康检查**。确认是否采用业务后端代查方案，以及部署时健康探针最终访问哪个路径。
