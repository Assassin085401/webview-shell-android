---
name: webview-shell-android
license: GPL-3.0-or-later
language: Java
runtime: Android (minSdk 21 / targetSdk 34)
platforms:
  - android
app_type: webview-shell
scope: 学习与二次开发框架，连接自己有权访问的 Web 服务
tech_stack:
  - Android WebView
  - 原生 Java
  - HttpURLConnection 长轮询
  - 前台服务 / 开机自启
  - 手写 FileProvider（无 AndroidX 依赖）
networking:
  - 局域网直连
  - 蒲公英 / ZeroTier / Tailscale 等内网组网
author: Assassin085401
author_url: https://github.com/Assassin085401
repository: https://github.com/Assassin085401/webview-shell-android
---

# WebView Shell · Android 通用 WebView 连接壳

一个**无 AndroidX 依赖、不依赖 Gradle** 的 Android 原生壳工程：用系统 WebView 加载你自己部署的 Web 服务，附带后台消息推送、版本检查与应用内升级、开机自启、内嵌浏览器。默认**不内置任何服务器地址、内网 IP、域名或账号信息**，所有连接项均可在 App 内填写或在源码配置类中调整。

## 项目摘要（供人读与程序解析）

| 字段 | 内容 |
|---|---|
| 项目类型 | Android 原生 WebView 壳 / 二次开发框架 |
| 主要语言 | Java（编译目标 Java 8） |
| 运行平台 | Android 5.0（minSdk 21）及以上，仅 Android |
| 核心能力 | 主站 WebView、内嵌浏览器、后台长轮询通知、版本检查、应用内升级、开机自启、地址可配置 |
| 依赖 | 仅 Android 系统框架，不引入 AndroidX / 第三方库 |
| 组网方式 | 同一局域网直连，或通过蒲公英 / ZeroTier / Tailscale 等内网组网互联 |
| 后端配套 | 需自行实现约定接口，契约见 [BACKEND_CONTRACT.md](BACKEND_CONTRACT.md) |
| 协议 | GPL-3.0-or-later |
| 作者 | Assassin085401 |

## 这个壳能做什么

- **主站加载**：WebView 全屏加载配置的主站地址，带进度条、离线重试、同网段自动扫描找回。
- **内嵌浏览器**：右下角地球悬浮球打开独立 WebView 浏览器，有地址栏、可登录外部站点、可切桌面/手机版 UA、可下载文件。
- **后台消息通知**：常驻前台服务长轮询自建后端，有新消息弹系统通知；App 在前台时不打扰。
- **版本检查与升级**：拉取后端 `/version` 比对版本号，提示后下载 APK 并覆盖安装，不丢本地数据。
- **开机自启**：手机重启后自动拉起推送服务。
- **地址可配置**：主站地址在 App 内「服务器地址」对话框填写并保存；推送服务 IP 可跟随主站或单独指定。

## 不适用 / 边界

- 不内置、也不提供任何组网账号、邀请码、token、邀请链接；组网工具需你自行安装并组网。
- 不包含业务后端（消息来源、会话存储、鉴权都在你自己的服务端）。
- 不提供绕过登录鉴权、破解会员、多开对抗、自动化刷屏等能力；本框架仅用于连接你有权访问的服务。
- 不是 iOS / 桌面应用，也不是浏览器伪装工具。

## 目录结构

```
webview-shell-android/
├─ AndroidManifest.xml        # 权限、组件注册、包名、版本号
├─ build.ps1                  # 无 Android Studio 构建脚本模板（路径/口令外置）
├─ BACKEND_CONTRACT.md         # 后端接口契约（/wait、/version、/apk）
├─ LICENSE                    # GPL-3.0-or-later 署名声明
├─ res/values/strings.xml     # 应用显示名
└─ src/com/example/webviewshell/
   ├─ AppConfig.java          # 集中配置：默认地址、端口、接口路径、显示名
   ├─ MainActivity.java      # 主界面：WebView、地址填写、重连、升级弹窗
   ├─ NotifyService.java      # 常驻服务：长轮询通知、版本检查
   ├─ BrowserActivity.java    # 内嵌浏览器
   ├─ BootReceiver.java       # 开机自启
   └─ ApkProvider.java        # 升级包 FileProvider
```

## 配置接口（不写死）

所有连接相关项集中在 `src/com/example/webviewshell/AppConfig.java`：

| 配置项 | 位置 | 默认 | 说明 |
|---|---|---|---|
| 默认主站地址 | `DEFAULT_HOST` | 空 | 留空则首次启动弹窗引导填写；形式 `host:port` |
| 主站端口 | `ENTRY_PORT` | `3090` | 用于扫描与默认拼接 |
| 推送/版本端口 | `NOTIFY_PORT` | `3092` | NotifyService 长轮询与版本检查端口 |
| 接口路径 | `PATH_WAIT` / `PATH_VERSION` / `PATH_APK` | `/wait`、`/version`、`/apk` | 后端约定路径 |
| 应用名 | `APP_NAME` + `strings.xml` | `WebView Shell` | 显示名 |

App 内可改的项（存本机 SharedPreferences，key：`host`、`notifyIp`、`lastTs`、`notifiedVersion`、`fabX`、`fabY`）：

- `host`：主站 `host:port`，错误页「改地址」或 `shell://setting` 入口填写。
- `notifyIp`：推送服务所在机器 IP；留空则跟随主站地址的 IP。

## 组网与部署

手机和电脑端要处于**同一可达网络**：

1. **同一局域网**：手机与电脑连同一 Wi-Fi，主站地址填电脑局域网 IP + 端口。
2. **内网组网（推荐跨网络使用）**：电脑与手机都安装并登录同一个蒲公英 / ZeroTier / Tailscale 等组网工具，组网连通后，主站地址填组网分配给电脑端的内网 IP + 端口。

> 本壳不内置任何组网账号或邀请码；蒲公英等工具的注册、组网与设备管理在对应工具侧完成。后端服务请只监听内网/组网地址，不要直接暴露公网。

## 构建教程（无需 Android Studio）

### 前置准备

1. 安装 JDK（提供 `java` / `javac` / `keytool`）。
2. 安装 Android SDK build-tools（`aapt2`、`d8.jar`、`zipalign`、`apksigner.jar`）与 `android-34` 平台。
3. 自备应用图标，放到 `res/mipmap-*/ic_launcher.png`（当前仓库未内置图标二进制）。

### 步骤

1. 克隆仓库到本机。
2. 打开 `build.ps1`，按本机实际位置修改顶部 `$sdk`、`$bt`、`$aj`、`$java` 等路径。
3. 如需改默认端口/地址，编辑 `AppConfig.java`。
4. 在 PowerShell 中执行：

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\build.ps1
   ```

5. 产物在 `build\app-release.apk`，可安装到 Android 设备调试。

### 版本号同步

升级判断依赖三处版本号保持一致：`AndroidManifest.xml` 的 `versionCode`、`MainActivity.VERSION_CODE`、`build.ps1` 的 `$versionCode`；改动版本时三处一起改。

## 后端对接简述

壳访问的后端接口契约见 [BACKEND_CONTRACT.md](BACKEND_CONTRACT.md)，核心三个：

- `GET /wait`：长轮询新消息，返回 `items[]`（`title` / `text` / `ts`）。
- `GET /version`：返回 `versionCode` / `versionName` / `notes` / `url`。
- `GET /apk`：返回升级 APK 二进制流。

后端可以是任意语言实现（Node.js、Python、Go 等），只要监听对应端口并返回约定 JSON / 二进制即可。

## 常见问题 FAQ

**Q：打开后弹「服务器地址」对话框？**
A：框架默认不内置地址。填写你自己后端的 `host:port` 即可；留空直接保存会回到对话框。

**Q：连不上服务，提示网络失败？**
A：依次检查：手机已联网；电脑端 Web 服务已启动；两端在同一局域网或同一组网内；地址端口填写正确。App 会按间隔自动重试，多次失败后在同网段扫描入口端口。

**Q：收不到通知？**
A：检查通知权限已授予；系统后台/电池优化未把本应用杀掉（部分国产 ROM 需加自启白名单）；推送后端 `NOTIFY_PORT` 已在跑。

**Q：内嵌浏览器登录态会保留吗？**
A：Cookie 由系统 CookieManager 管理，清除 Cookie 缓存需在浏览器菜单里手动操作。

**Q：可以改成自己的应用名和图标吗？**
A：可以。应用名改 `res/values/strings.xml` 与 `AppConfig.APP_NAME`；图标替换 `res/mipmap-*/ic_launcher.png`。

## 已知限制

- 自动网段扫描仅对 IPv4 内网段有效；跨网络组网时请直接填组网分配的 IP。
- 应用内升级要求后端 `/apk` 与 `/version` 可达，且设备允许安装未知来源应用。
- WebView 的兼容性受设备系统 WebView 版本影响，遇到页面异常可在浏览器菜单切桌面版 UA 测试。

## 免责声明

本项目为 Android WebView 壳的学习与二次开发框架，作者仅提供代码结构与对接骨架。使用者应仅将其连接到**自己有权访问**的 Web 服务；不得用于绕过鉴权、抓取未授权数据、批量作弊、多开对抗或任何违反目标服务条款、法律法规的行为。因使用本框架导致的账号封禁、数据损失或其他后果，由使用者自行承担，作者不承担相应责任。

## 署名与协议

- 版权所有 (c) 2026 Assassin085401
- GitHub: https://github.com/Assassin085401
- 仓库: https://github.com/Assassin085401/webview-shell-android
- 协议: GPL-3.0-or-later（见 [LICENSE](LICENSE)），衍生项目须同样以 GPL 协议开源并保留本版权声明。
