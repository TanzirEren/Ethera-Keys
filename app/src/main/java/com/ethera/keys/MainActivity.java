package com.ethera.keys;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends BaseActivity {
    private ImageView chk1, chk2;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setupPage(null, false);

        // ---- hero
        LinearLayout hero = Ui.col(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(0, Ui.dp(this, 28), 0, Ui.dp(this, 8));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_logo);
        hero.addView(logo, Ui.lp(Ui.dp(this, 92), Ui.dp(this, 92)));
        TextView name = Ui.tv(this, "Ethera Keys", 30, t.text, true);
        name.setPadding(0, Ui.dp(this, 12), 0, 0);
        hero.addView(name);
        hero.addView(Ui.tv(this, "Type beautifully. Think freely.", 14, t.sub, false));
        body.addView(hero);

        // ---- setup
        LinearLayout setup = Ui.section(this, t, body, "Get started");
        chk1 = Ui.icon(this, R.drawable.ic_check, t.sub, 22);
        chk2 = Ui.icon(this, R.drawable.ic_check, t.sub, 22);
        setup.addView(step(chk1, "1. Enable Ethera Keys", "Turn it on in your keyboard list", () ->
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))));
        setup.addView(Ui.divider(this, t));
        setup.addView(step(chk2, "2. Switch to Ethera", "Pick it as your active keyboard", () -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        }));
        setup.addView(Ui.divider(this, t));
        EditText test = new EditText(this);
        test.setHint("Try typing here — Bangla, Banglish, English…");
        test.setHintTextColor(t.sub);
        test.setTextColor(t.text);
        test.setBackground(Ui.bg(this, t.bg, 12));
        test.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        test.setMinLines(2);
        test.setGravity(Gravity.TOP);
        setup.addView(test, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- tiles
        LinearLayout tiles = Ui.section(this, t, body, "Explore");
        tiles.setBackground(null);
        tiles.setPadding(0, 0, 0, 0);
        addTileRow(tiles, tile("Settings", "45+ options", R.drawable.ic_sliders, SettingsActivity.class),
                tile("Themes", "Studio & custom", R.drawable.ic_palette, ThemeStudioActivity.class));
        addTileRow(tiles, tile("Notes", "Quick notes", R.drawable.ic_note, NotesActivity.class),
                tile("Clipboard", "History & pins", R.drawable.ic_clipboard, ClipboardActivity.class));
        addTileRow(tiles, tile("Phrases", "Text shortcuts", R.drawable.ic_zap, ShortcutsActivity.class),
                tile("Insights", "Typing style", R.drawable.ic_chart, StatsActivity.class));

        // ---- features
        LinearLayout f = Ui.section(this, t, body, "What's inside");
        String[] feats = {
                "Bangla, Banglish (with Bangla-script suggestions), English & Arabic",
                "Learns your style — more Banglish typed means more Banglish suggested",
                "Smart suggestions, next-word prediction & auto-correct",
                "Glide typing (swipe to type) for English / Banglish",
                "Notes key at the bottom right: write or paste notes, reuse anytime",
                "Clipboard history with pins, stored only on your device",
                "Emoji, kaomoji, recents and emoji suggestions",
                "12 keyboard themes + a full custom theme studio with photo backgrounds",
                "10 appearance themes for this app",
                "Privacy Shield: adult terms are never saved anywhere",
                "Incognito mode, password-safe typing",
                "Text tools: select, cut, copy, paste, undo, word / line navigation",
                "Voice typing, one-handed mode, adjustable height",
                "Space-bar cursor swipe, hold-to-repeat delete (word-delete on long hold)",
                "Long-press alternates, key preview, haptics & sounds",
                "Quick phrases / text shortcuts expansion",
                "Number row, symbols pages, numeric & phone layouts"
        };
        for (String s : feats) {
            TextView tv = Ui.tv(this, "•  " + s, 13.5f, t.text, false);
            tv.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            f.addView(tv);
        }
        TextView foot = hint("Ethera Keys 1.0  ·  everything stays on your device");
        foot.setGravity(Gravity.CENTER);
        body.addView(foot);
    }

    private View step(ImageView check, String title, String sub, Runnable r) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) check.getLayoutParams();
        lp.rightMargin = Ui.dp(this, 12);
        row.addView(check);
        LinearLayout left = Ui.col(this);
        left.addView(Ui.tv(this, title, 15, t.text, true));
        left.addView(Ui.tv(this, sub, 12, t.sub, false));
        row.addView(left, Ui.weight(1));
        row.addView(Ui.icon(this, R.drawable.ic_chevron_right, t.sub, 20));
        row.setOnClickListener(v -> r.run());
        return row;
    }

    private View tile(String title, String sub, int icon, Class<?> target) {
        LinearLayout c = Ui.col(this);
        c.setBackground(Ui.bg(this, t.card, 18));
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        ImageView iv = Ui.icon(this, icon, t.accent, 26);
        c.addView(iv);
        TextView tt = Ui.tv(this, title, 16, t.text, true);
        tt.setPadding(0, Ui.dp(this, 10), 0, 0);
        c.addView(tt);
        c.addView(Ui.tv(this, sub, 12, t.sub, false));
        c.setOnClickListener(v -> startActivity(new Intent(this, target)));
        return c;
    }

    private void addTileRow(LinearLayout parent, View a, View b) {
        LinearLayout r = Ui.row(this);
        LinearLayout.LayoutParams la = Ui.weight(1), lb = Ui.weight(1);
        la.rightMargin = Ui.dp(this, 6);
        lb.leftMargin = Ui.dp(this, 6);
        r.addView(a, la);
        r.addView(b, lb);
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 12);
        parent.addView(r, lp);
    }

    @Override
    protected void onResume() {
        super.onResume();
        String en = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_INPUT_METHODS);
        String def = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        chk1.setColorFilter(en != null && en.contains(getPackageName()) ? t.accent : t.sub);
        chk2.setColorFilter(def != null && def.startsWith(getPackageName()) ? t.accent : t.sub);
    }
}
