package com.ethera.keys;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Map;

public class ShortcutsActivity extends BaseActivity {
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setupPage("Quick phrases", true);
        body.addView(hint("Type a shortcut and press space: it expands to the full phrase. Phrases also appear in the keyboard's ⚡ panel."));
        TextView add = Ui.chip(this, "+ Add phrase", t.accent, 0xFFFFFFFF);
        add.setOnClickListener(v -> Ui.input(this, "Shortcut (e.g. omw)", "", false, key -> {
            final String k = key.trim().toLowerCase();
            if (k.isEmpty() || k.contains(" ")) { Ui.toast(this, "Shortcut must be one word"); return; }
            Ui.input(this, "Expands to", "", true, val -> {
                if (val.trim().isEmpty()) return;
                Map<String, String> m = Store.shortcuts(this);
                m.put(k, val.trim());
                save(m);
            });
        }));
        body.addView(add, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        list = Ui.col(this);
        body.addView(list);
        render();
    }

    private void save(Map<String, String> m) {
        Store.saveShortcuts(this, m);
        if (EtheraIME.instance != null) EtheraIME.instance.eng.reloadShortcuts();
        render();
    }

    private void render() {
        list.removeAllViews();
        Map<String, String> m = Store.shortcuts(this);
        if (m.isEmpty()) list.addView(emptyState("No phrases yet."));
        for (final Map.Entry<String, String> e : m.entrySet()) {
            LinearLayout c = Ui.row(this);
            c.setBackground(Ui.bg(this, t.card, 16));
            c.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12));
            TextView k = Ui.tv(this, e.getKey(), 15, t.accent, true);
            c.addView(k, Ui.lp(Ui.dp(this, 76), ViewGroup.LayoutParams.WRAP_CONTENT));
            c.addView(Ui.tv(this, e.getValue(), 14.5f, t.text, false), Ui.weight(1));
            ImageView del = Ui.icon(this, R.drawable.ic_trash, 0xFFFF5470, 20);
            del.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
            del.setLayoutParams(Ui.lp(Ui.dp(this, 38), Ui.dp(this, 38)));
            del.setOnClickListener(v -> {
                Map<String, String> mm = Store.shortcuts(this);
                mm.remove(e.getKey());
                save(mm);
            });
            c.addView(del);
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 10);
            list.addView(c, lp);
        }
    }
}
