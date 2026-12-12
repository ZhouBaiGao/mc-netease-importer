package com.lewan.mcimport;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.Settings;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** 网页侧控制「内置机器人」的桥 */
public class BotBridge {

    private final Context ctx;
    private OutputStream os;
    private File curFile;

    public BotBridge(Context c) { this.ctx = c; }

    private boolean accEnabled() {
        try {
            String s = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(ctx.getPackageName() + "/" + BotService.class.getName());
        } catch (Throwable t) {
            return false;
        }
    }

    private String imeId() {
        try {
            String def = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            return def == null ? "" : def;
        } catch (Throwable t) {
            return "";
        }
    }

    @JavascriptInterface
    public String status() {
        SharedPreferences sp = ctx.getSharedPreferences("bot", Context.MODE_PRIVATE);
        int x = sp.getInt("chat_x", -1), y = sp.getInt("chat_y", -1);
        int sx = sp.getInt("send_x", -1), sy = sp.getInt("send_y", -1);
        return "{\"acc\":" + accEnabled()
                + ",\"ime\":" + imeId().startsWith(ctx.getPackageName())
                + ",\"running\":" + BotRunner.isRunning()
                + ",\"done\":" + BotRunner.doneCount()
                + ",\"total\":" + BotRunner.totalCount()
                + ",\"chat\":\"" + x + "," + y + "\""
                + ",\"send\":\"" + sx + "," + sy + "\""
                + ",\"error\":\"" + esc(BotRunner.error()) + "\"}";
    }

    @JavascriptInterface
    public void openAccessibility() {
        try {
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            toast("找到「建筑导入器」并打开开关");
        } catch (Throwable t) {
            toast("请到 设置 → 无障碍 里手动开启");
        }
    }

    @JavascriptInterface
    public void openImeSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            toast("勾选「建筑导入器输入法」");
        } catch (Throwable t) {
            toast("请到 设置 → 输入法 里手动开启");
        }
    }

    @JavascriptInterface
    public void switchIme() {
        try {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.showInputMethodPicker();
            toast("在弹出的列表里选「建筑导入器输入法」");
        } catch (Throwable t) {
            toast("请到 设置 → 输入法 里手动切换");
        }
    }

    @JavascriptInterface
    public void pickSendButton() {
        Intent i = new Intent(ctx, PointPickerActivity.class);
        i.putExtra("target", "send");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(i);
    }

    @JavascriptInterface
    public void pickChatButton() {
        try {
            Intent i = new Intent(ctx, PointPickerActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Throwable t) {
            toast("打开取点页失败：" + t.getMessage());
        }
    }

    /** 网页把指令文件写进应用私有目录 */
    @JavascriptInterface
    public boolean beginTxt(String name) {
        try {
            File dir = new File(ctx.getFilesDir(), "bots");
            if (!dir.exists()) dir.mkdirs();
            curFile = new File(dir, name == null ? "cmds.txt" : name);
            os = new FileOutputStream(curFile);
            return true;
        } catch (Throwable t) {
            toast("创建文件失败：" + t.getMessage());
            return false;
        }
    }

    @JavascriptInterface
    public void chunkTxt(String b64) {
        if (os == null) return;
        try { os.write(Base64.decode(b64, Base64.DEFAULT)); } catch (Throwable ignored) { }
    }

    @JavascriptInterface
    public String endTxt() {
        try { if (os != null) os.flush(); } catch (Throwable ignored) { }
        try { if (os != null) os.close(); } catch (Throwable ignored) { }
        os = null;
        return curFile == null ? "" : curFile.getAbsolutePath();
    }

    @JavascriptInterface
    public void run(String path, int delayMs) {
        BotRunner.start(ctx, path, delayMs);
    }

    @JavascriptInterface
    public void stop() { BotRunner.stop(); }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    private void toast(String m) {
        Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show();
    }
}
