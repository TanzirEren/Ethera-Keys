package com.ethera.keys;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setupPage("Settings", true);
        final Prefs p = Prefs.get(this);

        // ---------------------------------------------------------- languages
        LinearLayout s = Ui.section(this, t, body, "Languages");
        s.addView(Ui.toggle(this, t, "English", "QWERTY with accents on long-press", "lang_en", null));
        s.addView(Ui.toggle(this, t, "Banglish", "Roman letters, with Bangla-script suggestions", "lang_bl", null));
        s.addView(Ui.toggle(this, t, "বাংলা  (Bangla)", "Native Bangla keys with kar & conjuncts", "lang_bn", null));
        s.addView(Ui.toggle(this, t, "العربية  (Arabic)", "Arabic layout with tashkeel", "lang_ar", null));
        s.addView(Ui.choice(this, t, "Default language", "default_lang",
                new String[]{"English", "Banglish", "Bangla", "Arabic"}, new String[]{"en", "bl", "bn", "ar"}, false, null));
        s.addView(Ui.toggle(this, t, "Learn my language style", "More Banglish typed → more Banglish suggested (and so on)", "personalize", null));
        s.addView(Ui.toggle(this, t, "Bangla script candidate", "Show বাংলা conversion while typing Banglish", "banglish_bn", null));
        s.addView(Ui.toggle(this, t, "Bangla digits", "Use ১২৩ on the Bangla number row", "bangla_digits", null));
        s.addView(hint("Tip: tap 🌐 to cycle languages, long-press space for the system keyboard picker."));

        // ---------------------------------------------------------- layout
        s = Ui.section(this, t, body, "Layout");
        s.addView(Ui.toggle(this, t, "Number row", "Dedicated 1-0 row on top", "number_row", null));
        s.addView(Ui.slider(this, t, "Keyboard height", "kbd_height", 70, 140, "%"));
        s.addView(Ui.slider(this, t, "Key text size", "key_text_scale", 70, 140, "%"));
        s.addView(Ui.slider(this, t, "Bottom padding", "bottom_pad", 0, 40, "dp"));
        s.addView(Ui.choice(this, t, "One-handed mode", "one_hand", new String[]{"Off", "Left", "Right"}, new String[]{"0", "1", "2"}, true, null));
        s.addView(Ui.toggle(this, t, "Key hints", "Small characters on keys (digits, Bangla letters)", "key_hints", null));
        s.addView(Ui.toggle(this, t, "Language name on space bar", null, "space_lang", null));
        s.addView(Ui.toggle(this, t, "Globe key", "Show the language-switch key", "show_globe", null));
        s.addView(Ui.toggle(this, t, "Suggestion strip", "Suggestions and the toolbar row", "show_strip", null));

        // ---------------------------------------------------------- typing
        s = Ui.section(this, t, body, "Typing");
        s.addView(Ui.toggle(this, t, "Suggestions", "Word completion in the strip", "suggestions", null));
        s.addView(Ui.toggle(this, t, "Auto-correct", "Fix typos when you press space (English)", "autocorrect", null));
        s.addView(Ui.toggle(this, t, "Next-word prediction", null, "next_word", null));
        s.addView(Ui.toggle(this, t, "Auto-capitalization", "Capital letter at sentence start", "auto_cap", null));
        s.addView(Ui.toggle(this, t, "Double-space period", "Two spaces → full stop", "double_space", null));
        s.addView(Ui.toggle(this, t, "Smart punctuation", "Remove stray space before , . ! ?", "smart_punct", null));
        s.addView(Ui.toggle(this, t, "Glide typing", "Swipe across letters to type a word", "glide", null));
        s.addView(Ui.toggle(this, t, "Text shortcuts", "Expand your quick phrases (omw → On my way!)", "shortcuts", null));
        s.addView(Ui.toggle(this, t, "Emoji suggestions", null, "emoji_suggest", null));
        s.addView(Ui.toggle(this, t, "Clipboard suggestion", "Offer the text you just copied", "clip_suggest", null));
        s.addView(Ui.toggle(this, t, "Learn new words", null, "learn_words", null));
        s.addView(Ui.toggle(this, t, "Space-bar cursor swipe", "Slide on space to move the cursor", "space_swipe", null));
        s.addView(Ui.slider(this, t, "Cursor swipe step", "space_sens", 6, 30, "dp"));
        s.addView(Ui.action(this, t, "Quick phrases", "Manage text shortcuts", R.drawable.ic_zap, false, () -> startActivity(new android.content.Intent(this, ShortcutsActivity.class))));

        // ---------------------------------------------------------- feedback
        s = Ui.section(this, t, body, "Feedback");
        s.addView(Ui.toggle(this, t, "Vibrate on key press", null, "haptic", null));
        s.addView(Ui.slider(this, t, "Vibration length", "haptic_ms", 5, 60, "ms"));
        s.addView(Ui.toggle(this, t, "Sound on key press", null, "sound", null));
        s.addView(Ui.slider(this, t, "Sound volume", "sound_vol", 5, 100, "%"));
        s.addView(Ui.toggle(this, t, "Key preview popup", "Big letter above the pressed key", "popup", null));
        s.addView(Ui.toggle(this, t, "Long-press alternates", "Accents, digits, symbols, conjuncts", "popup_alts", null));
        s.addView(Ui.slider(this, t, "Long-press delay", "long_press_ms", 150, 700, "ms"));
        s.addView(Ui.slider(this, t, "Key repeat speed", "repeat_ms", 20, 120, "ms"));

        // ---------------------------------------------------------- clipboard
        s = Ui.section(this, t, body, "Clipboard");
        s.addView(Ui.toggle(this, t, "Clipboard history", "Save copied text on this device", "clip_on", null));
        s.addView(Ui.slider(this, t, "Items to keep", "clip_max", 5, 100, ""));
        s.addView(Ui.choice(this, t, "Auto-clear unpinned after", "clip_clear_min",
                new String[]{"Never", "1 hour", "6 hours", "1 day", "1 week"}, new String[]{"0", "60", "360", "1440", "10080"}, true, null));
        s.addView(Ui.toggle(this, t, "Skip duplicates", null, "clip_dedupe", null));
        s.addView(Ui.action(this, t, "Open clipboard", null, R.drawable.ic_clipboard, false, () -> startActivity(new android.content.Intent(this, ClipboardActivity.class))));

        // ---------------------------------------------------------- privacy
        s = Ui.section(this, t, body, "Privacy");
        s.addView(Ui.toggle(this, t, "Privacy Shield", "Adult / sexual terms are never saved: not in learning, clipboard or notes", "shield", null));
        s.addView(Ui.toggle(this, t, "Incognito mode", "Nothing is learned or stored while on", "incognito", null));
        s.addView(hint("Password fields are always private. All data stays on this phone."));
        s.addView(Ui.action(this, t, "Erase learned words", "Forget vocabulary and language statistics", R.drawable.ic_trash, true, () ->
                Ui.confirm(this, "Erase learned words?", "This cannot be undone.", () -> {
                    if (EtheraIME.instance != null) EtheraIME.instance.eng.wipe();
                    else new SuggestionEngine(this).wipe();
                    Ui.toast(this, "Learning data erased");
                })));
        s.addView(Ui.action(this, t, "Erase clipboard history", null, R.drawable.ic_trash, true, () ->
                Ui.confirm(this, "Erase clipboard history?", "Pinned items are removed too.", () -> {
                    Store.delete(this, Store.CLIPS);
                    Ui.toast(this, "Clipboard erased");
                })));
        s.addView(Ui.action(this, t, "Erase all notes", null, R.drawable.ic_trash, true, () ->
                Ui.confirm(this, "Erase all notes?", "This cannot be undone.", () -> {
                    Store.delete(this, Store.NOTES);
                    Ui.toast(this, "Notes erased");
                })));

        // ---------------------------------------------------------- appearance
        s = Ui.section(this, t, body, "App appearance");
        LinearLayout grid = Ui.col(this);
        List<AppTheme> all = AppTheme.all();
        for (int i = 0; i < all.size(); i += 2) {
            LinearLayout r = Ui.row(this);
            for (int j = i; j < Math.min(i + 2, all.size()); j++) {
                final AppTheme at = all.get(j);
                boolean on = at.id.equals(t.id);
                LinearLayout c = Ui.row(this);
                c.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
                c.setBackground(Ui.outline(this, at.bg, on ? at.accent : (t.sub & 0x00FFFFFF) | 0x33000000, 14, on ? 2.5f : 1));
                View dot = new View(this);
                dot.setBackground(Ui.bg(this, at.accent, 20));
                c.addView(dot, Ui.lp(Ui.dp(this, 16), Ui.dp(this, 16)));
                TextView nm = Ui.tv(this, "  " + at.name, 13, at.text, true);
                c.addView(nm);
                c.setOnClickListener(v -> { p.put("app_theme", at.id); recreate(); });
                LinearLayout.LayoutParams lp = Ui.weight(1);
                lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
                r.addView(c, lp);
            }
            grid.addView(r);
        }
        s.addView(grid);
        s.addView(Ui.action(this, t, "Keyboard theme studio", "12 themes + custom builder", R.drawable.ic_palette, false, () ->
                startActivity(new android.content.Intent(this, ThemeStudioActivity.class))));

        // ---------------------------------------------------------- reset
        s = Ui.section(this, t, body, "Advanced");
        s.addView(Ui.action(this, t, "Reset all settings", "Back to factory defaults (keeps your notes)", R.drawable.ic_undo, true, () ->
                Ui.confirm(this, "Reset all settings?", "Your notes and clipboard are kept.", () -> {
                    p.resetAll();
                    recreate();
                })));
        TextView foot = hint("Ethera Keys 1.0.0");
        foot.setGravity(Gravity.CENTER);
        body.addView(foot);
    }
}
