package com.example.webviewshell;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * 开机自启：手机重启后自动把推送服务拉起来。
 *
 * 版权所有 (c) 2026 Assassin085401
 * GitHub: https://github.com/Assassin085401
 * 协议:   GPL-3.0-or-later
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context ctx, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        try {
            Intent s = new Intent(ctx, NotifyService.class);
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(s);
            else ctx.startService(s);
        } catch (Throwable t) {
        }
    }
}
