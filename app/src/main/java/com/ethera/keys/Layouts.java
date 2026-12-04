package com.ethera.keys;

import java.util.ArrayList;
import java.util.List;

/** All keyboard layouts: English, Banglish, Bangla (2 pages), Arabic, symbols, numeric. */
public final class Layouts {
    public static final int C_SHIFT = -1, C_DEL = -2, C_ENTER = -3, C_SPACE = 32, C_SYM = -4, C_ABC = -5,
            C_SYM2 = -6, C_SYM1 = -7, C_LANG = -8, C_EMOJI = -9, C_NOTE = -10, C_BNTOG = -11;
    public static final int T_CHAR = 0, T_SPECIAL = 1, T_SPACE = 2, T_ENTER = 3, T_FN = 4, T_GAP = 9;

    public static class Key {
        public String label, text, hint;
        public String[] alts;
        public int code, icon, type = T_CHAR;
        public float w = 1f;
        public boolean cased;
        public float x, y, wd, ht;
        public boolean isLetter() { return cased && type == T_CHAR; }
    }

    private Layouts() {}

    static String[] toAlts(String a) {
        if (a == null || a.isEmpty()) return null;
        if (a.contains(" ")) return a.split(" ");
        List<String> l = new ArrayList<>();
        for (int i = 0; i < a.length(); ) {
            int cp = a.codePointAt(i);
            l.add(new String(Character.toChars(cp)));
            i += Character.charCount(cp);
        }
        return l.toArray(new String[0]);
    }

    static Key ch(String s, String alts) {
        Key k = new Key();
        k.label = s; k.text = s; k.code = s.codePointAt(0); k.alts = toAlts(alts);
        return k;
    }

    static Key fn(String label, int code, float w, int type) {
        Key k = new Key();
        k.label = label; k.code = code; k.w = w; k.type = type;
        return k;
    }

    static Key ic(int icon, int code, float w, int type) {
        Key k = new Key();
        k.icon = icon; k.code = code; k.w = w; k.type = type;
        return k;
    }

    static Key gap(float w) {
        Key k = new Key();
        k.type = T_GAP; k.w = w;
        return k;
    }

    private static String enAlt(char c) {
        switch (c) {
            case 'a': return "àáâäæãåā";
            case 'e': return "èéêëēė";
            case 'i': return "ìíîïī";
            case 'o': return "òóôöõøō";
            case 'u': return "ùúûüū";
            case 's': return "ßśš";
            case 'c': return "çćč";
            case 'n': return "ñń";
            case 'z': return "žźż";
            case 'l': return "ł";
            case 'y': return "ýÿ";
            default: return "";
        }
    }

    private static String blHint(char c) {
        switch (c) {
            case 'a': return "আ"; case 'b': return "ব"; case 'c': return "চ"; case 'd': return "দ";
            case 'e': return "এ"; case 'f': return "ফ"; case 'g': return "গ"; case 'h': return "হ";
            case 'i': return "ই"; case 'j': return "জ"; case 'k': return "ক"; case 'l': return "ল";
            case 'm': return "ম"; case 'n': return "ন"; case 'o': return "ও"; case 'p': return "প";
            case 'q': return "ক"; case 'r': return "র"; case 's': return "স"; case 't': return "ত";
            case 'u': return "উ"; case 'v': return "ভ"; case 'w': return "ও"; case 'x': return "ক্স";
            case 'y': return "য়"; case 'z': return "য";
            default: return null;
        }
    }

    private static List<Key> latinRow(String letters, boolean digitHints, boolean bl, int digitStart) {
        List<Key> r = new ArrayList<>();
        for (int i = 0; i < letters.length(); i++) {
            char c = letters.charAt(i);
            String alt = enAlt(c);
            String hint = null;
            if (digitHints) {
                String d = String.valueOf((digitStart + i + 1) % 10);
                alt = d + alt;
                hint = d;
            }
            Key k = ch(String.valueOf(c), alt);
            k.cased = true;
            if (bl) { String h = blHint(c); if (h != null) k.hint = h; } else k.hint = hint;
            r.add(k);
        }
        return r;
    }

    private static List<Key> digitRow(boolean bangla) {
        String lat = "1234567890", bn = "১২৩৪৫৬৭৮৯০";
        List<Key> r = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String s = String.valueOf(bangla ? bn.charAt(i) : lat.charAt(i));
            Key k = ch(s, bangla ? String.valueOf(lat.charAt(i)) : (i == 9 ? "°" : ""));
            r.add(k);
        }
        return r;
    }

    private static List<Key> plain(String chars, String[] alts) {
        List<Key> r = new ArrayList<>();
        for (int i = 0; i < chars.length(); ) {
            int cp = chars.codePointAt(i);
            String s = new String(Character.toChars(cp));
            r.add(ch(s, alts != null && alts.length > r.size() ? alts[r.size()] : null));
            i += Character.charCount(cp);
        }
        return r;
    }

    private static List<Key> words(String spaced, String[] altsSpacedByPipe) {
        List<Key> r = new ArrayList<>();
        String[] w = spaced.split(" ");
        for (int i = 0; i < w.length; i++) {
            Key k = ch(w[i], altsSpacedByPipe != null && i < altsSpacedByPipe.length ? altsSpacedByPipe[i] : null);
            r.add(k);
        }
        return r;
    }

    private static List<Key> bottom(String lang, boolean sym, boolean globe) {
        List<Key> b = new ArrayList<>();
        b.add(sym ? fn("ABC", C_ABC, 1.25f, T_SPECIAL) : fn("?123", C_SYM, 1.25f, T_SPECIAL));
        if (globe) b.add(ic(R.drawable.ic_globe, C_LANG, 0.85f, T_SPECIAL));
        b.add(ic(R.drawable.ic_smile, C_EMOJI, 0.85f, T_SPECIAL));
        Key comma = lang.equals("ar") ? ch("،", ",;:!؟@") : ch(",", ";:!?@&");
        comma.w = 0.8f;
        b.add(comma);
        Key sp = fn("", C_SPACE, 3.4f, T_SPACE);
        b.add(sp);
        Key per = lang.equals("bn") ? ch("।", ".,?!") : ch(".", "?!:;-()'\"…");
        per.w = 0.8f;
        b.add(per);
        b.add(ic(R.drawable.ic_note, C_NOTE, 0.95f, T_FN));
        b.add(ic(R.drawable.ic_enter, C_ENTER, 1.3f, T_ENTER));
        return b;
    }

    private static Key del(float w) { return ic(R.drawable.ic_backspace, C_DEL, w, T_SPECIAL); }

    public static List<List<Key>> numeric(boolean phone) {
        List<List<Key>> r = new ArrayList<>();
        r.add(plain("123-", null));
        r.add(plain("456.", null));
        List<Key> r3 = plain("789", null);
        r3.add(del(1f));
        r.add(r3);
        List<Key> r4 = new ArrayList<>();
        r4.add(fn("ABC", C_ABC, 1f, T_SPECIAL));
        r4.add(ch(phone ? "+" : ",", phone ? "*#" : null));
        r4.add(ch("0", null));
        r4.add(fn("", C_SPACE, 1f, T_SPACE));
        r4.add(ic(R.drawable.ic_enter, C_ENTER, 1f, T_ENTER));
        r.add(r4);
        return r;
    }

    public static List<List<Key>> build(String id, boolean numRow, boolean bnDigits, boolean globe) {
        List<List<Key>> r = new ArrayList<>();
        switch (id) {
            case "en":
            case "bl": {
                boolean bl = id.equals("bl");
                if (numRow) r.add(digitRow(false));
                r.add(latinRow("qwertyuiop", !numRow, bl, 0));
                List<Key> r2 = new ArrayList<>();
                r2.add(gap(0.5f));
                r2.addAll(latinRow("asdfghjkl", false, bl, 0));
                r2.add(gap(0.5f));
                r.add(r2);
                List<Key> r3 = new ArrayList<>();
                r3.add(ic(R.drawable.ic_shift, C_SHIFT, 1.4f, T_SPECIAL));
                r3.addAll(latinRow("zxcvbnm", false, bl, 0));
                r3.add(del(1.4f));
                r.add(r3);
                r.add(bottom(id, false, globe));
                break;
            }
            case "bn": {
                if (numRow) r.add(digitRow(bnDigits));
                r.add(words("ক খ গ ঘ ঙ চ ছ জ ঝ ঞ", new String[]{"ক্ষ ক্ক ক্ত", "খ্য", "গ্র গ্ধ", "ঘ্ন", "ঙ্ক ঙ্গ", "চ্চ", "ছ", "জ্ঞ জ্জ", "ঝ", "ঞ্চ ঞ্জ"}));
                r.add(words("ট ঠ ড ঢ ণ ত থ দ ধ ন", new String[]{"ট্ট", "ঠ", "ড়", "ঢ়", "ণ্ড", "ৎ ত্ত ত্র", "থ", "দ্দ দ্ব", "ধ্ব", "ন্ত ন্দ ন্ন"}));
                r.add(words("প ফ ব ভ ম য র ল শ ষ", new String[]{"প্র প্ত", "ফ", "ব্ব", "ভ্র", "ম্ম", "য়", "র্", "ল্ল", "শ্র", "ষ্ট"}));
                List<Key> r4 = new ArrayList<>();
                r4.add(fn("অআ", C_BNTOG, 1.4f, T_SPECIAL));
                r4.addAll(words("স হ ড় য় ৎ ং ঃ ঁ", null));
                r4.add(del(1.4f));
                r.add(r4);
                r.add(bottom("bn", false, globe));
                break;
            }
            case "bn2": {
                if (numRow) r.add(digitRow(bnDigits));
                r.add(words("অ আ ই ঈ উ ঊ ঋ এ ঐ ও", null));
                r.add(words("ঔ া ি ী ু ূ ৃ ে ৈ ো", null));
                r.add(words("ৌ ্ ঁ ং ঃ ৎ ় ৳ ড় ঢ়", null));
                List<Key> r4 = new ArrayList<>();
                r4.add(fn("ক", C_BNTOG, 1.4f, T_SPECIAL));
                r4.addAll(words("ক্ষ জ্ঞ ত্র ক্র শ্র হ্ম ন্ত স্ত", null));
                r4.add(del(1.4f));
                r.add(r4);
                r.add(bottom("bn", false, globe));
                break;
            }
            case "ar": {
                if (numRow) r.add(digitRow(false));
                r.add(words("ض ص ث ق ف غ ع ه خ ح", null));
                r.add(words("ش س ي ب ل ا ت ن م ك", null));
                r.add(words("ج د ذ ط ز ر و ة ى ظ", null));
                List<Key> r4 = new ArrayList<>();
                Key tash = ch("\u064E", "\u064B \u064C \u064D \u064F \u0650 \u0651 \u0652");
                tash.label = "◌\u064E";
                tash.type = T_SPECIAL;
                tash.w = 1.4f;
                r4.add(tash);
                r4.addAll(words("ئ ء ؤ أ إ آ لا", null));
                r4.add(del(1.4f));
                r.add(r4);
                r.add(bottom("ar", false, globe));
                break;
            }
            case "sym1": {
                r.add(digitRow(false));
                r.add(plain("@#$%&-+()/", new String[]{null, null, "€£¥₹¢৳", "‰", null, "_–—", "±", "[{<", "]}>", "\\"}));
                List<Key> r3 = new ArrayList<>();
                r3.add(fn("=\\<", C_SYM2, 1.4f, T_SPECIAL));
                r3.addAll(plain("*\"':;!?", new String[]{"†‡★", "“”„«»", "‘’‚", null, null, "¡", "¿"}));
                r3.add(del(1.4f));
                r.add(r3);
                r.add(bottom("en", true, globe));
                break;
            }
            default: { // sym2
                r.add(plain("~`|•√π÷×¶∆", null));
                r.add(plain("£¢€¥^°={}\\", null));
                List<Key> r3 = new ArrayList<>();
                r3.add(fn("?123", C_SYM1, 1.4f, T_SPECIAL));
                r3.addAll(plain("©®™[]<>", null));
                r3.add(del(1.4f));
                r.add(r3);
                r.add(bottom("en", true, globe));
            }
        }
        return r;
    }
}
