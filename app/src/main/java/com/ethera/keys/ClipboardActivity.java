package com.ethera.keys;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class ClipboardActivity extends BaseActivity {
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setupPage("Clipboard", true);
        LinearLayout s = Ui.section(this, t, body, null);
        s.addView(Ui.toggle(this, t, "Clipboard history", "Saved only on this device", "clip_on", null));
        s.addView(Ui.action(this, t, "Save current clipboard", null, R.drawable.ic_plus, false, this::saveCurrent));
        s.addView(Ui.action(this, t, "Clear unpinned", null, R.drawable.ic_trash, true, () -> {
            List<Store.Item> keep = new ArrayList<>();
            for (Store.Item it : Store.items(this, Store.CLIPS)) if (it.pinned) keep.add(it);
            Store.saveItems(this, Store.CLIPS, keep);
            render();
        }));
        list = Ui.col(this);
        body.addView(list);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void saveCurrent() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        ClipData d = cm.getPrimaryClip();
        if (d == null || d.getItemCount() == 0) { Ui.toast(this, "Clipboard is empty"); return; }
        CharSequence cs = d.getItemAt(0).coerceToText(this);
        String text = cs == null ? "" : cs.toString().trim();
        if (text.isEmpty()) return;
        if (Prefs.get(this).b("shield") && SensitiveFilter.isSensitive(text)) {
            Ui.toast(this, "Privacy Shield: not saved");
            return;
        }
        List<Store.Item> l = Store.items(this, Store.CLIPS);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).text.equals(text)) l.remove(i);
        Store.Item n = new Store.Item();
        n.id = System.currentTimeMillis();
        n.ts = n.id;
        n.text = text;
        l.add(n);
        Store.saveItems(this, Store.CLIPS, l);
        render();
    }

    private void render() {
        list.removeAllViews();
        List<Store.Item> items = Store.items(this, Store.CLIPS);
        if (items.isEmpty()) { list.addView(emptyState("Nothing copied yet.\nText you copy appears here.")); return; }
        for (final Store.Item it : items) {
            LinearLayout c = Ui.row(this);
            c.setBackground(Ui.bg(this, t.card, 16));
            c.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
            LinearLayout left = Ui.col(this);
            TextView tx = Ui.tv(this, it.text, 14.5f, t.text, false);
            tx.setMaxLines(3);
            tx.setEllipsize(android.text.TextUtils.TruncateAt.END);
            left.addView(tx);
            left.addView(Ui.tv(this, DateUtils.getRelativeTimeSpanString(it.ts).toString(), 11, t.sub, false));
            c.addView(left, Ui.weight(1));
            c.addView(btn(R.drawable.ic_copy, t.text, () -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("clip", it.text));
                Ui.toast(this, "Copied");
            }));
            c.addView(btn(R.drawable.ic_pin, it.pinned ? t.accent : t.sub, () -> {
                List<Store.Item> l = Store.items(this, Store.CLIPS);
                for (Store.Item x : l) if (x.id == it.id) x.pinned = !x.pinned;
                Store.saveItems(this, Store.CLIPS, l);
                render();
            }));
            c.addView(btn(R.drawable.ic_trash, 0xFFFF5470, () -> {
                List<Store.Item> l = Store.items(this, Store.CLIPS);
                for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id == it.id) l.remove(i);
                Store.saveItems(this, Store.CLIPS, l);
                render();
            }));
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 10);
            list.addView(c, lp);
        }
    }

    private ImageView btn(int res, int color, Runnable r) {
        ImageView v = Ui.icon(this, res, color, 20);
        v.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        v.setLayoutParams(Ui.lp(Ui.dp(this, 38), Ui.dp(this, 38)));
        v.setOnClickListener(x -> r.run());
        return v;
    }
}
