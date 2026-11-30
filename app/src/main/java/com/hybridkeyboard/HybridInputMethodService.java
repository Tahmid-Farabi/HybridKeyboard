package com.hybridkeyboard;

import android.content.Intent;
import android.graphics.Paint;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The English + Bangla system keyboard. */
public class HybridInputMethodService extends InputMethodService
        implements KeyboardView.Listener, ToolbarView.Listener, EmojiPanel.Listener {

    private static final int MODE_LETTERS = 0, MODE_SYM1 = 1, MODE_SYM2 = 2, MODE_NUMPAD = 3;

    private Prefs prefs;
    private Handler ui;
    private FrameLayout root;
    private ToolbarView toolbar;
    private KeyboardView kv;
    private EmojiPanel emoji;
    private PopupOverlay overlay;

    private WordList enDict, bnDict;
    private EmojiDb emojiDb;
    private volatile boolean dataReady;

    private EditorInfo info;
    private boolean bangla;
    private int mode = MODE_LETTERS;
    private int bnPage;
    private boolean bnDigits;
    private int shift;               // 0 off, 1 one-shot, 2 caps lock
    private boolean shiftManual;
    private long lastShiftTap;
    private boolean emojiShown;
    private final StringBuilder searchText = new StringBuilder();

    private boolean passwordField, noSuggestField, textField, autoCapField;
    private String lastOriginal, lastCorrected;   // for undoing autocorrect with backspace
    private boolean autoSpacePending;             // a space was inserted after a suggestion
    private long lastSpaceTime;
    private int deleteWordFrom = 8;

    // ------------------------------------------------------------------ lifecycle

    @Override public void onCreate() {
        super.onCreate();
        prefs = new Prefs(this);
        ui = new Handler(Looper.getMainLooper());
        bangla = prefs.lastBangla();
        loadDataAsync();
    }

    private void loadDataAsync() {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    InputStream a = getAssets().open("en_words.txt");
                    WordList en = WordList.load(a, EnglishLogic.ALPHABET);
                    InputStream b = getAssets().open("bn_words.txt");
                    WordList bn = WordList.load(b, "");
                    restoreUserWords(en, Prefs.K_USER_EN);
                    restoreUserWords(bn, Prefs.K_USER_BN);
                    InputStream c = getAssets().open("emoji.tsv");
                    EmojiDb db = filterSupported(EmojiDb.load(c));
                    enDict = en;
                    bnDict = bn;
                    emojiDb = db;
                    dataReady = true;
                    ui.post(new Runnable() {
                        @Override public void run() {
                            if (emoji != null) {
                                emoji.setDb(emojiDb);
                                emoji.setRecents(prefs.recentEmoji());
                            }
                            updateSuggestions();
                        }
                    });
                } catch (Exception e) {
                    dataReady = false;
                }
            }
        }, "hybrid-data").start();
    }

    private EmojiDb filterSupported(EmojiDb db) {
        // keep only emoji the device font can draw (avoids empty boxes on older Android versions)
        try {
            Paint paint = new Paint();
            List<EmojiDb.Entry> ok = new ArrayList<>();
            for (EmojiDb.Entry e : db.all()) if (paint.hasGlyph(e.text)) ok.add(e);
            if (ok.size() > 200) return db.withEntries(ok);
        } catch (Throwable t) {
            // fall through: use everything
        }
        return db;
    }

    private void restoreUserWords(WordList list, String key) {
        String s = prefs.get(key);
        if (s.isEmpty()) return;
        for (String line : s.split("\n")) {
            int t = line.indexOf('\t');
            if (t <= 0) continue;
            String w = line.substring(0, t);
            int n = 1;
            try { n = Integer.parseInt(line.substring(t + 1)); } catch (NumberFormatException ignored) { }
            for (int i = 0; i < Math.min(n, 5); i++) list.learn(w);
        }
    }

    private void saveUserWords(WordList list, String key) {
        StringBuilder b = new StringBuilder();
        int count = 0;
        for (Map.Entry<String, Integer> e : list.userWords().entrySet()) {
            if (count++ > 3000) break;
            b.append(e.getKey()).append('\t').append(e.getValue()).append('\n');
        }
        prefs.put(key, b.toString());
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    @Override public View onCreateInputView() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Theme.BACKGROUND);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        toolbar = new ToolbarView(this);
        toolbar.setListener(this);
        kv = new KeyboardView(this);
        kv.setListener(this);
        emoji = new EmojiPanel(this);
        emoji.setListener(this);
        if (emojiDb != null) emoji.setDb(emojiDb);
        emoji.setRecents(prefs.recentEmoji());
        emoji.setVisibility(View.GONE);
        col.addView(toolbar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(kv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(emoji, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        overlay = new PopupOverlay(this);
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        kv.setOverlay(overlay);
        applyLayout();
        return root;
    }

    @Override public void onStartInputView(EditorInfo ei, boolean restarting) {
        super.onStartInputView(ei, restarting);
        info = ei;
        analyseField(ei);
        if (!restarting) {
            lastOriginal = null;
            autoSpacePending = false;
            searchText.setLength(0);
            if (emojiShown) hideEmoji();
            shift = 0;
            shiftManual = false;
            int cls = ei.inputType & InputType.TYPE_MASK_CLASS;
            if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME) {
                bangla = false;
                mode = MODE_NUMPAD;
            } else {
                mode = MODE_LETTERS;
                bangla = prefs.lastBangla();
            }
            bnPage = 0;
        }
        applyLayout();
        refreshShift();
        updateSuggestions();
    }

    @Override public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (kv != null) kv.cancelAll();
        if (emojiShown) hideEmoji();
    }

    @Override public void onCurrentInputMethodSubtypeChanged(InputMethodSubtype subtype) {
        super.onCurrentInputMethodSubtypeChanged(subtype);
        if (subtype == null || kv == null) return;
        String loc = subtype.getLocale();
        boolean bn = loc != null && loc.startsWith("bn");
        if (bn != bangla && mode != MODE_NUMPAD) {
            bangla = bn;
            prefs.setLastBangla(bangla);
            mode = MODE_LETTERS;
            bnPage = 0;
            applyLayout();
            refreshShift();
            updateSuggestions();
        }
    }

    @Override public void onUpdateSelection(int os, int oe, int ns, int ne, int cs, int ce) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce);
        if (ns != os || ne != oe) {
            ui.removeCallbacks(refresher);
            ui.post(refresher);
        }
    }

    private final Runnable refresher = new Runnable() {
        @Override public void run() {
            refreshShift();
            updateSuggestions();
        }
    };

    private void analyseField(EditorInfo ei) {
        int cls = ei.inputType & InputType.TYPE_MASK_CLASS;
        int var = ei.inputType & InputType.TYPE_MASK_VARIATION;
        textField = cls == InputType.TYPE_CLASS_TEXT;
        passwordField = (cls == InputType.TYPE_CLASS_TEXT && (var == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || var == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || var == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
                || (cls == InputType.TYPE_CLASS_NUMBER && (var == InputType.TYPE_NUMBER_VARIATION_PASSWORD));
        boolean special = cls == InputType.TYPE_CLASS_TEXT && (var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || var == InputType.TYPE_TEXT_VARIATION_URI || var == InputType.TYPE_TEXT_VARIATION_FILTER
                || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS);
        boolean noSugFlag = (ei.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0;
        noSuggestField = !textField || passwordField || special || noSugFlag;
        autoCapField = textField && !passwordField && !special;
    }

    // ------------------------------------------------------------------ layout

    private float dp() { return getResources().getDisplayMetrics().density; }

    private void applyLayout() {
        if (kv == null) return;
        float d = dp();
        boolean land = getResources().getDisplayMetrics().widthPixels > getResources().getDisplayMetrics().heightPixels;
        float scale = prefs.heightPercent() / 100f;
        Key[][] rows;
        float rowH;
        boolean latin = !bangla;
        if (mode == MODE_NUMPAD) {
            rows = Layouts.numpad();
            rowH = 54 * d;
        } else if (bangla) {
            if (mode == MODE_SYM1) rows = Layouts.banglaSymbols(bnDigits);
            else rows = Layouts.bangla(bnPage);
            rowH = 45 * d;
            latin = false;
        } else if (mode == MODE_SYM1) {
            rows = Layouts.symbols1();
            rowH = 52 * d;
        } else if (mode == MODE_SYM2) {
            rows = Layouts.symbols2();
            rowH = 52 * d;
        } else {
            rows = Layouts.english();
            rowH = 52 * d;
        }
        rowH *= scale * (land ? 0.78f : 1f);
        boolean searching = emoji != null && emoji.isSearch() && emojiShown;
        if (searching) {
            rows = Layouts.english();
            rowH = 46 * d * scale * (land ? 0.8f : 1f);
            latin = true;
        }
        kv.setLatinLetters(latin && mode == MODE_LETTERS || searching);
        kv.setTextSizePx((bangla && !searching ? 21 : 22) * d);
        kv.setSpaceLabel(bangla && !searching ? "বাংলা" : "English");
        kv.setEnterKind(enterKind());
        kv.setShowHints(prefs.hints());
        kv.setPreviewEnabled(prefs.preview());
        kv.setShiftState(shift);
        kv.setLayout(rows, rowH);
        toolbar.setBangla(bangla);
    }

    private int enterKind() {
        if (info == null) return Icons.ENTER_NEWLINE;
        if ((info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return Icons.ENTER_NEWLINE;
        switch (info.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_SEND: return Icons.ENTER_SEND;
            case EditorInfo.IME_ACTION_SEARCH: return Icons.ENTER_SEARCH;
            case EditorInfo.IME_ACTION_GO: return Icons.ENTER_GO;
            case EditorInfo.IME_ACTION_DONE: return Icons.ENTER_DONE;
            case EditorInfo.IME_ACTION_NEXT:
            case EditorInfo.IME_ACTION_PREVIOUS: return Icons.ENTER_NEXT;
            default: return Icons.ENTER_NEWLINE;
        }
    }

    // ------------------------------------------------------------------ feedback

    @Override public void onKeyPress(Key key) {
        if (prefs.vibrate() && kv != null) {
            kv.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
        if (prefs.sound()) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am != null) am.playSoundEffect(key.type == Key.SPACE ? AudioManager.FX_KEYPRESS_SPACEBAR
                    : key.type == Key.DELETE ? AudioManager.FX_KEYPRESS_DELETE : AudioManager.FX_KEYPRESS_STANDARD);
        }
    }

    // ------------------------------------------------------------------ keys

    @Override public void onKey(Key k, String alt) {
        switch (k.type) {
            case Key.TEXT:
                if (alt != null) typeText(alt, true);
                else typeText(textFor(k), false);
                break;
            case Key.SPACE: onSpace(); break;
            case Key.DELETE: onDelete(); break;
            case Key.ENTER: onEnter(); break;
            case Key.SHIFT: onShiftTap(); break;
            case Key.SYMBOLS: mode = MODE_SYM1; applyLayout(); break;
            case Key.SYMBOLS2: mode = MODE_SYM2; applyLayout(); break;
            case Key.NUMPAD: mode = MODE_NUMPAD; applyLayout(); break;
            case Key.ABC: mode = MODE_LETTERS; applyLayout(); refreshShift(); break;
            case Key.DIGITS: bnDigits = !bnDigits; applyLayout(); break;
            case Key.GLOBE: toggleLanguage(); break;
            case Key.EMOJI: showEmoji(); break;
            case Key.FOURDOT: bnPage = (bnPage + 1) % 3; applyLayout(); break;
            case Key.REF: commitRaw(BanglaEngine.REF); break;
            case Key.RA: commitRaw(BanglaEngine.RA_PHALA); break;
            case Key.YA: {
                InputConnection ic = getCurrentInputConnection();
                CharSequence before = ic == null ? "" : ic.getTextBeforeCursor(2, 0);
                commitRaw(BanglaEngine.yaPhala(before == null ? "" : before));
                break;
            }
            default: break;
        }
    }

    private String textFor(Key k) {
        if (!bangla && mode == MODE_LETTERS && shift != 0 && k.out.length() == 1 && Character.isLetter(k.out.charAt(0))) {
            return k.out.toUpperCase();
        }
        return k.out;
    }

    @Override public void onRepeat(Key k, int count) {
        if (k.type == Key.DELETE) {
            if (count >= deleteWordFrom && !emojiSearching()) deleteWord();
            else onDelete();
        }
    }

    @Override public void onLongPress(Key k) {
        if (k.type == Key.SPACE || k.type == Key.GLOBE) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        } else if (k.type == Key.TEXT && Layouts.HINT_SMILEY.equals(k.hint)) {
            showEmoji();
        }
    }

    private boolean emojiSearching() { return emojiShown && emoji != null && emoji.isSearch(); }

    // ------------------------------------------------------------------ text entry

    private void commitRaw(String s) {
        if (emojiSearching()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.commitText(s, 1);
        lastOriginal = null;
        autoSpacePending = false;
        updateSuggestions();
    }

    private static boolean isWordChar(String t) {
        if (t.length() != 1) return false;
        char c = t.charAt(0);
        return Character.isLetterOrDigit(c);
    }

    private void typeText(String t, boolean fromPopup) {
        if (emojiSearching()) {
            searchText.append(t);
            emoji.setQuery(searchText.toString());
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        lastOriginal = null;
        if (bangla) {
            ic.commitText(t, 1);
            autoSpacePending = false;
            updateSuggestions();
            return;
        }
        boolean wordChar = isWordChar(t) || (t.equals("'") && prevIsLetter(ic));
        ic.beginBatchEdit();
        if (!wordChar) {
            applyAutocorrect(ic);
            if (autoSpacePending && t.length() == 1 && ".,!?;:".indexOf(t.charAt(0)) >= 0) {
                CharSequence b = ic.getTextBeforeCursor(1, 0);
                if (b != null && b.length() == 1 && b.charAt(0) == ' ') ic.deleteSurroundingText(1, 0);
            }
        }
        ic.commitText(t, 1);
        ic.endBatchEdit();
        autoSpacePending = false;
        if (shift == 1 && shiftManual) { shift = 0; shiftManual = false; }
        else if (shift == 1) shift = 0;
        refreshShift();
        updateSuggestions();
    }

    private boolean prevIsLetter(InputConnection ic) {
        CharSequence b = ic.getTextBeforeCursor(1, 0);
        return b != null && b.length() == 1 && Character.isLetter(b.charAt(0));
    }

    private void applyAutocorrect(InputConnection ic) {
        if (!prefs.autocorrect() || noSuggestField || !dataReady || bangla) return;
        CharSequence before = ic.getTextBeforeCursor(40, 0);
        if (before == null) return;
        String word = EnglishLogic.currentWord(before);
        if (word.isEmpty()) return;
        CharSequence head = before.subSequence(0, before.length() - word.length());
        boolean sentenceStart = EnglishLogic.shouldAutoCap(head);
        EnglishLogic.Result r = EnglishLogic.suggest(word, enDict, sentenceStart);
        if (r.autocorrect != null && !r.autocorrect.equals(word)) {
            ic.deleteSurroundingText(word.length(), 0);
            ic.commitText(r.autocorrect, 1);
            lastOriginal = word;
            lastCorrected = r.autocorrect;
        }
    }

    private void onSpace() {
        if (emojiSearching()) {
            searchText.append(' ');
            emoji.setQuery(searchText.toString());
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long now = SystemClock.uptimeMillis();
        ic.beginBatchEdit();
        if (prefs.doubleSpace() && !bangla && now - lastSpaceTime < 550 && textField && !passwordField) {
            CharSequence b = ic.getTextBeforeCursor(2, 0);
            if (b != null && b.length() == 2 && b.charAt(1) == ' ' && Character.isLetterOrDigit(b.charAt(0))) {
                ic.deleteSurroundingText(1, 0);
                ic.commitText(". ", 1);
                ic.endBatchEdit();
                lastSpaceTime = 0;
                autoSpacePending = false;
                lastOriginal = null;
                refreshShift();
                updateSuggestions();
                return;
            }
        }
        boolean corrected = false;
        if (!bangla) {
            applyAutocorrect(ic);
            corrected = lastOriginal != null;
        }
        ic.commitText(" ", 1);
        ic.endBatchEdit();
        if (!corrected) lastOriginal = null;
        lastSpaceTime = now;
        autoSpacePending = false;
        refreshShift();
        updateSuggestions();
    }

    private void onEnter() {
        if (emojiSearching()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || info == null) return;
        ic.beginBatchEdit();
        if (!bangla) applyAutocorrect(ic);
        ic.endBatchEdit();
        lastOriginal = null;
        int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
        if (info.actionId != 0 && info.actionLabel != null) {
            ic.performEditorAction(info.actionId);
        } else if ((info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                || action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        } else {
            ic.performEditorAction(action);
        }
        refreshShift();
        ui.postDelayed(refresher, 60);
    }

    private void onDelete() {
        if (emojiSearching()) {
            if (searchText.length() > 0) {
                int n = EnglishLogic.backspaceLength(searchText);
                searchText.setLength(Math.max(0, searchText.length() - n));
                emoji.setQuery(searchText.toString());
            }
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.beginBatchEdit();
        CharSequence sel = ic.getSelectedText(0);
        if (sel != null && sel.length() > 0) {
            ic.commitText("", 1);
        } else {
            CharSequence before = ic.getTextBeforeCursor(12, 0);
            if (lastOriginal != null && lastCorrected != null && before != null
                    && before.toString().endsWith(lastCorrected + " ")) {
                // undo autocorrect: restore what the user typed
                ic.deleteSurroundingText(lastCorrected.length() + 1, 0);
                ic.commitText(lastOriginal, 1);
                if (enDict != null) {
                    enDict.learn(lastOriginal);
                    saveUserWords(enDict, Prefs.K_USER_EN);
                }
                lastOriginal = null;
            } else if (before == null || before.length() == 0) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
            } else {
                int n = bangla ? BanglaEngine.backspaceLength(before) : EnglishLogic.backspaceLength(before);
                if (n <= 0) n = 1;
                ic.deleteSurroundingText(n, 0);
                lastOriginal = null;
            }
        }
        ic.endBatchEdit();
        autoSpacePending = false;
        refreshShift();
        updateSuggestions();
    }

    private void deleteWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(60, 0);
        if (before == null || before.length() == 0) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
            return;
        }
        int i = before.length();
        while (i > 0 && Character.isWhitespace(before.charAt(i - 1))) i--;
        while (i > 0 && !Character.isWhitespace(before.charAt(i - 1))) i--;
        int n = before.length() - i;
        ic.deleteSurroundingText(Math.max(1, n), 0);
        refreshShift();
        updateSuggestions();
    }

    // ------------------------------------------------------------------ shift / auto-capitalisation

    private void onShiftTap() {
        if (bangla || mode != MODE_LETTERS) return;
        long now = SystemClock.uptimeMillis();
        if (shift == 2) {
            shift = 0;
        } else if (shift == 1 && now - lastShiftTap < 400) {
            shift = 2;
        } else if (shift == 1) {
            shift = 0;
        } else {
            shift = 1;
        }
        shiftManual = shift == 1;
        lastShiftTap = now;
        kv.setShiftState(shift);
    }

    private void refreshShift() {
        if (kv == null) return;
        if (bangla || mode != MODE_LETTERS || shift == 2 || emojiSearching()) {
            kv.setShiftState(shift);
            return;
        }
        if (shiftManual && shift == 1) {
            kv.setShiftState(shift);
            return;
        }
        boolean cap = false;
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && info != null && prefs.autocap() && autoCapField) {
            int flags = info.inputType & (InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            if (flags != 0) {
                if (ic.getCursorCapsMode(flags) != 0) cap = true;
                CharSequence before = ic.getTextBeforeCursor(60, 0);
                if (!cap && (flags & InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0 && before != null
                        && EnglishLogic.shouldAutoCap(before)) cap = true;
            }
        }
        shift = cap ? 1 : 0;
        kv.setShiftState(shift);
    }

    // ------------------------------------------------------------------ suggestions

    private void updateSuggestions() {
        if (toolbar == null) return;
        if (emojiSearching() || !prefs.suggest() || noSuggestField || !dataReady) {
            toolbar.setItems(null);
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            toolbar.setItems(null);
            return;
        }
        CharSequence before = ic.getTextBeforeCursor(40, 0);
        if (before == null) {
            toolbar.setItems(null);
            return;
        }
        if (bangla) {
            String w = BanglaEngine.currentWord(before);
            if (w.isEmpty()) {
                toolbar.setItems(null);
                return;
            }
            List<String> c = bnDict.complete(w, 3);
            if (c.isEmpty()) {
                toolbar.setItems(null);
                return;
            }
            String[] items = new String[3];
            items[0] = c.size() > 1 ? c.get(1) : "";
            items[1] = c.get(0);
            items[2] = c.size() > 2 ? c.get(2) : "";
            toolbar.setItems(items);
        } else {
            String w = EnglishLogic.currentWord(before);
            if (w.isEmpty()) {
                toolbar.setItems(null);
                return;
            }
            CharSequence head = before.subSequence(0, before.length() - w.length());
            EnglishLogic.Result r = EnglishLogic.suggest(w, enDict, EnglishLogic.shouldAutoCap(head));
            toolbar.setItems(r.items.toArray(new String[0]));
        }
    }

    @Override public void onSuggestion(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(40, 0);
        if (before == null) return;
        String w = bangla ? BanglaEngine.currentWord(before) : EnglishLogic.currentWord(before);
        ic.beginBatchEdit();
        if (!w.isEmpty()) ic.deleteSurroundingText(w.length(), 0);
        ic.commitText(text + " ", 1);
        ic.endBatchEdit();
        if (!passwordField) {
            WordList d = bangla ? bnDict : enDict;
            if (d != null && !d.contains(text)) {
                d.learn(text);
                saveUserWords(d, bangla ? Prefs.K_USER_BN : Prefs.K_USER_EN);
            }
        }
        autoSpacePending = true;
        lastOriginal = null;
        refreshShift();
        updateSuggestions();
    }

    @Override public void onEmoji() { showEmoji(); }

    @Override public void onSettings() {
        Intent i = new Intent(this, SettingsActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    @Override public void onLanguageChip() { toggleLanguage(); }

    // ------------------------------------------------------------------ language

    private void toggleLanguage() {
        if (emojiSearching()) return;
        bangla = !bangla;
        prefs.setLastBangla(bangla);
        mode = MODE_LETTERS;
        bnPage = 0;
        lastOriginal = null;
        autoSpacePending = false;
        applyLayout();
        refreshShift();
        updateSuggestions();
    }

    // ------------------------------------------------------------------ emoji

    private void showEmoji() {
        emojiShown = true;
        emoji.setSearchMode(false);
        emoji.setRecents(prefs.recentEmoji());
        toolbar.setVisibility(View.GONE);
        kv.setVisibility(View.GONE);
        emoji.setVisibility(View.VISIBLE);
    }

    private void hideEmoji() {
        emojiShown = false;
        if (emoji != null) emoji.setSearchMode(false);
        searchText.setLength(0);
        if (emoji != null) emoji.setVisibility(View.GONE);
        if (toolbar != null) toolbar.setVisibility(View.VISIBLE);
        if (kv != null) kv.setVisibility(View.VISIBLE);
        applyLayout();
        refreshShift();
        updateSuggestions();
    }

    @Override public void onEmoji(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(text, 1);
        prefs.setRecentEmoji(emoji.recentsString());
        lastOriginal = null;
        autoSpacePending = false;
    }

    @Override public void onBackToLetters() { hideEmoji(); }

    @Override public void onEmojiDelete() {
        onDeleteFromEmoji();
    }

    private void onDeleteFromEmoji() {
        if (emojiSearching()) {
            onDeleteSearch();
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(12, 0);
        if (before == null || before.length() == 0) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
        } else {
            ic.deleteSurroundingText(Math.max(1, EnglishLogic.backspaceLength(before)), 0);
        }
    }

    private void onDeleteSearch() {
        if (searchText.length() > 0) {
            int n = EnglishLogic.backspaceLength(searchText);
            searchText.setLength(Math.max(0, searchText.length() - n));
            emoji.setQuery(searchText.toString());
        }
    }

    @Override public void onSearchOpen() {
        searchText.setLength(0);
        emoji.setSearchMode(true);
        kv.setVisibility(View.VISIBLE);
        applyLayout();
        refreshShift();
        toolbar.setItems(null);
    }

    @Override public void onSearchClose() {
        searchText.setLength(0);
        emoji.setSearchMode(false);
        kv.setVisibility(View.GONE);
        applyLayout();
    }
}
