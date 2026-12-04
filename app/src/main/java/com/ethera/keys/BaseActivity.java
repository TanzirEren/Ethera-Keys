package com.ethera.keys;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Base screen: themed top bar + scrolling body. */
public abstract class BaseActivity extends Activity {
    protected AppTheme t;
    protected LinearLayout body;
    private String themeId;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        t = AppTheme.current(this);
        themeId = t.id;
        getWindow().setStatusBarColor(t.bg);
        getWindow().setNavigationBarColor(t.bg);
        int flags = 0;
        if (t.isLight()) flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.get(this).s("app_theme").equals(themeId)) recreate();
    }

    protected void setupPage(String title, boolean back) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(t.bg);
        if (title != null) {
            LinearLayout bar = Ui.row(this);
            bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 10));
            if (back) {
                ImageView bk = Ui.icon(this, R.drawable.ic_arrow_left, t.text, 24);
                bk.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
                bk.setOnClickListener(v -> finish());
                LinearLayout.LayoutParams p = Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36));
                p.rightMargin = Ui.dp(this, 8);
                bar.addView(bk, p);
            }
            bar.addView(Ui.tv(this, title, 22, t.text, true));
            root.addView(bar);
        }
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        body = Ui.col(this);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 32));
        sv.addView(body, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    protected void spacer(int dp) {
        body.addView(new View(this), Ui.lp(1, Ui.dp(this, dp)));
    }

    protected TextView hint(String s) {
        TextView v = Ui.tv(this, s, 12.5f, t.sub, false);
        v.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        return v;
    }

    protected View emptyState(String msg) {
        TextView v = Ui.tv(this, msg, 14, t.sub, false);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, Ui.dp(this, 36), 0, Ui.dp(this, 36));
        return v;
    }
}
