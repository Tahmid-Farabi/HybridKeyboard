package com.hybridkeyboard;

import android.content.Context;
import android.content.SharedPreferences;

/** Small wrapper around SharedPreferences. Everything stays on the device. */
final class Prefs {
    static final String NAME = "hybrid_keyboard_prefs";
    static final String K_VIBRATE = "vibrate";
    static final String K_SOUND = "sound";
    static final String K_SUGGEST = "suggest";
    static final String K_AUTOCORRECT = "autocorrect";
    static final String K_AUTOCAP = "autocap";
    static final String K_DOUBLE_SPACE = "double_space";
    static final String K_HINTS = "hints";
    static final String K_PREVIEW = "preview";
    static final String K_HEIGHT = "height_percent";
    static final String K_LANG = "last_lang";
    static final String K_RECENT = "recent_emoji";
    static final String K_USER_EN = "user_words_en";
    static final String K_USER_BN = "user_words_bn";

    private final SharedPreferences sp;

    Prefs(Context c) {
        sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    SharedPreferences raw() { return sp; }
    boolean vibrate() { return sp.getBoolean(K_VIBRATE, true); }
    boolean sound() { return sp.getBoolean(K_SOUND, false); }
    boolean suggest() { return sp.getBoolean(K_SUGGEST, true); }
    boolean autocorrect() { return sp.getBoolean(K_AUTOCORRECT, true); }
    boolean autocap() { return sp.getBoolean(K_AUTOCAP, true); }
    boolean doubleSpace() { return sp.getBoolean(K_DOUBLE_SPACE, true); }
    boolean hints() { return sp.getBoolean(K_HINTS, true); }
    boolean preview() { return sp.getBoolean(K_PREVIEW, true); }
    int heightPercent() { return sp.getInt(K_HEIGHT, 100); }
    boolean lastBangla() { return "bn".equals(sp.getString(K_LANG, "en")); }
    void setLastBangla(boolean bn) { sp.edit().putString(K_LANG, bn ? "bn" : "en").apply(); }
    String recentEmoji() { return sp.getString(K_RECENT, ""); }
    void setRecentEmoji(String s) { sp.edit().putString(K_RECENT, s).apply(); }
    String get(String k) { return sp.getString(k, ""); }
    void put(String k, String v) { sp.edit().putString(k, v).apply(); }
}
