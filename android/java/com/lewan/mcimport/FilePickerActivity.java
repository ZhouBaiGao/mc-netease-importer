package com.lewan.mcimport;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** 透明中转页：只负责调起文件选择，把内容交回悬浮窗里的网页 */
public class FilePickerActivity extends Activity {

    private static final int REQ = 3001;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(Intent.createChooser(i, "选择建筑文件"), REQ);
        } catch (Throwable t) {
            Toast.makeText(this, "没有可用的文件管理器", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req != REQ) {
            super.onActivityResult(req, res, data);
            return;
        }
        if (res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String name = queryName(uri);
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                in.close();
                if (FloatingService.INSTANCE != null) {
                    FloatingService.INSTANCE.onFilePicked(name, bos.toByteArray());
                }
            } catch (Throwable t) {
                Toast.makeText(this, "读取失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
        finish();
        overridePendingTransition(0, 0);
    }

    private String queryName(Uri uri) {
        String name = "structure.schem";
        try {
            Cursor c = getContentResolver().query(uri, null, null, null, null);
            if (c != null) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (c.moveToFirst() && idx >= 0) name = c.getString(idx);
                c.close();
            }
        } catch (Throwable ignored) {
        }
        if (name == null || name.length() == 0) name = "structure.schem";
        return name;
    }
}
