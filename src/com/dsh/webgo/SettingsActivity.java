package com.dsh.webgo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;

public class SettingsActivity extends Activity {

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        final int pad = Browser.dp(this, 8);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Browser.backdrop(this));
        root.setPadding(pad, pad, pad, pad);

        // 顶栏
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        Browser.applyGlass(top, Browser.dp(this, 16), Browser.glass1(this), Browser.glass2(this),
                Browser.stroke(this), Browser.dp(this, 1));
        int p = Browser.dp(this, 8);
        top.setPadding(p, p, p, p);
        Button b = glassButton("\u2190");
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        top.addView(b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView tv = new TextView(this);
        tv.setText("设置");
        tv.setTextColor(Browser.text(this));
        tv.setTextSize(18f);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tl.leftMargin = Browser.dp(this, 8);
        tl.gravity = Gravity.CENTER_VERTICAL;
        top.addView(tv, tl);
        root.addView(top);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int bp = Browser.dp(this, 10);
        body.setPadding(0, bp, 0, bp);
        sv.addView(body, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 搜索引擎
        final TextView engVal = new TextView(this);
        engVal.setText(Browser.ENG_NAMES[Browser.engine(this)]);
        engVal.setTextColor(Browser.accent(this));
        engVal.setTextSize(14f);
        View engRow = cardRow("默认搜索引擎", engVal, body);
        final int[] ei = { Browser.engine(this) };
        engRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle("搜索引擎")
                        .setItems(Browser.ENG_NAMES, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                ei[0] = w;
                                Browser.setEngine(SettingsActivity.this, w);
                                engVal.setText(Browser.ENG_NAMES[w]);
                            }
                        }).show();
            }
        });

        // 默认首页
        EditText home = new EditText(this);
        home.setText(Browser.home(this));
        home.setSingleLine(true);
        home.setTextColor(Browser.text(this));
        home.setHintTextColor(Browser.textDim(this));
        LinearLayout homeCard = cardBlock(body);
        homeCard.addView(label("默认首页"));
        homeCard.addView(home, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        Button save = glassButton("保存首页");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Browser.setHome(SettingsActivity.this, home.getText().toString().trim());
                Toast.makeText(SettingsActivity.this, "已保存", Toast.LENGTH_SHORT).show();
            }
        });
        homeCard.addView(save, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 字体
        final TextView fzVal = new TextView(this);
        fzVal.setText(Browser.fontSize(this) + "%");
        fzVal.setTextColor(Browser.textDim(this));
        fzVal.setTextSize(13f);
        LinearLayout fzCard = cardBlock(body);
        fzCard.addView(label("字体大小（" + fzVal.getText() + ")"));
        SeekBar sb = new SeekBar(this);
        sb.setMax(150); // 50..200
        sb.setProgress(Browser.fontSize(this) - 50);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seek, int pr, boolean u) {
                int pct = 50 + pr;
                Browser.setFontSize(SettingsActivity.this, pct);
                fzVal.setText(pct + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar seek) { }
            @Override public void onStopTrackingTouch(SeekBar seek) { }
        });
        fzCard.addView(sb, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 无痕
        LinearLayout incCard = cardBlock(body);
        incCard.addView(label("无痕模式"));
        CheckBox inc = new CheckBox(this);
        inc.setText(Browser.incognito(this) ? "已开启" : "已关闭");
        inc.setTextColor(Browser.text(this));
        inc.setChecked(Browser.incognito(this));
        inc.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton cb, boolean ck) {
                Browser.setIncognito(SettingsActivity.this, ck);
                inc.setText(ck ? "已开启" : "已关闭");
            }
        });
        incCard.addView(inc, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 外观
        LinearLayout apCard = cardBlock(body);
        apCard.addView(label("外观"));
        final CheckBox dark = new CheckBox(this);
        dark.setText(Browser.isDark(this) ? "深色模式（已开启）" : "深色模式（已关闭）");
        dark.setTextColor(Browser.text(this));
        dark.setChecked(Browser.isDark(this));
        dark.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton cb, boolean ck) {
                Browser.setDark(SettingsActivity.this, ck);
                dark.setText(ck ? "深色模式（已开启）" : "深色模式（已关闭）");
                recreate();
            }
        });
        apCard.addView(dark, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final CheckBox advCb = new CheckBox(this);
        advCb.setText(Browser.adv(this) ? "进阶毛玻璃（真·高斯模糊，已开启）" : "进阶毛玻璃（已关闭）");
        advCb.setTextColor(Browser.text(this));
        advCb.setChecked(Browser.adv(this));
        advCb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton cb, boolean ck) {
                Browser.setAdv(SettingsActivity.this, ck);
                advCb.setText(ck ? "进阶毛玻璃（真·高斯模糊，已开启）" : "进阶毛玻璃（已关闭）");
                recreate();
            }
        });
        apCard.addView(advCb, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 清除数据
        LinearLayout clrCard = cardBlock(body);
        clrCard.addView(label("清除数据"));
        LinearLayout clrRow = new LinearLayout(this);
        clrRow.setOrientation(LinearLayout.HORIZONTAL);
        clrCard.addView(clrRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        clrRow.addView(glassBtn("历史", new Runnable() {
            @Override public void run() { Browser.save(SettingsActivity.this, "history.json", new JSONArray()); }
        }));
        clrRow.addView(glassBtn("书签", new Runnable() {
            @Override public void run() { Browser.save(SettingsActivity.this, "bookmarks.json", new JSONArray()); }
        }));
        clrRow.addView(glassBtn("下载", new Runnable() {
            @Override public void run() { Browser.save(SettingsActivity.this, "downloads.json", new JSONArray()); }
        }));
        clrRow.addView(glassBtn("全部", new Runnable() {
            @Override public void run() {
                Browser.clearAllData(SettingsActivity.this);
                Toast.makeText(SettingsActivity.this, "已清除全部数据", Toast.LENGTH_SHORT).show();
            }
        }));

        // 缓存
        LinearLayout cacheCard = cardBlock(body);
        cacheCard.addView(label("缓存"));
        cacheCard.addView(glassBtn("清理缓存", new Runnable() {
            @Override public void run() {
                long freed = Browser.clearCache(SettingsActivity.this);
                String s = freed > 1024 * 1024 ? (freed / (1024 * 1024)) + " MB"
                        : freed > 1024 ? (freed / 1024) + " KB" : freed + " B";
                Toast.makeText(SettingsActivity.this, "已清理缓存 " + s, Toast.LENGTH_SHORT).show();
            }
        }), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 关于
        LinearLayout abCard = cardBlock(body);
        abCard.addView(label("关于"));
        TextView ab = new TextView(this);
        ab.setText("WebGo · 液态玻璃浏览器\n本地构建 · Android 10+ · 5 引擎 · 标签 ≤ 4");
        ab.setTextColor(Browser.textDim(this));
        ab.setTextSize(12f);
        abCard.addView(ab, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private View cardRow(String title, TextView value, LinearLayout body) {
        LinearLayout card = cardBlock(body);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = label(title);
        row.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(value, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private LinearLayout cardBlock(LinearLayout body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        Browser.applyGlass(card, Browser.dp(this, 18), Browser.glass1(this), Browser.glass2(this),
                Browser.stroke(this), Browser.dp(this, 1));
        int px = Browser.dp(this, 14);
        card.setPadding(px, px, px, px);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Browser.dp(this, 8);
        body.addView(card, lp);
        return card;
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Browser.text(this));
        t.setTextSize(14f);
        t.setPadding(0, Browser.dp(this, 2), 0, Browser.dp(this, 6));
        return t;
    }

    private Button glassButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Browser.text(this));
        b.setMinWidth(Browser.dp(this, 44));
        b.setMinHeight(Browser.dp(this, 40));
        Browser.applyGlass(b, Browser.dp(this, 14), Browser.chipFill(this), Browser.chipFill(this),
                Browser.stroke(this), Browser.dp(this, 1));
        return b;
    }

    private Button glassBtn(final String text, final Runnable r) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Browser.text(this));
        b.setMinWidth(Browser.dp(this, 56));
        b.setMinHeight(Browser.dp(this, 40));
        Browser.applyGlass(b, Browser.dp(this, 14), Browser.chipFill(this), Browser.chipFill(this),
                Browser.stroke(this), Browser.dp(this, 1));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { r.run(); }
        });
        return b;
    }
}
