package com.lewan.mcimport;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 悬浮球 + 悬浮窗：把导入器常驻在其他应用（含我的世界）上方 */
public class FloatingService extends Service {

    public static FloatingService INSTANCE;

    private WindowManager wm;
    private View bubble;
    private LinearLayout panel;
    private WebView web;
    private WindowManager.LayoutParams bubbleLp;
    private WindowManager.LayoutParams panelLp;
    private boolean panelShown = false;
    private boolean focusable = false;

    @Override
    public void onCreate() {
        super.onCreate();
        INSTANCE = this;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1, buildNotification());
        if (bubble == null) addBubble();
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /* ---------------- 悬浮球 ---------------- */

    private void addBubble() {
        TextView ball = new TextView(this);
        ball.setText("⛏");
        ball.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        ball.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.parseColor("#E62E7D52"));
        g.setStroke(dp(1), Color.parseColor("#7FE0A5"));
        ball.setBackground(g);
        ball.setElevation(dp(6));

        bubbleLp = new WindowManager.LayoutParams(
                dp(54), dp(54),
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.START;
        bubbleLp.x = getResources().getDisplayMetrics().widthPixels - dp(70);
        bubbleLp.y = getResources().getDisplayMetrics().heightPixels / 3;

        ball.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startX = bubbleLp.x;
                        startY = bubbleLp.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int nx = startX + (int) (e.getRawX() - downX);
                        int ny = startY + (int) (e.getRawY() - downY);
                        if (Math.abs(nx - startX) > dp(6) || Math.abs(ny - startY) > dp(6)) moved = true;
                        bubbleLp.x = nx;
                        bubbleLp.y = ny;
                        try {
                            wm.updateViewLayout(bubble, bubbleLp);
                        } catch (Throwable ignored) {
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) togglePanel();
                        return true;
                }
                return false;
            }
        });
        ball.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                stopSelf();
                return true;
            }
        });

        bubble = ball;
        try {
            wm.addView(bubble, bubbleLp);
        } catch (Throwable t) {
            stopSelf();
        }
    }

    /* ---------------- 悬浮窗 ---------------- */

    private void togglePanel() {
        if (panelShown) hidePanel();
        else showPanel();
    }

    private void showPanel() {
        if (panel != null) return;
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int w = Math.min(dp(360), (int) (screenW * 0.94f));
        int h = Math.min(dp(520), (int) (screenH * 0.78f));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#F20E1416"));
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), Color.parseColor("#33544A"));
        box.setBackground(bg);
        box.setClipToOutline(true);

        // 标题栏
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(10), dp(8), dp(10));
        GradientDrawable hg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.parseColor("#1D3A2B"), Color.parseColor("#122018")});
        hg.setCornerRadii(new float[]{dp(18), dp(18), dp(18), dp(18), 0, 0, 0, 0});
        head.setBackground(hg);

        TextView title = new TextView(this);
        title.setText("建筑导入器");
        title.setTextColor(Color.parseColor("#DFF3E7"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        head.addView(title, tlp);

        TextView pick = softBtn("选文件");
        pick.setPadding(dp(10), dp(6), dp(10), dp(6));
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPicker();
            }
        });
        head.addView(pick);

        TextView kb = softBtn("⌨");
        kb.setPadding(dp(10), dp(6), dp(10), dp(6));
        kb.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setFocusable(!focusable);
            }
        });
        head.addView(kb);

        TextView close = softBtn("✕");
        close.setPadding(dp(10), dp(6), dp(10), dp(6));
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hidePanel();
            }
        });
        head.addView(close);

        box.addView(head, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 网页
        web = buildWebView();
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        box.addView(web, wlp);

        // 底部：拖拽缩放
        TextView grip = new TextView(this);
        grip.setText("◢ 拖动缩放");
        grip.setTextColor(Color.parseColor("#5E7A6E"));
        grip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        grip.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        grip.setPadding(dp(10), dp(4), dp(12), dp(8));
        box.addView(grip, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        panel = box;
        panelLp = new WindowManager.LayoutParams(
                w, h,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        panelLp.gravity = Gravity.TOP | Gravity.START;
        panelLp.x = Math.max(dp(8), (screenW - w) / 2);
        panelLp.y = dp(90);

        // 标题栏拖动
        head.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int sx, sy;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX();
                    downY = e.getRawY();
                    sx = panelLp.x;
                    sy = panelLp.y;
                    return true;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    panelLp.x = sx + (int) (e.getRawX() - downX);
                    panelLp.y = sy + (int) (e.getRawY() - downY);
                    try {
                        wm.updateViewLayout(panel, panelLp);
                    } catch (Throwable ignored) {
                    }
                    return true;
                }
                return false;
            }
        });

        // 右下角缩放
        grip.setOnTouchListener(new View.OnTouchListener() {
            int sw, sh;
            float dx, dy;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    sw = panelLp.width;
                    sh = panelLp.height;
                    dx = e.getRawX();
                    dy = e.getRawY();
                    return true;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    int nw = Math.max(dp(240), sw + (int) (e.getRawX() - dx));
                    int nh = Math.max(dp(240), sh + (int) (e.getRawY() - dy));
                    int maxW = getResources().getDisplayMetrics().widthPixels - dp(10);
                    int maxH = getResources().getDisplayMetrics().heightPixels - dp(60);
                    panelLp.width = Math.min(nw, maxW);
                    panelLp.height = Math.min(nh, maxH);
                    try {
                        wm.updateViewLayout(panel, panelLp);
                    } catch (Throwable ignored) {
                    }
                    return true;
                }
                return false;
            }
        });

        try {
            wm.addView(panel, panelLp);
            panelShown = true;
        } catch (Throwable t) {
            panel = null;
            web = null;
        }
    }

    private void hidePanel() {
        if (panel != null) {
            try {
                wm.removeView(panel);
            } catch (Throwable ignored) {
            }
            if (web != null) {
                web.destroy();
                web = null;
            }
            panel = null;
            panelShown = false;
        }
    }

    private void setFocusable(boolean on) {
        focusable = on;
        if (panelLp == null) return;
        panelLp.flags = on
                ? WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                : (WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        try {
            wm.updateViewLayout(panel, panelLp);
        } catch (Throwable ignored) {
        }
        if (on && web != null) web.requestFocus();
    }

    private WebView buildWebView() {
        WebView v = new WebView(this);
        WebSettings s = v.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        v.setBackgroundColor(Color.parseColor("#0E1416"));
        v.setWebViewClient(new WebViewClient());
        v.addJavascriptInterface(new FileBridge(this), "AndroidBridge");
        v.addJavascriptInterface(new SaveBridge(this), "AndroidSave");
        v.addJavascriptInterface(new BotBridge(this), "AndroidBot");
        v.addJavascriptInterface(new Object() {
            @android.webkit.JavascriptInterface
            public void pick() {
                android.os.Handler h = new android.os.Handler(getMainLooper());
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        openPicker();
                    }
                });
            }
        }, "AndroidPick");
        v.loadUrl("file:///android_asset/www/index.html?float=1");
        return v;
    }

    /* ---------------- 选文件（悬浮窗内） ---------------- */

    private void openPicker() {
        try {
            Intent i = new Intent(this, FilePickerActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            toast("打不开文件选择器");
        }
    }

    /** FilePickerActivity 读完后回调 */
    public void onFilePicked(final String name, final byte[] data) {
        if (web == null || data == null) return;
        web.post(new Runnable() {
            @Override
            public void run() {
                try {
                    web.evaluateJavascript("window.__pickStart(" + jsStr(name) + ")", null);
                    final int CH = 192 * 1024;
                    for (int i = 0; i < data.length; i += CH) {
                        int end = Math.min(data.length, i + CH);
                        byte[] part = new byte[end - i];
                        System.arraycopy(data, i, part, 0, part.length);
                        String b64 = android.util.Base64.encodeToString(part, android.util.Base64.NO_WRAP);
                        web.evaluateJavascript("window.__pickChunk('" + b64 + "')", null);
                    }
                    web.evaluateJavascript("window.__pickEnd()", null);
                } catch (Throwable t) {
                    toast("读取文件失败");
                }
            }
        });
    }

    private String jsStr(String s) {
        if (s == null) return "''";
        return "'" + s.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    /* ---------------- 杂项 ---------------- */

    private int overlayType() {
        if (Build.VERSION.SDK_INT >= 26) return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    private TextView softBtn(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.parseColor("#BFE6D0"));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(9));
        g.setColor(Color.parseColor("#1B2B22"));
        g.setStroke(dp(1), Color.parseColor("#33544A"));
        t.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), 0, dp(4), 0);
        t.setLayoutParams(lp);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Notification buildNotification() {
        String ch = "float";
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel c = new NotificationChannel(ch, "悬浮窗", NotificationManager.IMPORTANCE_LOW);
            c.setShowBadge(false);
            nm.createNotificationChannel(c);
        }
        Intent i = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, i,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(this, ch);
        else b = new Notification.Builder(this);
        b.setContentTitle("建筑导入器悬浮窗运行中")
                .setContentText("点悬浮球打开导入器，长按悬浮球可退出")
                .setSmallIcon(getApplicationInfo().icon)
                .setContentIntent(pi)
                .setOngoing(true);
        return b.build();
    }

    private void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroy() {
        hidePanel();
        if (bubble != null) {
            try {
                wm.removeView(bubble);
            } catch (Throwable ignored) {
            }
            bubble = null;
        }
        INSTANCE = null;
        super.onDestroy();
    }
}
