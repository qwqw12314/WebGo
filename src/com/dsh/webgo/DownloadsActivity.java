package com.dsh.webgo;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DownloadsActivity extends Activity {

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Browser.backdrop(this));
        int pad = Browser.dp(this, 8);
        root.setPadding(pad, pad, pad, pad);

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
        tv.setText("下载");
        tv.setTextColor(Browser.text(this));
        tv.setTextSize(18f);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tl.leftMargin = Browser.dp(this, 8);
        tl.gravity = Gravity.CENTER_VERTICAL;
        top.addView(tv, tl);
        root.addView(top);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(list, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        render();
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

    private void render() {
        list.removeAllViews();
        final JSONArray arr = Browser.load(this, "downloads.json");
        if (arr.length() == 0) {
            TextView e = new TextView(this);
            e.setText("暂无下载。网页里的下载链接会保存到此处。");
            e.setTextColor(Browser.textDim(this));
            e.setPadding(Browser.dp(this, 8), Browser.dp(this, 12), Browser.dp(this, 8), Browser.dp(this, 8));
            list.addView(e);
            return;
        }
        SimpleDateFormat f = new SimpleDateFormat("MM-dd HH:mm", Locale.US);
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String n = o.optString("n");
            final String p = o.optString("p");
            final long ts = o.optLong("ts");

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            Browser.applyGlass(row, Browser.dp(this, 16), Browser.chipFill(this), Browser.chipFill(this),
                    Browser.stroke(this), Browser.dp(this, 1));
            int px = Browser.dp(this, 10);
            row.setPadding(px, px, px, px);

            LinearLayout tv = new LinearLayout(this);
            tv.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(n);
            name.setTextColor(Browser.text(this));
            name.setTextSize(14f);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            TextView meta = new TextView(this);
            meta.setText(ts > 0 ? f.format(new Date(ts)) : "");
            meta.setTextColor(Browser.textDim(this));
            meta.setTextSize(11f);
            tv.addView(name);
            tv.addView(meta);

            final int idx = i;
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    openFile(n, p);
                }
            });
            Button del = glassButton("\u2715");
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { new File(p).delete(); } catch (Exception e) { }
                    arr.remove(idx);
                    Browser.save(DownloadsActivity.this, "downloads.json", arr);
                    render();
                }
            });

            LinearLayout.LayoutParams tvlp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tvlp.rightMargin = Browser.dp(this, 8);
            row.addView(tv, tvlp);
            row.addView(del, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rl.bottomMargin = Browser.dp(this, 6);
            list.addView(row, rl);
        }
    }

    private void openFile(String n, String p) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.fromFile(new File(p))));
        } catch (Exception e) {
            Toast.makeText(this, "已存到 App 目录：\n" + p, Toast.LENGTH_LONG).show();
        }
    }
}
