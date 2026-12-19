package com.dsh.webgo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.animation.OvershootInterpolator;
import android.view.animation.TranslateAnimation;
import android.webkit.DownloadListener;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URLDecoder;

public class MainActivity extends Activity {

    static class Tab { WebView wv; String url; String title; boolean atHome; }
    private final java.util.ArrayList<Tab> tabs = new java.util.ArrayList<Tab>();
    private int cur = 0;
    private int engineIdx;

    private FrameLayout webContainer;
    private FrameLayout menuGrid;
    private LinearLayout menuPanel;
    private EditText urlBar;
    private LinearLayout chipRow;
    private ScrollView homeView;
    private EditText homeSearch;
    private boolean lastDark, lastAdv;

    // 常用站点磁贴图标（与 Browser.SITES 顺序对应）
    private static final String[] SITE_ICON = {
            "\uD83D\uDD0E", "\uD83D\uDCF8", "\u2753",
            "\uD83D\uDE72", "\uD83D\uDCE2", "\uD83D\uDCD6"
    };

    // 快捷功能磁贴
    private static final String[] QUICK_ICON = {
            "\u2B50", "\uD83D\uDD58", "\u2B07",
            "\u2699", "\uD83D\uDD56", "\uD83D\uDDD7"
    };
    private static final String[] QUICK_LABEL = { "书签", "历史", "下载", "设置", "无痕", "新建标签" };

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        lastDark = Browser.isDark(this);
        lastAdv = Browser.adv(this);
        engineIdx = Browser.engine(this);
        final int pad = Browser.dp(this, 8);
        final int gap = Browser.dp(this, 6);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Browser.backdrop(this));
        root.setPadding(pad, pad, pad, 0);

        // ---- 标签栏 ----
        HorizontalScrollView tagScroll = new HorizontalScrollView(this);
        tagScroll.setHorizontalScrollBarEnabled(false);
        chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, 0, gap, 0);
        tagScroll.addView(chipRow, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(tagScroll);

        // ---- 地址栏（玻璃）----
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        Browser.applyGlass(bar, Browser.dp(this, 18),
                Browser.glass1(this), Browser.glass2(this), Browser.stroke(this), Browser.dp(this, 1));
        int bp = Browser.dp(this, 8);
        bar.setPadding(bp, bp + gap, bp, bp);

        Button menu = glassButton("\u22EE");
        menu.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showMenu(); }
        });
        bar.addView(menu, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        urlBar = new EditText(this);
        urlBar.setSingleLine(true);
        urlBar.setHint("输入网址或搜索词");
        urlBar.setTextColor(Browser.text(this));
        urlBar.setHintTextColor(Browser.textDim(this));
        urlBar.setBackground(null);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ulp.leftMargin = gap;
        ulp.rightMargin = gap;
        bar.addView(urlBar, ulp);

        final Button back = glassButton("\u2190");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Tab t = tabs.get(cur);
                if (t.wv.canGoBack()) { t.wv.goBack(); updateViews(); }
            }
        });
        final Button fwd = glassButton("\u2192");
        fwd.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Tab t = tabs.get(cur);
                if (t.wv.canGoForward()) { t.wv.goForward(); updateViews(); }
            }
        });
        final Button rel = glassButton("\u21BB");
        rel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tabs.get(cur).wv.reload(); }
        });
        bar.addView(back, chipLp());
        bar.addView(fwd, chipLp());
        bar.addView(rel, chipLp());
        root.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- WebView 容器 + 起始页 ----
        webContainer = new FrameLayout(this);
        homeView = buildHome();
        webContainer.addView(homeView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(webContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        menuGrid = buildMenuGrid();
        FrameLayout rootFrame = new FrameLayout(this);
        rootFrame.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootFrame.addView(menuGrid, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(rootFrame);
        urlBar.setOnEditorActionListener(new android.widget.TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(android.widget.TextView v, int a, android.view.KeyEvent e) {
                loadFromBar();
                return true;
            }
        });
        newTab();
        String open = getIntent().getStringExtra("open");
        if (open != null) loadIn(tabs.get(0), open);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        String open = intent.getStringExtra("open");
        if (open != null) {
            newTab();
            loadIn(tabs.get(tabs.size() - 1), open);
        }
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lastDark != Browser.isDark(this) || lastAdv != Browser.adv(this)) recreate();
    }

    // ---------- 起始页（磁贴）----------
    private ScrollView buildHome() {
        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Browser.dp(this, 14);
        c.setPadding(pad, pad, pad, pad);

        homeSearch = new EditText(this);
        homeSearch.setSingleLine(true);
        homeSearch.setHint("\uD83D\uDD0D  搜索或输入网址");
        homeSearch.setTextColor(Browser.text(this));
        homeSearch.setHintTextColor(Browser.textDim(this));
        homeSearch.setTextSize(15f);
        Browser.applyGlass(homeSearch, Browser.dp(this, 18),
                Browser.glass1(this), Browser.glass2(this), Browser.stroke(this), Browser.dp(this, 1));
        int sp = Browser.dp(this, 14);
        homeSearch.setPadding(sp, sp, sp, sp);
        c.addView(homeSearch, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        homeSearch.setOnEditorActionListener(new android.widget.TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(android.widget.TextView v, int a, android.view.KeyEvent e) {
                String q = homeSearch.getText().toString().trim();
                if (!q.isEmpty()) loadIn(tabs.get(cur), q);
                return true;
            }
        });

        int total = Browser.SITES.length;
        c.addView(section("快捷"), rowLp());
        int qc = QUICK_LABEL.length;
        c.addView(quickRow(0, Math.min(qc, 4)), rowLp());
        if (qc > 4) c.addView(quickRow(4, qc - 4), rowLp());
        c.addView(section("常用"), rowLp());
        int first = Math.min(total, 4);
        c.addView(siteRow(0, first), rowLp());
        if (total > 4) c.addView(siteRow(4, total - 4), rowLp());

        sv.addView(c, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private View quickRow(final int from, int count) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < count; i++) {
            final int gi = from + i;
            View t = makeTile(QUICK_ICON[gi], QUICK_LABEL[gi]);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { quickAction(gi); }
            });
            row.addView(t, tileLp());
        }
        return row;
    }

    private void quickAction(final int gi) {
        switch (gi) {
            case 0: startActivity(new Intent(MainActivity.this, BookmarksActivity.class)); break;
            case 1: startActivity(new Intent(MainActivity.this, HistoryActivity.class)); break;
            case 2: startActivity(new Intent(MainActivity.this, DownloadsActivity.class)); break;
            case 3: startActivity(new Intent(MainActivity.this, SettingsActivity.class)); break;
            case 4:
                boolean nb = !Browser.incognito(this);
                Browser.setIncognito(this, nb);
                Toast.makeText(this, nb ? "无痕已开启" : "无痕已关闭", Toast.LENGTH_SHORT).show();
                break;
            case 5: newTab(); break;
        }
    }

    private View siteRow(final int from, int count) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < count; i++) {
            final int gi = from + i;
            final String ou = Browser.SITES[gi][1];
            View t = makeTile(SITE_ICON[gi % SITE_ICON.length], Browser.SITES[gi][0]);
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { loadIn(tabs.get(cur), ou); }
            });
            row.addView(t, tileLp());
        }
        return row;
    }

    private View makeTile(String emoji, String label) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        Browser.applyGlass(t, Browser.dp(this, 16),
                Browser.chipFill(this), Browser.chipFill(this), Browser.stroke(this), Browser.dp(this, 1));
        int p = Browser.dp(this, 8);
        t.setPadding(p, p, p, p);
        View topLine = new View(this);
        topLine.setBackgroundColor(0x55FFFFFF);
        t.addView(topLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Browser.dp(this, 2)));
        TextView e = new TextView(this);
        e.setText(emoji);
        e.setTextSize(26f);
        e.setGravity(Gravity.CENTER);
        TextView lb = new TextView(this);
        lb.setText(label);
        lb.setTextColor(Browser.textDim(this));
        lb.setTextSize(11f);
        lb.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lbp.topMargin = Browser.dp(this, 4);
        t.addView(e);
        t.addView(lb, lbp);
        return t;
    }

    private TextView section(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Browser.textDim(this));
        t.setTextSize(12f);
        t.setPadding(0, Browser.dp(this, 8), 0, Browser.dp(this, 4));
        return t;
    }

    private LinearLayout.LayoutParams rowLp() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams tileLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        int m = Browser.dp(this, 4);
        lp.leftMargin = m;
        lp.rightMargin = m;
        lp.bottomMargin = Browser.dp(this, 8);
        return lp;
    }

    // ---------- 标签管理 ----------
    private Tab makeTab() {
        Tab t = new Tab();
        t.wv = new WebView(this);
        WebSettings ws = t.wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setBuiltInZoomControls(true);
        ws.setSupportZoom(true);
        ws.setAllowFileAccess(true);
        ws.setTextZoom(Browser.fontSize(this));
        if (Browser.incognito(this)) {
            ws.setCacheMode(WebSettings.LOAD_NO_CACHE);
            ws.setSaveFormData(false);
        } else {
            ws.setCacheMode(WebSettings.LOAD_DEFAULT);
        }
        if (Build.VERSION.SDK_INT >= 21)
            ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        final Tab ft = t;
        t.wv.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url.startsWith("http") || url.startsWith("about:") || url.startsWith("data:")) {
                    ft.url = url;
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "无法打开: " + url, Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            @Override public void onPageStarted(WebView v, String url, Bitmap f) {
                ft.url = url;
            }
            @Override public void onPageFinished(WebView v, String url) {
                ft.url = url;
                ft.title = v.getTitle();
                Browser.addHistory(MainActivity.this, ft.title, url, System.currentTimeMillis());
                updateChips();
            }
            @Override public void onReceivedSslError(WebView v, SslErrorHandler h, android.net.http.SslError e) {
                h.cancel();
            }
        });
        t.wv.setWebChromeClient(new WebChromeClient() { });
        t.wv.setDownloadListener(new DownloadListener() {
            @Override public void onDownloadStart(String u, String ua, String cr, String mime, long sz) {
                startDownload(u, mime);
            }
        });
        return t;
    }

    private void newTab() {
        if (tabs.size() >= Browser.MAX_TABS) {
            Toast.makeText(this, "已达标签上限（" + Browser.MAX_TABS + "）", Toast.LENGTH_SHORT).show();
            return;
        }
        Tab t = makeTab();
        t.atHome = true;
        tabs.add(t);
        webContainer.addView(t.wv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        t.wv.setVisibility(View.INVISIBLE);
        cur = tabs.size() - 1;
        updateViews();
    }

    private void selectTab(int i) {
        cur = i;
        updateViews();
    }

    private void closeTab(int i) {
        if (tabs.size() == 1) { finish(); return; }
        Tab t = tabs.remove(i);
        t.wv.destroy();
        webContainer.removeView(t.wv);
        if (cur >= tabs.size()) cur = tabs.size() - 1;
        selectTab(cur);
    }

    private void updateViews() {
        if (tabs.isEmpty()) return;
        Tab ct = tabs.get(cur);
        for (int k = 0; k < tabs.size(); k++)
            tabs.get(k).wv.setVisibility((k == cur && !ct.atHome) ? View.VISIBLE : View.INVISIBLE);
        if (homeView != null) homeView.setVisibility(ct.atHome ? View.VISIBLE : View.GONE);
        urlBar.setText(ct.atHome ? "" : (ct.url == null ? "" : ct.url));
        updateChips();
    }

    // ---------- URL / 搜索 ----------
    private void loadFromBar() {
        String s = urlBar.getText().toString().trim();
        loadIn(tabs.get(cur), s);
    }

    private void loadIn(Tab t, String userText) {
        String s = userText == null ? "" : userText.trim();
        String target;
        if (s.isEmpty()) {
            target = "about:blank";
        } else if (s.startsWith("http://") || s.startsWith("https://") || s.contains("://")
                || s.startsWith("about:") || s.startsWith("data:") || s.startsWith("file:")) {
            target = s;
        } else if (s.contains(" ") || s.indexOf('.') < 0) {
            String q;
            try { q = java.net.URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { q = s; }
            target = Browser.ENG_URL[engineIdx] + q;
        } else {
            target = "https://" + s;
        }
        t.url = target;
        t.atHome = false;
        t.wv.loadUrl(target);
        if (t == tabs.get(cur)) urlBar.setText(target);
        updateViews();
        t.wv.requestFocus();
    }

    private void updateChips() {
        if (chipRow == null) return;
        chipRow.removeAllViews();
        for (int i = 0; i < tabs.size(); i++) {
            final int idx = i;
            TextView c = new TextView(this);
            c.setText(chipLabel(i) + "  \u00D7");
            c.setTextColor(i == cur ? 0xFFFFFFFF : Browser.textDim(this));
            c.setTextSize(13f);
            int px = Browser.dp(this, 10);
            c.setPadding(px, Browser.dp(this, 6), px, Browser.dp(this, 6));
            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { selectTab(idx); }
            });
            Browser.applyGlass(c, Browser.dp(this, 14),
                    i == cur ? Browser.chipOn(this) : Browser.chipFill(this),
                    i == cur ? Browser.chipOn(this) : Browser.chipFill(this),
                    Browser.stroke(this), Browser.dp(this, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Browser.dp(this, 6);
            chipRow.addView(c, lp);
        }
        TextView add = new TextView(this);
        add.setText("+");
        add.setTextColor(Browser.text(this));
        add.setTextSize(18f);
        int px = Browser.dp(this, 14);
        add.setPadding(px, px, px, px);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { newTab(); }
        });
        Browser.applyGlass(add, Browser.dp(this, 16),
                Browser.chipFill(this), Browser.chipFill(this), Browser.stroke(this), Browser.dp(this, 1));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.rightMargin = Browser.dp(this, 4);
        chipRow.addView(add, alp);
    }

    private String chipLabel(int i) {
        Tab t = tabs.get(i);
        if (t.atHome) return "新标签";
        String host = t.url == null ? "" : Uri.parse(t.url).getHost();
        String l = (host != null && !host.isEmpty()) ? host : (t.title == null ? "标签" + (i + 1) : t.title);
        if (l.length() > 10) l = l.substring(0, 10) + "\u2026";
        return l;
    }

    private LinearLayout.LayoutParams chipLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Browser.dp(this, 6);
        return lp;
    }

    private Button glassButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Browser.text(this));
        b.setMinWidth(Browser.dp(this, 44));
        b.setMinHeight(Browser.dp(this, 40));
        Browser.applyGlass(b, Browser.dp(this, 14),
                Browser.chipFill(this), Browser.chipFill(this), Browser.stroke(this), Browser.dp(this, 1));
        return b;
    }

    // ---------- 菜单 ----------
    // ---------- 菜单（磁贴网格）----------
    private FrameLayout buildMenuGrid() {
        FrameLayout grid = new FrameLayout(this);
        grid.setBackgroundColor(0x99000000);
        grid.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideMenu(); }
        });
        LinearLayout panel = new LinearLayout(this);
        menuPanel = panel;
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        Browser.applyGlass(panel, Browser.dp(this, 22),
                Browser.glass1(this), Browser.glass2(this), Browser.stroke(this), Browser.dp(this, 1));
        int pp = Browser.dp(this, 14);
        panel.setPadding(pp, pp, pp, pp);
        final String[] ic = { "\uD83D\uDDD7", "\u2716", "\u2B50",
                "\uD83D\uDDD1", "\uD83D\uDD58", "\u2B07",
                "\u2699", "\uD83D\uDD56", "\uD83D\uDD0E" };
        final String[] lb = { "新建标签", "关闭标签", "收藏",
                "书签", "历史", "下载", "设置", "无痕", "搜索" };
        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 3; c++) {
                final int gi = r * 3 + c;
                View t = makeTile(ic[gi], lb[gi]);
                t.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { menuAction(gi); hideMenu(); }
                });
                row.addView(t, tileLp());
            }
            panel.addView(row, rowLp());
        }
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.LEFT);
        int pm = Browser.dp(this, 8);
        plp.leftMargin = pm;
        plp.topMargin = pm;
        grid.addView(panel, plp);
        return grid;
    }

    private void menuAction(int gi) {
        switch (gi) {
            case 0: newTab(); break;
            case 1: closeTab(cur); break;
            case 2:
                Tab t = tabs.get(cur);
                Browser.addBookmark(this, t.title, t.url, System.currentTimeMillis());
                Toast.makeText(this, "已收藏", Toast.LENGTH_SHORT).show();
                break;
            case 3: startActivity(new Intent(this, BookmarksActivity.class)); break;
            case 4: startActivity(new Intent(this, HistoryActivity.class)); break;
            case 5: startActivity(new Intent(this, DownloadsActivity.class)); break;
            case 6: startActivity(new Intent(this, SettingsActivity.class)); break;
            case 7:
                boolean nb = !Browser.incognito(this);
                Browser.setIncognito(this, nb);
                Toast.makeText(this, nb ? "无痕已开启" : "无痕已关闭", Toast.LENGTH_SHORT).show();
                break;
            case 8:
                engineIdx = (engineIdx + 1) % Browser.ENG_NAMES.length;
                Browser.setEngine(this, engineIdx);
                Toast.makeText(this, "搜索引擎：" + Browser.ENG_NAMES[engineIdx], Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void showMenu() {
        if (menuGrid == null || menuGrid.getVisibility() == View.VISIBLE) return;
        menuGrid.setVisibility(View.VISIBLE);
        Animation maskIn = new AlphaAnimation(0f, 1f);
        maskIn.setDuration(140);
        menuGrid.startAnimation(maskIn);
        int[] p = new int[2];
        menuPanel.getLocationOnScreen(p);
        final int ox = p[0], oy = p[1];
        int idx = 0;
        for (int r = 0; r < menuPanel.getChildCount(); r++) {
            LinearLayout row = (LinearLayout) menuPanel.getChildAt(r);
            for (int c = 0; c < row.getChildCount(); c++) {
                final View tile = row.getChildAt(c);
                int[] tp = new int[2];
                tile.getLocationOnScreen(tp);
                final int dx = ox - (tp[0] + tile.getWidth() / 2);
                final int dy = oy - (tp[1] + tile.getHeight() / 2);
                tile.setVisibility(View.INVISIBLE);
                final int delay = idx * 45;
                menuPanel.postDelayed(new Runnable() {
                    @Override public void run() {
                        tile.setVisibility(View.VISIBLE);
                        AnimationSet st = new AnimationSet(false);
                        TranslateAnimation tr = new TranslateAnimation(dx, 0, dy, 0);
                        tr.setDuration(360);
                        tr.setInterpolator(new DecelerateInterpolator());
                        ScaleAnimation sc = new ScaleAnimation(0.1f, 1f, 0.16f, 1f,
                                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                                ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
                        sc.setDuration(380);
                        sc.setInterpolator(new OvershootInterpolator(1.6f));
                        AlphaAnimation al = new AlphaAnimation(0f, 1f);
                        al.setDuration(260);
                        st.addAnimation(tr);
                        st.addAnimation(sc);
                        st.addAnimation(al);
                        tile.startAnimation(st);
                    }
                }, delay);
                idx++;
            }
        }
    }

    private void hideMenu() {
        if (menuGrid == null || menuGrid.getVisibility() != View.VISIBLE) return;
        int[] p = new int[2];
        menuPanel.getLocationOnScreen(p);
        final int ox = p[0], oy = p[1];
        int n = 0;
        for (int r = 0; r < menuPanel.getChildCount(); r++)
            n += ((LinearLayout) menuPanel.getChildAt(r)).getChildCount();
        int order = 0;
        for (int r = menuPanel.getChildCount() - 1; r >= 0; r--) {
            LinearLayout row = (LinearLayout) menuPanel.getChildAt(r);
            for (int c = row.getChildCount() - 1; c >= 0; c--) {
                final View tile = row.getChildAt(c);
                int[] tp = new int[2];
                tile.getLocationOnScreen(tp);
                final int dx = ox - (tp[0] + tile.getWidth() / 2);
                final int dy = oy - (tp[1] + tile.getHeight() / 2);
                final int delay = order * 28;
                order++;
                menuPanel.postDelayed(new Runnable() {
                    @Override public void run() {
                        AnimationSet st = new AnimationSet(false);
                        TranslateAnimation tr = new TranslateAnimation(0, dx, 0, dy);
                        tr.setDuration(280);
                        tr.setInterpolator(new AccelerateInterpolator());
                        ScaleAnimation sc = new ScaleAnimation(1f, 0.1f, 1f, 0.14f,
                                ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                                ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
                        sc.setDuration(300);
                        sc.setInterpolator(new AccelerateInterpolator());
                        AlphaAnimation al = new AlphaAnimation(1f, 0f);
                        al.setDuration(200);
                        st.addAnimation(tr);
                        st.addAnimation(sc);
                        st.addAnimation(al);
                        tile.startAnimation(st);
                        tile.setVisibility(View.INVISIBLE);
                    }
                }, delay);
            }
        }
        Animation mo = new AlphaAnimation(1f, 0f);
        mo.setDuration(260);
        menuGrid.startAnimation(mo);
        int total = (n - 1) * 28 + 280;
        menuGrid.postDelayed(new Runnable() {
            @Override public void run() { menuGrid.setVisibility(View.GONE); }
        }, total);
    }

    // ---------- 下载 ----------
    private void startDownload(String url, String mime) {
        String nm = "file.bin";
        try {
            String last = Uri.parse(url).getLastPathSegment();
            if (last != null && last.length() > 1) {
                try { last = URLDecoder.decode(last, "UTF-8"); } catch (Exception e) { }
                if (!last.isEmpty()) nm = last;
            }
        } catch (Exception e) { }
        if (nm.length() > 40) nm = nm.substring(0, 40);
        final String name = nm;
        final File dir = new File(getFilesDir(), "downloads");
        if (!dir.exists()) dir.mkdirs();
        final File dest = new File(dir, name);
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    java.net.URL u = new java.net.URL(url);
                    InputStream in = u.openStream();
                    FileOutputStream out = new FileOutputStream(dest);
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    in.close();
                    out.close();
                    Browser.addDownload(MainActivity.this, name, url, dest.getAbsolutePath(), System.currentTimeMillis());
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            Toast.makeText(MainActivity.this, "已下载: " + name, Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            Toast.makeText(MainActivity.this, "下载失败", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }

    @Override
    public void onBackPressed() {
        if (tabs.size() > 1) { closeTab(cur); return; }
        Tab t = tabs.get(0);
        if (t.wv.canGoBack()) t.wv.goBack();
        else finish();
    }
}
