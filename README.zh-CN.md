# Sink for Android

![Android CI](https://github.com/wmy2981/sink-android/actions/workflows/android.yml/badge.svg)

[Sink](https://github.com/miantiao-me/Sink) 短链服务的第三方原生 Android 客户端。使用 Kotlin + Jetpack Compose 构建，界面遵循 Material Design 3，通过 Sink 的 REST API 连接任意自建实例。

[English](README.md) | **简体中文**

## 功能

- **连接实例**：填写实例地址与 `NUXT_SITE_TOKEN`，连接前调用 `/api/verify` 校验。
- **短链列表**：网页版风格的自定义/站点图标（内置内存与磁盘缓存）、备注标题与用量数据、筛选条件下的短链总数、可配游标分页（20 / 30 / 50 条每页）、多标签增量分页、下拉刷新、无限加载，支持按短码/链接/备注搜索，按时间或短码排序，按状态（有效/已过期/全部）、自定义域名、归属人（管理员）及多选标签筛选（匹配全部/任一），并支持修改归属人与删除时可选清理 R2 资源。
- **新建 / 编辑 / 删除短链**：支持目标地址、自定义域名、自定义短码、备注、过期时间、最多 10 个标签、更安全的掩码访问密码编辑与清除、跟随实例默认值的附带查询参数与禁用 OpenGraph 预览开关、目标地址伪装、反向代理、安全提示、自定义站点图标（URL 或 R2 上传）、社交预览（标题、描述、图片）、应用商店跳转、地理分流，以及未保存修改离开确认提示。
- **编辑辅助**：随机短码（跟随实例配置的位数）或 AI 建议短码、AI 生成社交标题与描述、UTM 参数生成器、OpenGraph 图片上传。
- **统计分析与单链详情**：全局及单条短链统计，支持预设与全屏自定义日期范围、域名筛选、搜索并多选短码筛选、访问量/访客数/来源数卡片、趋势折线面积/柱状图、星期×小时热力图，以及域名/国家/地区/城市/来源/短码/语言/时区/设备/系统/浏览器等全维度分布。
- **实时流量**：支持可配置轮询频率（5s / 10s / 30s / 60s）、5 分钟至 24 小时及今天的时间窗口、域名与搜索多选短码筛选、暂停/继续自动轮询、实时柱状图、活跃地区与最近访问事件流。
- **链接检测**：批量检测目标链接可用性与 HTTP 状态码，可调每批数量与超时时间，支持进度展示、按异常状态码分组筛选及快捷编辑/查看统计/删除。
- **数据与迁移**：分范围导出短链 JSON、选择文件分批导入（同时兼容标准导出对象与纯短链 JSON 数组）并支持导出失败条目、按时间导出访问日志 CSV、手动触发 R2 备份，以及查看和执行 KV → D1 存储迁移。
- **快捷操作与应用内浏览器**：复制短链、默认通过应用内浏览器（Custom Tabs，可切换外部浏览器）打开链接、系统分享、展示并保存支持自定义配色的二维码 PNG。
- **外观与交互**：采用 Material 3 Expressive 设计语言（`MaterialExpressiveTheme` + 弹簧物理动效）、全透明沉浸式状态栏与无边界顶栏、覆盖导航/开关/下拉刷新/核心操作的原生 Android 触觉反馈、Android 12+ 默认动态取色、内置 6 套 Material 3 调色板、跟随系统/浅色/深色主题、每页加载数、实时刷新频率、站点图标开关与缓存清理、Android 13+ 应用语言快捷入口及网页端控制台入口。
- **平板与宽屏适配**：宽屏自动切换左侧 `NavigationRail` 侧边导航，短链列表、统计分析、实时流量与链接检测采用响应式多列网格，连接、编辑、数据迁移与设置页采用居中舒适阅读宽度。
- **多语言界面**：支持英文与简体中文，跟随系统语言切换。
- **隐私与数据安全**：凭据只保存在本机 DataStore 私有存储中，不会上传至第三方；Android 10+ 卸载时支持选择保留用户数据（`hasFragileUserData`）。

## 技术栈

- Kotlin 2.1 + Jetpack Compose（Material 3 Expressive `1.5.0-alpha18`，Compose BOM 2025.10）
- MVVM：`ViewModel` + `StateFlow` + 手写 `AppContainer`
- Retrofit + OkHttp + kotlinx.serialization
- DataStore Preferences（实例地址、令牌、主题）
- ZXing core（二维码生成）

## 构建

环境要求：JDK 17、Android SDK Platform 35、Build-Tools 35.0.0。

```bash
# 可选：创建签名配置（未提供时 release 使用 debug 签名）
cat > keystore.properties <<PROPS
storeFile=keystore/sink-release.jks
storePassword=******
keyAlias=sink
keyPassword=******
PROPS

./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

调试构建：`./gradlew assembleDebug`。

单元测试：`./gradlew testDebugUnitTest`（覆盖 API 客户端、URL 规范化、标签、链接校验、UTM 参数与请求体映射）。

## 多语言

应用内置英文（默认）与简体中文，跟随系统语言显示。Android 13 及以上还可以在「设置 → 应用 → Sink → 应用语言」中单独为 Sink 选择语言。界面文案位于 `app/src/main/res/values/strings.xml` 与 `app/src/main/res/values-zh-rCN/strings.xml`；新增语言时创建 `app/src/main/res/values-<qualifier>/strings.xml`，并在 `app/src/main/res/xml/locales_config.xml` 中登记该语言。

## CI 与 APK 产物

GitHub Actions 工作流 `.github/workflows/android.yml` 在推送到 `main`、PR 与手动触发时执行：

1. 运行单元测试；
2. 构建 debug 与 release APK；
3. 将两个 APK 上传为构建产物 `sink-android-<run_number>`，在 Actions 运行页面底部 Artifacts 下载。

Release 签名通过仓库 Secrets 注入：`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`。未配置 Secret 时（例如来自 fork 的 PR）自动回退为 debug 签名。

## 发行

`.github/workflows/release.yml` 在推送 `v*` 标签时自动发行。标签必须与 `app/build.gradle.kts` 中的 `versionName` 一致（例如标签 `v1.2.0` 对应 `versionName = "1.2.0"`），否则工作流失败。它会运行单元测试、用发行签名 Secrets 构建 release APK，并创建标题为 `Sink for Android <版本号>` 的 GitHub Release，自动生成说明，并将 APK 以 `sink-android-<版本号>.apk` 附在发行页。该工作流强制要求签名 Secrets，因此不会发出 debug 签名的 APK。

## 使用的 Sink API

| 接口 | 用途 |
| --- | --- |
| `GET /api/verify` | 校验令牌并读取当前身份 |
| `GET /api/link/list` | 分页列出短链（sort/status/tag/cursor） |
| `GET /api/link/count` | 统计符合状态/标签/关键词条件的短链数量 |
| `GET /api/link/search` | 关键词搜索 |
| `GET /api/link/tags` | 标签及计数 |
| `GET /api/link/owners` | 获取短链归属人列表及计数（管理员） |
| `POST /api/link/owner` | 修改短链归属人（管理员） |
| `GET /api/stats/counters` | 访问量、访客数与来源数（全局、筛选或单链） |
| `GET /api/stats/views` | 按时间分桶的访问量与访客趋势 |
| `GET /api/stats/heatmap` | 星期×小时访问热力图 |
| `GET /api/stats/metrics` | 多维度统计明细（国家、地区、城市、来源、短码、设备、系统、浏览器等） |
| `GET /api/stats/export` | 导出访问统计 CSV |
| `GET /api/logs/events` | 实时访问事件流 |
| `GET /api/logs/locations` | 实时活跃地理位置汇总 |
| `POST /api/link/check` | 批量检测目标链接可用性与状态码 |
| `GET /api/link/export` | 分页导出短链 JSON |
| `POST /api/link/import` | 分批导入短链 JSON |
| `POST /api/backup` | 手动触发备份到 R2 |
| `GET /api/link/migration/status` | 读取 KV → D1 迁移状态 |
| `POST /api/link/migration/run` | 分页执行 KV → D1 迁移 |
| `GET /api/link/query` | 读取单条短链（编辑或查看单链统计前加载） |
| `POST /api/link/create` | 新建短链 |
| `PUT /api/link/edit` | 编辑短链（保留网页端配置的高级字段） |
| `POST /api/link/delete` | 删除短链 |
| `GET /api/link/ai` | 用 Workers AI 建议短码 |
| `GET /api/link/og-ai` | 用 Workers AI 建议社交标题与描述 |
| `POST /api/upload/image` | 上传社交预览图片（需要 R2） |

认证方式为请求头 `Authorization: Bearer <NUXT_SITE_TOKEN>`。

## 已知限制

- 仅支持站点令牌认证，暂不支持 Cloudflare Access 的交互式浏览器登录。
- 网页端实时页的 3D WebGL 地球仪和统计页的 GeoJSON 世界地图填色图未移植到移动端，改为活跃地区标签与完整的国家/地区/城市统计列表替代。
- 图片上传需要实例配置 R2，AI 建议需要绑定 Workers AI，反向代理模式需要在实例上开启；实例不支持时应用会给出明确提示。
- 随机短码按钮跟随实例的 `NUXT_PUBLIC_SLUG_DEFAULT_LENGTH`；若无法读取 dashboard 页面（例如被 Cloudflare Access 拦截），会回退为 6 位。
- 短链图标由 `favicon.domain.pizza` 加载，与 Sink v0.3.4 网页端一致（如短链配置了自定义 `favicon` 则优先显示）。
- 卡片用量数据依赖实例的 analytics 引擎；未启用时不会显示。
- 需要设备可直接访问实例地址；自建实例若只在内网，请确保手机处于同一网络。

## 目录结构

```
app/src/main/java/cool/sink/mobile
├── data/          # 模型、Retrofit API、DataStore、Repository
├── ui/            # Compose 主题、图表与组件、页面、ViewModel
├── util/          # 格式化、统计时间、导入导出、URL 校验、二维码
├── MainActivity.kt
└── SinkApplication.kt
```
