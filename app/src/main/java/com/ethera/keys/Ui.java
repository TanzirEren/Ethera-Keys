package com.ethera.keys;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.function.IntConsumer;

/** Small UI toolkit used by every screen (code-built, theme aware). */
public final class Ui {
    private Ui() {}

    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    public static GradientDrawable bg(Context c, int color, float rDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, rDp));
        return g;
    }

    public static GradientDrawable outline(Context c, int fill, int stroke, float rDp, float strokeDp) {
        GradientDrawable g = bg(c, fill, rDp);
        g.setStroke(dp(c, strokeDp), stroke);
        return g;
    }

    public static TextView tv(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        return t;
    }

    public static ImageView icon(Context c, int res, int color, float sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(c.getDrawable(res).mutate());
        v.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        int s = dp(c, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return v;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    public static void toast(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); }

    public static View divider(Context c, AppTheme t) {
        View v = new View(c);
        v.setBackgroundColor((t.sub & 0x00FFFFFF) | 0x33000000);
        LinearLayout.LayoutParams p = lp(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        p.topMargin = dp(c, 4);
        p.bottomMargin = dp(c, 4);
        v.setLayoutParams(p);
        return v;
    }

    /** Section title + rounded card. Returns the card to add rows into. */
    public static LinearLayout section(Context c, AppTheme t, LinearLayout parent, String title) {
        if (title != null) {
            TextView h = tv(c, title.toUpperCase(), 11.5f, t.accent, true);
            h.setLetterSpacing(0.12f);
            LinearLayout.LayoutParams p = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.topMargin = dp(c, 16);
            p.bottomMargin = dp(c, 8);
            p.leftMargin = dp(c, 6);
            parent.addView(h, p);
        }
        LinearLayout card = col(c);
        card.setBackground(bg(c, t.card, 18));
        card.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        parent.addView(card, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private static ColorStateList thumb(AppTheme t) {
        return new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{t.accent, t.sub});
    }

    private static ColorStateList track(AppTheme t) {
        return new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{(t.accent & 0x00FFFFFF) | 0x66000000, (t.sub & 0x00FFFFFF) | 0x33000000});
    }

    public static View toggle(Context c, AppTheme t, String title, String sub, String key, Runnable after) {
        final Prefs p = Prefs.get(c);
        LinearLayout r = row(c);
        r.setPadding(0, dp(c, 8), 0, dp(c, 8));
        LinearLayout left = col(c);
        left.addView(tv(c, title, 15, t.text, false));
        if (sub != null) left.addView(tv(c, sub, 12, t.sub, false));
        r.addView(left, weight(1));
        final Switch sw = new Switch(c);
        sw.setChecked(p.b(key));
        sw.setThumbTintList(thumb(t));
        sw.setTrackTintList(track(t));
        sw.setOnCheckedChangeListener((b, v) -> { p.put(key, v); if (after != null) after.run(); });
        r.addView(sw);
        r.setOnClickListener(v -> sw.toggle());
        return r;
    }

    public static View slider(Context c, AppTheme t, String title, String key, int min, int max, String unit) {
        final Prefs p = Prefs.get(c);
        LinearLayout r = col(c);
        r.setPadding(0, dp(c, 8), 0, dp(c, 8));
        LinearLayout h = row(c);
        h.addView(tv(c, title, 15, t.text, false), weight(1));
        final TextView val = tv(c, p.i(key) + unit, 13, t.accent, true);
        h.addView(val);
        r.addView(h);
        SeekBar sb = new SeekBar(c);
        sb.setMax(max - min);
        sb.setProgress(p.i(key) - min);
        sb.setProgressTintList(ColorStateList.valueOf(t.accent));
        sb.setThumbTintList(ColorStateList.valueOf(t.accent));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int pr, boolean user) {
                val.setText((pr + min) + unit);
                if (user) p.put(key, pr + min);
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { p.put(key, s.getProgress() + min); }
        });
        r.addView(sb);
        return r;
    }

    public static SeekBar seek(Context c, AppTheme t, int max, int progress, IntConsumer cb) {
        SeekBar sb = new SeekBar(c);
        sb.setMax(max);
        sb.setProgress(progress);
        sb.setProgressTintList(ColorStateList.valueOf(t.accent));
        sb.setThumbTintList(ColorStateList.valueOf(t.accent));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int pr, boolean user) { if (user) cb.accept(pr); }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        return sb;
    }

    private static AlertDialog.Builder dlg(Context c) {
        return new AlertDialog.Builder(c, android.R.style.Theme_DeviceDefault_Dialog_Alert);
    }

    /** Choice row. Values stored as int when {@code ints} is true, otherwise as string. */
    public static View choice(Context c, AppTheme t, String title, String key, String[] labels, String[] values, boolean ints, Runnable after) {
        final Prefs p = Prefs.get(c);
        LinearLayout r = row(c);
        r.setPadding(0, dp(c, 10), 0, dp(c, 10));
        r.addView(tv(c, title, 15, t.text, false), weight(1));
        final TextView cur = tv(c, "", 13, t.accent, true);
        r.addView(cur);
        Runnable refresh = () -> {
            String now = ints ? String.valueOf(p.i(key)) : p.s(key);
            String lab = now;
            for (int i = 0; i < values.length; i++) if (values[i].equals(now)) lab = labels[i];
            cur.setText(lab + "  ›");
        };
        refresh.run();
        r.setOnClickListener(v -> {
            String now = ints ? String.valueOf(p.i(key)) : p.s(key);
            int sel = -1;
            for (int i = 0; i < values.length; i++) if (values[i].equals(now)) sel = i;
            dlg(c).setTitle(title).setSingleChoiceItems(labels, sel, (d, which) -> {
                if (ints) p.put(key, Integer.parseInt(values[which])); else p.put(key, values[which]);
                refresh.run();
                d.dismiss();
                if (after != null) after.run();
            }).show();
        });
        return r;
    }

    public static View action(Context c, AppTheme t, String title, String sub, int iconRes, boolean danger, Runnable run) {
        LinearLayout r = row(c);
        r.setPadding(0, dp(c, 10), 0, dp(c, 10));
        int col = danger ? 0xFFFF5470 : t.accent;
        if (iconRes != 0) {
            ImageView iv = icon(c, iconRes, col, 20);
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) iv.getLayoutParams();
            p.rightMargin = dp(c, 12);
            r.addView(iv);
        }
        LinearLayout left = col(c);
        left.addView(tv(c, title, 15, danger ? 0xFFFF5470 : t.text, false));
        if (sub != null) left.addView(tv(c, sub, 12, t.sub, false));
        r.addView(left, weight(1));
        r.setOnClickListener(v -> run.run());
        return r;
    }

    public static void confirm(Context c, String title, String msg, Runnable yes) {
        dlg(c).setTitle(title).setMessage(msg)
                .setPositiveButton("Yes", (d, w) -> yes.run())
                .setNegativeButton("Cancel", null).show();
    }

    public static void input(Context c, String title, String initial, boolean multiline, java.util.function.Consumer<String> cb) {
        EditText et = new EditText(c);
        et.setText(initial);
        if (multiline) { et.setMinLines(3); et.setGravity(Gravity.TOP); }
        et.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));
        dlg(c).setTitle(title).setView(et)
                .setPositiveButton("Save", (d, w) -> cb.accept(et.getText().toString()))
                .setNegativeButton("Cancel", null).show();
    }

    public static TextView chip(Context c, String label, int fill, int fg) {
        TextView t = tv(c, label, 13, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        t.setBackground(bg(c, fill, 20));
        return t;
    }

    /** RGB + hex color picker dialog. */
    public static void colorPicker(Activity a, AppTheme t, String title, int initial, IntConsumer cb) {
        final int[] rgb = {Color.red(initial), Color.green(initial), Color.blue(initial)};
        LinearLayout box = col(a);
        box.setPadding(dp(a, 20), dp(a, 12), dp(a, 20), dp(a, 4));
        final View preview = new View(a);
        box.addView(preview, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 48)));
        final EditText hex = new EditText(a);
        hex.setSingleLine(true);
        box.addView(hex);
        final SeekBar[] bars = new SeekBar[3];
        final boolean[] lock = {false};
        Runnable sync = () -> {
            int col = Color.rgb(rgb[0], rgb[1], rgb[2]);
            preview.setBackground(bg(a, col, 10));
            lock[0] = true;
            hex.setText(String.format("#%06X", col & 0xFFFFFF));
            lock[0] = false;
        };
        String[] names = {"Red", "Green", "Blue"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView l = tv(a, names[i], 12, 0xFF888888, false);
            box.addView(l);
            bars[i] = seek(a, t, 255, rgb[i], v -> { rgb[idx] = v; sync.run(); });
            box.addView(bars[i]);
        }
        hex.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c1) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c1) { }
            @Override public void afterTextChanged(Editable e) {
                if (lock[0]) return;
                try {
                    int col = Color.parseColor(e.toString().trim());
                    rgb[0] = Color.red(col); rgb[1] = Color.green(col); rgb[2] = Color.blue(col);
                    for (int i = 0; i < 3; i++) bars[i].setProgress(rgb[i]);
                    preview.setBackground(bg(a, col, 10));
                } catch (Exception ignored) { }
            }
        });
        sync.run();
        dlg(a).setTitle(title).setView(box)
                .setPositiveButton("Apply", (d, w) -> cb.accept(0xFF000000 | Color.rgb(rgb[0], rgb[1], rgb[2])))
                .setNegativeButton("Cancel", null).show();
    }
}
