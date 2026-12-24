# 更新日志 / Changelog

本项目遵循语义化版本（SemVer）：`主版本.次版本.修订号`；`versionCode` 随每次发布单调递增。
This project follows Semantic Versioning: `MAJOR.MINOR.PATCH`; `versionCode` increases on every release.

## [1.0.0] - 2026-12-24

### 新增 / Added
- DSH 配套 Android 手机远程操作端：系统 WebView 加载自己部署的 DSH / Web 服务。
  DSH companion Android mobile remote shell: loads your own DSH / Web service in the system WebView.
- 后台长轮询通知、版本检查、应用内升级、开机自启、内嵌浏览器。
  Background long-poll notifications, version check, in-app update, boot auto-start, embedded browser.
- 地址 / 端口 / 网络全部可在 App 内或 `AppConfig.java` 配置，不写死任何作者侧私有信息。
  Address / port / network are configurable in-app or in `AppConfig.java`; no author-side private value is hardcoded.
- 中英双语 README 与后端接口契约文档。
  Bilingual (zh/en) README and backend API contract.

### 修复 / Fixed
- 适配 android-36：修正 `ApkProvider` 的 `query` / `update` 方法签名。
- Adapt to android-36: fixed `ApkProvider` `query` / `update` method signatures.

### 协议 / License
- GPL-3.0-or-later；衍生项目须同样以 GPL 开源并保留版权声明。
- GPL-3.0-or-later; derivatives must remain GPL-licensed and keep the copyright notice.

[1.0.0]: https://github.com/Assassin085401/webview-shell-android/releases/tag/v1.0.0
