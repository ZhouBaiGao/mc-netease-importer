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

        TextView tip = new TextView(this);
        tip.setText("点一下游戏里的「聊天」按钮\n（按返回键取消）");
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
                    sp.edit().putInt("chat_x", x).putInt("chat_y", y).apply();
                    Toast.makeText(PointPickerActivity.this, "已记录聊天按钮：" + x + ", " + y, Toast.LENGTH_SHORT).show();
                    finish();
                }
                return true;
            }
        });

        setContentView(root);
    }
}
