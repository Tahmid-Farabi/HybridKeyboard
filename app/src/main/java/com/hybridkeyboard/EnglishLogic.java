package com.hybridkeyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** English typing helpers: capitalisation, word extraction, suggestions and autocorrect. Pure Java. */
public final class EnglishLogic {
    public static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz'";
    private static final Map<String, String> TYPOS = new HashMap<>();
    static {
        String[] t = {
            "i", "I", "im", "I'm", "ive", "I've", "ill", "I'll", "id", "I'd",
            "dont", "don't", "cant", "can't", "wont", "won't", "didnt", "didn't", "doesnt", "doesn't",
            "isnt", "isn't", "wasnt", "wasn't", "arent", "aren't", "werent", "weren't", "couldnt", "couldn't",
            "wouldnt", "wouldn't", "shouldnt", "shouldn't", "havent", "haven't", "hasnt", "hasn't", "hadnt", "hadn't",
            "youre", "you're", "theyre", "they're", "thats", "that's", "whats", "what's", "lets", "let's",
            "teh", "the", "adn", "and", "taht", "that", "thier", "their", "recieve", "receive",
            "definately", "definitely", "seperate", "separate", "wich", "which", "becuase", "because", "beleive", "believe",
            "freind", "friend", "wierd", "weird", "untill", "until", "tommorow", "tomorrow", "tomorow", "tomorrow",
            "alot", "a lot", "thankyou", "thank you", "occured", "occurred", "wont", "won't", "yuo", "you",
            "jsut", "just", "waht", "what", "hte", "the", "nad", "and", "tihs", "this", "sould", "should"
        };
        for (int i = 0; i + 1 < t.length; i += 2) TYPOS.put(t[i], t[i + 1]);
    }

    private EnglishLogic() {}

    public static boolean isWordChar(int cp) {
        return Character.isLetterOrDigit(cp) || cp == '\'' || cp == '’';
    }

    /** The word being typed (trailing run of letters/digits/apostrophes), without leading apostrophes. */
    public static String currentWord(CharSequence before) {
        int i = before.length();
        while (i > 0) {
            int cp = Character.codePointBefore(before, i);
            if (!isWordChar(cp)) break;
            i -= Character.charCount(cp);
        }
        while (i < before.length() && (before.charAt(i) == '\'' || before.charAt(i) == '’')) i++;
        return before.subSequence(i, before.length()).toString();
    }

    /** True if the next typed letter should be capitalised (start of text / sentence / line). */
    public static boolean shouldAutoCap(CharSequence before) {
        int i = before.length();
        if (i == 0) return true;
        int ws = 0;
        while (i > 0 && (before.charAt(i - 1) == ' ' || before.charAt(i - 1) == '\t' || before.charAt(i - 1) == ' ')) {
            i--;
            ws++;
        }
        if (i == 0) return true;
        if (before.charAt(i - 1) == '\n') return true;
        if (ws == 0) return false;
        int j = i;
        while (j > 0 && "\"')]}”’".indexOf(before.charAt(j - 1)) >= 0) j--;
        if (j == 0) return false;
        char c = before.charAt(j - 1);
        return c == '.' || c == '!' || c == '?' || c == '…' || c == '।';
    }

    public static String matchCase(String suggestion, String typed) {
        if (typed.length() > 1 && typed.equals(typed.toUpperCase()) && !typed.equals(typed.toLowerCase())) {
            return suggestion.toUpperCase();
        }
        if (!typed.isEmpty() && Character.isUpperCase(typed.charAt(0))) {
            if (suggestion.isEmpty()) return suggestion;
            return Character.toUpperCase(suggestion.charAt(0)) + suggestion.substring(1);
        }
        return suggestion;
    }

    private static boolean hasDigit(String s) {
        for (int i = 0; i < s.length(); i++) if (Character.isDigit(s.charAt(i))) return true;
        return false;
    }

    /** What the suggestion strip shows and what a separator key will auto-apply. */
    public static final class Result {
        public final List<String> items;        // up to 3 entries: [left, centre, right]
        public final String autocorrect;        // replacement applied on space/punctuation, or null
        Result(List<String> items, String autocorrect) {
            this.items = items;
            this.autocorrect = autocorrect;
        }
    }

    public static Result suggest(String typed, WordList dict, boolean allowCapitalisedCorrection) {
        List<String> none = new ArrayList<>();
        if (typed.isEmpty() || hasDigit(typed)) return new Result(none, null);
        String lower = typed.toLowerCase();
        boolean known = dict.contains(typed);
        boolean capital = Character.isUpperCase(typed.charAt(0));
        boolean allCaps = typed.length() > 1 && typed.equals(typed.toUpperCase());
        boolean mixed = !typed.equals(lower) && !capital && !allCaps; // e.g. iPhone
        boolean mayCorrect = !allCaps && !mixed && (!capital || allowCapitalisedCorrection);

        String auto = null;
        String typo = TYPOS.get(lower);
        if (lower.equals("i") && typed.equals("i")) {
            auto = "I";
        } else if (typo != null && mayCorrect && !typo.equals(typed)) {
            auto = matchCase(typo, typed);
        } else if (!known && mayCorrect && typed.length() > 2) {
            for (String f : dict.corrections(typed, 3)) {
                if (dict.rankOf(f) < 60000) {
                    auto = matchCase(f, typed);
                    break;
                }
            }
        }

        List<String> cands = new ArrayList<>();
        if (auto != null) cands.add(auto);
        if (known) {
            // a valid word: offer completions first, and only corrections that are more common than it
            for (String c : dict.complete(typed, 4)) addUnique(cands, matchCase(c, typed), typed);
            int typedRank = dict.rankOf(typed);
            for (String f : dict.corrections(typed, 3)) {
                if (dict.rankOf(f) < typedRank) addUnique(cands, matchCase(f, typed), typed);
            }
        } else {
            for (String f : dict.corrections(typed, 3)) addUnique(cands, matchCase(f, typed), typed);
            for (String c : dict.complete(typed, 4)) addUnique(cands, matchCase(c, typed), typed);
        }

        List<String> items = new ArrayList<>();
        if (known || cands.isEmpty()) {
            items.add(cands.size() > 0 ? cands.get(0) : "");
            items.add(typed);
            items.add(cands.size() > 1 ? cands.get(1) : "");
        } else {
            items.add(typed);
            items.add(cands.get(0));
            items.add(cands.size() > 1 ? cands.get(1) : "");
        }
        return new Result(items, auto);
    }

    private static boolean isModifier(int cp) {
        return cp == 0xFE0F || cp == 0xFE0E || cp == 0x20E3 || (cp >= 0x1F3FB && cp <= 0x1F3FF)
                || (cp >= 0xE0020 && cp <= 0xE007F);
    }

    /** UTF-16 length of the last user-perceived character (handles emoji sequences). */
    public static int backspaceLength(CharSequence before) {
        int n = before.length();
        if (n == 0) return 0;
        int i = n;
        while (true) {
            int cp = Character.codePointBefore(before, i);
            i -= Character.charCount(cp);
            while (isModifier(cp) && i > 0) {
                cp = Character.codePointBefore(before, i);
                i -= Character.charCount(cp);
            }
            if (cp >= 0x1F1E6 && cp <= 0x1F1FF && i > 0) {
                int prev = Character.codePointBefore(before, i);
                if (prev >= 0x1F1E6 && prev <= 0x1F1FF) i -= Character.charCount(prev);
            }
            if (i > 0 && before.charAt(i - 1) == '\u200D') {
                i--;
                if (i > 0) continue;
            }
            break;
        }
        return n - i;
    }

    private static void addUnique(List<String> list, String s, String typed) {
        if (s.equalsIgnoreCase(typed) && s.equals(typed)) return;
        if (!list.contains(s)) list.add(s);
    }
}
