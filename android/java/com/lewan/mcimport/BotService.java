package com.lewan.mcimport;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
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

    /** 直接把文字塞进当前获得焦点的输入框（不依赖输入法） */
    public boolean setText(String text) {
        try {
            AccessibilityNodeInfo n = getRootInActiveWindow();
            AccessibilityNodeInfo focus = n == null ? null : n.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if (focus == null) focus = n;
            if (focus == null) return false;
            if (!focus.isEditable()) return false;
            Bundle b = new Bundle();
            b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            return focus.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
        } catch (Throwable t) {
            return false;
        }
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
