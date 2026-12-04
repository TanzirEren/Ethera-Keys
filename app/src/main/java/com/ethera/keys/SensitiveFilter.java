package com.ethera.keys;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Privacy Shield. Anything that matches adult / sexual terms is NEVER written to storage:
 * not to learned words, not to clipboard history, not to notes, not to statistics.
 */
public final class SensitiveFilter {
    private static final String[] CONTAINS = {
            "xhamster", "xvideos", "xnxx", "pornhub", "porn", "redtube", "youporn", "brazzers",
            "hentai", "nsfw", "xxx", "onlyfans", "chudachudi", "sexvideo", "sexchat", "camgirl",
            "পর্ন", "পর্নো", "চুদা", "চুদি", "সেক্স", "যৌনকর্ম"
    };
    private static final Set<String> TOKENS = new HashSet<>(Arrays.asList(
            "sex", "sexy", "nude", "nudes", "naked", "milf", "horny", "erotic", "blowjob", "handjob",
            "boobs", "pussy", "cumshot", "orgasm", "fetish", "bdsm", "escort", "chuda", "magi",
            "nongra", "sexi", "xnxx", "xvideo", "nangta", "ন্যাংটা", "মাগি"
    ));

    private SensitiveFilter() {}

    public static boolean isSensitive(String text) {
        if (text == null || text.isEmpty()) return false;
        String s = text.toLowerCase(Locale.ROOT);
        for (String c : CONTAINS) if (s.contains(c)) return true;
        StringBuilder tok = new StringBuilder();
        for (int i = 0; i <= s.length(); i++) {
            char ch = i < s.length() ? s.charAt(i) : ' ';
            if (Character.isLetterOrDigit(ch) || Character.getType(ch) == Character.NON_SPACING_MARK
                    || Character.getType(ch) == Character.COMBINING_SPACING_MARK) {
                tok.append(ch);
            } else {
                if (tok.length() > 0 && TOKENS.contains(tok.toString())) return true;
                tok.setLength(0);
            }
        }
        return false;
    }
}
