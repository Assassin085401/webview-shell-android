---
name: webview-shell-android
product: DSH
title: DSH Mobile Remote Client
license: GPL-3.0-or-later
language: Java
languages:
  - zh
  - en
runtime: Android (minSdk 21 / targetSdk 34)
platforms:
  - android
app_type: webview-shell
role: DSH 配套手机远程操作端 / DSH companion mobile remote client
scope: 学习与二次开发框架，连接自己有权访问的 Web 服务
tech_stack:
  - Android WebView
  - 原生 Java
  - HttpURLConnection 长轮询
  - 前台服务 / 开机自启
  - 手写 FileProvider（无 AndroidX 依赖）
networking:
  - 局域网直连
  - 蒲公英 / 向日葵 / ZeroTier / Tailscale 等内网组网
author: Assassin085401
author_url: https://github.com/Assassin085401
repository: https://github.com/Assassin085401/webview-shell-android
---

# DSH · Android WebView Shell（手机远程操作端）
# DSH · Android WebView Shell (Mobile Remote Client)

本工程是 **DSH 配套的 Android 手机端远程操作壳**：用系统 WebView 远程加载你自己部署、自己有权访问的 DSH / Web 服务，附带后台消息通知、版本检查、应用内升级、开机自启和内嵌浏览器。默认**不内置任何服务器地址、内网 IP、域名或账号信息**，所有连接项均可在 App 内填写或在源码配置类中调整。

This project is the **DSH companion Android mobile remote shell**: it uses the system WebView to remotely load the DSH / Web service you deploy and are authorized to access, with background push notifications, version check, in-app update, boot auto-start, and a built-in browser. It ships **with no built-in server address, LAN IP, domain, or account**; every connection value can be entered in the app or edited in the source config class.

---

## 项目摘要 / Summary

| 字段 / Field | 内容 / Value |
|---|---|
| 项目类型 / Type | Android 原生 WebView 壳 / 二次开发框架 · Native Android WebView shell / dev framework |
| 产品归属 / Product | DSH 手机远程操作端 · DSH companion mobile remote client |
| 主要语言 / Language | Java（编译目标 Java 8 · target Java 8） |
| 运行平台 / Platform | Android 5.0（minSdk 21）及以上，仅 Android · Android 5.0+ (minSdk 21), Android only |
| 核心能力 / Features | 主站 WebView、内嵌浏览器、后台长轮询通知、版本检查、应用内升级、开机自启、地址可配置 · Main WebView, embedded browser, long-poll notifications, version check, in-app update, boot auto-start, configurable address |
| 依赖 / Dependencies | 仅 Android 系统框架，不引入 AndroidX / 第三方库 · Android framework only, no AndroidX / third-party libs |
| 组网方式 / Networking | 同一局域网直连，或蒲公英 / 向日葵 / ZeroTier / Tailscale 等内网组网 · Same LAN, or VPN-like mesh via Oray Pgy / Sunlogin / ZeroTier / Tailscale |
| 后端配套 / Backend | 需自行实现约定接口，契约见 [BACKEND_CONTRACT.md](BACKEND_CONTRACT.md) · See BACKEND_CONTRACT.md |
| 协议 / License | GPL-3.0-or-later |
| 作者 / Author | Assassin085401 |

## ⚠️ 上手前必读 / Before You Start

- 本壳**不内置作者本人的任何内网 IP、局域网地址、域名或账号**。README、源码注释、后端契约里出现的 `192.168.1.20`、`172.16.x.x`、`3090`、`3092` 等都只是**格式示例 / 占位值**，不是作者可对外访问的服务；作者本人的内网地址只在他自己的局域网内，**外部任何人都连不上**，不要照着填。
  This shell ships **no author-side LAN IP, address, domain, or account**. Values like `192.168.1.20`, `172.16.x.x`, `3090`, `3092` are **format examples / placeholders only**, not reachable author services. The author's own LAN address is unreachable from outside; do not copy them.
- 你必须把 App 内「服务器地址」填成**你自己部署、自己有权访问**的后端服务实际监听地址（`host:port`），端口也要与你自己后端实际监听的端口一致。
  Enter the actual `host:port` of **your own** backend service that you are authorized to access; the port must match your backend's real listening port.
- 手机与电脑要能互相访问，需由你自己完成组网：同一 Wi-Fi，或用蒲公英 / 向日葵 / ZeroTier / Tailscale 等组网工具把两台设备组进同一可达网络；本壳不提供组网账号、邀请码或 token。
  You must set up connectivity yourself: same Wi-Fi, or a mesh tool (Pgy / Sunlogin / ZeroTier / Tailscale) joining both devices to one reachable network. This app provides no mesh account, invite code, or token.

## 这个壳能做什么 / Features

- **主站加载 / Main WebView**：WebView 全屏加载配置的主站地址，带进度条、离线重试、同网段自动扫描找回。 Full-screen WebView with progress bar, offline retry, and same-subnet rediscovery.
- **内嵌浏览器 / Embedded browser**：右下角地球悬浮球打开独立 WebView，有地址栏、可登录外部站点、可切桌面/手机版 UA、可下载文件. Floating globe button opens a standalone WebView with address bar, external login, desktop/mobile UA toggle, and downloads.
- **后台消息通知 / Push notifications**：常驻前台服务长轮询自建后端，有新消息弹系统通知；App 在前台时不打扰. Foreground service long-polls your backend and posts system notifications; stays quiet while the app is in foreground.
- **版本检查与升级 / Version check & update**：拉取后端 `/version` 比对版本号，提示后下载 APK 覆盖安装，不丢本地数据. Polls `/version`, prompts then downloads and installs the APK over-the-air without losing local data.
- **开机自启 / Boot auto-start**：手机重启后自动拉起推送服务. Restarts the push service after reboot.
- **地址可配置 / Configurable address**：主站地址在 App 内「服务器地址」对话框填写并保存；推送服务 IP 可跟随主站或单独指定. Main address entered/saved in the in-app dialog; push IP follows the main host or can be set separately.

## 不适用 / 边界 / Scope & Boundaries

- 不内置、也不提供任何组网账号、邀请码、token、邀请链接；组网工具需你自行安装并组网. No mesh account, invite code, token, or link is provided; install and join the mesh tool yourself.
- 不包含业务后端（消息来源、会话存储、鉴权都在你自己的服务端）. No business backend is included; message source, session storage, and auth live on your own server.
- 不提供绕过登录鉴权、破解会员、多开对抗、自动化刷屏等能力；本框架仅用于连接你有权访问的服务. No auth bypass, membership cracking, multi-instance evasion, or spam automation; use it only against services you are authorized to access.
- 不是 iOS / 桌面应用，也不是浏览器伪装工具. Not an iOS/desktop app, nor a browser spoofing tool.

## 目录结构 / Layout

```
webview-shell-android/
├─ AndroidManifest.xml        # 权限、组件注册、包名、版本号 / permissions, components, package, version
├─ build.ps1                  # 无 Android Studio 构建脚本模板（路径/口令外置） / Gradle-free build template
├─ BACKEND_CONTRACT.md         # 后端接口契约（/wait、/version、/apk） / backend API contract
├─ CHANGELOG.md               # 版本变更记录 / release notes
├─ LICENSE                    # GPL-3.0-or-later 署名声明 / license notice
├─ res/values/strings.xml     # 应用显示名 / app display name
├─ res/mipmap-*/ic_launcher.png # 占位应用图标（可覆盖替换） / placeholder icons (replaceable)
└─ src/com/example/webviewshell/
   ├─ AppConfig.java          # 集中配置：默认地址、端口、接口路径、显示名 / central config
   ├─ MainActivity.java        # 主界面：WebView、地址填写、重连、升级弹窗 / main shell, settings, update
   ├─ NotifyService.java      # 常驻服务：长轮询通知、版本检查 / foreground service, polling, version check
   ├─ BrowserActivity.java    # 内嵌浏览器 / embedded browser
   ├─ BootReceiver.java       # 开机自启 / boot receiver
   └─ ApkProvider.java        # 升级包 FileProvider / APK FileProvider
```

## 配置接口（不写死）/ Configuration (No Hardcoding)

所有连接相关项集中在 `src/com/example/webviewshell/AppConfig.java`：

| 配置项 / Key | 位置 / Where | 默认 / Default | 说明 / Note |
|---|---|---|---|
| 默认主站地址 / Default host | `DEFAULT_HOST` | 空 / empty | 留空则首次启动弹窗引导填写；形式 `host:port` · Empty shows the setup dialog on first launch; format `host:port` |
| 主站端口 / Entry port | `ENTRY_PORT` | `3090`（示例占位 / placeholder） | 用于扫描与默认拼接；按你自己后端实际端口修改 · For scan/fallback; set to your real backend port |
| 推送/版本端口 / Notify port | `NOTIFY_PORT` | `3092`（示例占位 / placeholder） | 长轮询与版本检查端口；按你自己后端实际端口修改 · Polling/version port; set to your real port |
| 接口路径 / Paths | `PATH_WAIT` / `PATH_VERSION` / `PATH_APK` | `/wait`、`/version`、`/apk` | 后端约定路径 · Backend contract paths |
| 应用名 / App name | `APP_NAME` + `strings.xml` | `DSH Remote` | 显示名 · Display name |

App 内可改的项（存本机 SharedPreferences，key：`host`、`notifyIp`、`lastTs`、`notifiedVersion`、`fabX`、`fabY`）：

- `host`：主站 `host:port`，错误页「改地址」或 `shell://setting` 入口填写。 Main `host:port`, set via the error-page settings entry or `shell://setting`.
- `notifyIp`：推送服务所在机器 IP；留空则跟随主站地址的 IP. Push machine IP; empty follows the main host IP.

## 组网与部署 / Networking & Deployment

手机和电脑端要处于**同一可达网络**：Both devices must be on one reachable network:

1. **同一局域网 / Same LAN**：手机与电脑连同一 Wi-Fi，主站地址填电脑局域网 IP + 端口. Connect both to the same Wi-Fi; enter the computer's LAN IP + port.
2. **内网组网 / Mesh (cross-network)**：电脑与手机都安装并登录同一个蒲公英 / ZeroTier / Tailscale 等组网工具，组网连通后，主站地址填组网分配给电脑端的内网 IP + 端口. Install and log into the same mesh tool (Pgy / ZeroTier / Tailscale), then enter the virtual LAN IP + port assigned to the computer.

> 本壳不内置任何组网账号或邀请码；组网工具的注册、组网与设备管理在对应工具侧完成。后端服务请只监听内网/组网地址，不要直接暴露公网。
> No mesh account/invite is bundled; handle registration and device management in the mesh tool. Keep the backend bound to LAN/mesh addresses, not the public internet.

### 举例：以向日葵为例 / Example: Sunlogin (Sunlogin)

> 向日葵属于远程控制类工具；如果你用的是蒲公英 / ZeroTier / Tailscale 等虚拟局域网工具，思路相同——取工具分配给电脑端的可达地址填进壳即可。本壳只认 `http://host:port`，需要的是后端 Web 服务在网络里可被直接访问的地址。
> Sunlogin is a remote-control tool; with Pgy / ZeroTier / Tailscale the idea is the same: use the reachable address the tool assigns to the computer. The shell only accepts `http://host:port`, i.e. an address where the backend Web service is directly reachable.

1. 电脑端与手机端都安装并登录同一个向日葵（或你选用的组网工具）账号. Install and log into the same Sunlogin (or chosen mesh tool) account on both devices.
2. 在电脑端确认你的后端 Web 服务已经启动，并记下它实际监听的地址与端口（例如局域网 `192.168.x.x:3090`，或组网工具分配给电脑端的虚拟内网 IP:端口）. Confirm the backend is running on the computer; note its real listening address and port (LAN `192.168.x.x:3090` or the virtual IP:port from the mesh tool).
3. 在手机端本壳的「服务器地址」里，填入第 2 步记下的 `地址:端口`（只填你自己后端的地址，不要填本文档里的示例值）. Enter that `address:port` in the shell's server-address field (your own backend only, not the placeholders here).
4. 保存后壳会自动连接；若失败，先确认：两端在同一组网内、后端服务正在运行、地址与端口填写正确. Save and reconnect; on failure check: both on the same mesh, backend running, address/port correct.

> 说明：向日葵默认走远程控制通道，并不直接提供可被 WebView 访问的虚拟局域网 IP；如果你需要手机直接用 IP:端口访问电脑后端，优先选蒲公英 / ZeroTier / Tailscale 这类提供虚拟内网地址的组网工具.
> Note: Sunlogin mainly provides a remote-control channel and does not directly expose a WebView-reachable virtual LAN IP. For direct IP:port access, prefer Pgy / ZeroTier / Tailscale.

### 配置项怎么填（全部为你自己的值）/ What to Fill (Your Own Values)

| 填写项 / Field | 在哪填 / Where | 取值来源 / Source |
|---|---|---|
| 主站地址 `host:port` / Main host | App 内「服务器地址」对话框 / in-app dialog | 你自己后端 Web 服务实际监听的地址与端口 / Real backend address:port |
| 推送服务 IP / Push IP | 留空跟随主站 IP，或单独配置 / empty follows main IP | 你自己推送/版本服务所在机器的可达 IP / Reachable IP of the push backend |
| 端口号 / Ports | `AppConfig.java` 的 `ENTRY_PORT` / `NOTIFY_PORT` | 你自己后端实际监听的端口，示例 `3090` / `3092` 仅为占位 / Real ports; `3090`/`3092` are placeholders |

## 构建教程（无需 Android Studio）/ Build (No Android Studio)

### 前置准备 / Prerequisites

1. 安装 JDK（提供 `java` / `javac` / `keytool`）. Install a JDK providing `java` / `javac` / `keytool`.
2. 安装 Android SDK build-tools（`aapt2`、`d8.jar`、`zipalign`、`apksigner.jar`）与对应平台 android.jar. Install SDK build-tools (`aapt2`, `d8.jar`, `zipalign`, `apksigner.jar`) and the platform android.jar.
3. 仓库已内置一套占位图标（`res/mipmap-*/ic_launcher.png`）；如需替换成你自己的图标，按相同密度目录与文件名覆盖即可. Placeholder icons are bundled; replace them by density folder and filename if you want your own.

### 步骤 / Steps

1. 克隆仓库到本机. Clone the repo.
2. 打开 `build.ps1`，按本机实际位置修改顶部 `$sdk`、`$bt`、`$aj`、`$java` 等路径. Open `build.ps1` and adjust the top-level `$sdk`, `$bt`, `$aj`, `$java` paths to your machine.
3. 如需改默认端口/地址，编辑 `AppConfig.java`. Edit `AppConfig.java` to change default ports/addresses.
4. 在 PowerShell 中执行 / Run in PowerShell:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\build.ps1
   ```

5. 产物在 `build\app-release.apk`，可安装到 Android 设备调试. Output: `build\app-release.apk`, installable on an Android device for debugging.

### 版本号同步 / Version Sync

升级判断依赖三处版本号保持一致：`AndroidManifest.xml` 的 `versionCode`、`MainActivity.VERSION_CODE`、`build.ps1` 的 `$versionCode`；改动版本时三处一起改.
The updater relies on three matching version numbers: `AndroidManifest.xml` `versionCode`, `MainActivity.VERSION_CODE`, and `build.ps1` `$versionCode`. Update all three together.

## 后端对接简述 / Backend Overview

壳访问的后端接口契约见 [BACKEND_CONTRACT.md](BACKEND_CONTRACT.md)，核心三个：See BACKEND_CONTRACT.md; core endpoints:

- `GET /wait`：长轮询新消息，返回 `items[]`（`title` / `text` / `ts`）. Long-poll new messages; returns `items[]` (`title`/`text`/`ts`).
- `GET /version`：返回 `versionCode` / `versionName` / `notes` / `url`. Returns `versionCode` / `versionName` / `notes` / `url`.
- `GET /apk`：返回升级 APK 二进制流. Returns the update APK binary stream.

后端可以是任意语言实现（Node.js、Python、Go 等），只要监听对应端口并返回约定 JSON / 二进制即可. The backend can be any language (Node.js, Python, Go, ...) as long as it listens on the port and returns the agreed JSON / binary.

## 常见问题 FAQ

**Q：打开后弹「服务器地址」对话框？ / Server-address dialog on launch?**
A：框架默认不内置地址。填写你自己后端的 `host:port` 即可；留空直接保存会回到对话框. No address is bundled. Enter your own backend `host:port`; saving empty returns to the dialog.

**Q：连不上服务，提示网络失败？ / Network failure?**
A：依次检查：手机已联网；电脑端 Web 服务已启动；两端在同一局域网或同一组网内；地址端口填写正确。App 会按间隔自动重试，多次失败后在同网段扫描入口端口. Check: phone online; backend running; both on same LAN/mesh; address/port correct. The app retries and scans the local subnet after repeated failures.

**Q：收不到通知？ / No notifications?**
A：检查通知权限已授予；系统后台/电池优化未把本应用杀掉（部分国产 ROM 需加自启白名单）；推送后端 `NOTIFY_PORT` 已在跑. Check notification permission; battery/background kill (add to auto-start whitelist on OEM ROMs); push backend on `NOTIFY_PORT`.

**Q：内嵌浏览器登录态会保留吗？ / Is the browser login kept?**
A：Cookie 由系统 CookieManager 管理，清除 Cookie 缓存需在浏览器菜单里手动操作. Cookies are managed by the system CookieManager; clear them manually in the browser menu.

**Q：可以改成自己的应用名和图标吗？ / Custom name and icons?**
A：可以。应用名改 `res/values/strings.xml` 与 `AppConfig.APP_NAME`；图标替换 `res/mipmap-*/ic_launcher.png`. Yes: edit `res/values/strings.xml` and `AppConfig.APP_NAME`; replace `res/mipmap-*/ic_launcher.png`.

## 已知限制 / Known Limitations

- 自动网段扫描仅对 IPv4 内网段有效；跨网络组网时请直接填组网分配的 IP. Auto subnet scan covers IPv4 LAN only; for mesh, enter the assigned virtual IP directly.
- 应用内升级要求后端 `/apk` 与 `/version` 可达，且设备允许安装未知来源应用. OTA update requires reachable `/apk` and `/version`, and permission to install unknown sources.
- WebView 的兼容性受设备系统 WebView 版本影响，遇到页面异常可在浏览器菜单切桌面版 UA 测试. WebView compatibility depends on the system WebView version; toggle desktop UA in the browser menu if a page misbehaves.

## 免责声明 / Disclaimer

本项目为 Android WebView 壳的学习与二次开发框架，作者仅提供代码结构与对接骨架。使用者应仅将其连接到**自己有权访问**的 Web 服务；不得用于绕过鉴权、抓取未授权数据、批量作弊、多开对抗或任何违反目标服务条款、法律法规的行为。因使用本框架导致的账号封禁、数据损失或其他后果，由使用者自行承担，作者不承担相应责任。
This project is a learning/secondary-development framework for an Android WebView shell; the author provides only structure and integration skeleton. Connect only to services you are authorized to access. Do not use it for auth bypass, unauthorized data scraping, bulk cheating, multi-instance evasion, or anything violating target terms or law. Account bans, data loss, or other consequences are borne by the user; the author is not liable.

## 署名与协议 / Attribution & License

- 版权所有 (c) 2026 Assassin085401
- GitHub: https://github.com/Assassin085401
- 仓库 / Repository: https://github.com/Assassin085401/webview-shell-android
- 协议 / License: GPL-3.0-or-later（见 [LICENSE](LICENSE)），衍生项目须同样以 GPL 协议开源并保留本版权声明. Derivatives must remain GPL-licensed and keep this copyright notice.
