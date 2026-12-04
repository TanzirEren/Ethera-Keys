package com.ethera.keys;

import android.content.Context;
import android.graphics.Color;

import java.util.ArrayList;
import java.util.List;

/** The 10 appearance themes for the app screens. */
public final class AppTheme {
    public final String id, name;
    public final int bg, card, text, sub, accent, accent2;

    private AppTheme(String id, String name, int bg, int card, int text, int sub, int accent, int accent2) {
        this.id = id; this.name = name; this.bg = bg; this.card = card;
        this.text = text; this.sub = sub; this.accent = accent; this.accent2 = accent2;
    }

    public boolean isLight() { return Color.luminance(bg) > 0.5f; }

    public static List<AppTheme> all() {
        List<AppTheme> l = new ArrayList<>();
        l.add(new AppTheme("ethera_dark", "Ethera Dark", 0xFF0F0D1F, 0xFF1A1736, 0xFFF1EFFF, 0xFF9A96C8, 0xFF8B7CFF, 0xFF00D2FF));
        l.add(new AppTheme("midnight", "Midnight", 0xFF000000, 0xFF111114, 0xFFFFFFFF, 0xFF8A8A93, 0xFF00E5A0, 0xFF00B4FF));
        l.add(new AppTheme("snow", "Snow", 0xFFF3F5FB, 0xFFFFFFFF, 0xFF161A2B, 0xFF6B7392, 0xFF4F6BFF, 0xFF8B5CF6));
        l.add(new AppTheme("ocean", "Ocean", 0xFF04202F, 0xFF0A3347, 0xFFE6F7FF, 0xFF7FB3CC, 0xFF00D2FF, 0xFF3A86FF));
        l.add(new AppTheme("sakura", "Sakura", 0xFFFFF1F5, 0xFFFFFFFF, 0xFF4A1F30, 0xFFB07890, 0xFFFF5C8A, 0xFFFF9A8B));
        l.add(new AppTheme("forest", "Forest", 0xFF0B1A12, 0xFF132A1C, 0xFFE4F5E9, 0xFF7FB391, 0xFF4ADE80, 0xFFA3E635));
        l.add(new AppTheme("sunset", "Sunset", 0xFF1E0F2E, 0xFF2D1744, 0xFFFFF1E6, 0xFFD1A3B8, 0xFFFF7A59, 0xFFFFC857));
        l.add(new AppTheme("mocha", "Mocha", 0xFF1C1510, 0xFF2A2018, 0xFFF5E6D3, 0xFFB39B84, 0xFFD4A373, 0xFFE9C46A));
        l.add(new AppTheme("lavender", "Lavender", 0xFFF4F0FF, 0xFFFFFFFF, 0xFF2A1F4D, 0xFF8A7DB5, 0xFF7C5CFF, 0xFFD16BFF));
        l.add(new AppTheme("neon", "Neon", 0xFF07070D, 0xFF11111D, 0xFFE9FEFF, 0xFF6FA8B0, 0xFF00F5FF, 0xFFFF2BD6));
        return l;
    }

    public static AppTheme byId(String id) {
        for (AppTheme t : all()) if (t.id.equals(id)) return t;
        return all().get(0);
    }

    public static AppTheme current(Context c) {
        return byId(Prefs.get(c).s("app_theme"));
    }
}
