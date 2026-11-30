package com.hybridkeyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Offline emoji database (assets/emoji.tsv) with category browsing and keyword search. Pure Java. */
public final class EmojiDb {
    public static final String[] GROUPS =
            {"smileys", "people", "animals", "food", "activities", "travel", "objects", "symbols", "flags"};

    public static final class Entry {
        public final String group, text, name, keywords, bengali;
        final String hay;
        Entry(String group, String text, String name, String keywords, String bengali) {
            this.group = group;
            this.text = text;
            this.name = name;
            this.keywords = keywords;
            this.bengali = bengali;
            this.hay = " " + keywords.toLowerCase(Locale.ROOT) + " ";
        }
    }

    private final List<Entry> all = new ArrayList<>();

    public static EmojiDb load(InputStream in) throws IOException {
        EmojiDb db = new EmojiDb();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        try {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t", -1);
                if (p.length < 4) continue;
                db.all.add(new Entry(p[0], p[1], p[2], p[3], p.length > 4 ? p[4] : ""));
            }
        } finally {
            r.close();
        }
        return db;
    }

    public List<Entry> all() { return all; }

    /** New database containing only the given entries. */
    public EmojiDb withEntries(List<Entry> entries) {
        EmojiDb d = new EmojiDb();
        d.all.addAll(entries);
        return d;
    }

    public List<Entry> group(String group) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : all) if (e.group.equals(group)) out.add(e);
        return out;
    }

    /** Case-insensitive search; every query word must match a keyword/name word (prefix) or the Bengali name. */
    public List<Entry> search(String query, int max) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        if (q.isEmpty()) return out;
        String[] terms = q.split("\\s+");
        List<int[]> scored = new ArrayList<>();
        for (int idx = 0; idx < all.size(); idx++) {
            Entry e = all.get(idx);
            int score = 0;
            boolean ok = true;
            for (String t : terms) {
                int s;
                if (e.hay.contains(" " + t + " ")) s = 3;
                else if (e.hay.contains(" " + t)) s = 2;
                else if (e.bengali.contains(t)) s = 2;
                else if (t.length() > 2 && e.hay.contains(t)) s = 1;
                else { ok = false; break; }
                score += s;
            }
            if (ok) scored.add(new int[]{score, idx});
        }
        java.util.Collections.sort(scored, new java.util.Comparator<int[]>() {
            @Override public int compare(int[] a, int[] b) {
                if (a[0] != b[0]) return b[0] - a[0];
                return a[1] - b[1];
            }
        });
        for (int[] s : scored) {
            out.add(all.get(s[1]));
            if (out.size() >= max) break;
        }
        return out;
    }

    public static List<String> groupsList() { return Arrays.asList(GROUPS); }
}
