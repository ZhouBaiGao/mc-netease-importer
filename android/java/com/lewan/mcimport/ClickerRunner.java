package com.lewan.mcimport;

/** 连点器：按顺序把记录的点位循环点下去（依赖无障碍 BotService） */
public class ClickerRunner {

    private static volatile boolean running = false;
    private static volatile int done = 0;
    private static Thread th;

    public static boolean isRunning() { return running; }
    public static int doneCount() { return done; }

    public static void start(final int[][] pts, final int intervalMs, final int loops) {
        stop();
        if (pts == null || pts.length == 0) return;
        done = 0;
        running = true;
        th = new Thread(new Runnable() {
            @Override
            public void run() {
                int round = 0;
                try {
                    while (running) {
                        for (int i = 0; i < pts.length && running; i++) {
                            BotService s = BotService.get();
                            if (s == null) { running = false; break; }
                            s.tap(pts[i][0], pts[i][1]);
                            done++;
                            Thread.sleep(Math.max(30, intervalMs));
                        }
                        round++;
                        if (loops > 0 && round >= loops) break;
                    }
                } catch (InterruptedException e) {
                    // stop
                } catch (Throwable t) {
                    // ignore
                } finally {
                    running = false;
                }
            }
        }, "mc-clicker");
        th.start();
    }

    public static void stop() {
        running = false;
        if (th != null) { th.interrupt(); th = null; }
    }
}
