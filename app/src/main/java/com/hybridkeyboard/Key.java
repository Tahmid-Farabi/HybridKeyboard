package com.hybridkeyboard;

import android.graphics.RectF;

/** One key of a keyboard layout. */
final class Key {
    static final int TEXT = 0;
    static final int SHIFT = 1;
    static final int DELETE = 2;
    static final int ENTER = 3;
    static final int SPACE = 4;
    static final int SYMBOLS = 5;      // ?123 / ?1#  -> symbol page 1
    static final int ABC = 6;          // back to letters
    static final int EMOJI = 7;
    static final int GLOBE = 8;        // English <-> Bangla
    static final int FOURDOT = 9;      // Bangla: cycle the three character groups
    static final int REF = 10;         // Bangla ref
    static final int YA = 11;          // Bangla ya-phala
    static final int RA = 12;          // Bangla ra-phala
    static final int SYMBOLS2 = 13;    // =\<  -> symbol page 2
    static final int NUMPAD = 14;      // 1234 -> numeric pad
    static final int DIGITS = 15;      // Bangla: toggle Bengali / Latin digits
    static final int SPACER = 99;

    static final int STYLE_LETTER = 0;
    static final int STYLE_FUNC = 1;
    static final int STYLE_PILL = 2;
    static final int STYLE_BLUE = 3;

    final int type;
    final String label;     // text drawn on the key ("" for icon keys)
    final String out;       // text committed for TEXT keys
    final String hint;      // small hint drawn in the top-right corner
    final String[] popups;  // long-press alternatives (may be null)
    final float weight;
    final int style;
    float textScale = 1f;
    final RectF cell = new RectF(); // full cell incl. gaps (hit testing)
    final RectF rect = new RectF(); // drawn rectangle

    Key(int type, String label, String out, String hint, String[] popups, float weight, int style) {
        this.type = type;
        this.label = label == null ? "" : label;
        this.out = out == null ? "" : out;
        this.hint = hint;
        this.popups = popups;
        this.weight = weight;
        this.style = style;
    }

    static Key text(String label, String out, float w, int style) {
        return new Key(TEXT, label, out, null, null, w, style);
    }

    static Key special(int type, String label, float w, int style) {
        return new Key(type, label, "", null, null, w, style);
    }

    static Key spacer(float w) {
        return new Key(SPACER, "", "", null, null, w, STYLE_LETTER);
    }

    boolean isText() { return type == TEXT; }
}
