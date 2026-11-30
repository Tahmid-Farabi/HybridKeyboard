package com.hybridkeyboard;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Offline word list ordered by frequency rank (line number = rank). Pure Java. */
public final class WordList {
    private final String alphabet;
    private final String[] keys;     // sorted, case-folded
    private final String[] canon;    // canonical spelling, parallel to keys
    private final int[] rank;        // lower = more frequent
    private final Map<String, Integer> user = new HashMap<>(); // learned words (key -> use count)
    private final Map<String, String> userCanon = new HashMap<>();

    public WordList(List<String> wordsInRankOrder, String alphabet) {
        this.alphabet = alphabet;
        Map<String, int[]> best = new HashMap<>();
        Map<String, String> canonical = new HashMap<>();
        for (int i = 0; i < wordsInRankOrder.size(); i++) {
            String w = wordsInRankOrder.get(i).trim();
            if (w.isEmpty()) continue;
            String k = fold(w);
            if (!best.containsKey(k)) {
                best.put(k, new int[]{i});
                canonical.put(k, w);
            }
        }
        String[] ks = best.keySet().toArray(new String[0]);
        Arrays.sort(ks);
        keys = ks;
        canon = new String[ks.length];
        rank = new int[ks.length];
        for (int i = 0; i < ks.length; i++) {
            canon[i] = canonical.get(ks[i]);
            rank[i] = best.get(ks[i])[0];
        }
    }

    public static WordList load(InputStream in, String alphabet) throws IOException {
        List<String> words = new ArrayList<>();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        try {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) words.add(line);
            }
        } finally {
            r.close();
        }
        return new WordList(words, alphabet);
    }

    public static String fold(String s) {
        return s.toLowerCase(java.util.Locale.ROOT).replace('’', '\'');
    }

    public int size() { return keys.length; }

    private int indexOf(String key) {
        return Arrays.binarySearch(keys, key);
    }

    public boolean contains(String word) {
        String k = fold(word);
        return indexOf(k) >= 0 || user.containsKey(k);
    }

    /** Rank of the word, Integer.MAX_VALUE if unknown. */
    public int rankOf(String word) {
        String k = fold(word);
        int i = indexOf(k);
        if (i >= 0) return rank[i];
        if (user.containsKey(k)) return 5000 - Math.min(user.get(k), 4000);
        return Integer.MAX_VALUE;
    }

    public String canonical(String word) {
        String k = fold(word);
        int i = indexOf(k);
        if (i >= 0) return canon[i];
        String u = userCanon.get(k);
        return u != null ? u : word;
    }

    public void learn(String word) {
        String k = fold(word);
        if (k.length() < 2) return;
        Integer c = user.get(k);
        user.put(k, c == null ? 1 : c + 1);
        if (!userCanon.containsKey(k)) userCanon.put(k, word);
    }

    public Map<String, Integer> userWords() { return user; }

    /** Most frequent words starting with prefix (excluding the prefix itself). */
    public List<String> complete(String prefix, int max) {
        String p = fold(prefix);
        List<Integer> bestRank = new ArrayList<>();
        List<String> bestWord = new ArrayList<>();
        int start = Arrays.binarySearch(keys, p);
        if (start < 0) start = -start - 1;
        for (int i = start; i < keys.length && keys[i].startsWith(p); i++) {
            if (keys[i].length() == p.length()) continue;
            insertBest(bestRank, bestWord, rank[i], canon[i], max);
        }
        for (Map.Entry<String, Integer> e : user.entrySet()) {
            String k = e.getKey();
            if (k.startsWith(p) && k.length() > p.length() && indexOf(k) < 0) {
                insertBest(bestRank, bestWord, 5000 - Math.min(e.getValue(), 4000), userCanon.get(k), max);
            }
        }
        return bestWord;
    }

    private static void insertBest(List<Integer> ranks, List<String> words, int r, String w, int max) {
        int pos = ranks.size();
        while (pos > 0 && ranks.get(pos - 1) > r) pos--;
        if (pos >= max) return;
        ranks.add(pos, r);
        words.add(pos, w);
        if (ranks.size() > max) {
            ranks.remove(ranks.size() - 1);
            words.remove(words.size() - 1);
        }
    }

    /** Dictionary words within one edit (delete / transpose / replace / insert), most frequent first. */
    public List<String> corrections(String word, int max) {
        String w = fold(word);
        List<Integer> bestRank = new ArrayList<>();
        List<String> bestWord = new ArrayList<>();
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        int n = w.length();
        for (int i = 0; i < n; i++) {
            consider(w.substring(0, i) + w.substring(i + 1), w, seen, bestRank, bestWord, max);
        }
        for (int i = 0; i + 1 < n; i++) {
            consider(w.substring(0, i) + w.charAt(i + 1) + w.charAt(i) + w.substring(i + 2),
                    w, seen, bestRank, bestWord, max);
        }
        for (int i = 0; i < n; i++) {
            for (int a = 0; a < alphabet.length(); a++) {
                consider(w.substring(0, i) + alphabet.charAt(a) + w.substring(i + 1), w, seen, bestRank, bestWord, max);
            }
        }
        for (int i = 0; i <= n; i++) {
            for (int a = 0; a < alphabet.length(); a++) {
                consider(w.substring(0, i) + alphabet.charAt(a) + w.substring(i), w, seen, bestRank, bestWord, max);
            }
        }
        return bestWord;
    }

    private void consider(String cand, String original, java.util.HashSet<String> seen,
                          List<Integer> bestRank, List<String> bestWord, int max) {
        if (cand.isEmpty() || cand.equals(original) || !seen.add(cand)) return;
        int i = indexOf(cand);
        if (i >= 0) {
            insertBest(bestRank, bestWord, rank[i], canon[i], max);
        } else if (user.containsKey(cand)) {
            insertBest(bestRank, bestWord, 5000 - Math.min(user.get(cand), 4000), userCanon.get(cand), max);
        }
    }
}
