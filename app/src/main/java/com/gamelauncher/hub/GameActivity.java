package com.gamelauncher.hub;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

/** Menjalankan satu game di WebView layar penuh. */
public class GameActivity extends Activity {
    static final String EXTRA_ID = "id";
    static final String EXTRA_TITLE = "title";
    static final String EXTRA_ORIENTATION = "orientation";

    private static final String TAG = "GameActivity";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private WebView web;
    private View splash;
    private View errorView;
    private long lastBack;
    private boolean splashHidden;
    private boolean errorShown;
    private String gameId;
    private String gameTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String id = getIntent().getStringExtra(EXTRA_ID);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String ori = getIntent().getStringExtra(EXTRA_ORIENTATION);
        if (id == null) {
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
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);

        try {
            web = new WebView(this);
        } catch (Exception e) {
            Toast.makeText(this, "WebView tidak tersedia. Perbarui Android System WebView / Chrome.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        configureWebView(id);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        splash = buildSplash(title != null ? title : id);
        root.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                hideSplash();
            }
        }, 8000); // pengaman bila game tidak memanggil gameLoaded()

        web.loadUrl("https://" + AssetServer.hostFor(id) + "/" + id + "/index.html");
    }

    private void configureWebView(String gameId) {
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true);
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
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);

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

        final AssetServer server = new AssetServer(getAssets(), readRaw(R.raw.bridge));

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return server.handle(request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Tetap di dalam game; link keluar (iklan, "more games", dll.) diabaikan.
                return !AssetServer.isOurHost(request.getUrl().getHost());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                ui.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        hideSplash();
                    }
                }, 1500);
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
                Toast.makeText(GameActivity.this,
                        "Game berhenti (memori habis). Coba buka lagi.", Toast.LENGTH_LONG).show();
                finish();
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                Log.d("GameConsole", m.message() + " (" + m.sourceId() + ":" + m.lineNumber() + ")");
                return true;
            }
        });
    }

    private View buildSplash(String title) {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(0xFF12141C);
        f.setClickable(true);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tl = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        tl.bottomMargin = 120;
        f.addView(t, tl);

        ProgressBar pb = new ProgressBar(this);
        pb.setIndeterminate(true);
        f.addView(pb, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL | Gravity.CENTER_VERTICAL));
        return f;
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
            // Event lain (level, skor, iklan interstitial) sengaja diabaikan.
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
            // Beberapa game (export Construct "cordova") menunggu event DOM "resume", bukan
            // Page Visibility API, untuk tahu kapan harus lanjut (lihat bridge.js).
            web.evaluateJavascript(
                    "document.dispatchEvent(new Event('resume'));", null);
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

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        if (web != null) {
            root.removeView(web);
            web.stopLoading();
            web.removeJavascriptInterface("AndroidNative");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
