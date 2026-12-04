package com.ethera.keys;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tiny local JSON storage. Everything stays on the device in the app's private folder. */
public final class Store {
    public static final String NOTES = "notes.json";
    public static final String CLIPS = "clips.json";
    public static final String SHORTCUTS = "shortcuts.json";
    private static final Object LOCK = new Object();

    public static class Item {
        public long id;
        public String text = "";
        public boolean pinned;
        public long ts;
    }

    public static String read(Context c, String name) {
        synchronized (LOCK) {
            File f = new File(c.getFilesDir(), name);
            if (!f.exists()) return "";
            try (FileInputStream in = new FileInputStream(f)) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] b = new byte[4096];
                int n;
                while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                return bo.toString("UTF-8");
            } catch (Exception e) {
                return "";
            }
        }
    }

    public static void write(Context c, String name, String data) {
        synchronized (LOCK) {
            try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), name))) {
                o.write(data.getBytes("UTF-8"));
            } catch (Exception ignored) {
            }
        }
    }

    public static void delete(Context c, String name) {
        synchronized (LOCK) {
            new File(c.getFilesDir(), name).delete();
        }
    }

    public static JSONObject object(Context c, String name) {
        try {
            String s = read(c, name);
            return s.isEmpty() ? new JSONObject() : new JSONObject(s);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static List<Item> items(Context c, String file) {
        List<Item> out = new ArrayList<>();
        try {
            String s = read(c, file);
            if (!s.isEmpty()) {
                JSONArray a = new JSONArray(s);
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    Item it = new Item();
                    it.id = o.optLong("id");
                    it.text = o.optString("text");
                    it.pinned = o.optBoolean("pinned");
                    it.ts = o.optLong("ts");
                    out.add(it);
                }
            }
        } catch (Exception ignored) {
        }
        sort(out);
        return out;
    }

    public static void sort(List<Item> l) {
        Collections.sort(l, (a, b) -> {
            if (a.pinned != b.pinned) return a.pinned ? -1 : 1;
            return Long.compare(b.ts, a.ts);
        });
    }

    public static void saveItems(Context c, String file, List<Item> l) {
        try {
            JSONArray a = new JSONArray();
            for (Item it : l) {
                JSONObject o = new JSONObject();
                o.put("id", it.id);
                o.put("text", it.text);
                o.put("pinned", it.pinned);
                o.put("ts", it.ts);
                a.put(o);
            }
            write(c, file, a.toString());
        } catch (Exception ignored) {
        }
    }

    public static Map<String, String> shortcuts(Context c) {
        Map<String, String> m = new LinkedHashMap<>();
        String s = read(c, SHORTCUTS);
        if (s.isEmpty()) {
            m.put("omw", "On my way!");
            m.put("brb", "Be right back");
            m.put("ty", "Thank you!");
            m.put("np", "No problem");
            m.put("gm", "Good morning");
            m.put("gn", "Good night");
            m.put("asw", "Assalamu alaikum");
            m.put("jkl", "Jazakallahu khairan");
            saveShortcuts(c, m);
            return m;
        }
        try {
            JSONObject o = new JSONObject(s);
            Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String k = it.next();
                m.put(k, o.optString(k));
            }
        } catch (Exception ignored) {
        }
        return m;
    }

    public static void saveShortcuts(Context c, Map<String, String> m) {
        try {
            JSONObject o = new JSONObject();
            for (Map.Entry<String, String> e : m.entrySet()) o.put(e.getKey(), e.getValue());
            write(c, SHORTCUTS, o.toString());
        } catch (Exception ignored) {
        }
    }
}
