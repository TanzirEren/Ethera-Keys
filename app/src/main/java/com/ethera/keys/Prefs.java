package com.ethera.keys;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Map;

/** Central typed access to every user setting, with defaults. */
public final class Prefs {
    private static Prefs inst;
    public final SharedPreferences sp;
    private static final Map<String, Object> D = new HashMap<>();

    static {
        // keyboard layout
        D.put("number_row", true);
        D.put("kbd_height", 100);
        D.put("one_hand", 0);            // 0 off, 1 left, 2 right
        D.put("key_hints", true);
        D.put("space_lang", true);
        D.put("show_globe", true);
        D.put("bangla_digits", false);
        D.put("bottom_pad", 4);
        D.put("show_strip", true);
        D.put("toolbar_open", false);
        D.put("kbd_theme", "ethera_dark");
        D.put("key_text_scale", 100);
        // typing
        D.put("suggestions", true);
        D.put("autocorrect", true);
        D.put("next_word", true);
        D.put("auto_cap", true);
        D.put("double_space", true);
        D.put("smart_punct", true);
        D.put("learn_words", true);
        D.put("personalize", true);
        D.put("glide", true);
        D.put("shortcuts", true);
        D.put("emoji_suggest", true);
        D.put("clip_suggest", true);
        D.put("banglish_bn", true);
        D.put("space_swipe", true);
        D.put("space_sens", 14);
        // feedback
        D.put("haptic", true);
        D.put("haptic_ms", 18);
        D.put("sound", false);
        D.put("sound_vol", 50);
        D.put("popup", true);
        D.put("popup_alts", true);
        D.put("long_press_ms", 350);
        D.put("repeat_ms", 45);
        // languages
        D.put("lang_en", true);
        D.put("lang_bl", true);
        D.put("lang_bn", true);
        D.put("lang_ar", false);
        D.put("default_lang", "en");
        D.put("last_lang", "");
        // clipboard
        D.put("clip_on", true);
        D.put("clip_max", 40);
        D.put("clip_clear_min", 0);
        D.put("clip_dedupe", true);
        // privacy
        D.put("incognito", false);
        D.put("shield", true);
        // app + misc
        D.put("app_theme", "ethera_dark");
        D.put("custom_theme", "");
        D.put("bg_photo", "");
        D.put("emoji_recent", "");
    }

    private Prefs(Context c) {
        sp = c.getSharedPreferences("ethera_prefs", Context.MODE_PRIVATE);
    }

    public static synchronized Prefs get(Context c) {
        if (inst == null) inst = new Prefs(c.getApplicationContext());
        return inst;
    }

    public boolean b(String k) { return sp.getBoolean(k, (Boolean) D.get(k)); }
    public int i(String k) { return sp.getInt(k, (Integer) D.get(k)); }
    public String s(String k) { return sp.getString(k, (String) D.get(k)); }

    public void put(String k, Object v) {
        SharedPreferences.Editor e = sp.edit();
        if (v instanceof Boolean) e.putBoolean(k, (Boolean) v);
        else if (v instanceof Integer) e.putInt(k, (Integer) v);
        else e.putString(k, String.valueOf(v));
        e.apply();
    }

    public void resetAll() {
        String theme = s("app_theme");
        sp.edit().clear().apply();
        put("app_theme", theme);
    }
}
