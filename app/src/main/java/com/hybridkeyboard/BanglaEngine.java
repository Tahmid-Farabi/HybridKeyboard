package com.hybridkeyboard;

/**
 * Bengali typing rules (pure Java, no Android dependency so it can be unit tested).
 *
 * Behaviour is taken from the reference "Bangla Board" keyboard:
 *  - every key commits Unicode directly (consonants, vowels, kar signs, conjunct keys);
 *  - the ref key commits RA + HASANTA (U+09B0 U+09CD) so that it renders as a ref over the next consonant;
 *  - the ya-phala key commits HASANTA + YA; after a RA it commits ZWJ + HASANTA + YA so that the
 *    result is "র‍্য" (RA + ya-phala) instead of a ref + YA;
 *  - the ra-phala key commits HASANTA + RA.
 */
public final class BanglaEngine {
    public static final char HASANTA = '্';
    public static final char ZWJ = '‍';
    public static final char ZWNJ = '‌';
    public static final char RA = 'র';
    public static final char YA = 'য';
    public static final String REF = "র্";
    public static final String YA_PHALA = "্য";
    public static final String RA_PHALA = "্র";
    public static final String[] BENGALI_DIGITS =
            {"০", "১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯"};

    private BanglaEngine() {}

    /** Text to insert when the ya-phala key is pressed, given the text before the cursor. */
    public static String yaPhala(CharSequence before) {
        int n = before.length();
        if (n > 0 && before.charAt(n - 1) == RA) {
            // a RA that is itself the tail of a conjunct (…্র) behaves like any other consonant
            return ZWJ + YA_PHALA;
        }
        return YA_PHALA;
    }

    public static boolean isBengaliConsonant(int cp) {
        return (cp >= 0x0995 && cp <= 0x09B9) || cp == 0x09DC || cp == 0x09DD || cp == 0x09DF || cp == 0x09CE;
    }

    public static boolean isBengaliChar(int cp) {
        return (cp >= 0x0980 && cp <= 0x09FF) || cp == ZWJ || cp == ZWNJ;
    }

    /**
     * Number of UTF-16 chars to delete for one backspace press.
     * Deleting a conjunct tail (HASANTA + consonant) removes both so that no dangling hasanta is left;
     * the ZWJ used by RA + ya-phala is removed together with it.
     */
    public static int backspaceLength(CharSequence before) {
        int n = before.length();
        if (n == 0) return 0;
        int last = Character.codePointBefore(before, n);
        int lastLen = Character.charCount(last);
        int idx = n - lastLen;
        if (isBengaliConsonant(last) && idx >= 1 && before.charAt(idx - 1) == HASANTA) {
            int len = lastLen + 1;
            if (idx >= 2 && before.charAt(idx - 2) == ZWJ) len++;
            return len;
        }
        return lastLen;
    }

    /** Trailing run of Bengali characters (the word being typed), or "" if none. */
    public static String currentWord(CharSequence before) {
        int i = before.length();
        while (i > 0) {
            int cp = Character.codePointBefore(before, i);
            if (!isBengaliChar(cp) || cp == 0x0964 || (cp >= 0x09E6 && cp <= 0x09EF)) break;
            i -= Character.charCount(cp);
        }
        return before.subSequence(i, before.length()).toString();
    }
}
