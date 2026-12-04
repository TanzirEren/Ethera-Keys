package com.ethera.keys;

import android.content.Context;
import android.graphics.Color;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Keyboard theme model: 12 presets + one fully customizable theme. */
public class KeyboardTheme {
    public String id = "custom", name = "My Theme";
    public int bg1, bg2, key, keyPressed, special, text, hint, accent, accentText, strip, stripText, popup, popupText, border;
    public int radius = 8, gap = 3, borderW = 0, alpha = 100, shadow = 0, dim = 35;
    public float textSp = 20f;
    public boolean useImage = false;

    public static int blend(int a, int b, float t) {
        int r = (int) (Color.red(a) * (1 - t) + Color.red(b) * t);
        int g = (int) (Color.green(a) * (1 - t) + Color.green(b) * t);
        int bl = (int) (Color.blue(a) * (1 - t) + Color.blue(b) * t);
        return Color.rgb(r, g, bl);
    }

    /** Re-derive helper colors after editing main ones. */
    public void derive() {
        keyPressed = blend(key | 0xFF000000, accent, 0.45f);
        hint = (text & 0x00FFFFFF) | 0x99000000;
        accentText = Color.luminance(accent) > 0.6f ? 0xFF101018 : 0xFFFFFFFF;
        int bgm = blend(bg1, bg2, 0.5f);
        strip = blend(bgm, Color.luminance(bgm) < 0.5f ? 0xFF000000 : 0xFFFFFFFF, 0.12f);
        stripText = text | 0xFF000000;
        popup = blend(key | 0xFF000000, text | 0xFF000000, 0.12f);
        popupText = text | 0xFF000000;
    }

    private static KeyboardTheme mk(String id, String name, int bg1, int bg2, int key, int special, int text,
                                    int accent, int radius, int gap, int borderW, int alpha, int shadow, int border) {
        KeyboardTheme t = new KeyboardTheme();
        t.id = id; t.name = name; t.bg1 = bg1; t.bg2 = bg2; t.key = key; t.special = special; t.text = text;
        t.accent = accent; t.radius = radius; t.gap = gap; t.borderW = borderW; t.alpha = alpha;
        t.shadow = shadow; t.border = border;
        t.derive();
        return t;
    }

    public static List<KeyboardTheme> presets() {
        List<KeyboardTheme> l = new ArrayList<>();
        l.add(mk("ethera_dark", "Ethera Dark", 0xFF14122B, 0xFF1E1B3A, 0xFF2A2650, 0xFF3A3570, 0xFFEDEBFF, 0xFF8B7CFF, 9, 3, 0, 100, 2, 0xFF4A4590));
        l.add(mk("amoled", "Midnight AMOLED", 0xFF000000, 0xFF000000, 0xFF121212, 0xFF1E1E1E, 0xFFFFFFFF, 0xFF00E5A0, 10, 3, 0, 100, 0, 0xFF333333));
        l.add(mk("snow", "Snow", 0xFFE9ECF5, 0xFFDDE2EF, 0xFFFFFFFF, 0xFFC9D0E2, 0xFF1B1E2E, 0xFF4F6BFF, 9, 3, 0, 100, 2, 0xFFBBC3D8));
        l.add(mk("ocean", "Ocean Glass", 0xFF06283D, 0xFF0B4F6C, 0xFF14658A, 0xFF0E4D6B, 0xFFE6F7FF, 0xFF00D2FF, 12, 3, 8, 85, 0, 0xFF3FA9D6));
        l.add(mk("sakura", "Sakura", 0xFFFFE9EF, 0xFFFFD6E2, 0xFFFFFFFF, 0xFFFFC2D4, 0xFF5A2A3C, 0xFFFF5C8A, 14, 4, 0, 100, 2, 0xFFFFB3C7));
        l.add(mk("forest", "Forest", 0xFF0F2318, 0xFF163521, 0xFF1F4A31, 0xFF173B27, 0xFFE4F5E9, 0xFF4ADE80, 8, 3, 0, 100, 1, 0xFF2F6B47));
        l.add(mk("sunset", "Sunset Glass", 0xFF3A1C71, 0xFFFF6F61, 0xFFFFFFFF, 0xFF000000, 0xFFFFFFFF, 0xFFFFC857, 12, 4, 8, 22, 0, 0x66FFFFFF));
        l.add(mk("neon", "Cyber Neon", 0xFF0A0A12, 0xFF0A0A12, 0xFF12121F, 0xFF12121F, 0xFF00F5FF, 0xFFFF2BD6, 6, 4, 14, 100, 0, 0xFF00F5FF));
        l.add(mk("mocha", "Mocha", 0xFF2B2118, 0xFF3A2C20, 0xFF4A382A, 0xFF5A4534, 0xFFF5E6D3, 0xFFD4A373, 8, 3, 0, 100, 2, 0xFF7A5C44));
        l.add(mk("lavender", "Lavender Mist", 0xFFEFE9FF, 0xFFE3D9FF, 0xFFFFFFFF, 0xFFD6C9FF, 0xFF2D2250, 0xFF7C5CFF, 12, 3, 0, 100, 2, 0xFFC4B5F5));
        l.add(mk("outline", "Mono Outline", 0xFF111111, 0xFF111111, 0xFF111111, 0xFF111111, 0xFFFFFFFF, 0xFFFFFFFF, 6, 3, 12, 100, 0, 0xFF666666));
        l.add(mk("aurora", "Aurora", 0xFF021B2B, 0xFF0B3D2E, 0xFF0F5A4A, 0xFF0B3D4A, 0xFFE8FFF5, 0xFF6EF3C5, 10, 3, 0, 90, 1, 0xFF3FBF9A));
        return l;
    }

    public static KeyboardTheme custom(Context c) {
        String s = Prefs.get(c).s("custom_theme");
        if (!s.isEmpty()) {
            try { return fromJson(new JSONObject(s)); } catch (Exception ignored) { }
        }
        KeyboardTheme t = copy(presets().get(0));
        t.id = "custom"; t.name = "My Theme";
        return t;
    }

    public static void saveCustom(Context c, KeyboardTheme t) {
        t.id = "custom"; t.name = "My Theme";
        Prefs.get(c).put("custom_theme", t.toJson().toString());
    }

    public static KeyboardTheme byId(Context c, String id) {
        if ("custom".equals(id) && c != null) return custom(c);
        for (KeyboardTheme t : presets()) if (t.id.equals(id)) return t;
        return presets().get(0);
    }

    public static KeyboardTheme copy(KeyboardTheme o) {
        return fromJson(o.toJson());
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id); o.put("name", name);
            o.put("bg1", bg1); o.put("bg2", bg2); o.put("key", key); o.put("special", special);
            o.put("text", text); o.put("accent", accent); o.put("border", border);
            o.put("radius", radius); o.put("gap", gap); o.put("borderW", borderW); o.put("alpha", alpha);
            o.put("shadow", shadow); o.put("dim", dim); o.put("textSp", (double) textSp); o.put("useImage", useImage);
        } catch (Exception ignored) { }
        return o;
    }

    public static KeyboardTheme fromJson(JSONObject o) {
        KeyboardTheme t = new KeyboardTheme();
        t.id = o.optString("id", "custom"); t.name = o.optString("name", "My Theme");
        t.bg1 = o.optInt("bg1", 0xFF14122B); t.bg2 = o.optInt("bg2", 0xFF1E1B3A);
        t.key = o.optInt("key", 0xFF2A2650); t.special = o.optInt("special", 0xFF3A3570);
        t.text = o.optInt("text", 0xFFEDEBFF); t.accent = o.optInt("accent", 0xFF8B7CFF);
        t.border = o.optInt("border", 0xFF4A4590);
        t.radius = o.optInt("radius", 9); t.gap = o.optInt("gap", 3); t.borderW = o.optInt("borderW", 0);
        t.alpha = o.optInt("alpha", 100); t.shadow = o.optInt("shadow", 0); t.dim = o.optInt("dim", 35);
        t.textSp = (float) o.optDouble("textSp", 20.0); t.useImage = o.optBoolean("useImage", false);
        t.derive();
        return t;
    }
}
