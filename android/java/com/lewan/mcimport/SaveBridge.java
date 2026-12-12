package com.lewan.mcimport;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 把结构直接写进网易版的存档（behavior_packs/<包>/structures/xxx.mcstructure），
 * 不用经过「下载 → 手动复制」。
 */
public class SaveBridge {

    private static final String NET_DIR = "Android/data/com.netease.x19/files/minecraftWorlds";

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private OutputStream os;
    private File curFile;
    private String curPack, curName;
    private long written;

    public SaveBridge(Context c) { this.ctx = c; }

    /** 是否有「所有文件访问」权限（Android 11+ 写入别的应用目录必须） */
    @JavascriptInterface
    public boolean hasAllFiles() {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return true;
    }

    @JavascriptInterface
    public void requestAllFiles() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + ctx.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } else {
                toast("Android 10 及以下不需要这个权限");
            }
        } catch (Throwable t) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            } catch (Throwable ignored) {
                toast("请到系统设置里手动开启「所有文件访问」");
            }
        }
    }

    /** 列出网易版存档：名字 + 路径 */
    @JavascriptInterface
    public String listWorlds() {
        JSONArray out = new JSONArray();
        try {
            List<File> roots = new ArrayList<>();
            File ext = Environment.getExternalStorageDirectory();
            roots.add(new File(ext, NET_DIR));
            File[] vols = ctx.getExternalFilesDirs(null);
            if (vols != null) {
                for (File v : vols) {
                    if (v == null) continue;
                    // /storage/XXXX-XXXX/Android/data/<pkg>/files -> /storage/XXXX-XXXX/Android/data/com.netease.x19/...
                    String p = v.getAbsolutePath();
                    int i = p.indexOf("/Android/data/");
                    if (i > 0) roots.add(new File(p.substring(0, i) + "/" + NET_DIR));
                }
            }
            List<String> seen = new ArrayList<>();
            for (File root : roots) {
                File[] dirs = root.listFiles();
                if (dirs == null) continue;
                for (File d : dirs) {
                    if (!d.isDirectory()) continue;
                    String path = d.getAbsolutePath();
                    if (seen.contains(path)) continue;
                    seen.add(path);
                    JSONObject o = new JSONObject();
                    o.put("name", d.getName());
                    o.put("path", path);
                    o.put("writable", d.canWrite());
                    out.put(o);
                }
            }
        } catch (Throwable t) {
            try {
                JSONObject err = new JSONObject();
                err.put("error", String.valueOf(t.getMessage()));
                out.put(err);
            } catch (Throwable ignored) {
            }
        }
        return out.toString();
    }

    /** 网页侧开始写入：worldPath 来自 listWorlds */
    @JavascriptInterface
    public boolean begin(String worldPath, String structName) {
        try {
            closeQuietly();
            curName = safe(structName);
            curPack = curName + "_bp";
            File world = new File(worldPath);
            if (!world.isDirectory()) { toast("存档目录不存在"); return false; }
            File pack = new File(new File(world, "behavior_packs"), curPack);
            File structures = new File(pack, "structures");
            if (!structures.exists() && !structures.mkdirs()) {
                toast("无法创建目录，请检查「所有文件访问」权限");
                return false;
            }
            writeManifest(pack);
            registerPack(world);
            curFile = new File(structures, curName + ".mcstructure");
            os = new FileOutputStream(curFile);
            written = 0;
            return true;
        } catch (Throwable t) {
            closeQuietly();
            toast("写入失败：" + t.getMessage());
            return false;
        }
    }

    @JavascriptInterface
    public void chunk(String b64) {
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
    public void end() {
        boolean ok = os != null;
        try { if (os != null) os.flush(); } catch (Throwable ignored) { }
        closeQuietly();
        if (ok) toast("已写入存档：" + curName + "（" + Math.max(1, written / 1024) + " KB）");
    }

    private void writeManifest(File pack) throws Exception {
        File mf = new File(pack, "manifest.json");
        if (mf.exists()) return;
        JSONObject header = new JSONObject();
        header.put("name", curPack);
        header.put("description", "建筑导入器生成的结构包");
        header.put("uuid", UUID.randomUUID().toString());
        header.put("version", new JSONArray().put(1).put(0).put(0));
        header.put("min_engine_version", new JSONArray().put(1).put(16).put(0));
        JSONObject module = new JSONObject();
        module.put("type", "data");
        module.put("uuid", UUID.randomUUID().toString());
        module.put("version", new JSONArray().put(1).put(0).put(0));
        JSONObject root = new JSONObject();
        root.put("format_version", 2);
        root.put("header", header);
        root.put("modules", new JSONArray().put(module));
        String body = root.toString(2);
        try (OutputStream o = new FileOutputStream(mf)) {
            o.write(body.getBytes(Charset.forName("UTF-8")));
        }
    }

    /** 把包登记进 world_behavior_packs.json，否则进游戏不会生效 */
    private void registerPack(File world) {
        try {
            File f = new File(world, "world_behavior_packs.json");
            JSONArray arr = new JSONArray();
            if (f.exists()) {
                String s = readAll(f);
                if (s != null && s.trim().length() > 0) arr = new JSONArray(s);
            }
            File mf = new File(new File(new File(world, "behavior_packs"), curPack), "manifest.json");
            String uuid = "";
            try {
                uuid = new JSONObject(readAll(mf)).getJSONObject("header").getString("uuid");
            } catch (Throwable ignored) { }
            JSONObject entry = new JSONObject();
            entry.put("pack_id", uuid);
            entry.put("version", new JSONArray().put(1).put(0).put(0));
            // 去重后追加
            JSONArray next = new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null && uuid.equals(o.optString("pack_id"))) continue;
                next.put(o);
            }
            next.put(entry);
            try (OutputStream o = new FileOutputStream(f)) {
                o.write(next.toString(2).getBytes(Charset.forName("UTF-8")));
            }
        } catch (Throwable ignored) {
        }
    }

    private String readAll(File f) {
        try {
            byte[] buf = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = in.read(buf);
            in.close();
            return new String(buf, 0, Math.max(0, n), Charset.forName("UTF-8"));
        } catch (Throwable t) {
            return null;
        }
    }

    private String safe(String s) {
        if (s == null || s.trim().length() == 0) return "structure";
        return s.replaceAll("[^A-Za-z0-9_\\-]", "_");
    }

    private void closeQuietly() {
        try { if (os != null) os.close(); } catch (Throwable ignored) { }
        os = null;
    }

    private void toast(final String msg) {
        ui.post(new Runnable() {
            @Override public void run() { Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show(); }
        });
    }
}
