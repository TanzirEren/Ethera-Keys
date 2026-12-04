package com.ethera.keys;

import java.util.Locale;

/** Avro-style phonetic transliteration: Banglish (Roman letters) to Bangla script. */
public final class BanglaPhonetic {
    private static final String[][] OTHER = {
            {"ng", "ং"}, {"w", "ও"}
    };
    private static final String[][] VOW = {
            {"rri", "ঋ", "ৃ"}, {"oi", "ঐ", "ৈ"}, {"ou", "ঔ", "ৌ"}, {"ii", "ঈ", "ী"}, {"uu", "ঊ", "ূ"},
            {"ee", "ঈ", "ী"}, {"a", "আ", "া"}, {"i", "ই", "ি"}, {"u", "উ", "ু"}, {"e", "এ", "ে"}, {"o", "ও", "ো"}
    };
    private static final String[][] CONS = {
            {"kkh", "ক্ষ"}, {"ksh", "ক্ষ"}, {"chh", "ছ"}, {"jh", "ঝ"}, {"kh", "খ"}, {"gh", "ঘ"}, {"ch", "চ"},
            {"th", "থ"}, {"dh", "ধ"}, {"ph", "ফ"}, {"bh", "ভ"}, {"sh", "শ"}, {"rh", "ঢ়"},
            {"k", "ক"}, {"g", "গ"}, {"c", "চ"}, {"j", "জ"}, {"t", "ত"}, {"d", "দ"}, {"n", "ন"},
            {"p", "প"}, {"f", "ফ"}, {"b", "ব"}, {"v", "ভ"}, {"m", "ম"}, {"z", "য"}, {"r", "র"},
            {"l", "ল"}, {"s", "স"}, {"h", "হ"}, {"y", "য়"}, {"q", "ক"}, {"x", "ক্স"}
    };

    private static String[] find(String[][] table, String s, int i) {
        String[] best = null;
        for (String[] row : table) {
            if (s.startsWith(row[0], i) && (best == null || row[0].length() > best[0].length())) best = row;
        }
        return best;
    }

    public static String convert(String in) {
        String s = in.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder();
        boolean prevCons = false;
        int i = 0;
        while (i < s.length()) {
            String[] m = find(OTHER, s, i);
            String[] v = find(VOW, s, i);
            String[] c = find(CONS, s, i);
            // "ng" wins over n+g only when it is not followed by a vowel-less conjunct start
            if (m != null && m[0].equals("ng") && c != null && c[0].length() >= 2) m = null;
            if (m != null) {
                out.append(m[1]);
                i += m[0].length();
                prevCons = false;
            } else if (v != null) {
                out.append(prevCons ? v[2] : v[1]);
                i += v[0].length();
                prevCons = false;
            } else if (c != null) {
                String cc = c[1];
                if (c[0].equals("y") && prevCons) cc = "য";
                if (prevCons) out.append('্');
                out.append(cc);
                prevCons = true;
                i += c[0].length();
            } else {
                out.append(s.charAt(i));
                i++;
                prevCons = false;
            }
        }
        return out.toString();
    }
}
