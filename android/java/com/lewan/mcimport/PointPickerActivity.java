package com.lewan.mcimport;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

/** 全屏透明取点页：点哪儿就把哪儿记成聊天按钮位置 */
public class PointPickerActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#AA000000"));

        final String target = getIntent().getStringExtra("target");
        final boolean isSend = "send".equals(target);
        final boolean isClick = "clicker".equals(target);
        final TextView tip = new TextView(this);
        tip.setText(isClick ? "连点器取点：点哪儿记哪儿，可以连着点好几个\n按返回键结束取点"
                            : (isSend ? "点一下「发送」按钮（键盘上的发送键）\n（按返回键取消）"
                                      : "点一下游戏里的「聊天」按钮\n（按返回键取消）"));
        tip.setTextColor(Color.WHITE);
        tip.setTextSize(16);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(48, 48, 48, 48);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.topMargin = 160;
        root.addView(tip, lp);

        root.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    int x = (int) e.getRawX();
                    int y = (int) e.getRawY();
                    SharedPreferences sp = getSharedPreferences("bot", Context.MODE_PRIVATE);
                    if (isClick) {
                        String old = sp.getString("click_points", "");
                        int n = old.isEmpty() ? 1 : old.split(";").length + 1;
                        sp.edit().putString("click_points", old.isEmpty() ? (x + "," + y) : (old + ";" + x + "," + y)).apply();
                        tip.setText("已记录第 " + n + " 个点：" + x + ", " + y + "\n继续点，或按返回键结束");
                        Toast.makeText(PointPickerActivity.this, "已记录第 " + n + " 个点", Toast.LENGTH_SHORT).show();
                        return true;
                    }
                    if (isSend) sp.edit().putInt("send_x", x).putInt("send_y", y).apply();
                    else sp.edit().putInt("chat_x", x).putInt("chat_y", y).apply();
                    Toast.makeText(PointPickerActivity.this,
                            (isSend ? "已记录发送位置：" : "已记录聊天按钮：") + x + ", " + y, Toast.LENGTH_SHORT).show();
                    finish();
                }
                return true;
            }
        });

        setContentView(root);
    }
}
