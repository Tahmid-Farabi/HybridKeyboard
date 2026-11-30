package com.hybridkeyboard;

import android.graphics.Color;

/** Gboard-inspired light palette. Bangla vowel block (yellow in the reference) is light blue. */
final class Theme {
    private Theme() {}
    static final int BACKGROUND = Color.parseColor("#ECEBF5");
    static final int KEY = Color.WHITE;
    static final int KEY_FUNC = Color.parseColor("#DFE0F8");
    static final int KEY_PRESSED = Color.parseColor("#C5C8EE");
    static final int KEY_BLUE = Color.parseColor("#C9E4FA");      // replaces the yellow vowel block
    static final int KEY_BLUE_PRESSED = Color.parseColor("#9CCBF2");
    static final int TEXT = Color.parseColor("#1B1B1F");
    static final int TEXT_HINT = Color.parseColor("#5C5E6B");
    static final int POPUP_BG = Color.WHITE;
    static final int POPUP_SELECTED = Color.parseColor("#AFC6FF");
    static final int ACCENT = Color.parseColor("#3D5AFE");
    static final int DIVIDER = Color.parseColor("#C8C9DA");
    static final int SHADOW = Color.parseColor("#33000000");
}
