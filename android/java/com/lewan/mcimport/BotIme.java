package com.lewan.mcimport;

import android.inputmethodservice.InputMethodService;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputConnection;

/**
 * 一个「零高度」输入法：不弹键盘，只负责把文字提交进当前输入框。
 * 游戏里用普通无障碍输入不了文字，得靠它。
 */
public class BotIme extends InputMethodService {

    private static volatile BotIme inst;

    public static BotIme get() { return inst; }
    public static boolean ready() { return inst != null; }

    @Override
    public void onCreate() {
        super.onCreate();
        inst = this;
    }

    @Override
    public void onDestroy() {
        inst = null;
        super.onDestroy();
    }

    @Override
    public View onCreateInputView() {
        // 不显示键盘，返回一个空视图
        return new View(this);
    }

    /** 把一段文字塞进当前输入框 */
    public boolean commit(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return false;
        try {
            ic.commitText(text, 1);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 发送（回车） */
    public boolean enter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return false;
        try {
            long now = android.os.SystemClock.uptimeMillis();
            ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER, 0));
            ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER, 0));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
