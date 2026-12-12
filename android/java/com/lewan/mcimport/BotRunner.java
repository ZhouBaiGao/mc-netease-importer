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
        final int sx2 = sp.getInt("send_x", -1);
        final int sy2 = sp.getInt("send_y", -1);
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
                        BotService.get().tap(cx, cy);
                        Thread.sleep(240 + delayMs);

                        boolean ok = false;
                        // 优先：无障碍直接给输入框设文字（不需要输入法）
                        for (int tries = 0; tries < 3 && !ok; tries++) {
                            ok = BotService.get().setText(c);
                            if (!ok) Thread.sleep(120);
                        }
                        // 退路：内置输入法提交
                        if (!ok && BotIme.ready()) {
                            ok = BotIme.get().commit(c);
                            Thread.sleep(80);
                        }

                        // 发送：输入法回车，或者点发送按钮
                        boolean sent = false;
                        if (ok && BotIme.ready()) sent = BotIme.get().enter();
                        if (!sent && sx2 >= 0) { BotService.get().tap(sx2, sy2); sent = true; }

                        Thread.sleep(delayMs);
                        done++;
                        if (!ok && done > 3) {
                            lastError = "文字进不去聊天框：先确认聊天框真的打开了、并且光标在里面";
                            break;
                        }
                        if (!sent && done > 3) {
                            lastError = "文字进去了但没发送：去设置里选一个「发送位置」，或启用内置输入法";
                            break;
                        }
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
