package com.lewan.mcimport;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;

/** 无障碍服务：只干一件事——按坐标点屏幕（给自动建造用） */
public class BotService extends AccessibilityService {

    private static volatile BotService inst;

    public static BotService get() { return inst; }
    public static boolean ready() { return inst != null; }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        inst = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        inst = null;
        super.onDestroy();
    }

    /** 点一下屏幕上的 (x, y) */
    public void tap(int x, int y) {
        if (Build.VERSION.SDK_INT < 24) return;
        try {
            Path p = new Path();
            p.moveTo(x, y);
            GestureDescription.Builder b = new GestureDescription.Builder();
            b.addStroke(new GestureDescription.StrokeDescription(p, 0, 50));
            dispatchGesture(b.build(), null, null);
        } catch (Throwable ignored) {
        }
    }
}
