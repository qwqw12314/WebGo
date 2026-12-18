package com.dsh.webgo;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Shader;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;

/** 共享层：引擎表 / JSON 存储 / 设置读写 / 液态玻璃 Drawable 工厂 */
public class Browser {

    public static final String[] ENG_NAMES = { "Google", "Bing", "百度", "360", "搜狗" };
    public static final String[] ENG_URL = {
            "https://www.google.com/search?q=",
            "https://www.bing.com/search?q=",
            "https://www.baidu.com/s?wd=",
            "https://www.so.com/s?q=",
            "https://www.sogou.com/web?query=" };
    public static final String DEF_HOME = "https://example.com";
    public static final int MAX_TABS = 4;
    public static final int MAX_HISTORY = 300;
    public static final String[][] SITES = {
            { "百度", "https://www.baidu.com" },
            { "哔哩哔哩", "https://www.bilibili.com" },
            { "知乎", "https://www.zhihu.com" },
            { "淘宝", "https://www.taobao.com" },
            { "微博", "https://weibo.com" },
            { "豆瓣", "https://www.douban.com" },
    };

    // ---- 液态玻璃色板 ----
    public static final int BG_TOP    = 0xFF141a2e;
    public static final int BG_BOTTOM = 0xFF0e1630;
    public static final int GLASS_FILL1 = 0x3C2a3350;   // 玻璃面板渐变起（更透，毛玻璃）
    public static final int GLASS_FILL2 = 0x22101630;   // 渐变止（更透）
    public static final int GLASS_STROKE = 0x99aebfff;  // 高光描边（更亮）
    public static final int ACCENT      = 0xFF4f8cff;   // 强调色
    public static final int TEXT        = 0xFFeef2ff;
    public static final int TEXT_DIM    = 0x99c3ccff;
    public static final int CHIP_FILL   = 0x34222a44;   // 更透
    public static final int CHIP_ON     = 0x664f8cff;

    /** 液态玻璃面板：圆角 + 半透明渐变 + 高光描边 */
    public static GradientDrawable glass(int corner, int fill1, int fill2, int stroke, int strokeW) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(corner);
        g.setOrientation(GradientDrawable.Orientation.TL_BR);
        g.setColors(new int[] { fill1, fill2 });
        g.setStroke(strokeW, stroke);
        return g;
    }
    /** 全屏毛玻璃背景：深色渐变 + 模糊光斑（多层圆叠加近似高斯模糊，minSdk8 安全） */
    public static Drawable backdrop() {
        int W = 720, H = 1560;
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint bg = new Paint();
        bg.setShader(new LinearGradient(0, 0, 0, H, BG_TOP, BG_BOTTOM, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, bg);
        frostSpot(c, 0x404a6a, 190, 300, 400);
        frostSpot(c, 0x6A9EC0, 560, 540, 440);
        frostSpot(c, 0x7FD0D0, 380, 1260, 480);
        BitmapDrawable bd = new BitmapDrawable(b);
        bd.setTileModeXY(Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        return bd;
    }

    /** 模糊光斑：28 层低 alpha 圆叠加（中心实、边缘虚，近似高斯模糊） */
    private static void frostSpot(Canvas c, int base, int cx, int cy, int r) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 28; i >= 1; i--) {
            p.setColor((0x09 << 24) | (base & 0x00FFFFFF));
            c.drawCircle(cx, cy, r * i / 28, p);
        }
    }
    public static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }
    /** 给 View 设玻璃背景 */
    public static void applyGlass(View v, int corner, int fill1, int fill2, int stroke, int strokeW) {
        v.setBackground(glass(corner, fill1, fill2, stroke, strokeW));
    }

    // ---- 设置读写 ----
    private static SharedPreferences P(Context c) {
        return c.getSharedPreferences("webgo", Context.MODE_PRIVATE);
    }
    public static int engine(Context c)   { return P(c).getInt("engine", 2); }      // 默认百度
    public static void setEngine(Context c, int i) { P(c).edit().putInt("engine", i).commit(); }
    public static int engineIdxOf(String name) {
        for (int i = 0; i < ENG_NAMES.length; i++) if (ENG_NAMES[i].equals(name)) return i;
        return 0;
    }
    public static String home(Context c)  { String s = P(c).getString("home", DEF_HOME); return s == null ? DEF_HOME : s; }
    public static void setHome(Context c, String s) { P(c).edit().putString("home", s).commit(); }
    public static int fontSize(Context c) { int s = P(c).getInt("fontsize", 100); return s <= 0 ? 100 : s; }
    public static void setFontSize(Context c, int p) { P(c).edit().putInt("fontsize", p).commit(); }
    public static boolean incognito(Context c) { return P(c).getBoolean("incog", false); }
    public static void setIncognito(Context c, boolean b) { P(c).edit().putBoolean("incog", b).commit(); }

    // ---- JSON 存储 ----
    public static File f(Context c, String n) { return new File(c.getFilesDir(), n); }
    public static JSONArray load(Context c, String name) {
        try {
            FileInputStream in = new FileInputStream(f(c, name));
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String l; while ((l = br.readLine()) != null) sb.append(l);
            br.close(); in.close();
            String s = sb.toString().trim();
            return s.isEmpty() ? new JSONArray() : new JSONArray(s);
        } catch (Exception e) { return new JSONArray(); }
    }
    public static void save(Context c, String name, JSONArray arr) {
        try {
            FileOutputStream out = new FileOutputStream(f(c, name), false);
            byte[] b = arr.toString().getBytes("UTF-8");
            out.write(b); out.close();
        } catch (Exception e) { }
    }
    /** 记一条历史（去重、封顶） */
    public static void addHistory(Context c, String title, String url, long ts) {
        if (incognito(c)) return;
        try {
            JSONArray arr = load(c, "history.json");
            JSONArray out = new JSONArray();
            for (int i = arr.length() - 1; i >= 0 && out.length() < MAX_HISTORY; i--) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (url.equals(o.optString("u"))) continue;
                out.put(o);
            }
            JSONObject top = new JSONObject();
            try { top.put("t", title == null ? url : title).put("u", url).put("ts", ts); } catch (Exception e) { }
            out.put(0, top);
            save(c, "history.json", out);
        } catch (Exception e) { }
    }
    /** 收藏当前页 */
    public static void addBookmark(Context c, String title, String url, long ts) {
        JSONArray arr = load(c, "bookmarks.json");
        for (int i = 0; i < arr.length(); i++)
            if (url.equals(arr.optJSONObject(i).optString("u"))) return; // 已存在
        JSONObject o = new JSONObject();
        try { o.put("t", title == null ? url : title).put("u", url).put("ts", ts); } catch (Exception e) { }
        arr.put(o);
        save(c, "bookmarks.json", arr);
    }
    /** 记录一次下载 */
    public static void addDownload(Context c, String name, String url, String path, long ts) {
        try {
            JSONArray arr = load(c, "downloads.json");
            JSONObject o = new JSONObject();
            try { o.put("n", name).put("u", url).put("p", path).put("ts", ts); } catch (Exception e) { }
            arr.put(0, o);
            while (arr.length() > 100) arr.remove(arr.length() - 1);
            save(c, "downloads.json", arr);
        } catch (Exception e) { }
    }
    public static void clearAllData(Context c) {
        for (String n : new String[] { "history.json", "bookmarks.json", "downloads.json" }) {
            try { new FileOutputStream(f(c, n), false).close(); } catch (Exception e) { }
        }
    }
}
