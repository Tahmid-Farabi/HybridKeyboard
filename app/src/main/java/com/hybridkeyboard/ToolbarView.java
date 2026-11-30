package com.hybridkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Gboard-style top strip: emoji button, three suggestion slots, settings button. */
final class ToolbarView extends View {
    interface Listener {
        void onEmoji();
        void onSettings();
        void onSuggestion(String text);
        void onLanguageChip();
    }

    private final float dp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ic = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private String[] items = new String[0];
    private boolean bangla;
    private Listener listener;
    private int downZone = -1;

    ToolbarView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        p.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
    }

    void setListener(Listener l) { listener = l; }

    void setBangla(boolean b) { bangla = b; invalidate(); }

    /** items: [left, centre, right]; empty array = idle toolbar. */
    void setItems(String[] i) {
        items = i == null ? new String[0] : i;
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), (int) (44 * dp));
    }

    private boolean hasItems() {
        for (String s : items) if (s != null && !s.isEmpty()) return true;
        return false;
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float btn = 44 * dp;
        Icons.smiley(c, ic, btn / 2f, h / 2f, 10 * dp, Theme.TEXT_HINT);
        Icons.gear(c, ic, w - btn / 2f, h / 2f, 10 * dp, Theme.TEXT_HINT);
        float left = btn, right = w - btn;
        if (hasItems()) {
            float slot = (right - left) / 3f;
            for (int i = 0; i < 3 && i < items.length; i++) {
                String s = items[i];
                if (s == null || s.isEmpty()) continue;
                boolean centre = i == 1;
                p.setColor(Theme.TEXT);
                p.setFakeBoldText(centre);
                p.setTextSize(17 * dp);
                float tw = p.measureText(s);
                float max = slot - 12 * dp;
                if (tw > max) p.setTextSize(17 * dp * max / tw);
                c.drawText(s, left + slot * i + slot / 2f, h / 2f - (p.ascent() + p.descent()) / 2f, p);
                if (i > 0) {
                    p.setColor(Theme.DIVIDER);
                    c.drawRect(left + slot * i - dp / 2f, h * 0.25f, left + slot * i + dp / 2f, h * 0.75f, p);
                }
            }
            p.setFakeBoldText(false);
        } else {
            // idle: language chip  [EN | বাং]
            float cw = 112 * dp, ch = 30 * dp;
            float cx = w / 2f, cy = h / 2f;
            r.set(cx - cw / 2f, cy - ch / 2f, cx + cw / 2f, cy + ch / 2f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.KEY_FUNC);
            c.drawRoundRect(r, ch / 2f, ch / 2f, p);
            r.set(bangla ? cx : cx - cw / 2f, cy - ch / 2f, bangla ? cx + cw / 2f : cx, cy + ch / 2f);
            p.setColor(Theme.KEY_BLUE);
            c.drawRoundRect(r, ch / 2f, ch / 2f, p);
            p.setColor(Theme.TEXT);
            p.setTextSize(14 * dp);
            c.drawText("English", cx - cw / 4f, cy - (p.ascent() + p.descent()) / 2f, p);
            c.drawText("বাংলা", cx + cw / 4f, cy - (p.ascent() + p.descent()) / 2f, p);
        }
    }

    private int zone(float x) {
        float w = getWidth(), btn = 44 * dp;
        if (x < btn) return 0;
        if (x > w - btn) return 4;
        if (hasItems()) {
            float slot = (w - 2 * btn) / 3f;
            int i = (int) ((x - btn) / slot);
            return 1 + Math.max(0, Math.min(2, i)) + 10; // 11,12,13
        }
        return 5;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downZone = zone(e.getX());
                return true;
            case MotionEvent.ACTION_UP:
                if (listener != null && downZone == zone(e.getX())) {
                    if (downZone == 0) listener.onEmoji();
                    else if (downZone == 4) listener.onSettings();
                    else if (downZone == 5) listener.onLanguageChip();
                    else if (downZone >= 11) {
                        int i = downZone - 11;
                        if (i < items.length && items[i] != null && !items[i].isEmpty()) listener.onSuggestion(items[i]);
                    }
                }
                downZone = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                downZone = -1;
                return true;
            default:
                return true;
        }
    }
}
