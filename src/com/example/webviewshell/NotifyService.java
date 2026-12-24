package com.example.webviewshell;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.IBinder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 常驻前台服务：长轮询自己部署的推送后端，有新消息就弹系统通知。
 * App 在前台时不弹，避免用户正在看还被打扰。
 *
 * 后端接口约定详见仓库根目录 BACKEND_CONTRACT.md。
 *
 * 版权所有 (c) 2026 Assassin085401
 * GitHub: https://github.com/Assassin085401
 * 协议:   GPL-3.0-or-later
 */
public class NotifyService extends Service {

    public static final String CH_RUN = "shell_run";
    public static final String CH_MSG = "shell_msg";
    private static final int ID_RUN = 1001;
    private static final int ID_MSG = 2000;
    private static final String PREFS = "webview_shell";

    public static volatile boolean appVisible = false;

    private volatile boolean alive = true;
    private Thread worker;

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        makeChannels();
        goForeground();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        makeChannels();
        goForeground();
        if (worker == null || !worker.isAlive()) {
            worker = new Thread(new Runnable() {
                @Override
                public void run() {
                    loop();
                }
            });
            worker.setDaemon(true);
            worker.start();
        }
        return START_STICKY;
    }

    private void makeChannels() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        NotificationChannel run = new NotificationChannel(CH_RUN, "常驻服务", NotificationManager.IMPORTANCE_MIN);
        run.setShowBadge(false);
        run.setDescription("保持与后端服务的连接");
        nm.createNotificationChannel(run);
        NotificationChannel msg = new NotificationChannel(CH_MSG, "新消息通知", NotificationManager.IMPORTANCE_HIGH);
        msg.setDescription("后端推送了新消息");
        msg.enableVibration(true);
        nm.createNotificationChannel(msg);
    }

    private PendingIntent openApp() {
        Intent i = new Intent(this, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(this, 0, i, flags);
    }

    @SuppressWarnings("deprecation")
    private void goForeground() {
        try {
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CH_RUN)
                    : new Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.stat_notify_sync)
                    .setContentTitle(AppConfig.APP_NAME)
                    .setContentText("正在监听后端的新消息")
                    .setOngoing(true)
                    .setPriority(Notification.PRIORITY_MIN)
                    .setContentIntent(openApp());
            startForeground(ID_RUN, b.build());
        } catch (Throwable t) {
            // Android 12+ 后台启动限制 / 14 前台服务类型校验失败时静默降级。
        }
    }

    private void loop() {
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        long since = sp.getLong("lastTs", 0);
        int fail = 0;
        int tick = 0;
        while (alive) {
            try {
                String ip = notifyHost(sp);
                if (ip == null || ip.length() == 0) {
                    Thread.sleep(5000);
                    continue;
                }
                // 长轮询一次挂 25 秒，约每 5 分钟顺带看一眼有没有新版本。
                if (tick % 12 == 0) checkVersion(sp, ip);
                tick++;
                String body = getWait("http://" + ip + ":" + AppConfig.NOTIFY_PORT + AppConfig.PATH_WAIT
                        + "?since=" + since + "&timeout=25000");
                JSONObject j = new JSONObject(body);
                JSONArray arr = j.optJSONArray("items");
                if (arr != null && arr.length() > 0) {
                    StringBuilder sb = new StringBuilder();
                    long newest = since;
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject it = arr.getJSONObject(i);
                        long ts = it.optLong("ts", 0);
                        if (ts > newest) newest = ts;
                        if (i > 0) sb.append("\n");
                        sb.append("【").append(it.optString("title", "消息")).append("】")
                                .append(it.optString("text", ""));
                    }
                    since = newest;
                    sp.edit().putLong("lastTs", since).apply();
                    if (!appVisible) {
                        String title = arr.length() == 1
                                ? AppConfig.APP_NAME + " · " + arr.getJSONObject(0).optString("title", "新消息")
                                : AppConfig.APP_NAME + " · " + arr.length() + " 条新消息";
                        pop(title, sb.toString());
                    }
                }
                fail = 0;
            } catch (Throwable t) {
                fail++;
                // 断了就退避，别空转烧电。
                long wait = Math.min(30000L, 2000L * (1L << Math.min(fail, 4)));
                try {
                    Thread.sleep(wait);
                } catch (InterruptedException e) {
                    return;
                }
                continue;
            }
        }
    }

    /** 推送服务地址：显式配了 notifyIp 就用它，否则跟着入口地址的 IP 走（换 IP 只需改一处）。 */
    private String notifyHost(SharedPreferences sp) {
        String ip = sp.getString("notifyIp", "");
        if (ip != null && ip.length() > 0) return ip;
        String h = sp.getString("host", AppConfig.DEFAULT_HOST);
        if (h == null || h.length() == 0) return "";
        int c = h.indexOf(':');
        return c > 0 ? h.substring(0, c) : h;
    }

    /** 后端出了新版就主动弹一条通知，点开进入 App 触发升级弹窗（同一个版本只提醒一次）。 */
    private void checkVersion(SharedPreferences sp, String ip) {
        try {
            JSONObject j = new JSONObject(get("http://" + ip + ":" + AppConfig.NOTIFY_PORT + AppConfig.PATH_VERSION));
            int vc = j.optInt("versionCode", 0);
            String vn = j.optString("versionName", "");
            if (vc <= MainActivity.VERSION_CODE) return;
            if (sp.getInt("notifiedVersion", 0) >= vc) return;
            sp.edit().putInt("notifiedVersion", vc).apply();
            pop(AppConfig.APP_NAME + " 有新版本 " + vn, "点这里打开 App，会提示你一键更新（装完数据不丢）");
        } catch (Throwable t) {
        }
    }

    private void pop(String title, String body) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(this, CH_MSG)
                    : new Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.stat_notify_chat)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .setPriority(Notification.PRIORITY_HIGH)
                    .setDefaults(Notification.DEFAULT_ALL)
                    .setContentIntent(openApp());
            nm.notify(ID_MSG, b.build());
        } catch (Throwable t) {
        }
    }

    private String get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(5000);
        c.setRequestMethod("GET");
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "utf-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    /** 长轮询专用：服务端会挂 25 秒才回，读超时必须放大，否则被自己掐断。 */
    private String getWait(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(40000);
        c.setRequestMethod("GET");
        c.setRequestProperty("Connection", "keep-alive");
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "utf-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    @Override
    public void onDestroy() {
        alive = false;
        super.onDestroy();
    }
}
