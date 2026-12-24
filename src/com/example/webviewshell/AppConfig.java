package com.example.webviewshell;

/**
 * 全局配置收口处。
 *
 * 框架默认不内置任何真实服务器地址、内网 IP、域名或账号信息；
 * 部署到自己的环境时，只需在本类（或 App 内「改地址」入口）填写对应的
 * 主机与端口即可，其余逻辑不需要改动。
 *
 * 版权所有 (c) 2026 Assassin085401
 * GitHub: https://github.com/Assassin085401
 * 仓库:   https://github.com/Assassin085401/webview-shell-android
 * 协议:   GPL-3.0-or-later（见仓库根目录 LICENSE）
 *
 * 免责声明：本项目仅作为 Android WebView 壳的学习与二次开发框架，
 * 使用者应仅将其连接到自己有权访问的 Web 服务；不得用于绕过鉴权、
 * 批量作弊、多开对抗或任何违反目标服务条款的行为，相关风险由使用者自负。
 */
public final class AppConfig {

    private AppConfig() {}

    /** 应用显示名（可在 res/values/strings.xml 的 app_name 同步修改）。 */
    public static final String APP_NAME = "DSH Remote";

    /**
     * 默认主站地址（host:port）。留空表示不内置任何地址，
     * 首次启动时弹出「服务器地址」对话框引导用户填写。
     * 示例填写形式："192.168.1.20:3090" 或 "example.com:3090"。
     */
    public static final String DEFAULT_HOST = "";

    /**
     * 主 Web 服务端口：用于自动网段扫描、以及默认 host 为空时的兜底拼接。
     * 这里的 3090 只是示例占位，不是作者可对外访问的端口；
     * 请改成你自己部署的后端实际监听端口。
     */
    public static final int ENTRY_PORT = 3090;

    /**
     * 推送 / 版本检查服务端口：NotifyService 长轮询与版本检查走这个端口。
     * 这里的 3092 只是示例占位，不是作者可对外访问的端口；
     * 请改成你自己部署的推送/版本服务实际监听端口。
     */
    public static final int NOTIFY_PORT = 3092;

    /** 后端约定接口路径（详见仓库根目录 BACKEND_CONTRACT.md）。 */
    public static final String PATH_WAIT = "/wait";      // 长轮询新消息
    public static final String PATH_VERSION = "/version"; // 版本检查
    public static final String PATH_APK = "/apk";        // 升级包下载

    /**
     * 组网方式说明：手机与电脑端处于同一可达网络即可，
     * 常见做法是通过蒲公英 / 向日葵 / ZeroTier / Tailscale 等内网组网工具，
     * 或在同一局域网内直连；App 本身不内置任何组网账号、邀请码或 token。
     */
    public static final String NETWORK_NOTE =
            "手机与电脑端需处于同一可达网络（同一局域网，或通过蒲公英 / 向日葵 / ZeroTier / Tailscale 等内网组网）";
}
