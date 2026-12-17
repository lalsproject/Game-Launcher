package com.gamelauncher.hub;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
<<<<<<< HEAD
=======
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.Uri;
>>>>>>> b30ebc4e5b690788b5bc8a6de713ccffd8eacacf
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

/** Menjalankan satu game lokal atau URL web online di WebView layar penuh. */
public class GameActivity extends Activity {
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_ORIENTATION = "orientation";
    public static final String EXTRA_URL = "url";

    private static final String TAG = "GameActivity";
    private static final int BG_DARK = 0xFF0B0D14;
    private static final int CARD_DARK = 0xFF191F30;
    private static final int ACCENT_CYAN = 0xFF38BDF8;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private WebView web;
    private View splash;
<<<<<<< HEAD
    private View errorView;
    private long lastBack;
    private boolean splashHidden;
    private boolean errorShown;
    private String gameId;
    private String gameTitle;
=======
    private View errorOverlay;
    private ProgressBar topProgress;
    private long lastBack;
    private boolean splashHidden;
    private boolean usedSoftwareFallback;
    private String remoteHost;
    private String launchUrl;
    private AssetServer assetServer;

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
>>>>>>> b30ebc4e5b690788b5bc8a6de713ccffd8eacacf

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String id = getIntent().getStringExtra(EXTRA_ID);
        String url = getIntent().getStringExtra(EXTRA_URL);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String ori = getIntent().getStringExtra(EXTRA_ORIENTATION);

        if (id == null && (url == null || url.trim().isEmpty())) {
            finish();
            return;
        }
        gameId = id;
        gameTitle = title != null ? title : id;

        if ("portrait".equals(ori)) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
        } else if ("landscape".equals(ori)) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        }

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        root = new FrameLayout(this);
        root.setBackgroundColor(BG_DARK);
        setContentView(root);

        try {
            web = new WebView(this);
        } catch (Exception e) {
            Toast.makeText(this, "WebView tidak tersedia. Perbarui Android System WebView / Chrome.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (url != null && !url.trim().isEmpty()) {
            launchUrl = url.trim();
            Uri parsed = Uri.parse(launchUrl);
            remoteHost = parsed.getHost() != null ? parsed.getHost().toLowerCase(Locale.ROOT) : null;
        } else {
            launchUrl = "https://" + AssetServer.hostFor(id) + "/" + id + "/index.html";
            remoteHost = null;
        }

        assetServer = new AssetServer(getAssets(), readRaw(R.raw.bridge));
        configureWebView(false);
        registerNetworkMonitor();

        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        topProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        topProgress.setMax(100);
        topProgress.setIndeterminate(false);
        topProgress.setProgressDrawable(createProgressDrawable());
        int barHeight = Math.round(3 * getResources().getDisplayMetrics().density);
        root.addView(topProgress, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, barHeight, Gravity.TOP));

        errorOverlay = buildErrorOverlay();
        errorOverlay.setVisibility(View.GONE);
        root.addView(errorOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        String displayTitle = title != null ? title : (id != null ? id : launchUrl);
        splash = buildSplash(displayTitle, remoteHost != null);
        root.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                hideSplash();
            }
        }, 8000);

        web.loadUrl(launchUrl);
    }

    private void configureWebView(boolean softwareLayer) {
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        if (softwareLayer) {
            web.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        if (Build.VERSION.SDK_INT >= 26) {
            try {
                web.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false);
            } catch (Throwable ignored) {
            }
        }

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setBlockNetworkLoads(false);
        s.setBlockNetworkImage(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);

        try {
            CookieManager cm = CookieManager.getInstance();
            cm.setAcceptCookie(true);
            cm.setAcceptThirdPartyCookies(web, true);
        } catch (Throwable ignored) {
        }

        web.resumeTimers();
        web.setNetworkAvailable(isNetworkOnline());
        web.setBackgroundColor(Color.BLACK);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setLongClickable(false);
        web.setHapticFeedbackEnabled(false);
        web.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                return true;
            }
        });

        web.addJavascriptInterface(new JsBridge(), "AndroidNative");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                // Request untuk host internal disajikan lokal; URL internet diteruskan ke WebView.
                return assetServer.handle(request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                    return true;
                }
                String host = uri.getHost();
                if (remoteHost != null) {
                    if (host == null) return true;
                    String lower = host.toLowerCase(Locale.ROOT);
                    return !(lower.equals(remoteHost) || lower.endsWith("." + remoteHost));
                }
                // Untuk game lokal, cegah redirect iklan keluar sambil tetap izinkan fetch/WebSocket.
                return !AssetServer.isOurHost(host);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (topProgress != null) {
                    topProgress.setVisibility(View.GONE);
                }
                ui.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        hideSplash();
                    }
                }, 900);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame() && remoteHost != null) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            hideSplash();
                            if (errorOverlay != null) {
                                errorOverlay.setVisibility(View.VISIBLE);
                            }
                        }
                    });
                }
            }

            @TargetApi(23)
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    Log.e(TAG, "Gagal memuat halaman utama " + request.getUrl()
                            + " : " + error.getErrorCode() + " " + error.getDescription());
                    showLoadError(String.valueOf(error.getDescription()));
                }
            }

            @TargetApi(23)
            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse errorResponse) {
                if (request.isForMainFrame() && errorResponse.getStatusCode() >= 400) {
                    Log.e(TAG, "HTTP " + errorResponse.getStatusCode() + " saat memuat " + request.getUrl());
                    showLoadError("HTTP " + errorResponse.getStatusCode());
                }
            }

            @TargetApi(26)
            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                Log.w(TAG, "WebView renderer gone, didCrash=" + (detail != null && detail.didCrash()));
                destroyCurrentWebView();
                if (!usedSoftwareFallback) {
                    usedSoftwareFallback = true;
                    recreateAndLoadWebView(true);
                } else {
                    hideSplash();
                    if (errorOverlay != null) {
                        errorOverlay.setVisibility(View.VISIBLE);
                    }
                }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (topProgress == null) return;
                if (newProgress >= 100) {
                    topProgress.setVisibility(View.GONE);
                } else {
                    topProgress.setVisibility(View.VISIBLE);
                    topProgress.setProgress(newProgress);
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                Log.d("GameConsole", m.message() + " (" + m.sourceId() + ":" + m.lineNumber() + ")");
                return true;
            }
        });
    }

    private void registerNetworkMonitor() {
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager == null) return;

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                updateWebNetwork(true);
            }

            @Override
            public void onLost(Network network) {
                updateWebNetwork(isNetworkOnline());
            }

            @Override
            public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                updateWebNetwork(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
            }
        };

        try {
            NetworkRequest req = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();
            connectivityManager.registerNetworkCallback(req, networkCallback);
        } catch (Exception e) {
            Log.w(TAG, "Gagal mendaftarkan monitor jaringan", e);
        }
    }

    private void updateWebNetwork(final boolean online) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                if (web != null) {
                    web.setNetworkAvailable(online);
                }
            }
        });
    }

    private boolean isNetworkOnline() {
        if (connectivityManager == null) return false;
        Network active = connectivityManager.getActiveNetwork();
        if (active == null) return false;
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(active);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private View buildSplash(String title, boolean isRemote) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF11182C, BG_DARK});
        f.setBackground(bg);
        f.setClickable(true);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        center.setPadding(pad, pad, pad, pad);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(0xFFF8FAFC);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        center.addView(t);

        TextView sub = new TextView(this);
        sub.setText(isRemote ? "Menghubungkan ke server game…" : "Menyiapkan arena game…");
        sub.setTextColor(0xFF94A3B8);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(8), 0, dp(20));
        center.addView(sub);

        ProgressBar pb = new ProgressBar(this);
        pb.setIndeterminate(true);
        center.addView(pb);

        f.addView(center, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return f;
    }

    private View buildErrorOverlay() {
        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(BG_DARK);
        container.setClickable(true);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = dp(24);
        card.setPadding(pad, pad, pad, pad);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(CARD_DARK);
        cardBg.setCornerRadius(dp(20));
        cardBg.setStroke(dp(1), 0xFF28314A);
        card.setBackground(cardBg);

        TextView heading = new TextView(this);
        heading.setText(R.string.offline_error_title);
        heading.setTextColor(0xFFF8FAFC);
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setGravity(Gravity.CENTER);
        card.addView(heading);

        TextView desc = new TextView(this);
        desc.setText(R.string.offline_error_desc);
        desc.setTextColor(0xFF94A3B8);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        desc.setGravity(Gravity.CENTER);
        desc.setPadding(0, dp(10), 0, dp(20));
        card.addView(desc);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);

        Button retryBtn = new Button(this);
        retryBtn.setText(R.string.retry);
        retryBtn.setTextColor(0xFF041724);
        GradientDrawable retryBg = new GradientDrawable();
        retryBg.setColor(ACCENT_CYAN);
        retryBg.setCornerRadius(dp(12));
        retryBtn.setBackground(retryBg);
        retryBtn.setMinHeight(dp(48));
        retryBtn.setPadding(dp(20), 0, dp(20), 0);
        retryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                errorOverlay.setVisibility(View.GONE);
                if (launchUrl != null) {
                    if (web != null) {
                        web.loadUrl(launchUrl);
                    } else {
                        recreateAndLoadWebView(usedSoftwareFallback);
                    }
                }
            }
        });
        actions.addView(retryBtn);

        View spacer = new View(this);
        actions.addView(spacer, new LinearLayout.LayoutParams(dp(12), dp(1)));

        Button closeBtn = new Button(this);
        closeBtn.setText(R.string.close);
        closeBtn.setTextColor(0xFFF8FAFC);
        GradientDrawable closeBg = new GradientDrawable();
        closeBg.setColor(0xFF232A3E);
        closeBg.setCornerRadius(dp(12));
        closeBtn.setBackground(closeBg);
        closeBtn.setMinHeight(dp(48));
        closeBtn.setPadding(dp(20), 0, dp(20), 0);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        actions.addView(closeBtn);

        card.addView(actions);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        lp.leftMargin = dp(24);
        lp.rightMargin = dp(24);
        container.addView(card, lp);
        return container;
    }

    private GradientDrawable createProgressDrawable() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(ACCENT_CYAN);
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideSplash() {
        if (splashHidden || splash == null) return;
        splashHidden = true;
        root.removeView(splash);
    }

    /** Menampilkan layar error yang jelas (bukan cuma layar hitam/blank) saat halaman utama
     *  game gagal dimuat, lengkap dengan tombol untuk mencoba lagi atau kembali ke menu. */
    private void showLoadError(String detail) {
        if (errorShown) return;
        errorShown = true;
        ui.post(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) return;
                hideSplash();
                if (errorView != null) return;
                errorView = buildErrorView(detail);
                root.addView(errorView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
        });
    }

    private View buildErrorView(String detail) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(0xFF12141C);
        box.setPadding(dp(32), dp(32), dp(32), dp(32));

        TextView icon = new TextView(this);
        icon.setText("\u26A0");
        icon.setTextColor(0xFFF6B93B);
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44);
        icon.setGravity(Gravity.CENTER);
        box.addView(icon);

        TextView title = new TextView(this);
        title.setText("Game ini gagal dimuat");
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(12), 0, dp(6));
        box.addView(title);

        TextView msg = new TextView(this);
        msg.setText(gameTitle + " (" + gameId + ") tidak bisa dibuka"
                + (detail != null && !detail.isEmpty() ? ":\n" + detail : ".")
                + "\n\nCoba muat ulang, atau kembali ke menu dan beri tahu detail ini supaya bisa diperbaiki.");
        msg.setTextColor(0xFFB8BECF);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, 0, 0, dp(20));
        box.addView(msg);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);

        Button retry = pillButton("Muat ulang", 0xFF3D5AFE);
        retry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                errorShown = false;
                splashHidden = false;
                root.removeView(errorView);
                errorView = null;
                root.addView(splash = buildSplash(gameTitle), new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web.reload();
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.setMargins(0, 0, dp(10), 0);
        row.addView(retry, rlp);

        Button back = pillButton("Kembali ke menu", 0xFF2A2F42);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        row.addView(back);

        box.addView(row);
        return box;
    }

    private Button pillButton(String text, int bg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(24));
        b.setBackground(d);
        b.setPadding(dp(22), dp(10), dp(22), dp(10));
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String readRaw(int resId) {
        try (InputStream in = getResources().openRawResource(resId)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toString("UTF-8");
        } catch (Exception e) {
            Log.e(TAG, "bridge.js tidak terbaca", e);
            return "";
        }
    }

    // ------------------------------------------------------------------ jembatan JS -> native

    /** Dipanggil oleh bridge.js lewat window.AndroidNative.post(nama, jsonArgs). */
    public final class JsBridge {
        @JavascriptInterface
        public void post(String name, String json) {
            if ("gameLoaded".equals(name)) {
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        hideSplash();
                    }
                });
            } else if ("jsError".equals(name)) {
                // Dicatat ke Logcat (tag GameConsole) supaya bisa dilacak game mana yang
                // melempar error JS saat dimuat. Tidak otomatis menampilkan layar error di sini
                // karena satu error yang tertangkap di tempat lain belum tentu fatal.
                Log.e("GameConsole", "[" + gameId + "] JS error: " + json);
            }
        }
    }

    // ------------------------------------------------------------------ siklus hidup & UI

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            web.resumeTimers();
<<<<<<< HEAD
            // Beberapa game (export Construct "cordova") menunggu event DOM "resume", bukan
            // Page Visibility API, untuk tahu kapan harus lanjut (lihat bridge.js).
            web.evaluateJavascript(
                    "document.dispatchEvent(new Event('resume'));", null);
=======
            web.setNetworkAvailable(isNetworkOnline());
>>>>>>> b30ebc4e5b690788b5bc8a6de713ccffd8eacacf
        }
        hideSystemUi();
    }

    @Override
    protected void onPause() {
        if (web != null) {
            web.evaluateJavascript(
                    "document.dispatchEvent(new Event('pause'));", null);
            web.onPause();
            web.pauseTimers();
        }
        super.onPause();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        long now = System.currentTimeMillis();
        if (now - lastBack < 2000) {
            finish();
        } else {
            lastBack = now;
            Toast.makeText(this, "Tekan sekali lagi untuk keluar", Toast.LENGTH_SHORT).show();
        }
    }

    private void recreateAndLoadWebView(boolean softwareLayer) {
        try {
            web = new WebView(this);
        } catch (Exception e) {
            Toast.makeText(this, "WebView tidak tersedia.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        configureWebView(softwareLayer);
        root.addView(web, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (launchUrl != null) {
            web.loadUrl(launchUrl);
        }
    }

    private void destroyCurrentWebView() {
        if (web != null) {
            root.removeView(web);
            try {
                web.stopLoading();
                web.clearHistory();
                web.loadUrl("about:blank");
                web.removeJavascriptInterface("AndroidNative");
                web.destroy();
            } catch (Throwable ignored) {
            }
            web = null;
        }
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        if (connectivityManager != null && networkCallback != null) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception ignored) {
            }
            networkCallback = null;
        }
        destroyCurrentWebView();
        super.onDestroy();
    }
}
