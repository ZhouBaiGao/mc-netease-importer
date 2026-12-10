package com.lewan.mcimport;

import android.content.Context;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** 网页里点「导出」时，交给原生写入手机的「下载/建筑导入器」目录 */
public class FileBridge {

    private final Context act;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private OutputStream os;
    private String curName;
    private String shownPath;
    private long written;

    public FileBridge(Context c) {
        this.act = c;
    }

    @JavascriptInterface
    public void startFile(final String name) {
        try {
            closeQuietly();
            curName = name == null || name.length() == 0 ? "structure.mcstructure" : name;
            written = 0;
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, curName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, mimeOf(curName));
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/建筑导入器");
                Uri uri = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw new Exception("无法创建下载文件");
                os = act.getContentResolver().openOutputStream(uri);
                shownPath = "下载/建筑导入器/" + curName;
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "建筑导入器");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, curName);
                os = new FileOutputStream(f);
                shownPath = f.getAbsolutePath();
            }
        } catch (Throwable t) {
            os = null;
            toast("保存失败：" + t.getMessage());
        }
    }

    @JavascriptInterface
    public void writeChunk(String b64) {
        if (os == null) return;
        try {
            byte[] b = Base64.decode(b64, Base64.DEFAULT);
            os.write(b);
            written += b.length;
        } catch (Throwable t) {
            closeQuietly();
            toast("写入失败：" + t.getMessage());
        }
    }

    @JavascriptInterface
    public void finishFile() {
        try {
            if (os != null) os.flush();
        } catch (Throwable ignored) {
        }
        closeQuietly();
        toast("已保存到 " + (shownPath == null ? "下载目录" : shownPath) + "（" + Math.max(1, written / 1024) + " KB）");
    }

    private void closeQuietly() {
        try {
            if (os != null) os.close();
        } catch (Throwable ignored) {
        }
        os = null;
    }

    private String mimeOf(String n) {
        if (n.endsWith(".zip") || n.endsWith(".mcpack")) return "application/zip";
        if (n.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    private void toast(final String msg) {
        ui.post(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(act, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
