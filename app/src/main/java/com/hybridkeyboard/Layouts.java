package com.hybridkeyboard;

import java.util.ArrayList;
import java.util.List;

/** Builds the key grids for every keyboard page. */
final class Layouts {
    private Layouts() {}

    static final String HINT_SMILEY = "@smiley";

    private static String[] alts(String s) {
        String[] a = new String[s.length()];
        for (int i = 0; i < s.length(); i++) a[i] = String.valueOf(s.charAt(i));
        return a;
    }

    private static String accents(String letter) {
        switch (letter) {
            case "a": return "àáâäæãåā";
            case "e": return "èéêëēėę";
            case "i": return "îïíīįì";
            case "o": return "ôöòóœøōõ";
            case "u": return "ûüùúū";
            case "c": return "çćč";
            case "n": return "ñń";
            case "s": return "ßśš";
            case "y": return "ÿ";
            case "z": return "žźż";
            case "l": return "ł";
            case "d": return "ð";
            default: return "";
        }
    }

    private static Key letter(String l, String digit) {
        String extra = accents(l);
        String[] pop;
        if (digit != null) {
            pop = alts(digit + extra);
        } else {
            pop = extra.isEmpty() ? null : alts(extra);
        }
        return new Key(Key.TEXT, l, l, digit, pop, 1f, Key.STYLE_LETTER);
    }

    private static Key sym(String s) {
        return Key.text(s, s, 1f, Key.STYLE_LETTER);
    }

    private static Key symPopup(String s, String popups) {
        return new Key(Key.TEXT, s, s, null, alts(popups), 1f, Key.STYLE_LETTER);
    }

    private static Key[] row(Key... keys) { return keys; }

    /** Row of plain symbol keys. */
    private static Key[] symRow(String chars) {
        Key[] r = new Key[chars.length()];
        for (int i = 0; i < chars.length(); i++) r[i] = sym(String.valueOf(chars.charAt(i)));
        return r;
    }

    static Key[][] english() {
        String r1 = "qwertyuiop";
        String digits = "1234567890";
        Key[] a = new Key[10];
        for (int i = 0; i < 10; i++) a[i] = letter(String.valueOf(r1.charAt(i)), String.valueOf(digits.charAt(i)));
        String r2 = "asdfghjkl";
        List<Key> b = new ArrayList<>();
        b.add(Key.spacer(0.5f));
        for (int i = 0; i < r2.length(); i++) b.add(letter(String.valueOf(r2.charAt(i)), null));
        b.add(Key.spacer(0.5f));
        String r3 = "zxcvbnm";
        List<Key> c = new ArrayList<>();
        c.add(Key.special(Key.SHIFT, "", 1.5f, Key.STYLE_FUNC));
        for (int i = 0; i < r3.length(); i++) c.add(letter(String.valueOf(r3.charAt(i)), null));
        Key del = Key.special(Key.DELETE, "", 1.5f, Key.STYLE_FUNC);
        c.add(del);
        Key comma = new Key(Key.TEXT, ",", ",", HINT_SMILEY, null, 1f, Key.STYLE_FUNC);
        Key period = new Key(Key.TEXT, ".", ".", null, alts("!?,':;-@()"), 1f, Key.STYLE_FUNC);
        Key[] d = row(
                Key.special(Key.SYMBOLS, "?123", 1.4f, Key.STYLE_PILL),
                comma,
                Key.special(Key.GLOBE, "", 1f, Key.STYLE_LETTER),
                Key.special(Key.SPACE, "", 4.2f, Key.STYLE_LETTER),
                period,
                Key.special(Key.ENTER, "", 1.4f, Key.STYLE_PILL));
        return new Key[][]{a, b.toArray(new Key[0]), c.toArray(new Key[0]), d};
    }

    private static Key[] bottomSymbols(String left, String right, boolean fromPage2) {
        Key l = Key.text(left, left, 1f, Key.STYLE_FUNC);
        Key r = Key.text(right, right, 1f, Key.STYLE_FUNC);
        return row(
                Key.special(Key.ABC, "ABC", 1.4f, Key.STYLE_PILL),
                l,
                Key.special(Key.NUMPAD, "1 2\n3 4", 1f, Key.STYLE_LETTER),
                Key.special(Key.SPACE, "", 4.2f, Key.STYLE_LETTER),
                r,
                Key.special(Key.ENTER, "", 1.4f, Key.STYLE_PILL));
    }

    static Key[][] symbols1() {
        Key[] a = symRow("1234567890");
        Key[] b = new Key[]{sym("@"), sym("#"), symPopup("£", "৳$€¥₹"), sym("_"), sym("&"),
                sym("-"), sym("+"), sym("("), sym(")"), sym("/")};
        List<Key> c = new ArrayList<>();
        c.add(Key.special(Key.SYMBOLS2, "=\\<", 1.5f, Key.STYLE_FUNC));
        String[] r3 = {"*", "\"", "'", ":", ";", "!", "?"};
        for (String s : r3) c.add(sym(s));
        c.add(Key.special(Key.DELETE, "", 1.5f, Key.STYLE_FUNC));
        return new Key[][]{a, b, c.toArray(new Key[0]), bottomSymbols(",", ".", false)};
    }

    static Key[][] symbols2() {
        Key[] a = symRow("~`|•√π÷×§Δ");
        Key[] b = symRow("€¥$¢^°={}\\");
        List<Key> c = new ArrayList<>();
        c.add(Key.special(Key.SYMBOLS, "?123", 1.5f, Key.STYLE_FUNC));
        String[] r3 = {"%", "©", "®", "™", "✓", "[", "]"};
        for (String s : r3) c.add(sym(s));
        c.add(Key.special(Key.DELETE, "", 1.5f, Key.STYLE_FUNC));
        return new Key[][]{a, b, c.toArray(new Key[0]), bottomSymbols("<", ">", true)};
    }

    static Key[][] numpad() {
        float w = 2.5f;
        Key[] a = row(num("1"), num("2"), num("3"), Key.special(Key.DELETE, "", w, Key.STYLE_FUNC));
        Key[] b = row(num("4"), num("5"), num("6"), fn(".", w));
        Key[] c = row(num("7"), num("8"), num("9"), fn(",", w));
        Key[] d = row(Key.special(Key.ABC, "ABC", w, Key.STYLE_PILL), num("0"),
                Key.special(Key.SPACE, "", w, Key.STYLE_LETTER), Key.special(Key.ENTER, "", w, Key.STYLE_PILL));
        return new Key[][]{a, b, c, d};
    }

    private static Key num(String s) { return Key.text(s, s, 2.5f, Key.STYLE_LETTER); }

    private static Key fn(String s, float w) { return Key.text(s, s, w, Key.STYLE_FUNC); }

    // ------------------------------------------------------------------ Bangla

    private static Key[][] fromData(String[][] data) {
        Key[][] rows = new Key[data.length][];
        for (int r = 0; r < data.length; r++) {
            List<Key> keys = new ArrayList<>();
            for (String cell : data[r]) {
                String[] f = cell.split("\\|", -1);
                String label = f[0], out = f[1], special = f[2], popup = f[3], style = f[4];
                float w = Float.parseFloat(f[5]);
                int st = "B".equals(style) ? Key.STYLE_BLUE : Key.STYLE_LETTER;
                if (special.isEmpty() && label.isEmpty() && out.isEmpty()) {
                    keys.add(Key.spacer(w));
                } else if (special.isEmpty()) {
                    String[] pop = popup.isEmpty() ? null : alts(popup);
                    keys.add(new Key(Key.TEXT, label, out, popup.isEmpty() ? null : popup, pop, w, st));
                } else {
                    switch (special) {
                        case "DEL": keys.add(Key.special(Key.DELETE, "", w, Key.STYLE_FUNC)); break;
                        case "REF": keys.add(Key.special(Key.REF, label, w, st)); break;
                        case "YA": keys.add(Key.special(Key.YA, label, w, st)); break;
                        case "RA": keys.add(Key.special(Key.RA, label, w, st)); break;
                        case "FOURDOT": keys.add(Key.special(Key.FOURDOT, "", w, Key.STYLE_FUNC)); break;
                        case "SYM": keys.add(Key.special(Key.SYMBOLS, "?1#", w, Key.STYLE_PILL)); break;
                        case "EMOJI": keys.add(Key.special(Key.EMOJI, "", w, Key.STYLE_FUNC)); break;
                        case "GLOBE": keys.add(Key.special(Key.GLOBE, "", w, Key.STYLE_LETTER)); break;
                        case "SPACE": keys.add(Key.special(Key.SPACE, "", w, Key.STYLE_LETTER)); break;
                        case "ENTER": keys.add(Key.special(Key.ENTER, "", w, Key.STYLE_PILL)); break;
                        default: keys.add(Key.spacer(w)); break;
                    }
                }
            }
            rows[r] = keys.toArray(new Key[0]);
        }
        return rows;
    }

    /** page 0..2 = the three character groups of the reference keyboard (cycled by the four-dot key). */
    static Key[][] bangla(int page) {
        switch (page) {
            case 1: return fromData(BanglaData.PAGE2);
            case 2: return fromData(BanglaData.PAGE3);
            default: return fromData(BanglaData.PAGE1);
        }
    }

    static Key[][] banglaSymbols(boolean bengaliDigits) {
        Key[][] rows = fromData(BanglaData.SYMBOLS);
        Key[] digitRow = new Key[10];
        String latin = "1234567890";
        for (int i = 0; i < 10; i++) {
            // keys are laid out 1..9,0 ; Bengali digit for the same position
            int n = (i + 1) % 10;
            String bd = BanglaEngine.BENGALI_DIGITS[n];
            String ld = String.valueOf(latin.charAt(i));
            if (bengaliDigits) {
                digitRow[i] = new Key(Key.TEXT, bd, bd, ld, alts(ld), 1f, Key.STYLE_LETTER);
            } else {
                digitRow[i] = new Key(Key.TEXT, ld, ld, bd, alts(bd), 1f, Key.STYLE_LETTER);
            }
        }
        rows[0] = digitRow;
        rows[rows.length - 1] = row(
                Key.special(Key.ABC, "কখ", 2.0f, Key.STYLE_PILL),
                Key.special(Key.DIGITS, bengaliDigits ? "123" : "১২৩", 1.5f, Key.STYLE_FUNC),
                Key.special(Key.SPACE, "", 4.5f, Key.STYLE_LETTER),
                Key.special(Key.ENTER, "", 2.0f, Key.STYLE_PILL));
        return rows;
    }
}
