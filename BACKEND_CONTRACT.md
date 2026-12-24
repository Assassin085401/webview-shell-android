# 后端接口约定（BACKEND_CONTRACT）

本仓库的 Android 壳本身不包含任何业务后端。手机端通过两个端口访问你自己部署的服务：

> 文中出现的 `3090` / `3092`、`192.168.1.20` 等均为格式示例 / 占位值，不是作者可对外访问的地址或端口；请填你自己后端实际监听的地址与端口。作者本人的内网地址只在他自己的局域网内，外部任何人都连不上。

- **主站端口**（`AppConfig.ENTRY_PORT`，默认 `3090`，示例占位）：加载的 Web 页面，直接在 WebView 里渲染。
- **推送 / 版本端口**（`AppConfig.NOTIFY_PORT`，默认 `3092`，示例占位）：长轮询新消息、版本检查、升级包下载。

后端需按下面的约定提供 HTTP 接口。路径可在 `AppConfig.java` 的 `PATH_WAIT` / `PATH_VERSION` / `PATH_APK` 修改。

> 安全提示：这些服务应只监听你自己的内网 / 组网地址（局域网 IP、或蒲公英 / ZeroTier / Tailscale 分配的内网地址），不要直接暴露到公网；如需公网访问，请自行加登录鉴权。

## 1. 新消息长轮询 `GET /wait`

手机端挂起等待新消息，有消息立即返回，无消息挂到 `timeout` 后返回空列表。

查询参数：

| 参数 | 说明 |
|---|---|
| `since` | 本地最近一条消息的时间戳（毫秒），只返回该时间之后的消息 |
| `timeout` | 服务端最长挂起毫秒数，默认 25000 |

响应 JSON：

```json
{
  "ok": true,
  "ts": 1730000000000,
  "newest": 1730000000000,
  "items": [
    {
      "title": "会话标题",
      "text": "消息正文（建议截断到数百字以内）",
      "ts": 1730000000000
    }
  ]
}
```

| 字段 | 说明 |
|---|---|
| `items[].title` | 通知标题，可空，缺省显示「消息」 |
| `items[].text` | 通知正文，可空 |
| `items[].ts` | 消息时间戳（毫秒），用于更新本地 `since` |

## 2. 版本检查 `GET /version`

手机端定期拉取，判断是否提示升级。

响应 JSON：

```json
{
  "versionCode": 2,
  "versionName": "1.1",
  "notes": "本次更新说明，会显示在升级弹窗里",
  "url": "http://192.168.1.20:3092/apk"
}
```

| 字段 | 说明 |
|---|---|
| `versionCode` | 整数版本号，大于 App 内 `MainActivity.VERSION_CODE` 才提示升级 |
| `versionName` | 展示用版本名，如 `1.1` |
| `notes` | 升级说明，可空 |
| `url` | 升级包下载地址；为空则即使版本更新也不触发下载 |

## 3. 升级包下载 `GET /apk`

返回 `application/vnd.android.package-archive` 的 APK 二进制流。手机端下载到私有目录后调系统安装器覆盖安装。

响应头示例：

```
Content-Type: application/vnd.android.package-archive
Content-Disposition: attachment; filename="app-release.apk"
```

## 4. 可选健康检查 `GET /ping`（壳当前未调用，预留）

响应：`{"ok": true, "ts": 1730000000000}`，用于自行排查后端是否存活。

## 地址配置在 App 内的入口

- 主站地址（host:port）：首次启动弹窗，或错误页「改地址」入口（`shell://setting`），保存在本机 SharedPreferences。
- 推送服务 IP：默认跟随主站地址的 IP；如推送服务在另一台机器，可在 SharedPreferences 单独写入 `notifyIp`。
- 端口与接口路径：改 `AppConfig.java` 常量后重新构建。
