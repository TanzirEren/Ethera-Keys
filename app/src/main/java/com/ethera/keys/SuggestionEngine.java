package com.ethera.keys;

import android.content.Context;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Suggestions, next-word prediction, auto-correct, glide matching and the
 * "follow the user's language" learning (English / Banglish / Bangla / Arabic).
 */
public class SuggestionEngine {
    public static final String[] LANGS = {"en", "bl", "bn", "ar"};
    private static final String USER = "user_words.json", BIG = "bigrams.json", STATS = "stats.json";

    static class Dict {
        String[] words = new String[0];
        Set<String> set = new HashSet<>();
        Map<String, String> bangla = new HashMap<>(); // banglish -> bangla
    }

    private final Context ctx;
    private final Dict[] dicts = new Dict[4];
    private final Map<String, Integer> user = new HashMap<>();
    private final Map<String, Map<String, Integer>> big = new HashMap<>();
    private final Set<String> ignored = new HashSet<>();
    private final int[] use = new int[4];
    private int wordsTyped;
    private int dirty;
    private Map<String, String> shortcuts = new HashMap<>();

    private static final Map<String, String> FIXES = new HashMap<>();
    private static final Map<String, String[]> SEEDS = new HashMap<>();
    private static final Map<String, String> EMOJI = new HashMap<>();

    static {
        String[] f = {"i", "I", "im", "I'm", "ive", "I've", "dont", "don't", "cant", "can't", "wont", "won't",
                "didnt", "didn't", "doesnt", "doesn't", "isnt", "isn't", "wasnt", "wasn't", "couldnt", "couldn't",
                "shouldnt", "shouldn't", "wouldnt", "wouldn't", "youre", "you're", "thats", "that's", "theyre",
                "they're", "teh", "the", "adn", "and", "taht", "that", "recieve", "receive", "definately",
                "definitely", "wierd", "weird", "seperate", "separate", "thier", "their", "becuase", "because",
                "alot", "a lot", "wanna", "want to", "gonna", "going to", "thx", "thanks", "pls", "please"};
        for (int i = 0; i < f.length; i += 2) FIXES.put(f[i], f[i + 1]);
        SEEDS.put("i", new String[]{"am", "have", "will", "can"});
        SEEDS.put("you", new String[]{"are", "can", "have", "will"});
        SEEDS.put("how", new String[]{"are", "to", "is", "much"});
        SEEDS.put("thank", new String[]{"you", "you!", "u"});
        SEEDS.put("good", new String[]{"morning", "night", "evening", "luck"});
        SEEDS.put("what", new String[]{"is", "are", "do", "about"});
        SEEDS.put("i'm", new String[]{"going", "not", "so", "sorry"});
        SEEDS.put("see", new String[]{"you", "it", "the"});
        SEEDS.put("let", new String[]{"me", "us", "you"});
        SEEDS.put("have", new String[]{"a", "to", "you", "been"});
        SEEDS.put("do", new String[]{"you", "not", "it", "that"});
        SEEDS.put("ami", new String[]{"tomake", "tumi", "ekhon", "jabo"});
        SEEDS.put("tumi", new String[]{"kemon", "ki", "kothay", "amar"});
        SEEDS.put("ki", new String[]{"korcho", "korbo", "hoyeche", "khobor"});
        SEEDS.put("kemon", new String[]{"acho", "achen", "ache", "lagche"});
        SEEDS.put("bhalo", new String[]{"achi", "lagche", "thako", "laglo"});
        SEEDS.put("kothay", new String[]{"acho", "jaccho", "theke", "ache"});
        SEEDS.put("আমি", new String[]{"তোমাকে", "এখন", "যাব", "ভালো"});
        SEEDS.put("তুমি", new String[]{"কেমন", "কি", "কোথায়", "আমার"});
        SEEDS.put("কেমন", new String[]{"আছো", "আছেন", "আছি", "লাগছে"});
        String[] e = {"love", "❤️", "heart", "❤️", "happy", "😊", "sad", "😢", "lol", "😂", "haha", "😂", "smile", "😊",
                "cry", "😭", "angry", "😡", "cool", "😎", "thanks", "🙏", "thank", "🙏", "please", "🙏", "yes", "👍",
                "ok", "👌", "good", "👍", "great", "👍", "nice", "👍", "bad", "👎", "sleep", "😴", "food", "🍔",
                "pizza", "🍕", "coffee", "☕", "tea", "🍵", "birthday", "🎂", "party", "🎉", "congrats", "🎉",
                "fire", "🔥", "star", "⭐", "sun", "☀️", "moon", "🌙", "rain", "🌧️", "money", "💰", "phone", "📱",
                "computer", "💻", "car", "🚗", "home", "🏠", "book", "📚", "music", "🎵", "game", "🎮",
                "football", "⚽", "flower", "🌸", "dog", "🐶", "cat", "🐱", "hello", "👋", "hi", "👋", "bye", "👋",
                "wow", "😮", "sorry", "🙏", "baby", "👶", "bangladesh", "🇧🇩", "eid", "🌙", "bhalobashi", "❤️",
                "bhalobasha", "❤️", "hashi", "😄", "kanna", "😭", "dukkho", "😢", "khushi", "😊", "ghum", "😴",
                "cha", "☕", "ভালোবাসা", "❤️", "হাসি", "😄", "কান্না", "😭", "ঈদ", "🌙", "বাংলাদেশ", "🇧🇩"};
        for (int i = 0; i < e.length; i += 2) EMOJI.put(e[i], e[i + 1]);
    }

    public SuggestionEngine(Context c) {
        ctx = c.getApplicationContext();
        for (int i = 0; i < 4; i++) dicts[i] = loadDict(LANGS[i]);
        loadUser();
        reloadShortcuts();
    }

    private Dict loadDict(String lang) {
        Dict d = new Dict();
        List<String> w = new ArrayList<>();
        try (InputStream in = ctx.getAssets().open("dict/" + lang + ".txt");
             BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                if (lang.equals("bl")) {
                    int sp = line.indexOf(' ');
                    String roman = sp > 0 ? line.substring(0, sp) : line;
                    if (sp > 0 && !d.bangla.containsKey(roman)) d.bangla.put(roman, line.substring(sp + 1).trim());
                    line = roman;
                }
                w.add(line);
            }
        } catch (Exception ignored) { }
        d.words = w.toArray(new String[0]);
        for (String s : d.words) d.set.add(s.toLowerCase(Locale.ROOT));
        return d;
    }

    public void reloadShortcuts() {
        shortcuts = Store.shortcuts(ctx);
    }

    private void loadUser() {
        try {
            JSONObject o = Store.object(ctx, USER);
            Iterator<String> it = o.keys();
            while (it.hasNext()) { String k = it.next(); user.put(k, o.optInt(k)); }
            JSONObject b = Store.object(ctx, BIG);
            Iterator<String> bi = b.keys();
            while (bi.hasNext()) {
                String k = bi.next();
                JSONObject m = b.optJSONObject(k);
                if (m == null) continue;
                Map<String, Integer> mm = new HashMap<>();
                Iterator<String> mi = m.keys();
                while (mi.hasNext()) { String x = mi.next(); mm.put(x, m.optInt(x)); }
                big.put(k, mm);
            }
            JSONObject s = Store.object(ctx, STATS);
            for (int i = 0; i < 4; i++) use[i] = s.optInt(LANGS[i]);
            wordsTyped = s.optInt("words");
        } catch (Exception ignored) { }
    }

    public synchronized void save() {
        try {
            JSONObject o = new JSONObject();
            for (Map.Entry<String, Integer> e : user.entrySet()) o.put(e.getKey(), e.getValue());
            Store.write(ctx, USER, o.toString());
            JSONObject b = new JSONObject();
            for (Map.Entry<String, Map<String, Integer>> e : big.entrySet()) {
                JSONObject m = new JSONObject();
                for (Map.Entry<String, Integer> x : e.getValue().entrySet()) m.put(x.getKey(), x.getValue());
                b.put(e.getKey(), m);
            }
            Store.write(ctx, BIG, b.toString());
            JSONObject s = new JSONObject();
            for (int i = 0; i < 4; i++) s.put(LANGS[i], use[i]);
            s.put("words", wordsTyped);
            Store.write(ctx, STATS, s.toString());
            dirty = 0;
        } catch (Exception ignored) { }
    }

    public synchronized void wipe() {
        user.clear(); big.clear();
        Arrays.fill(use, 0);
        wordsTyped = 0;
        Store.delete(ctx, USER); Store.delete(ctx, BIG); Store.delete(ctx, STATS);
    }

    // ---------------------------------------------------------------- helpers
    private static int idx(String lang) {
        for (int i = 0; i < 4; i++) if (LANGS[i].equals(lang)) return i;
        return 0;
    }

    private static boolean isBengali(int cp) { return cp >= 0x0980 && cp <= 0x09FF; }
    private static boolean isArabic(int cp) { return cp >= 0x0600 && cp <= 0x06FF; }

    private static int scriptOf(String w) {
        if (w.isEmpty()) return 0;
        int cp = w.codePointAt(0);
        if (isBengali(cp)) return 2;
        if (isArabic(cp)) return 3;
        return 0; // latin
    }

    private static int langScript(int li) { return li == 2 ? 2 : (li == 3 ? 3 : 0); }

    private float share(int pool) {
        float total = use[0] + use[1] + use[2] + use[3] + 4f;
        return (use[pool] + 1) / total;
    }

    private float userBoost(String lw) {
        Integer c = user.get(lw);
        return c == null ? 0f : Math.min(1.5f, 0.12f * c);
    }

    private static String applyCase(String src, String w) {
        if (src.isEmpty() || w.isEmpty()) return w;
        if (src.length() > 1 && src.equals(src.toUpperCase(Locale.ROOT)) && !src.equals(src.toLowerCase(Locale.ROOT)))
            return w.toUpperCase(Locale.ROOT);
        if (Character.isUpperCase(src.charAt(0)))
            return Character.toUpperCase(w.charAt(0)) + w.substring(1);
        return w;
    }

    private int[] pools(int li) {
        switch (li) {
            case 0: return new int[]{0, 1};
            case 1: return new int[]{1, 0};
            case 2: return new int[]{2};
            default: return new int[]{3};
        }
    }

    // ---------------------------------------------------------------- completion
    public List<String> complete(String word, String lang, int n, boolean personalize) {
        String lw = word.toLowerCase(Locale.ROOT);
        int li = idx(lang);
        Map<String, Float> best = new HashMap<>();
        for (int pool : pools(li)) {
            Dict d = dicts[pool];
            float sh = share(pool);
            float wgt;
            if (personalize) wgt = (pool == li) ? 1f + 0.3f * sh : 0.3f + 1.6f * sh;
            else wgt = (pool == li) ? 1f : 0.6f;
            for (int r = 0; r < d.words.length; r++) {
                String w = d.words[r];
                String lwd = w.toLowerCase(Locale.ROOT);
                if (!lwd.startsWith(lw)) continue;
                float base = 1f - 0.8f * r / Math.max(1, d.words.length);
                float s = base * wgt + 0.15f * lw.length() / lwd.length();
                if (personalize) s += userBoost(lwd);
                Float old = best.get(w);
                if (old == null || s > old) best.put(w, s);
            }
        }
        if (personalize) {
            int sc = langScript(li);
            for (Map.Entry<String, Integer> e : user.entrySet()) {
                String k = e.getKey();
                if (!k.startsWith(lw) || scriptOf(k) != sc) continue;
                float s = 0.6f + userBoost(k);
                Float old = best.get(k);
                if (old == null || s > old) best.put(k, s);
            }
        }
        List<Map.Entry<String, Float>> l = new ArrayList<>(best.entrySet());
        Collections.sort(l, (a, b) -> Float.compare(b.getValue(), a.getValue()));
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Float> e : l) {
            if (SensitiveFilter.isSensitive(e.getKey())) continue;
            out.add(applyCase(word, e.getKey()));
            if (out.size() >= n) break;
        }
        return out;
    }

    public List<String> nextWords(String prev, String lang, int n) {
        List<String> out = new ArrayList<>();
        String p = prev == null ? "" : prev.toLowerCase(Locale.ROOT);
        Map<String, Integer> m = big.get(p);
        if (m != null) {
            List<Map.Entry<String, Integer>> l = new ArrayList<>(m.entrySet());
            Collections.sort(l, (a, b) -> b.getValue() - a.getValue());
            for (Map.Entry<String, Integer> e : l) {
                if (!out.contains(e.getKey())) out.add(e.getKey());
                if (out.size() >= n) return out;
            }
        }
        String[] s = SEEDS.get(p);
        if (s != null) for (String x : s) { if (!out.contains(x)) out.add(x); if (out.size() >= n) return out; }
        String[] starters;
        switch (lang) {
            case "bl": starters = new String[]{"ami", "tumi", "ki"}; break;
            case "bn": starters = new String[]{"আমি", "তুমি", "কি"}; break;
            case "ar": starters = new String[]{"السلام", "أنا", "في"}; break;
            default: starters = new String[]{"I", "The", "Thanks"};
        }
        for (String x : starters) { if (!out.contains(x)) out.add(x); if (out.size() >= n) break; }
        return out;
    }

    // ---------------------------------------------------------------- correction
    private static int distance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1))
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
            }
        }
        return d[a.length()][b.length()];
    }

    public String autoCorrect(String word, String lang, boolean sentenceStart) {
        if (!lang.equals("en") || word.length() < 1) return null;
        for (int i = 0; i < word.length(); i++) if (!Character.isLetter(word.charAt(i)) && word.charAt(i) != '\'') return null;
        String lw = word.toLowerCase(Locale.ROOT);
        if (ignored.contains(lw)) return null;
        String fix = FIXES.get(word.equals("i") ? "i" : lw);
        if (fix != null) return word.equals(fix) ? null : (Character.isUpperCase(word.charAt(0)) && !fix.equals("I") && !fix.startsWith("I'") ? applyCase(word, fix) : fix);
        if (lw.length() < 3) return null;
        if (dicts[0].set.contains(lw) || dicts[1].set.contains(lw)) return null;
        Integer uc = user.get(lw);
        if (uc != null && uc >= 2) return null;
        if (Character.isUpperCase(word.charAt(0)) && !sentenceStart) return null;
        for (int i = 1; i < word.length(); i++) if (Character.isUpperCase(word.charAt(i))) return null;
        int maxD = lw.length() <= 5 ? 1 : 2;
        String bestW = null;
        int bestD = 99;
        float bestS = -1;
        Dict d = dicts[0];
        for (int r = 0; r < d.words.length; r++) {
            String w = d.words[r];
            String x = w.toLowerCase(Locale.ROOT);
            if (Math.abs(x.length() - lw.length()) > maxD || x.charAt(0) != lw.charAt(0)) continue;
            int dist = distance(lw, x);
            if (dist > maxD) continue;
            float s = 1f - 0.8f * r / d.words.length;
            if (dist < bestD || (dist == bestD && s > bestS)) { bestD = dist; bestS = s; bestW = w; }
        }
        return bestW == null ? null : applyCase(word, bestW);
    }

    public void ignore(String w) { ignored.add(w.toLowerCase(Locale.ROOT)); }

    public String expandShortcut(String word) {
        return shortcuts.get(word.toLowerCase(Locale.ROOT));
    }

    public String toBangla(String roman) {
        String k = roman.toLowerCase(Locale.ROOT);
        String b = dicts[1].bangla.get(k);
        if (b != null) return b;
        return BanglaPhonetic.convert(roman);
    }

    public String emojiFor(String word) {
        return EMOJI.get(word.toLowerCase(Locale.ROOT));
    }

    // ---------------------------------------------------------------- glide typing
    public List<String> glide(String path, String lang, int n) {
        List<String> out = new ArrayList<>();
        if (path.length() < 2) return out;
        String p = path.toLowerCase(Locale.ROOT);
        char first = p.charAt(0), last = p.charAt(p.length() - 1);
        int li = idx(lang);
        Map<String, Float> scores = new HashMap<>();
        for (int pool : pools(li)) {
            if (pool > 1) continue;
            Dict d = dicts[pool];
            float sh = share(pool);
            float wgt = (pool == li) ? 1f + 0.3f * sh : 0.3f + 1.6f * sh;
            for (int r = 0; r < d.words.length; r++) {
                String w = d.words[r].toLowerCase(Locale.ROOT);
                if (w.length() < 2 || w.charAt(0) != first) continue;
                boolean ok = true;
                for (int i = 0; i < w.length(); i++) if (w.charAt(i) < 'a' || w.charAt(i) > 'z') { ok = false; break; }
                if (!ok) continue;
                StringBuilder cw = new StringBuilder();
                for (int i = 0; i < w.length(); i++) if (i == 0 || w.charAt(i) != w.charAt(i - 1)) cw.append(w.charAt(i));
                int pi = 0;
                for (int i = 0; i < cw.length(); i++) {
                    int f = p.indexOf(cw.charAt(i), pi);
                    if (f < 0) { ok = false; break; }
                    pi = f + 1;
                }
                if (!ok) continue;
                float s = (1f - 0.8f * r / d.words.length) * wgt - 0.03f * (p.length() - cw.length()) + userBoost(w);
                if (w.charAt(w.length() - 1) == last) s += 0.5f;
                Float old = scores.get(w);
                if (old == null || s > old) scores.put(w, s);
            }
        }
        List<Map.Entry<String, Float>> l = new ArrayList<>(scores.entrySet());
        Collections.sort(l, (a, b) -> Float.compare(b.getValue(), a.getValue()));
        for (Map.Entry<String, Float> e : l) {
            if (SensitiveFilter.isSensitive(e.getKey())) continue;
            out.add(e.getKey());
            if (out.size() >= n) break;
        }
        return out;
    }

    // ---------------------------------------------------------------- learning
    public synchronized void learn(String word, String prev, String lang) {
        String lw = word.toLowerCase(Locale.ROOT);
        if (lw.length() < 2 || SensitiveFilter.isSensitive(lw)) return;
        for (int i = 0; i < lw.length(); i++) if (Character.isDigit(lw.charAt(i))) return;
        user.merge(lw, 1, Integer::sum);
        if (prev != null && !prev.isEmpty() && !SensitiveFilter.isSensitive(prev)) {
            Map<String, Integer> m = big.get(prev);
            if (m == null) { m = new HashMap<>(); big.put(prev, m); }
            m.merge(lw, 1, Integer::sum);
            if (m.size() > 12) {
                String minK = null; int minV = Integer.MAX_VALUE;
                for (Map.Entry<String, Integer> e : m.entrySet()) if (e.getValue() < minV) { minV = e.getValue(); minK = e.getKey(); }
                if (minK != null) m.remove(minK);
            }
        }
        int sc = scriptOf(lw), pool;
        if (sc == 2) pool = 2;
        else if (sc == 3) pool = 3;
        else {
            boolean inEn = dicts[0].set.contains(lw), inBl = dicts[1].set.contains(lw);
            if (inBl && !inEn) pool = 1;
            else if (inEn && !inBl) pool = 0;
            else pool = lang.equals("bl") ? 1 : 0;
        }
        use[pool]++;
        wordsTyped++;
        if (++dirty >= 25) save();
    }

    // ---------------------------------------------------------------- stats
    public int[] languageUse() { return use.clone(); }
    public int wordsTyped() { return wordsTyped; }
    public int learnedWords() { return user.size(); }

    public List<String> topWords(int n) {
        List<Map.Entry<String, Integer>> l = new ArrayList<>(user.entrySet());
        Collections.sort(l, (a, b) -> b.getValue() - a.getValue());
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : l) { out.add(e.getKey() + "  ×" + e.getValue()); if (out.size() >= n) break; }
        return out;
    }
}
