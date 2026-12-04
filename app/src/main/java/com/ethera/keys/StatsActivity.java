package com.ethera.keys;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class StatsActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setupPage("Typing insights", true);
        SuggestionEngine eng = EtheraIME.instance != null ? EtheraIME.instance.eng : new SuggestionEngine(this);
        int[] use = eng.languageUse();
        int total = Math.max(1, use[0] + use[1] + use[2] + use[3]);

        LinearLayout s = Ui.section(this, t, body, "Your language style");
        String[] names = {"English", "Banglish", "বাংলা", "العربية"};
        int[] cols = {t.accent, t.accent2, 0xFF4ADE80, 0xFFFFC857};
        for (int i = 0; i < 4; i++) {
            int pct = Math.round(use[i] * 100f / total);
            LinearLayout r = Ui.row(this);
            r.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 2));
            r.addView(Ui.tv(this, names[i], 14.5f, t.text, false), Ui.weight(1));
            r.addView(Ui.tv(this, (use[0] + use[1] + use[2] + use[3] == 0 ? 0 : pct) + "%", 13, cols[i], true));
            s.addView(r);
            LinearLayout bar = Ui.row(this);
            bar.setBackground(Ui.bg(this, (t.sub & 0x00FFFFFF) | 0x33000000, 4));
            View fill = new View(this);
            fill.setBackground(Ui.bg(this, cols[i], 4));
            bar.addView(fill, new LinearLayout.LayoutParams(0, Ui.dp(this, 6), Math.max(0.01f, use[i] / (float) total)));
            bar.addView(new View(this), new LinearLayout.LayoutParams(0, Ui.dp(this, 6), Math.max(0.01f, 1f - use[i] / (float) total)));
            s.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 6)));
        }
        s.addView(hint("The keyboard ranks suggestions using this mix — type more Banglish and Banglish words rise to the top."));

        s = Ui.section(this, t, body, "Numbers");
        s.addView(line("Words typed (learned)", String.valueOf(eng.wordsTyped())));
        s.addView(line("Unique words known", String.valueOf(eng.learnedWords())));

        s = Ui.section(this, t, body, "Your most used words");
        List<String> top = eng.topWords(12);
        if (top.isEmpty()) s.addView(emptyState("Start typing and your favorite words will show up here."));
        for (String w : top) {
            TextView tv = Ui.tv(this, w, 14.5f, t.text, false);
            tv.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
            s.addView(tv);
        }
        body.addView(hint("Adult / sexual terms are never counted or saved (Privacy Shield). Nothing here ever leaves your phone."));
    }

    private View line(String k, String v) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
        r.addView(Ui.tv(this, k, 14.5f, t.text, false), Ui.weight(1));
        r.addView(Ui.tv(this, v, 15, t.accent, true));
        return r;
    }
}
