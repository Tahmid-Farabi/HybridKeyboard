package com.hybridkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;

/** Draws a keyboard grid (Gboard-style white keys) and turns touches into key events. */
final class KeyboardView extends View {
    interface Listener {
        void onKeyPress(Key key);
        void onKey(Key key, String alt);
        void onRepeat(Key key, int count);
        void onLongPress(Key key);
    }

    private static final int MSG_LONG = 1;
    private static final int MSG_REPEAT = 2;
    private static final int LONG_DELAY = 360;
    private static final int REPEAT_START = 380;
    private static final int REPEAT_INTERVAL = 48;

    private static final class Ptr {
        Key key;
        boolean longFired;
        boolean fired;
        boolean popup;
        String[] alts;
        RectF popupRect;
        int sel;
        int repeats;
    }

    private final float dp;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final SparseArray<Ptr> ptrs = new SparseArray<>();

    private Key[][] rows = new Key[0][];
    private float rowHeight;
    private float textSizePx;
    private int shiftState;
    private int enterKind;
    private String spaceLabel = "";
    private boolean showHints = true;
    private boolean previewEnabled = true;
    private boolean latinLetters = true;
    private Listener listener;
    private PopupOverlay overlay;

    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override public void handleMessage(Message m) {
            Ptr p = (Ptr) m.obj;
            if (p == null || ptrs.indexOfValue(p) < 0) return;
            if (m.what == MSG_LONG) {
                if (p.fired || p.longFired || p.key == null) return;
                p.longFired = true;
                if (p.key.popups != null && p.key.popups.length > 0) {
                    openPopup(p);
                } else if (listener != null) {
                    hidePreview();
                    listener.onLongPress(p.key);
                }
                invalidate();
            } else if (m.what == MSG_REPEAT) {
                if (p.key == null) return;
                p.repeats++;
                if (listener != null) listener.onRepeat(p.key, p.repeats);
                handler.sendMessageDelayed(Message.obtain(handler, MSG_REPEAT, p), REPEAT_INTERVAL);
            }
        }
    };

    KeyboardView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        text.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
    }

    void setListener(Listener l) { listener = l; }
    void setOverlay(PopupOverlay o) { overlay = o; }
    void setSpaceLabel(String s) { spaceLabel = s; invalidate(); }
    void setEnterKind(int k) { enterKind = k; invalidate(); }
    void setShowHints(boolean b) { showHints = b; invalidate(); }
    void setPreviewEnabled(boolean b) { previewEnabled = b; }
    void setLatinLetters(boolean b) { latinLetters = b; invalidate(); }
    void setTextSizePx(float px) { textSizePx = px; invalidate(); }

    void setShiftState(int s) {
        if (s != shiftState) {
            shiftState = s;
            invalidate();
        }
    }

    void setLayout(Key[][] newRows, float rowHeightPx) {
        cancelAll();
        rows = newRows;
        rowHeight = rowHeightPx;
        layoutKeys(getWidth());
        requestLayout();
        invalidate();
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = (int) (rows.length * rowHeight + 4 * dp);
        setMeasuredDimension(w, h);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        layoutKeys(w);
    }

    private float padTop() { return 2 * dp; }

    private void layoutKeys(int width) {
        if (width <= 0) return;
        float side = 3 * dp;
        float avail = width - 2 * side;
        float insetX = 2 * dp;
        float insetY = 3 * dp;
        for (int r = 0; r < rows.length; r++) {
            float total = 0;
            for (Key k : rows[r]) total += k.weight;
            float x = side;
            float top = padTop() + r * rowHeight;
            for (Key k : rows[r]) {
                float w = avail * k.weight / total;
                k.cell.set(x, top, x + w, top + rowHeight);
                k.rect.set(x + insetX, top + insetY, x + w - insetX, top + rowHeight - insetY);
                x += w;
            }
        }
    }

    // ------------------------------------------------------------------ drawing

    private boolean isDown(Key k) {
        for (int i = 0; i < ptrs.size(); i++) {
            Ptr p = ptrs.valueAt(i);
            if (p.key == k) return true;
        }
        return false;
    }

    private String displayLabel(Key k) {
        if (k.type == Key.TEXT && latinLetters && k.label.length() == 1
                && Character.isLetter(k.label.charAt(0)) && shiftState != 0) {
            return k.label.toUpperCase();
        }
        return k.label;
    }

    @Override protected void onDraw(Canvas c) {
        for (Key[] row : rows) {
            for (Key k : row) {
                if (k.type == Key.SPACER) continue;
                drawKey(c, k);
            }
        }
    }

    private void drawKey(Canvas c, Key k) {
        boolean down = isDown(k);
        int color;
        switch (k.style) {
            case Key.STYLE_FUNC:
            case Key.STYLE_PILL:
                color = down ? Theme.KEY_PRESSED : Theme.KEY_FUNC;
                break;
            case Key.STYLE_BLUE:
                color = down ? Theme.KEY_BLUE_PRESSED : Theme.KEY_BLUE;
                break;
            default:
                color = down ? Theme.KEY_PRESSED : Theme.KEY;
                break;
        }
        // shift highlights when active
        if (k.type == Key.SHIFT && shiftState != 0 && !down) color = Theme.KEY_PRESSED;
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(color);
        float rad = k.style == Key.STYLE_PILL ? k.rect.height() / 2f : 9 * dp;
        c.drawRoundRect(k.rect, rad, rad, fill);

        float cx = k.rect.centerX();
        float cy = k.rect.centerY();
        float s = Math.min(k.rect.height(), 60 * dp) * 0.2f;
        switch (k.type) {
            case Key.SHIFT:
                Icons.shift(c, icon, cx, cy, s * 1.15f, shiftState, Theme.TEXT);
                return;
            case Key.DELETE:
                Icons.backspace(c, icon, cx, cy, s * 1.2f, Theme.TEXT);
                return;
            case Key.ENTER:
                Icons.enter(c, icon, cx, cy, s * 1.1f, enterKind, Theme.TEXT);
                return;
            case Key.GLOBE:
                Icons.globe(c, icon, cx, cy, s * 1.05f, Theme.TEXT);
                return;
            case Key.EMOJI:
                Icons.smiley(c, icon, cx, cy, s * 1.3f, Theme.TEXT);
                return;
            case Key.FOURDOT:
                Icons.fourDots(c, icon, cx, cy, s * 1.1f, Theme.TEXT);
                return;
            case Key.SPACE:
                drawLabel(c, spaceLabel, cx, cy, k.rect.width() * 0.9f, textSizePx * 0.72f, Theme.TEXT_HINT);
                return;
            case Key.NUMPAD:
                text.setColor(Theme.TEXT);
                text.setTextSize(textSizePx * 0.6f);
                c.drawText("1 2", cx, cy - 2 * dp, text);
                c.drawText("3 4", cx, cy + textSizePx * 0.55f, text);
                return;
            default:
                break;
        }
        String label = displayLabel(k);
        if (!label.isEmpty()) {
            boolean pill = k.style == Key.STYLE_PILL || k.type == Key.SYMBOLS || k.type == Key.ABC
                    || k.type == Key.SYMBOLS2 || k.type == Key.DIGITS;
            float size = pill ? textSizePx * 0.78f : textSizePx;
            float yShift = 0;
            if (k.type == Key.TEXT && k.hint != null && Layouts.HINT_SMILEY.equals(k.hint)) yShift = 4 * dp;
            drawLabel(c, label, cx, cy + yShift, k.rect.width() * 0.9f, size, Theme.TEXT);
        }
        if (showHints && k.hint != null && k.type == Key.TEXT) {
            if (Layouts.HINT_SMILEY.equals(k.hint)) {
                Icons.smiley(c, icon, cx, k.rect.top + 11 * dp, 4.5f * dp, Theme.TEXT_HINT);
            } else {
                text.setColor(Theme.TEXT_HINT);
                text.setTextSize(Math.max(9 * dp, textSizePx * 0.42f));
                c.drawText(k.hint, k.rect.right - 7 * dp, k.rect.top + 12 * dp, text);
            }
        }
    }

    private void drawLabel(Canvas c, String label, float cx, float cy, float maxW, float size, int color) {
        text.setColor(color);
        text.setTextSize(size);
        float w = text.measureText(label);
        if (w > maxW && w > 0) text.setTextSize(size * maxW / w);
        c.drawText(label, cx, cy - (text.ascent() + text.descent()) / 2f, text);
    }

    // ------------------------------------------------------------------ touch

    private Key findKey(float x, float y) {
        if (rows.length == 0) return null;
        int r = (int) ((y - padTop()) / rowHeight);
        if (r < 0) r = 0;
        if (r >= rows.length) r = rows.length - 1;
        Key best = null;
        float bestDist = Float.MAX_VALUE;
        for (Key k : rows[r]) {
            if (k.type == Key.SPACER) continue;
            if (x >= k.cell.left && x < k.cell.right) return k;
            float d = Math.min(Math.abs(x - k.cell.left), Math.abs(x - k.cell.right));
            if (d < bestDist) {
                bestDist = d;
                best = k;
            }
        }
        return best;
    }

    private boolean wantsLong(Key k) {
        return (k.popups != null && k.popups.length > 0) || k.type == Key.SPACE || k.type == Key.GLOBE
                || (k.hint != null && Layouts.HINT_SMILEY.equals(k.hint));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                pointerDown(e.getPointerId(idx), e.getX(idx), e.getY(idx));
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                pointerDown(e.getPointerId(idx), e.getX(idx), e.getY(idx));
                break;
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getPointerCount(); i++) {
                    pointerMove(e.getPointerId(i), e.getX(i), e.getY(i));
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                pointerUp(e.getPointerId(idx), false);
                break;
            case MotionEvent.ACTION_CANCEL:
                cancelAll();
                break;
            default:
                break;
        }
        return true;
    }

    private void pointerDown(int id, float x, float y) {
        Key k = findKey(x, y);
        if (k == null) return;
        Ptr p = new Ptr();
        p.key = k;
        ptrs.put(id, p);
        if (listener != null) listener.onKeyPress(k);
        if (k.type == Key.DELETE) {
            p.fired = true;
            if (listener != null) listener.onKey(k, null);
            handler.sendMessageDelayed(Message.obtain(handler, MSG_REPEAT, p), REPEAT_START);
        } else if (wantsLong(k)) {
            handler.sendMessageDelayed(Message.obtain(handler, MSG_LONG, p), LONG_DELAY);
        }
        showPreviewFor(p);
        invalidate();
    }

    private void pointerMove(int id, float x, float y) {
        Ptr p = ptrs.get(id);
        if (p == null) return;
        if (p.popup) {
            updatePopupSelection(p, x);
            return;
        }
        if (p.fired || p.longFired || p.key == null) return;
        Key k = findKey(x, y);
        if (k != null && k != p.key && p.key.isText() && k.isText()) {
            handler.removeMessages(MSG_LONG, p);
            p.key = k;
            if (wantsLong(k)) {
                handler.sendMessageDelayed(Message.obtain(handler, MSG_LONG, p), LONG_DELAY);
            }
            showPreviewFor(p);
            invalidate();
        } else if (k != p.key && !p.key.isText()) {
            // slid off a function key: cancel it
            handler.removeMessages(MSG_LONG, p);
            p.key = null;
            hidePreview();
            invalidate();
        }
    }

    private void pointerUp(int id, boolean cancel) {
        Ptr p = ptrs.get(id);
        if (p == null) return;
        ptrs.remove(id);
        handler.removeMessages(MSG_LONG, p);
        handler.removeMessages(MSG_REPEAT, p);
        if (!cancel && p.key != null && listener != null) {
            if (p.popup && p.alts != null) {
                listener.onKey(p.key, p.alts[p.sel]);
            } else if (!p.longFired && !p.fired) {
                listener.onKey(p.key, null);
            }
        }
        if (overlay != null) {
            overlay.hidePopup();
            overlay.hidePreview();
        }
        invalidate();
    }

    void cancelAll() {
        for (int i = ptrs.size() - 1; i >= 0; i--) {
            Ptr p = ptrs.valueAt(i);
            handler.removeMessages(MSG_LONG, p);
            handler.removeMessages(MSG_REPEAT, p);
        }
        ptrs.clear();
        if (overlay != null) {
            overlay.hidePopup();
            overlay.hidePreview();
        }
        invalidate();
    }

    // ------------------------------------------------------------------ preview + alternates

    private void showPreviewFor(Ptr p) {
        if (overlay == null) return;
        Key k = p.key;
        if (previewEnabled && k != null && k.type == Key.TEXT && !k.label.isEmpty() && k.label.length() <= 6) {
            overlay.setTextSize(textSizePx);
            overlay.showPreview(this, k.rect, displayLabel(k));
        } else {
            overlay.hidePreview();
        }
    }

    private void hidePreview() {
        if (overlay != null) overlay.hidePreview();
    }

    private void openPopup(Ptr p) {
        Key k = p.key;
        String[] src = k.popups;
        String[] items = new String[src.length];
        for (int i = 0; i < src.length; i++) {
            items[i] = (latinLetters && shiftState != 0) ? src[i].toUpperCase() : src[i];
        }
        p.alts = items;
        float cell = Math.max(k.rect.width(), 40 * dp);
        float total = cell * items.length;
        float maxW = getWidth() - 4 * dp;
        if (total > maxW) {
            cell = maxW / items.length;
            total = maxW;
        }
        float left = k.rect.centerX() - total / 2f;
        if (left < 2 * dp) left = 2 * dp;
        if (left + total > getWidth() - 2 * dp) left = getWidth() - 2 * dp - total;
        float h = rowHeight * 0.95f;
        float top = k.rect.top - h - 6 * dp;
        p.popupRect = new RectF(left, top, left + total, top + h);
        p.popup = true;
        p.sel = 0;
        // preselect the item under the finger's key position
        float cx = k.rect.centerX();
        int s = (int) ((cx - left) / cell);
        p.sel = Math.max(0, Math.min(items.length - 1, s));
        if (overlay != null) overlay.showPopup(this, p.popupRect, items, p.sel);
    }

    private void updatePopupSelection(Ptr p, float x) {
        if (p.popupRect == null || p.alts == null) return;
        float cell = p.popupRect.width() / p.alts.length;
        int s = (int) ((x - p.popupRect.left) / cell);
        s = Math.max(0, Math.min(p.alts.length - 1, s));
        if (s != p.sel) {
            p.sel = s;
            if (overlay != null) overlay.showPopup(this, p.popupRect, p.alts, p.sel);
        }
    }
}
