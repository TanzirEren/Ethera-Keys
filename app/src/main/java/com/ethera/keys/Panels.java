package com.ethera.keys;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** In-keyboard panels: emoji, clipboard, notes, quick phrases, text tools, quick settings. */
final class Panels {
    private Panels() {}

    private static int dp(Context c, float v) { return Ui.dp(c, v); }

    private static LinearLayout shell(EtheraIME ime, int h) {
        LinearLayout r = new LinearLayout(ime);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setBackgroundColor(KeyboardTheme.blend(ime.theme.bg1, ime.theme.bg2, 0.5f));
        r.setLayoutParams(new FrameLayout.LayoutParams(-1, h));
        return r;
    }

    private static int fg(EtheraIME ime) { return ime.theme.stripText; }
    private static int chipBg(EtheraIME ime) { return KeyboardTheme.blend(ime.theme.strip, ime.theme.stripText, 0.12f); }

    private static TextView label(EtheraIME ime, String s, float sp) {
        TextView t = new TextView(ime);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(fg(ime));
        return t;
    }

    private static ImageView iconBtn(EtheraIME ime, int res, int color, Runnable r) {
        ImageView v = new ImageView(ime);
        v.setImageResource(res);
        v.setColorFilter(color);
        v.setPadding(dp(ime, 10), dp(ime, 8), dp(ime, 10), dp(ime, 8));
        v.setOnClickListener(x -> r.run());
        return v;
    }

    private static void repeatOnHold(View v, Runnable r) {
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable[] loop = new Runnable[1];
        loop[0] = () -> { r.run(); h.postDelayed(loop[0], 55); };
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: r.run(); h.postDelayed(loop[0], 380); return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: h.removeCallbacks(loop[0]); return true;
            }
            return true;
        });
    }

    private static LinearLayout header(EtheraIME ime, String title, int iconRes, Runnable... extra) {
        LinearLayout hd = new LinearLayout(ime);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.setPadding(dp(ime, 12), 0, dp(ime, 4), 0);
        ImageView ic = new ImageView(ime);
        ic.setImageResource(iconRes);
        ic.setColorFilter(ime.theme.accent);
        hd.addView(ic, new LinearLayout.LayoutParams(dp(ime, 18), dp(ime, 18)));
        TextView t = label(ime, "  " + title, 14);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        hd.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        return hd;
    }

    private static void bottomBar(EtheraIME ime, LinearLayout root, boolean withDelete) {
        LinearLayout b = new LinearLayout(ime);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(ime, 8), dp(ime, 3), dp(ime, 8), dp(ime, 3));
        TextView abc = label(ime, "ABC", 14);
        abc.setGravity(Gravity.CENTER);
        abc.setTypeface(abc.getTypeface(), android.graphics.Typeface.BOLD);
        abc.setBackground(Ui.bg(ime, ime.theme.special | 0xFF000000, 9));
        abc.setOnClickListener(v -> ime.closePanel());
        b.addView(abc, new LinearLayout.LayoutParams(dp(ime, 64), dp(ime, 34)));
        View sp = new View(ime);
        b.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        if (withDelete) {
            ImageView del = new ImageView(ime);
            del.setImageResource(R.drawable.ic_backspace);
            del.setColorFilter(fg(ime));
            del.setPadding(dp(ime, 12), dp(ime, 7), dp(ime, 12), dp(ime, 7));
            repeatOnHold(del, () -> ime.backspace(false));
            b.addView(del, new LinearLayout.LayoutParams(dp(ime, 52), dp(ime, 34)));
        }
        root.addView(b, new LinearLayout.LayoutParams(-1, dp(ime, 42)));
    }

    // =================================================================== EMOJI
    static View emoji(final EtheraIME ime, int h) {
        final LinearLayout root = shell(ime, h);
        final ScrollView sv = new ScrollView(ime);
        final LinearLayout grid = new LinearLayout(ime);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(ime, 6), dp(ime, 2), dp(ime, 6), dp(ime, 2));
        sv.addView(grid);

        final HorizontalScrollView tabsScroll = new HorizontalScrollView(ime);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        final LinearLayout tabs = new LinearLayout(ime);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        tabsScroll.addView(tabs);
        final TextView[] tabViews = new TextView[EmojiData.TAB_LABELS.length];
        final int[] sel = {ime.p.s("emoji_recent").isEmpty() ? 1 : 0};

        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            grid.removeAllViews();
            for (int i = 0; i < tabViews.length; i++)
                tabViews[i].setBackground(i == sel[0] ? Ui.bg(ime, ime.theme.accent, 10) : null);
            String data = sel[0] == 0 ? ime.p.s("emoji_recent") : EmojiData.CATS[sel[0]];
            if (data.trim().isEmpty()) {
                TextView e = label(ime, "No recent emoji yet", 13);
                e.setGravity(Gravity.CENTER);
                e.setPadding(0, dp(ime, 30), 0, 0);
                grid.addView(e);
                return;
            }
            boolean kao = sel[0] == EmojiData.CATS.length - 1;
            int cols = kao ? 3 : 8;
            String[] items = data.trim().split(" ");
            LinearLayout rowL = null;
            for (int i = 0; i < items.length; i++) {
                if (i % cols == 0) {
                    rowL = new LinearLayout(ime);
                    grid.addView(rowL, new LinearLayout.LayoutParams(-1, dp(ime, kao ? 38 : 40)));
                }
                final String it = items[i];
                TextView t = new TextView(ime);
                t.setText(it);
                t.setTextSize(kao ? 14 : 24);
                t.setTextColor(fg(ime));
                t.setGravity(Gravity.CENTER);
                t.setSingleLine(true);
                t.setOnClickListener(v -> ime.commitEmoji(it));
                rowL.addView(t, new LinearLayout.LayoutParams(0, -1, 1f));
            }
            if (rowL != null) {
                int rem = (cols - (items.length % cols)) % cols;
                for (int k = 0; k < rem; k++) rowL.addView(new View(ime), new LinearLayout.LayoutParams(0, -1, 1f));
            }
            sv.scrollTo(0, 0);
        };

        for (int i = 0; i < EmojiData.TAB_LABELS.length; i++) {
            final int idx = i;
            TextView t = new TextView(ime);
            t.setText(EmojiData.TAB_LABELS[i]);
            t.setTextSize(i == EmojiData.TAB_LABELS.length - 1 ? 13 : 18);
            t.setTextColor(fg(ime));
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v -> { sel[0] = idx; fill[0].run(); });
            tabViews[i] = t;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ime, 40), dp(ime, 32));
            lp.setMargins(dp(ime, 2), 0, dp(ime, 2), 0);
            tabs.addView(t, lp);
        }
        root.addView(tabsScroll, new LinearLayout.LayoutParams(-1, dp(ime, 38)));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        bottomBar(ime, root, true);
        fill[0].run();
        return root;
    }

    // =================================================================== ITEM LISTS (clipboard / notes)
    private interface RowBuilder { void build(LinearLayout row, Store.Item it, Runnable refresh); }

    private static View itemList(EtheraIME ime, int h, String title, int icon, String file, String empty, boolean notes) {
        final LinearLayout root = shell(ime, h);
        LinearLayout hd = header(ime, title, icon);
        if (notes) {
            hd.addView(iconBtn(ime, R.drawable.ic_plus, ime.theme.accent, ime::startNewNote), new LinearLayout.LayoutParams(dp(ime, 42), dp(ime, 38)));
            hd.addView(iconBtn(ime, R.drawable.ic_note, fg(ime), () -> {
                android.content.Intent i = new android.content.Intent(ime, NotesActivity.class);
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                ime.startActivity(i);
            }), new LinearLayout.LayoutParams(dp(ime, 42), dp(ime, 38)));
        } else {
            hd.addView(iconBtn(ime, R.drawable.ic_trash, fg(ime), () -> {
                List<Store.Item> l = Store.items(ime, file), keep = new ArrayList<>();
                for (Store.Item it : l) if (it.pinned) keep.add(it);
                Store.saveItems(ime, file, keep);
                ime.openPanel("clip");
            }), new LinearLayout.LayoutParams(dp(ime, 42), dp(ime, 38)));
        }
        root.addView(hd, new LinearLayout.LayoutParams(-1, dp(ime, 40)));
        ScrollView sv = new ScrollView(ime);
        LinearLayout list = new LinearLayout(ime);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(ime, 8), 0, dp(ime, 8), dp(ime, 4));
        sv.addView(list);
        List<Store.Item> items = Store.items(ime, file);
        if (items.isEmpty()) {
            TextView e = label(ime, empty, 13);
            e.setGravity(Gravity.CENTER);
            e.setAlpha(0.7f);
            e.setPadding(dp(ime, 20), dp(ime, 30), dp(ime, 20), 0);
            list.addView(e);
        }
        for (final Store.Item it : items) {
            LinearLayout row = new LinearLayout(ime);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.bg(ime, chipBg(ime), 12));
            row.setPadding(dp(ime, 12), dp(ime, 6), dp(ime, 4), dp(ime, 6));
            TextView t = label(ime, it.text, 14);
            t.setMaxLines(2);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            row.setOnClickListener(v -> ime.pasteText(it.text));
            final String panel = notes ? "notes" : "clip";
            row.addView(iconBtn(ime, R.drawable.ic_pin, it.pinned ? ime.theme.accent : (fg(ime) & 0x00FFFFFF) | 0x66000000, () -> {
                List<Store.Item> l = Store.items(ime, file);
                for (Store.Item x : l) if (x.id == it.id) x.pinned = !x.pinned;
                Store.saveItems(ime, file, l);
                ime.openPanel(panel);
            }), new LinearLayout.LayoutParams(dp(ime, 36), dp(ime, 34)));
            if (notes) row.addView(iconBtn(ime, R.drawable.ic_edit, fg(ime), () -> ime.editNote(it)), new LinearLayout.LayoutParams(dp(ime, 36), dp(ime, 34)));
            row.addView(iconBtn(ime, R.drawable.ic_trash, 0xFFFF6B81, () -> {
                List<Store.Item> l = Store.items(ime, file);
                for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id == it.id) l.remove(i);
                Store.saveItems(ime, file, l);
                ime.openPanel(panel);
            }), new LinearLayout.LayoutParams(dp(ime, 36), dp(ime, 34)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(ime, 5);
            list.addView(row, lp);
        }
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        bottomBar(ime, root, false);
        return root;
    }

    static View clipboard(EtheraIME ime, int h) {
        return itemList(ime, h, "Clipboard", R.drawable.ic_clipboard, Store.CLIPS,
                ime.p.b("clip_on") ? "Copied text shows up here.\nTap an item to paste it." : "Clipboard history is turned off in settings.", false);
    }

    static View notes(EtheraIME ime, int h) {
        return itemList(ime, h, "Quick Notes", R.drawable.ic_note, Store.NOTES,
                "No notes yet.\nTap + to write or paste one, then reuse it anytime.", true);
    }

    // =================================================================== PHRASES
    static View phrases(final EtheraIME ime, int h) {
        LinearLayout root = shell(ime, h);
        root.addView(header(ime, "Quick Phrases", R.drawable.ic_zap), new LinearLayout.LayoutParams(-1, dp(ime, 40)));
        ScrollView sv = new ScrollView(ime);
        LinearLayout list = new LinearLayout(ime);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(ime, 8), 0, dp(ime, 8), dp(ime, 4));
        sv.addView(list);
        Map<String, String> m = Store.shortcuts(ime);
        if (m.isEmpty()) {
            TextView e = label(ime, "No phrases yet. Add some in the app.", 13);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, dp(ime, 30), 0, 0);
            list.addView(e);
        }
        for (final Map.Entry<String, String> e : m.entrySet()) {
            LinearLayout row = new LinearLayout(ime);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.bg(ime, chipBg(ime), 12));
            row.setPadding(dp(ime, 12), dp(ime, 8), dp(ime, 12), dp(ime, 8));
            TextView k = label(ime, e.getKey(), 13);
            k.setTextColor(ime.theme.accent);
            k.setTypeface(k.getTypeface(), android.graphics.Typeface.BOLD);
            row.addView(k, new LinearLayout.LayoutParams(dp(ime, 60), -2));
            TextView v = label(ime, e.getValue(), 14);
            v.setSingleLine(true);
            v.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
            row.setOnClickListener(x -> ime.pasteText(e.getValue()));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(ime, 5);
            list.addView(row, lp);
        }
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        bottomBar(ime, root, false);
        return root;
    }

    // =================================================================== EDIT TOOLS
    private static View tool(final EtheraIME ime, String text, int icon, Runnable r) {
        LinearLayout b = new LinearLayout(ime);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.bg(ime, chipBg(ime), 10));
        if (icon != 0) {
            ImageView iv = new ImageView(ime);
            iv.setImageResource(icon);
            iv.setColorFilter(fg(ime));
            b.addView(iv, new LinearLayout.LayoutParams(dp(ime, 20), dp(ime, 20)));
        }
        if (text != null) {
            TextView t = label(ime, text, icon != 0 ? 10.5f : 14);
            t.setGravity(Gravity.CENTER);
            b.addView(t);
        }
        b.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        lp.setMargins(dp(ime, 3), dp(ime, 3), dp(ime, 3), dp(ime, 3));
        b.setLayoutParams(lp);
        return b;
    }

    private static LinearLayout toolRow(EtheraIME ime) {
        LinearLayout r = new LinearLayout(ime);
        r.setPadding(dp(ime, 6), 0, dp(ime, 6), 0);
        return r;
    }

    static View edit(final EtheraIME ime, int h) {
        LinearLayout root = shell(ime, h);
        root.addView(header(ime, "Text tools", R.drawable.ic_cursor), new LinearLayout.LayoutParams(-1, dp(ime, 40)));
        final int meta = 0;
        LinearLayout r1 = toolRow(ime);
        r1.addView(tool(ime, "Select all", R.drawable.ic_select_all, () -> ime.contextAction(android.R.id.selectAll)));
        r1.addView(tool(ime, "Cut", R.drawable.ic_scissors, () -> ime.contextAction(android.R.id.cut)));
        r1.addView(tool(ime, "Copy", R.drawable.ic_copy, () -> ime.contextAction(android.R.id.copy)));
        r1.addView(tool(ime, "Paste", R.drawable.ic_clipboard, () -> ime.contextAction(android.R.id.paste)));
        root.addView(r1, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout r2 = toolRow(ime);
        r2.addView(tool(ime, null, R.drawable.ic_arrow_left, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_DPAD_LEFT, ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0)));
        r2.addView(tool(ime, null, R.drawable.ic_arrow_up, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_DPAD_UP, ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0)));
        r2.addView(tool(ime, null, R.drawable.ic_arrow_down, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_DPAD_DOWN, ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0)));
        r2.addView(tool(ime, null, R.drawable.ic_arrow_right, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_DPAD_RIGHT, ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0)));
        root.addView(r2, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout r3 = toolRow(ime);
        r3.addView(tool(ime, "Home", 0, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_MOVE_HOME, ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0)));
        r3.addView(tool(ime, "End", 0, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_MOVE_END, ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0)));
        r3.addView(tool(ime, "◀ Word", 0, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.META_CTRL_ON | (ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0))));
        r3.addView(tool(ime, "Word ▶", 0, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_DPAD_RIGHT, android.view.KeyEvent.META_CTRL_ON | (ime.selectMode ? android.view.KeyEvent.META_SHIFT_ON : 0))));
        root.addView(r3, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout r4 = toolRow(ime);
        r4.addView(tool(ime, "Undo", R.drawable.ic_undo, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_Z, android.view.KeyEvent.META_CTRL_ON)));
        r4.addView(tool(ime, "Redo", R.drawable.ic_redo, () -> ime.sendKey(android.view.KeyEvent.KEYCODE_Z, android.view.KeyEvent.META_CTRL_ON | android.view.KeyEvent.META_SHIFT_ON)));
        final View selTool = tool(ime, ime.selectMode ? "Select: ON" : "Select: OFF", R.drawable.ic_cursor, () -> { });
        selTool.setOnClickListener(v -> {
            ime.selectMode = !ime.selectMode;
            ((TextView) ((LinearLayout) selTool).getChildAt(1)).setText(ime.selectMode ? "Select: ON" : "Select: OFF");
            selTool.setBackground(Ui.bg(ime, ime.selectMode ? ime.theme.accent : chipBg(ime), 10));
        });
        if (ime.selectMode) selTool.setBackground(Ui.bg(ime, ime.theme.accent, 10));
        r4.addView(selTool);
        r4.addView(tool(ime, "Delete word", R.drawable.ic_backspace, ime::deleteWord));
        root.addView(r4, new LinearLayout.LayoutParams(-1, 0, 1f));
        bottomBar(ime, root, false);
        return root;
    }

    // =================================================================== QUICK SETTINGS
    static View quick(final EtheraIME ime, int h) {
        final Prefs p = ime.p;
        LinearLayout root = shell(ime, h);
        root.addView(header(ime, "Quick settings", R.drawable.ic_sliders), new LinearLayout.LayoutParams(-1, dp(ime, 40)));
        ScrollView sv = new ScrollView(ime);
        LinearLayout box = new LinearLayout(ime);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(ime, 10), 0, dp(ime, 10), dp(ime, 6));
        sv.addView(box);

        // themes
        box.addView(label(ime, "Theme", 12));
        HorizontalScrollView hs = new HorizontalScrollView(ime);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout tl = new LinearLayout(ime);
        hs.addView(tl);
        List<KeyboardTheme> all = new ArrayList<>(KeyboardTheme.presets());
        all.add(KeyboardTheme.custom(ime));
        for (final KeyboardTheme t : all) {
            boolean on = p.s("kbd_theme").equals(t.id);
            TextView c = new TextView(ime);
            c.setText(t.name);
            c.setTextSize(12.5f);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(ime, 12), dp(ime, 7), dp(ime, 12), dp(ime, 7));
            c.setTextColor(t.text | 0xFF000000);
            c.setBackground(Ui.outline(ime, KeyboardTheme.blend(t.bg1, t.bg2, 0.5f) | 0xFF000000, on ? ime.theme.accent : 0x33888888, 12, on ? 2.5f : 1));
            final String id = t.id;
            c.setOnClickListener(v -> { p.put("kbd_theme", id); ime.openPanel("quick"); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = dp(ime, 6);
            lp.topMargin = dp(ime, 4);
            lp.bottomMargin = dp(ime, 6);
            tl.addView(c, lp);
        }
        box.addView(hs);

        // toggles
        final String[][] toggles = {
                {"haptic", "Vibrate"}, {"sound", "Sound"}, {"number_row", "Number row"}, {"suggestions", "Suggest"},
                {"autocorrect", "Auto-correct"}, {"glide", "Glide typing"}, {"key_hints", "Key hints"}, {"popup", "Key preview"},
                {"clip_on", "Clipboard"}, {"incognito", "Incognito"}, {"auto_cap", "Auto-caps"}, {"personalize", "Learn my style"}
        };
        LinearLayout row = null;
        for (int i = 0; i < toggles.length; i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(ime);
                box.addView(row, new LinearLayout.LayoutParams(-1, dp(ime, 38)));
            }
            final String key = toggles[i][0];
            final TextView c = new TextView(ime);
            c.setText(toggles[i][1]);
            c.setTextSize(12.5f);
            c.setGravity(Gravity.CENTER);
            Runnable paint = () -> {
                boolean on = p.b(key);
                c.setBackground(Ui.bg(ime, on ? ime.theme.accent : chipBg(ime), 10));
                c.setTextColor(on ? ime.theme.accentText : fg(ime));
            };
            paint.run();
            c.setOnClickListener(v -> { p.put(key, !p.b(key)); paint.run(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
            lp.setMargins(dp(ime, 3), dp(ime, 3), dp(ime, 3), dp(ime, 3));
            row.addView(c, lp);
        }
        TextView ht = label(ime, "Keyboard height", 12);
        ht.setPadding(0, dp(ime, 8), 0, 0);
        box.addView(ht);
        SeekBar sb = Ui.seek(ime, AppTheme.byId("ethera_dark"), 70, p.i("kbd_height") - 70, v -> p.put("kbd_height", v + 70));
        sb.setProgressTintList(android.content.res.ColorStateList.valueOf(ime.theme.accent));
        sb.setThumbTintList(android.content.res.ColorStateList.valueOf(ime.theme.accent));
        box.addView(sb);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        bottomBar(ime, root, false);
        return root;
    }
}
