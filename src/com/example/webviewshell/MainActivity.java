package com.example.webviewshell;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 主界面：一个 WebView 壳，加载用户在「服务器地址」里填写的主站。
 *
 * 版权所有 (c) 2026 Assassin085401
 * GitHub: https://github.com/Assassin085401
 * 协议:   GPL-3.0-or-later
 * 免责声明：仅用于连接自己有权访问的 Web 服务，使用者自行承担使用风险。
 */
public class MainActivity extends Activity {

    private static final String PREF = "webview_shell";

    /** 与 AndroidManifest 的 versionCode 保持一致，用于升级判断。 */
    public static final int VERSION_CODE = 1;

    /** 连不上时的重试间隔（毫秒），用完就停在最后一档反复试。 */
    private static final long[] RETRY_MS = {3000, 5000, 8000, 12000, 18000, 25000, 30000};

    private WebView web;
    private ProgressBar bar;
    private FrameLayout root;
    private String host;
    private int retryIdx = 0;
    private boolean pageOk = false;
    private boolean scanning = false;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private final Runnable retryTask = new Runnable() {
        @Override
        public void run() {
            if (!pageOk) silentLoad();
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.parseColor("#0B0E14"));
        getWindow().setBackgroundDrawableResource(android.R.color.black);

        SharedPreferences sp = getSharedPreferences(PREF, MODE_PRIVATE);
        host = sp.getString("host", AppConfig.DEFAULT_HOST);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0B0E14"));

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0B0E14"));
        // 允许 adb 远程调试这个 WebView（排查页面内交互问题用，仅本机 adb 可达）。
        try {
            WebView.setWebContentsDebuggingEnabled(true);
        } catch (Throwable t) {
        }

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setLoadWithOverviewMode(false);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        // 让 target=_blank / window.open 的链接能被接住（站外的交给内嵌浏览器）。
        s.setSupportMultipleWindows(true);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                if (bar != null) bar.setVisibility(View.GONE);
                pageOk = true;
                retryIdx = 0;
            }

            @Override
            public void onReceivedError(WebView v, int code, String desc, String url) {
                if (bar != null) bar.setVisibility(View.GONE);
                pageOk = false;
                if (v != null && url != null && url.equals(v.getUrl())) {
                    showErrorPage(desc);
                }
                scheduleRetry();
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req != null && req.isForMainFrame()) {
                    if (bar != null) bar.setVisibility(View.GONE);
                    pageOk = false;
                    showErrorPage(err == null ? "网络请求失败" : String.valueOf(err.getDescription()));
                    scheduleRetry();
                }
            }

            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest req, WebResourceResponse res) {
                if (req != null && req.isForMainFrame() && res != null) {
                    int sc = res.getStatusCode();
                    pageOk = false;
                    if (sc == 401 || sc == 403) {
                        if (bar != null) bar.setVisibility(View.GONE);
                        showErrorPage("鉴权失败（HTTP " + sc + "）：主站需要登录或入口未同步，请检查后端与地址配置");
                        scheduleRetry();
                    } else if (sc >= 500) {
                        if (bar != null) bar.setVisibility(View.GONE);
                        showErrorPage("服务端返回错误 HTTP " + sc);
                        scheduleRetry();
                    }
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url != null && url.startsWith("shell://setting")) {
                    askHost();
                    return true;
                }
                // 非 http(s) 的 scheme（intent://、tel: 等）交给系统。
                if (url != null && !url.startsWith("http")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                        return true;
                    } catch (Exception e) {
                    }
                }
                return false;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                if (bar != null) {
                    bar.setVisibility(p < 100 ? View.VISIBLE : View.GONE);
                    bar.setProgress(p);
                }
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture, Message resultMsg) {
                final WebView tmp = new WebView(MainActivity.this);
                tmp.getSettings().setJavaScriptEnabled(true);
                tmp.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, String url) {
                        openPopup(url);
                        destroyLater(v);
                        return true;
                    }

                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                        openPopup(req == null || req.getUrl() == null
                                ? null : req.getUrl().toString());
                        destroyLater(v);
                        return true;
                    }
                });
                try {
                    WebView.WebViewTransport tr = (WebView.WebViewTransport) resultMsg.obj;
                    tr.setWebView(tmp);
                    resultMsg.sendToTarget();
                } catch (Throwable t) {
                }
                return true;
            }

            @Override
            public boolean onConsoleMessage(android.webkit.ConsoleMessage m) {
                try {
                    android.util.Log.i("WebViewShell", "[" + m.messageLevel() + "] " + m.message()
                            + " @" + m.sourceId() + ":" + m.lineNumber());
                } catch (Throwable t) {
                }
                return true;
            }
        });

        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 6);
        bp.topMargin = 0;
        root.addView(bar, bp);

        setContentView(root);
        addBrowserFab();

        askNotificationPermission();
        startNotifyService();

        // 未内置地址：先引导填写，避免打开空白。
        if (host == null || host.trim().isEmpty()) {
            askHost();
        } else {
            load();
        }
        checkUpdate();
    }

    // ---------- 内嵌浏览器 ----------

    /** 新窗口链接：本机/内网地址回主窗，站外地址交给内嵌浏览器。 */
    private void openPopup(String url) {
        if (url == null || url.length() == 0) return;
        if (url.startsWith("http://") || url.startsWith("https://")) {
            if (isLocalUrl(url)) {
                web.loadUrl(url);
            } else {
                try {
                    Intent i = new Intent(MainActivity.this, BrowserActivity.class);
                    i.putExtra(BrowserActivity.EXTRA_URL, url);
                    startActivity(i);
                } catch (Throwable t) {
                }
            }
        } else {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Throwable t) {
            }
        }
    }

    /** 判断是否属于本机/内网地址（同网段直连、回环、或与已填 host 一致）。 */
    private boolean isLocalUrl(String u) {
        if (u == null) return false;
        return u.contains("127.0.0.1") || u.contains("localhost")
                || u.contains("10.") || u.contains("192.168.")
                || u.contains("172.16.") || u.contains("172.17.") || u.contains("172.18.")
                || u.contains("172.19.") || u.contains("172.20.") || u.contains("172.21.")
                || u.contains("172.22.") || u.contains("172.23.") || u.contains("172.24.")
                || u.contains("172.25.") || u.contains("172.26.") || u.contains("172.27.")
                || u.contains("172.28.") || u.contains("172.29.") || u.contains("172.30.")
                || u.contains("172.31.")
                || (host != null && u.contains(host));
    }

    private void destroyLater(final WebView v) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                try {
                    v.destroy();
                } catch (Throwable t) {
                }
            }
        });
    }

    /** 右下角悬浮球：点开内嵌浏览器，可拖动，位置会记住。 */
    private void addBrowserFab() {
        final GlobeFab fab = new GlobeFab(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#D91D6FE0"));
        fab.setBackground(bg);

        final int size = dp(44);
        SharedPreferences sp = getSharedPreferences(PREF, MODE_PRIVATE);
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(size, size);
        fp.gravity = Gravity.LEFT | Gravity.TOP;
        fp.leftMargin = sp.getInt("fabX", sw - size - dp(6));
        fp.topMargin = sp.getInt("fabY", sh - size - dp(170));
        root.addView(fab, fp);

        fab.setOnTouchListener(new View.OnTouchListener() {
            float downRawX, downRawY;
            int startL, startT;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) v.getLayoutParams();
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downRawX = e.getRawX();
                        downRawY = e.getRawY();
                        startL = lp.leftMargin;
                        startT = lp.topMargin;
                        v.setAlpha(0.6f);
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        int l = startL + (int) (e.getRawX() - downRawX);
                        int t = startT + (int) (e.getRawY() - downRawY);
                        lp.leftMargin = Math.max(0, Math.min(l,
                                getResources().getDisplayMetrics().widthPixels - v.getWidth()));
                        lp.topMargin = Math.max(0, Math.min(t,
                                getResources().getDisplayMetrics().heightPixels - v.getHeight()));
                        v.setLayoutParams(lp);
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.setAlpha(1f);
                        if (Math.abs(e.getRawX() - downRawX) < dp(8)
                                && Math.abs(e.getRawY() - downRawY) < dp(8)) {
                            try {
                                startActivity(new Intent(MainActivity.this, BrowserActivity.class));
                            } catch (Throwable t) {
                            }
                        } else {
                            getSharedPreferences(PREF, MODE_PRIVATE).edit()
                                    .putInt("fabX", lp.leftMargin)
                                    .putInt("fabY", lp.topMargin).apply();
                        }
                        return true;
                }
                return false;
            }
        });
    }

    /** 球里画个地球，不依赖 emoji 字体。 */
    private class GlobeFab extends View {
        GlobeFab(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas cv) {
            super.onDraw(cv);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) * 0.29f;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.5f));
            p.setColor(Color.WHITE);
            cv.drawCircle(cx, cy, r, p);
            cv.drawLine(cx - r, cy, cx + r, cy, p);
            RectF slim = new RectF(cx - r * 0.45f, cy - r, cx + r * 0.45f, cy + r);
            cv.drawOval(slim, p);
        }
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ---------- 连接 ----------

    private void load() {
        if (host == null || host.trim().isEmpty()) {
            askHost();
            return;
        }
        if (!networkUp()) {
            pageOk = false;
            showErrorPage("手机没有联网（内网组网可能已断开）");
            scheduleRetry();
            return;
        }
        bar.setVisibility(View.VISIBLE);
        web.loadUrl("http://" + host + "/");
    }

    /** 静默重试：页面还停在错误页，不显示进度条，成功就自动换成正文。 */
    private void silentLoad() {
        if (web == null) return;
        if (host == null || host.trim().isEmpty()) return;
        if (!networkUp()) {
            scheduleRetry();
            return;
        }
        web.loadUrl("http://" + host + "/");
    }

    private void scheduleRetry() {
        ui.removeCallbacks(retryTask);
        long d = RETRY_MS[Math.min(retryIdx, RETRY_MS.length - 1)];
        retryIdx++;
        // 连着失败好几次，说明可能是电脑那边 IP 变了：自动在同网段找一遍。
        if (retryIdx == 6) autoFindHost();
        ui.postDelayed(retryTask, d);
    }

    /** 在同网段的入口端口上扫一遍，找到电脑就把地址切过去。 */
    private void autoFindHost() {
        if (scanning) return;
        scanning = true;
        final String cur = host;
        new Thread(new Runnable() {
            @Override
            public void run() {
                String ipPart = cur.contains(":") ? cur.substring(0, cur.indexOf(':')) : cur;
                String[] seg = ipPart.split("\\.");
                if (seg.length != 4) {
                    scanning = false;
                    return;
                }
                final String prefix = seg[0] + "." + seg[1] + "." + seg[2] + ".";
                final java.util.concurrent.atomic.AtomicReference<String> found =
                        new java.util.concurrent.atomic.AtomicReference<String>(null);
                java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(24);
                for (int i = 1; i < 255; i++) {
                    final int n = i;
                    ex.submit(new Runnable() {
                        @Override
                        public void run() {
                            if (found.get() != null) return;
                            java.net.Socket s = new java.net.Socket();
                            try {
                                s.connect(new java.net.InetSocketAddress(prefix + n, AppConfig.ENTRY_PORT), 500);
                                found.compareAndSet(null, prefix + n);
                            } catch (Throwable t) {
                            } finally {
                                try {
                                    s.close();
                                } catch (Throwable t) {
                                }
                            }
                        }
                    });
                }
                ex.shutdown();
                try {
                    ex.awaitTermination(18, java.util.concurrent.TimeUnit.SECONDS);
                } catch (Throwable t) {
                }
                scanning = false;
                final String f = found.get();
                if (f != null && !f.equals(ipPart)) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            host = f + ":" + AppConfig.ENTRY_PORT;
                            getSharedPreferences(PREF, MODE_PRIVATE).edit().putString("host", host).apply();
                            retryIdx = 0;
                            pageOk = false;
                            Toast.makeText(MainActivity.this, "已自动找到电脑：" + f, Toast.LENGTH_LONG).show();
                            silentLoad();
                        }
                    });
                }
            }
        }).start();
    }

    private boolean networkUp() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected();
        } catch (Exception e) {
            return true;
        }
    }

    private void showErrorPage(String reason) {
        String html = "<!DOCTYPE html><html><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>body{margin:0;background:#0B0E14;color:#E6E9EF;font:15px/1.7 -apple-system,'PingFang SC','Noto Sans CJK SC',sans-serif;"
                + "display:flex;align-items:center;justify-content:center;height:100vh;text-align:center}"
                + "h2{font-size:19px;margin:0 0 6px}p{color:#8C93A3;font-size:14px;margin:6px 0}"
                + ".box{padding:0 28px}b{color:#7FB3FF}"
                + "a{display:inline-block;margin-top:22px;padding:11px 26px;border-radius:22px;"
                + "background:#1D6FE0;color:#fff;text-decoration:none;font-size:15px}"
                + "a.g{margin-left:10px;background:#252A36;color:#B9C0CE}"
                + ".tip{margin-top:18px;font-size:12.5px;color:#5F6673}"
                + "</style></head><body><div class='box'>"
                + "<h2>连不上服务</h2>"
                + "<p>当前地址 <b>http://" + (host == null ? "" : host) + "</b></p>"
                + "<p>" + (reason == null ? "" : reason) + "</p>"
                + "<p style='margin-top:16px'>检查三件事：</p>"
                + "<p>1. 电脑端 Web 服务已启动</p>"
                + "<p>2. 两端处于同一可达网络（局域网或内网组网已连接）</p>"
                + "<p>3. 手机端网络正常</p>"
                + "<div class='tip'>我会自己一直重试，服务端好了就会自动进来</div>"
                + "<a href='http://" + (host == null ? "" : host) + "/'>立即重试</a>"
                + "<a class='g' href='shell://setting'>改地址</a>"
                + "</div></body></html>";
        web.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
    }

    private void askHost() {
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        if (host != null) et.setText(host);
        et.setSelection(et.getText().length());
        new AlertDialog.Builder(this)
                .setTitle("服务器地址")
                .setMessage("填写 host:port（主站地址，端口默认 " + AppConfig.ENTRY_PORT + "）。"
                        + AppConfig.NETWORK_NOTE + "。")
                .setView(et)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String v = et.getText().toString().trim();
                        if (v.length() == 0) return;
                        host = v.replace("http://", "").replace("https://", "").replaceAll("/.*$", "");
                        getSharedPreferences(PREF, MODE_PRIVATE).edit().putString("host", host).apply();
                        retryIdx = 0;
                        load();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    // ---------- 通知服务 ----------

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
            } catch (Throwable t) {
            }
        }
    }

    private void startNotifyService() {
        try {
            Intent i = new Intent(this, NotifyService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
            else startService(i);
        } catch (Throwable t) {
        }
    }

    // ---------- 自动升级 ----------

    private void checkUpdate() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    SharedPreferences sp = getSharedPreferences(PREF, MODE_PRIVATE);
                    String ip = sp.getString("notifyIp", "");
                    if (ip == null || ip.length() == 0) {
                        String h = sp.getString("host", AppConfig.DEFAULT_HOST);
                        int c = h.indexOf(':');
                        ip = c > 0 ? h.substring(0, c) : h;
                    }
                    if (ip == null || ip.length() == 0) return;
                    JSONObject j = new JSONObject(httpGet("http://" + ip + ":" + AppConfig.NOTIFY_PORT + AppConfig.PATH_VERSION));
                    final int vc = j.optInt("versionCode", 0);
                    final String vn = j.optString("versionName", "");
                    final String notes = j.optString("notes", "");
                    final String url = j.optString("url", "");
                    if (vc > VERSION_CODE && url.length() > 0) {
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                askUpdate(vn, notes, url);
                            }
                        });
                    }
                } catch (Throwable t) {
                }
            }
        }).start();
    }

    private void askUpdate(String vn, String notes, final String url) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
                .setTitle("有新版本 " + vn)
                .setMessage((notes == null || notes.length() == 0 ? "包含功能改进。" : notes)
                        + "\n\n更新不会丢数据，装完直接覆盖。")
                .setPositiveButton("下载并安装", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Toast.makeText(MainActivity.this, "开始下载…", Toast.LENGTH_SHORT).show();
                        downloadApk(url);
                    }
                })
                .setNegativeButton("以后", null)
                .show();
    }

    private void downloadApk(final String url) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File dir = getExternalFilesDir("apk");
                    if (dir == null) return;
                    if (!dir.exists()) dir.mkdirs();
                    File out = new File(dir, "update.apk");
                    if (out.exists()) out.delete();
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(8000);
                    c.setReadTimeout(60000);
                    InputStream in = c.getInputStream();
                    FileOutputStream fos = new FileOutputStream(out);
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                    fos.close();
                    in.close();
                    c.disconnect();
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            installApk();
                        }
                    });
                } catch (Throwable t) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this, "下载失败，请稍后再试", Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void installApk() {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.parse("content://" + ApkProvider.AUTH + "/update.apk"),
                    "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "无法调起安装器，请到设置里允许本应用安装未知应用", Toast.LENGTH_LONG).show();
        }
    }

    private String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(6000);
        java.io.BufferedReader r = new java.io.BufferedReader(
                new java.io.InputStreamReader(c.getInputStream(), "utf-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        c.disconnect();
        return sb.toString();
    }

    // ---------- 生命周期 ----------

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_BACK) {
            if (web != null && web.canGoBack()) {
                web.goBack();
                return true;
            }
        }
        return super.onKeyDown(code, e);
    }

    @Override
    protected void onPause() {
        super.onPause();
        NotifyService.appVisible = false;
        if (web != null) web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        NotifyService.appVisible = true;
        if (web != null) web.onResume();
        // 从后台回来时，如果还停在错误页，立刻补一次。
        if (!pageOk) {
            retryIdx = 0;
            ui.removeCallbacks(retryTask);
            ui.postDelayed(retryTask, 600);
        }
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacks(retryTask);
        super.onDestroy();
    }
}
