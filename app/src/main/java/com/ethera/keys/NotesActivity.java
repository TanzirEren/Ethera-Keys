package com.ethera.keys;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class NotesActivity extends BaseActivity {
    private LinearLayout list;
    private String query = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setupPage("Notes", true);
        LinearLayout bar = Ui.row(this);
        EditText search = new EditText(this);
        search.setHint("Search notes");
        search.setHintTextColor(t.sub);
        search.setTextColor(t.text);
        search.setSingleLine(true);
        search.setBackground(Ui.bg(this, t.card, 14));
        search.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b2, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b2, int c) { }
            @Override public void afterTextChanged(Editable e) { query = e.toString().toLowerCase(); render(); }
        });
        bar.addView(search, Ui.weight(1));
        TextView add = Ui.chip(this, "+ New", t.accent, 0xFFFFFFFF);
        add.setOnClickListener(v -> edit(null));
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(this, 8);
        bar.addView(add, lp);
        body.addView(bar);
        TextView ex = Ui.chip(this, "Share all", t.card, t.text);
        LinearLayout.LayoutParams el = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        el.topMargin = Ui.dp(this, 8);
        ex.setOnClickListener(v -> shareAll());
        body.addView(ex, el);
        list = Ui.col(this);
        body.addView(list);
        body.addView(hint("Tip: tap the note icon at the bottom-right of the keyboard to write notes anywhere. Long-press it for a new note."));
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        list.removeAllViews();
        List<Store.Item> items = Store.items(this, Store.NOTES);
        int shown = 0;
        for (final Store.Item it : items) {
            if (!query.isEmpty() && !it.text.toLowerCase().contains(query)) continue;
            shown++;
            LinearLayout c = Ui.col(this);
            c.setBackground(Ui.bg(this, t.card, 16));
            c.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 8));
            TextView tx = Ui.tv(this, it.text, 15, t.text, false);
            tx.setMaxLines(6);
            tx.setEllipsize(android.text.TextUtils.TruncateAt.END);
            c.addView(tx);
            LinearLayout r = Ui.row(this);
            r.addView(Ui.tv(this, DateUtils.getRelativeTimeSpanString(it.ts).toString(), 11.5f, t.sub, false), Ui.weight(1));
            r.addView(btn(R.drawable.ic_copy, t.text, () -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("note", it.text));
                Ui.toast(this, "Copied");
            }));
            r.addView(btn(R.drawable.ic_pin, it.pinned ? t.accent : t.sub, () -> {
                List<Store.Item> l = Store.items(this, Store.NOTES);
                for (Store.Item x : l) if (x.id == it.id) x.pinned = !x.pinned;
                Store.saveItems(this, Store.NOTES, l);
                render();
            }));
            r.addView(btn(R.drawable.ic_edit, t.text, () -> edit(it)));
            r.addView(btn(R.drawable.ic_trash, 0xFFFF5470, () -> Ui.confirm(this, "Delete note?", "This cannot be undone.", () -> {
                List<Store.Item> l = Store.items(this, Store.NOTES);
                for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id == it.id) l.remove(i);
                Store.saveItems(this, Store.NOTES, l);
                render();
            })));
            c.addView(r);
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 10);
            list.addView(c, lp);
        }
        if (shown == 0) list.addView(emptyState(items.isEmpty() ? "No notes yet.\nTap + New to write one." : "No matching notes."));
    }

    private ImageView btn(int res, int color, Runnable r) {
        ImageView v = Ui.icon(this, res, color, 20);
        v.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        v.setLayoutParams(Ui.lp(Ui.dp(this, 38), Ui.dp(this, 38)));
        v.setOnClickListener(x -> r.run());
        return v;
    }

    private void edit(final Store.Item it) {
        Ui.input(this, it == null ? "New note" : "Edit note", it == null ? "" : it.text, true, text -> {
            text = text.trim();
            if (text.isEmpty()) return;
            if (Prefs.get(this).b("shield") && SensitiveFilter.isSensitive(text)) {
                Ui.toast(this, "Privacy Shield: this note was not saved");
                return;
            }
            List<Store.Item> l = Store.items(this, Store.NOTES);
            boolean found = false;
            for (Store.Item x : l) if (it != null && x.id == it.id) { x.text = text; x.ts = System.currentTimeMillis(); found = true; }
            if (!found) {
                Store.Item n = new Store.Item();
                n.id = System.currentTimeMillis();
                n.ts = n.id;
                n.text = text;
                l.add(n);
            }
            Store.saveItems(this, Store.NOTES, l);
            render();
        });
    }

    private void shareAll() {
        StringBuilder sb = new StringBuilder();
        for (Store.Item it : Store.items(this, Store.NOTES)) sb.append(it.text).append("\n\n— — —\n\n");
        if (sb.length() == 0) { Ui.toast(this, "Nothing to share"); return; }
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(i, "Share notes"));
    }
}
