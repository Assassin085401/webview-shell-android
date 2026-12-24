package com.example.webviewshell;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Message;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.net.URLEncoder;

/**
 * 内嵌浏览器：用系统 WebView 真内核渲染，独立页面、有自己的地址栏，可登录外部站点。
 *
 * 版权所有 (c) 2026 Assassin085401
 * GitHub: https://github.com/Assassin085401
 * 协议:   GPL-3.0-or-later
 */
public class BrowserActivity extends Activity {

    public static final String EXTRA_URL = "url";

    private static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private static final String MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";

    private WebView web;
    private EditText addr;
    private ProgressBar bar;
    private TextView btnBack, btnFwd;
    private boolean desktopMode = false;
    private ValueCallback<Uri[]> filePathCallback;
    private static final int REQ_FILE = 2001;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.parseColor("#0B0E14"));
        getWindow().setBackgroundDrawableResource(android.R.color.black);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.parseColor("#0B0E14"));

        // ---------- 顶部工具栏 ----------
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(Color.parseColor("#12161F"));
        top.setPadding(dp(4), 0, dp(4), 0);

        TextView btnClose = icon("✕", 38);
        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(btnClose);

        btnBack = icon("‹", 34);
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (web != null && web.canGoBack()) web.goBack();
            }
        });
        top.addView(btnBack);

        btnFwd = icon("›", 34);
        btnFwd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (web != null && web.canGoForward()) web.goForward();
            }
        });
        top.addView(btnFwd);

        addr = new EditText(this);
        addr.setSingleLine(true);
        addr.setTextSize(13.5f);
        addr.setTextColor(Color.parseColor("#E6E9EF"));
        addr.setHintTextColor(Color.parseColor("#6F7787"));
        addr.setHint("输入网址或搜索");
        addr.setBackground(round(Color.parseColor("#1C2230"), dp(17)));
        addr.setPadding(dp(13), 0, dp(13), 0);
        addr.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        addr.setImeOptions(EditorInfo.IME_ACTION_GO);
        addr.setSelectAllOnFocus(true);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, dp(35), 1f);
        ap.setMargins(dp(2), 0, dp(2), 0);
        top.addView(addr, ap);
        addr.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent ev) {
                if (actionId == EditorInfo.IME_ACTION_GO
                        || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    String u = normalize(addr.getText().toString());
                    if (u != null) {
                        hideKeyboard();
                        web.loadUrl(u);
                    }
                    return true;
                }
                return false;
            }
        });

        TextView btnMenu = icon("⋮", 36);
        btnMenu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMenu();
            }
        });
        top.addView(btnMenu);

        col.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        // ---------- 进度条 ----------
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(
                Color.parseColor("#1D6FE0")));
        col.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(2)));

        // ---------- WebView ----------
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0B0E14"));
        try {
            WebView.setWebContentsDebuggingEnabled(true);
        } catch (Throwable t) {
        }

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setUserAgentString(MOBILE_UA);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }

        // Cookie（登录态需要保留）。
        try {
            CookieManager cm = CookieManager.getInstance();
            cm.setAcceptCookie(true);
            if (Build.VERSION.SDK_INT >= 21) {
                cm.setAcceptThirdPartyCookies(web, true);
            }
        } catch (Throwable t) {
        }

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap fav) {
                bar.setVisibility(View.VISIBLE);
                if (url != null && !url.startsWith("data:")) addr.setText(url);
                updateNav();
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                bar.setVisibility(View.GONE);
                updateNav();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return handleScheme(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return handleScheme(req == null || req.getUrl() == null
                        ? null : req.getUrl().toString());
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                bar.setVisibility(p < 100 ? View.VISIBLE : View.GONE);
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture, Message resultMsg) {
                // 站内弹窗（target=_blank）就在本页打开，不开新窗口。
                final WebView tmp = new WebView(BrowserActivity.this);
                tmp.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, String url) {
                        if (url != null && url.startsWith("http")) web.loadUrl(url);
                        v.post(new Runnable() {
                            @Override
                            public void run() {
                                tmp.destroy();
                            }
                        });
                        return true;
                    }
                });
                WebView.WebViewTransport tr = (WebView.WebViewTransport) resultMsg.obj;
                tr.setWebView(tmp);
                resultMsg.sendToTarget();
                return true;
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb,
                                             FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = cb;
                try {
                    Intent i = params.createIntent();
                    startActivityForResult(i, REQ_FILE);
                    return true;
                } catch (Throwable t) {
                    filePathCallback = null;
                    return false;
                }
            }
        });

        // 下载交给系统下载器（带 Cookie，登录态下也能下）。
        web.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                try {
                    DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                    req.setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    String name = android.webkit.URLUtil.guessFileName(url, cd, mime);
                    req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                    String ck = CookieManager.getInstance().getCookie(url);
                    if (ck != null) req.addRequestHeader("Cookie", ck);
                    req.addRequestHeader("User-Agent", ua);
                    ((DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(req);
                    Toast.makeText(BrowserActivity.this, "开始下载：" + name, Toast.LENGTH_SHORT).show();
                } catch (Throwable t) {
                    Toast.makeText(BrowserActivity.this, "下载失败，可点 ⋮ 用系统浏览器打开",
                            Toast.LENGTH_LONG).show();
                }
            }
        });

        col.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(col);

        String start = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_URL);
        if (start != null && start.length() > 0) {
            web.loadUrl(start);
        } else {
            showHome();
        }
    }

    // ---------- 首页 ----------

    private void showHome() {
        String html = "<!DOCTYPE html><html><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>body{margin:0;background:#0B0E14;color:#E6E9EF;"
                + "font:15px/1.6 -apple-system,'PingFang SC','Noto Sans CJK SC',sans-serif;"
                + "padding:26px 20px 40px}"
                + "h1{font-size:19px;margin:0 0 3px}p{color:#8C93A3;font-size:13px;margin:0 0 24px}"
                + ".g{display:grid;grid-template-columns:1fr 1fr;gap:11px}"
                + "a{display:block;padding:15px 14px;border-radius:14px;background:#171C26;"
                + "color:#E6E9EF;text-decoration:none;font-size:15px}"
                + "a span{display:block;color:#6F7787;font-size:11.5px;margin-top:3px}"
                + ".tip{margin-top:26px;color:#5A6172;font-size:12px;line-height:1.8}"
                + "</style></head><body>"
                + "<h1>浏览器</h1><p>点上面的地址栏输网址，或从这里进</p>"
                + "<div class='g'>"
                + "<a href='https://www.baidu.com'>百度<span>搜索</span></a>"
                + "<a href='https://www.bilibili.com'>哔哩哔哩<span>视频</span></a>"
                + "<a href='https://www.zhihu.com'>知乎<span>问答</span></a>"
                + "<a href='https://www.xiaohongshu.com'>小红书<span>网页版</span></a>"
                + "<a href='https://www.douyin.com'>抖音<span>网页版</span></a>"
                + "<a href='https://www.example.com'>示例站点<span>可替换</span></a>"
                + "</div>"
                + "<div class='tip'>右上 ⋮ 可切「桌面版网页」——部分站点用手机版会被要求打开 App，"
                + "切成桌面版就能在网页里看。</div>"
                + "</body></html>";
        web.loadDataWithBaseURL("https://local.home/", html, "text/html", "utf-8", null);
        addr.setText("");
        addr.setHint("输入网址或搜索");
    }

    // ---------- 菜单 ----------

    private void showMenu() {
        final String cur = web == null ? "" : web.getUrl();
        String[] items = new String[]{
                desktopMode ? "切换为手机版网页" : "切换为桌面版网页",
                "在系统浏览器打开",
                "复制当前链接",
                "刷新",
                "清除 Cookie 和缓存",
                "返回首页"
        };
        new AlertDialog.Builder(this)
                .setTitle("浏览器")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        switch (which) {
                            case 0:
                                desktopMode = !desktopMode;
                                web.getSettings().setUserAgentString(
                                        desktopMode ? DESKTOP_UA : MOBILE_UA);
                                web.reload();
                                Toast.makeText(BrowserActivity.this,
                                        desktopMode ? "已切桌面版" : "已切手机版",
                                        Toast.LENGTH_SHORT).show();
                                break;
                            case 1:
                                if (cur != null && cur.length() > 0) {
                                    try {
                                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(cur)));
                                    } catch (Throwable t) {
                                        Toast.makeText(BrowserActivity.this, "没有可用的外部浏览器",
                                                Toast.LENGTH_SHORT).show();
                                    }
                                }
                                break;
                            case 2:
                                try {
                                    ClipboardManager cm = (ClipboardManager)
                                            getSystemService(Context.CLIPBOARD_SERVICE);
                                    cm.setPrimaryClip(ClipData.newPlainText("url", cur));
                                    Toast.makeText(BrowserActivity.this, "已复制", Toast.LENGTH_SHORT).show();
                                } catch (Throwable t) {
                                }
                                break;
                            case 3:
                                web.reload();
                                break;
                            case 4:
                                try {
                                    CookieManager.getInstance().removeAllCookies(null);
                                    CookieManager.getInstance().flush();
                                    web.clearCache(true);
                                    web.clearHistory();
                                    Toast.makeText(BrowserActivity.this, "已清除", Toast.LENGTH_SHORT).show();
                                } catch (Throwable t) {
                                }
                                break;
                            case 5:
                                showHome();
                                break;
                        }
                    }
                })
                .show();
    }

    // ---------- 工具 ----------

    /** 站外 scheme（intent://、tel: 等）交给系统，http(s) 自己加载。 */
    private boolean handleScheme(String url) {
        if (url == null) return false;
        if (url.startsWith("http://") || url.startsWith("https://")
                || url.startsWith("about:") || url.startsWith("data:")
                || url.startsWith("blob:")) {
            return false;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
        }
        return true;
    }

    /** 输入框内容 → 真地址：IP/域名补协议，其余当搜索词。 */
    private String normalize(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.length() == 0) return null;
        if (s.startsWith("http://") || s.startsWith("https://")) return s;
        if (s.matches("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")) return "http://" + s;
        if (s.matches("^[\\w.-]+\\.[a-zA-Z]{2,}(:\\d+)?(/.*)?$")) return "https://" + s;
        try {
            return "https://www.baidu.com/s?wd=" + URLEncoder.encode(s, "utf-8");
        } catch (Throwable t) {
            return "https://www.baidu.com";
        }
    }

    private void updateNav() {
        if (btnBack != null) {
            boolean can = web != null && web.canGoBack();
            btnBack.setAlpha(can ? 1f : 0.35f);
        }
        if (btnFwd != null) {
            boolean can = web != null && web.canGoForward();
            btnFwd.setAlpha(can ? 1f : 0.35f);
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            im.hideSoftInputFromWindow(addr.getWindowToken(), 0);
            addr.clearFocus();
        } catch (Throwable t) {
        }
    }

    private TextView icon(String txt, int w) {
        TextView t = new TextView(this);
        t.setText(txt);
        t.setTextColor(Color.parseColor("#C7CEDA"));
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        t.setWidth(dp(w));
        t.setHeight(dp(38));
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(radius);
        g.setColor(color);
        return g;
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ---------- 生命周期 ----------

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_FILE) {
            if (filePathCallback == null) return;
            Uri[] out = null;
            if (res == RESULT_OK && data != null) {
                if (data.getDataString() != null) {
                    out = new Uri[]{Uri.parse(data.getDataString())};
                } else if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    out = new Uri[n];
                    for (int i = 0; i < n; i++) {
                        out[i] = data.getClipData().getItemAt(i).getUri();
                    }
                }
            }
            filePathCallback.onReceiveValue(out);
            filePathCallback = null;
            return;
        }
        super.onActivityResult(req, res, data);
    }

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
        if (web != null) web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        try {
            if (web != null) {
                web.loadUrl("about:blank");
                web.destroy();
            }
        } catch (Throwable t) {
        }
        super.onDestroy();
    }
}
