package com.lewan.mcimport;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/** 自动建造执行器：点聊天 → 塞文字 → 回车，循环 */
public class BotRunner {

    private static volatile boolean running = false;
    private static volatile boolean stopFlag = false;
    private static volatile int done = 0;
    private static volatile int total = 0;
    private static volatile String lastError = "";
    private static Thread worker;

    private static final Handler UI = new Handler(Looper.getMainLooper());

    public static boolean isRunning() { return running; }
    public static int doneCount() { return done; }
    public static int totalCount() { return total; }
    public static String error() { return lastError; }

    public static void stop() { stopFlag = true; }

    public static void start(final Context ctx, final String path, final int delayMs) {
        if (running) return;
        final SharedPreferences sp = ctx.getSharedPreferences("bot", Context.MODE_PRIVATE);
        final int cx = sp.getInt("chat_x", -1);
        final int cy = sp.getInt("chat_y", -1);
        if (cx < 0 || cy < 0) {
            toast(ctx, "还没设置聊天按钮位置，先点「选取聊天按钮位置」");
            return;
        }
        running = true;
        stopFlag = false;
        done = 0;
        lastError = "";
        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    List<String> cmds = read(path);
                    total = cmds.size();
                    if (total == 0) { lastError = "指令文件是空的"; return; }
                    for (String c : cmds) {
                        if (stopFlag) break;
                        if (!BotService.ready()) { lastError = "无障碍服务未开启"; break; }
                        if (!BotIme.ready()) { lastError = "内置输入法没在运行，请到输入法设置里选「建筑导入器输入法」"; break; }
                        BotService.get().tap(cx, cy);
                        Thread.sleep(220 + delayMs);
                        boolean ok = BotIme.get().commit(c);
                        Thread.sleep(60);
                        BotIme.get().enter();
                        Thread.sleep(delayMs);
                        done++;
                        if (!ok && done > 5) { lastError = "文字没能输入，聊天框可能没打开"; break; }
                    }
                } catch (InterruptedException ignored) {
                } catch (Throwable t) {
                    lastError = String.valueOf(t.getMessage());
                } finally {
                    running = false;
                    final int d = done, tt = total;
                    final String e = lastError;
                    UI.post(new Runnable() {
                        @Override public void run() {
                            if (e == null || e.length() == 0) {
                                toast(ctx, "自动建造结束：" + d + "/" + tt);
                            } else {
                                toast(ctx, "自动建造中断（" + d + "/" + tt + "）：" + e);
                            }
                        }
                    });
                }
            }
        });
        worker.start();
    }

    private static List<String> read(String path) {
        List<String> out = new ArrayList<>();
        File f = new File(path);
        if (!f.exists()) return out;
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0 || line.startsWith("#")) continue;
                if (!line.startsWith("/")) line = "/" + line;
                out.add(line);
            }
            r.close();
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static void toast(final Context c, final String m) {
        UI.post(new Runnable() {
            @Override public void run() { Toast.makeText(c, m, Toast.LENGTH_SHORT).show(); }
        });
    }
}
