# NotifyHub 控制台

在本目录运行 `npm run dev`，打开 [本地预览](http://127.0.0.1:8182/)。启动脚本仅使用 Node.js 内置模块，无需安装 npm 依赖。更换端口可在 PowerShell 中先执行 `$env:PORT=5182`。

浏览器直接加载 Vue 3、Element Plus、ECharts 的 CDN 版本，需要联网。部署时只需将 `public/` 的内容放到静态站点，保留 `js/` 目录结构。使用 HTTP 访问，避免双击 HTML 时浏览器拦截 ES 模块。

本版是独立的本地演示。打开后默认进入概览，从管理员菜单退出后可用 `admin` / `admin` 体验登录。模拟消息刷新后重置，所有渠道都不会实际发送。

| 文件 | 用途 |
| --- | --- |
| `public/index.html`、`public/style.css` | 页面模板及样式 |
| `public/js/main.js` | Vue 入口、界面状态与交互 |
| `public/js/components.js` | 图标、品牌和状态标签 |
| `public/js/model.js` | 渠道、状态和显示格式 |
| `public/js/dashboard.js` | 概览统计与趋势计算 |
| `public/js/mock.js` | 模拟登录、消息数据、重试和重放 |

后续联调按项目 RFC 使用 `/api/v1/admin/` 下的管理员接口。当前没有接入真实鉴权或消息 API，请勿作为正式管理端上线。
