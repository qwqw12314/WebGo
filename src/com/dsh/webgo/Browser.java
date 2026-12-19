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

    // ---- 浅色色板 ----
    static final int L_BG_TOP   = 0xFFF3F6FF;
    static final int L_BG_BOT   = 0xFFE1E9FB;
    static final int L_TEXT     = 0xFF182040;
    static final int L_DIM      = 0x99505a80;
    static final int L_G1       = 0x4DFFFFFF;
    static final int L_G2       = 0x26FFFFFF;
    static final int L_STROKE   = 0x5580A0FF;
    static final int L_CHIP     = 0x3AFFFFFF;
    static final int L_CHIP_ON  = 0x444F8CFF;
    static final int L_ACCENT   = 0xFF3A6FE0;
    static final int D_BG_TOP   = BG_TOP,   D_BG_BOT = BG_BOTTOM;
    static final int D_TEXT     = TEXT,     D_DIM    = TEXT_DIM;
    static final int D_G1       = GLASS_FILL1, D_G2 = GLASS_FILL2;
    static final int D_STROKE   = GLASS_STROKE, D_CHIP = CHIP_FILL, D_CHIP_ON = CHIP_ON, D_ACCENT = ACCENT;

    // ---- 主题 / 进阶 / 清缓存 ----
    public static boolean isDark(Context c) {
        return P(c).getInt("darkmode", 1) != 0;
    }
    public static void setDark(Context c, boolean v) {
        P(c).edit().putInt("darkmode", v ? 1 : 0).commit();
    }
    public static int bgTop(Context c)  { return isDark(c) ? D_BG_TOP   : L_BG_TOP; }
    public static int bgBot(Context c)  { return isDark(c) ? D_BG_BOT   : L_BG_BOT; }
    public static int text(Context c)   { return isDark(c) ? D_TEXT     : L_TEXT; }
    public static int textDim(Context c){ return isDark(c) ? D_DIM      : L_DIM; }
    public static int glass1(Context c) { return isDark(c) ? D_G1       : L_G1; }
    public static int glass2(Context c) { return isDark(c) ? D_G2       : L_G2; }
    public static int stroke(Context c) { return isDark(c) ? D_STROKE   : L_STROKE; }
    public static int chipFill(Context c){ return isDark(c) ? D_CHIP    : L_CHIP; }
    public static int chipOn(Context c) { return isDark(c) ? D_CHIP_ON  : L_CHIP_ON; }
    public static int accent(Context c) { return isDark(c) ? D_ACCENT   : L_ACCENT; }

    /** 清理缓存（递归删缓存目录，含 WebView 缓存文件），返回释放字节数 */
    public static long clearCache(Context c) {
        File cd = c.getCacheDir();
        if (cd == null) return 0;
        return deleteRec(cd);
    }
    private static long deleteRec(File f) {
        long sz = 0;
        if (f == null) return 0;
        if (f.isDirectory()) {
            File[] ch = f.listFiles();
            if (ch != null) for (File x : ch) sz += deleteRec(x);
            f.delete();
        } else {
            sz = f.length();
            f.delete();
        }
        return sz;
    }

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
    /** 全屏液态玻璃背景：真实系统壁纸 + 真·高斯模糊（box blur）＋主题着色；无壁纸回退渐变 */
    private static BitmapDrawable cachedBackdrop;
    private static boolean cachedBackdropDark;
    public static Drawable backdrop(Context c) {
        boolean dark = isDark(c);
        if (cachedBackdrop != null && cachedBackdropDark == dark) return cachedBackdrop;
        int W = c.getResources().getDisplayMetrics().widthPixels;
        int H = c.getResources().getDisplayMetrics().heightPixels;
        if (W <= 0) W = 720;
        if (H <= 0) H = 1560;
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Bitmap wp = wallpaper(c);
        if (wp != null && wp.getWidth() > 0 && wp.getHeight() > 0) {
            // 中心覆盖裁剪 + 降采样 + box blur（直接一步，省内存）
            int bw = Math.max(1, W / 4), bh = Math.max(1, H / 4);
            float ta = (float) W / H, wa = (float) wp.getWidth() / wp.getHeight();
            int sw, sh, sx, sy;
            if (wa > ta) {
                sh = wp.getHeight();
                sw = Math.max(1, (int) (sh * ta));
                sx = (wp.getWidth() - sw) / 2; sy = 0;
            } else {
                sw = wp.getWidth();
                sh = Math.max(1, (int) (sw / ta));
                sx = 0; sy = (wp.getHeight() - sh) / 2;
            }
            float sc = (float) bw / sw;
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.setScale(sc, sc);
            Bitmap small = Bitmap.createBitmap(wp, sx, sy, sw, sh, m, true);
            Bitmap blurred = blur(small, 14);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            cv.drawBitmap(blurred, null, new android.graphics.Rect(0, 0, W, H), p);
            Paint tp = new Paint();
            tp.setColor(dark ? 0x400e1630 : 0x2affffff);
            cv.drawRect(0, 0, W, H, tp);
        } else {
            Paint bg = new Paint();
            bg.setShader(new LinearGradient(0, 0, 0, H, bgTop(c), bgBot(c), Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, W, H, bg);
            frostSpot(cv, dark ? 0x404a6a : 0x3a5a9a, W / 4, H / 5, W / 3);
            frostSpot(cv, dark ? 0x6A9EC0 : 0x3aa0c0, W * 3 / 4, H / 3, W / 3);
            frostSpot(cv, dark ? 0x7FD0D0 : 0x30c0d0d0, W / 2, H * 4 / 5, W / 3);
        }
        BitmapDrawable bd = new BitmapDrawable(b);
        bd.setTileModeXY(Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        cachedBackdrop = bd;
        cachedBackdropDark = dark;
        return bd;
    }

    /** 取系统壁纸（无需权限）；失败返回 null */
    private static Bitmap wallpaper(Context c) {
        try {
            android.app.WallpaperManager wm = android.app.WallpaperManager.getInstance(c);
            Drawable d = wm.getDrawable();
            if (d == null) return null;
            if (d instanceof BitmapDrawable) {
                Bitmap bm = ((BitmapDrawable) d).getBitmap();
                if (bm != null && bm.getWidth() > 0 && bm.getHeight() > 0) return bm;
            }
            int w = d.getIntrinsicWidth(), h = d.getIntrinsicHeight();
            if (w <= 0) w = 720;
            if (h <= 0) h = 1560;
            Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bm);
            d.setBounds(0, 0, w, h);
            d.draw(cv);
            return bm;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 真·高斯近似：两遍 box blur（纯 Java，minSdk 无关，稳定） */
    public static Bitmap blur(Bitmap src, int radius) {
        if (radius < 1) radius = 1;
        int w = src.getWidth(), h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        boxBlur(px, w, h, radius);
        Bitmap out = Bitmap.createBitmap(w, h,
                src.getConfig() != null ? src.getConfig() : Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return out;
    }

    private static void boxBlur(int[] pix, int w, int h, int radius) {
        int[] tmp = new int[w * h];
        int div = radius * 2 + 1;
        for (int y = 0; y < h; y++) {
            int r = 0, g = 0, b = 0, a = 0, base = y * w;
            for (int x = 0; x < w + radius; x++) {
                int c = pix[base + Math.min(x, w - 1)];
                r += (c >>> 16) & 255; g += (c >>> 8) & 255; b += c & 255; a += (c >>> 24) & 255;
                if (x >= div) {
                    int oc = pix[base + (x - div)];
                    r -= (oc >>> 16) & 255; g -= (oc >>> 8) & 255; b -= oc & 255; a -= (oc >>> 24) & 255;
                }
                if (x >= radius) {
                    int tgt = x - radius;
                    tmp[base + tgt] = (Math.min(255, a / div) << 24) | (Math.min(255, r / div) << 16)
                            | (Math.min(255, g / div) << 8) | Math.min(255, b / div);
                }
            }
        }
        for (int x = 0; x < w; x++) {
            int r = 0, g = 0, b = 0, a = 0;
            for (int y = 0; y < h + radius; y++) {
                int c = tmp[Math.min(y, h - 1) * w + x];
                r += (c >>> 16) & 255; g += (c >>> 8) & 255; b += c & 255; a += (c >>> 24) & 255;
                if (y >= div) {
                    int oc = tmp[(y - div) * w + x];
                    r -= (oc >>> 16) & 255; g -= (oc >>> 8) & 255; b -= oc & 255; a -= (oc >>> 24) & 255;
                }
                if (y >= radius) {
                    int tgt = y - radius;
                    pix[tgt * w + x] = (Math.min(255, a / div) << 24) | (Math.min(255, r / div) << 16)
                            | (Math.min(255, g / div) << 8) | Math.min(255, b / div);
                }
            }
        }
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
