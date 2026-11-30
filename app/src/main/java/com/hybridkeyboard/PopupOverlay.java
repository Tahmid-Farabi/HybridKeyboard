package com.hybridkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Transparent layer above the keyboard that draws key-preview bubbles and long-press alternates. */
final class PopupOverlay extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final int[] a = new int[2];
    private final int[] b = new int[2];
    private final RectF tmp = new RectF();

    private View source;
    private RectF previewRect;      // in source coordinates
    private String previewText;
    private RectF popupRect;        // in source coordinates
    private String[] popupItems;
    private int popupSel;
    private float textSize = 40f;

    PopupOverlay(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(Theme.TEXT);
        setClickable(false);
        setFocusable(false);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    /**
     * Never ask for more height than the keyboard itself. Without this, Android gives this
     * full-size layer the whole screen height, which made the keyboard fill the screen with
     * the keys pinned to the top. The parent FrameLayout re-measures it to the keyboard's
     * exact height afterwards, so the preview bubbles still have room to draw.
     */
    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = MeasureSpec.getMode(hSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(hSpec) : 0;
        setMeasuredDimension(w, h);
    }

    @Override public boolean onTouchEvent(android.view.MotionEvent event) { return false; }

    void setTextSize(float px) { textSize = px; }

    void showPreview(View src, RectF keyRect, String label) {
        source = src;
        previewRect = new RectF(keyRect);
        previewText = label;
        invalidate();
    }

    void hidePreview() {
        previewRect = null;
        previewText = null;
        invalidate();
    }

    void showPopup(View src, RectF rectInSource, String[] items, int selected) {
        source = src;
        popupRect = new RectF(rectInSource);
        popupItems = items;
        popupSel = selected;
        previewRect = null;
        invalidate();
    }

    void hidePopup() {
        popupRect = null;
        popupItems = null;
        invalidate();
    }

    private void offsets() {
        source.getLocationInWindow(a);
        getLocationInWindow(b);
    }

    @Override protected void onDraw(Canvas c) {
        if (source == null) return;
        if (previewRect != null && previewText != null) {
            offsets();
            float ox = a[0] - b[0], oy = a[1] - b[1];
            float w = previewRect.width() * 1.3f;
            float h = previewRect.height() * 1.25f;
            float left = previewRect.centerX() - w / 2f + ox;
            if (left < 2 * dp) left = 2 * dp;
            if (left + w > getWidth() - 2 * dp) left = getWidth() - 2 * dp - w;
            float top = previewRect.top + oy - h + 6 * dp;
            if (top < 0) top = 0;
            tmp.set(left, top, left + w, top + h);
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Theme.POPUP_BG);
            fill.setShadowLayer(6 * dp, 0, 2 * dp, Theme.SHADOW);
            c.drawRoundRect(tmp, 12 * dp, 12 * dp, fill);
            fill.clearShadowLayer();
            text.setTextSize(textSize * 1.25f);
            fitText(previewText, w * 0.86f);
            c.drawText(previewText, tmp.centerX(), tmp.centerY() - (text.ascent() + text.descent()) / 2f, text);
        }
        if (popupRect != null && popupItems != null) {
            offsets();
            float ox = a[0] - b[0], oy = a[1] - b[1];
            float left = popupRect.left + ox;
            float top = popupRect.top + oy;
            float w = popupRect.width();
            float h = popupRect.height();
            if (top < 0) top = 0;
            tmp.set(left, top, left + w, top + h);
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Theme.POPUP_BG);
            fill.setShadowLayer(8 * dp, 0, 2 * dp, Theme.SHADOW);
            c.drawRoundRect(tmp, 12 * dp, 12 * dp, fill);
            fill.clearShadowLayer();
            float cw = w / popupItems.length;
            for (int i = 0; i < popupItems.length; i++) {
                float l = left + i * cw;
                if (i == popupSel) {
                    fill.setColor(Theme.POPUP_SELECTED);
                    RectF r = new RectF(l + 3 * dp, top + 3 * dp, l + cw - 3 * dp, top + h - 3 * dp);
                    c.drawRoundRect(r, 9 * dp, 9 * dp, fill);
                }
                text.setTextSize(textSize);
                String s = popupItems[i];
                fitText(s, cw * 0.86f);
                c.drawText(s, l + cw / 2f, top + h / 2f - (text.ascent() + text.descent()) / 2f, text);
            }
        }
    }

    private void fitText(String s, float maxWidth) {
        float wd = text.measureText(s);
        if (wd > maxWidth && wd > 0) text.setTextSize(text.getTextSize() * maxWidth / wd);
    }
}
