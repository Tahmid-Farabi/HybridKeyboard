package com.hybridkeyboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Vector-style key icons drawn with Canvas (no image resources needed). */
final class Icons {
    private Icons() {}

    static final int ENTER_NEWLINE = 0;
    static final int ENTER_SEND = 1;
    static final int ENTER_SEARCH = 2;
    static final int ENTER_GO = 3;
    static final int ENTER_DONE = 4;
    static final int ENTER_NEXT = 5;

    private static final Path P = new Path();
    private static final RectF R = new RectF();

    private static void stroke(Paint p, float s, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, s * 0.12f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
    }

    /** state: 0 off, 1 on (one-shot), 2 caps lock. s = half size of the icon. */
    static void shift(Canvas c, Paint p, float cx, float cy, float s, int state, int color) {
        P.reset();
        P.moveTo(cx, cy - s);
        P.lineTo(cx + s, cy + 0.05f * s);
        P.lineTo(cx + 0.45f * s, cy + 0.05f * s);
        P.lineTo(cx + 0.45f * s, cy + 0.8f * s);
        P.lineTo(cx - 0.45f * s, cy + 0.8f * s);
        P.lineTo(cx - 0.45f * s, cy + 0.05f * s);
        P.lineTo(cx - s, cy + 0.05f * s);
        P.close();
        if (state != 0) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            c.drawPath(P, p);
        } else {
            stroke(p, s, color);
            c.drawPath(P, p);
        }
        if (state == 2) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            R.set(cx - 0.45f * s, cy + 0.98f * s, cx + 0.45f * s, cy + 1.14f * s);
            c.drawRect(R, p);
        }
    }

    static void backspace(Canvas c, Paint p, float cx, float cy, float s, int color) {
        P.reset();
        P.moveTo(cx - s, cy);
        P.lineTo(cx - 0.45f * s, cy - 0.75f * s);
        P.lineTo(cx + s, cy - 0.75f * s);
        P.lineTo(cx + s, cy + 0.75f * s);
        P.lineTo(cx - 0.45f * s, cy + 0.75f * s);
        P.close();
        stroke(p, s, color);
        c.drawPath(P, p);
        float x = cx + 0.25f * s;
        float d = 0.28f * s;
        c.drawLine(x - d, cy - d, x + d, cy + d, p);
        c.drawLine(x - d, cy + d, x + d, cy - d, p);
    }

    static void globe(Canvas c, Paint p, float cx, float cy, float s, int color) {
        stroke(p, s, color);
        p.setStrokeWidth(Math.max(2f, s * 0.1f));
        c.drawCircle(cx, cy, s, p);
        R.set(cx - 0.45f * s, cy - s, cx + 0.45f * s, cy + s);
        c.drawOval(R, p);
        c.drawLine(cx, cy - s, cx, cy + s, p);
        c.drawLine(cx - s, cy, cx + s, cy, p);
        R.set(cx - 0.9f * s, cy - 0.62f * s, cx + 0.9f * s, cy - 0.3f * s);
        c.drawLine(cx - 0.85f * s, cy - 0.5f * s, cx + 0.85f * s, cy - 0.5f * s, p);
        c.drawLine(cx - 0.85f * s, cy + 0.5f * s, cx + 0.85f * s, cy + 0.5f * s, p);
    }

    static void smiley(Canvas c, Paint p, float cx, float cy, float s, int color) {
        stroke(p, s, color);
        p.setStrokeWidth(Math.max(2f, s * 0.11f));
        c.drawCircle(cx, cy, s, p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx - 0.36f * s, cy - 0.22f * s, 0.1f * s, p);
        c.drawCircle(cx + 0.36f * s, cy - 0.22f * s, 0.1f * s, p);
        stroke(p, s, color);
        p.setStrokeWidth(Math.max(2f, s * 0.11f));
        R.set(cx - 0.52f * s, cy - 0.45f * s, cx + 0.52f * s, cy + 0.55f * s);
        c.drawArc(R, 25f, 130f, false, p);
    }

    static void fourDots(Canvas c, Paint p, float cx, float cy, float s, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        float d = 0.5f * s;
        float r = 0.3f * s;
        c.drawCircle(cx - d, cy - d, r, p);
        c.drawCircle(cx + d, cy - d, r, p);
        c.drawCircle(cx - d, cy + d, r, p);
        c.drawCircle(cx + d, cy + d, r, p);
    }

    static void grid(Canvas c, Paint p, float cx, float cy, float s, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        float g = 0.1f * s;
        float h = 0.9f * s;
        R.set(cx - h, cy - h, cx - g, cy - g);
        c.drawRoundRect(R, 0.25f * s, 0.25f * s, p);
        R.set(cx + g, cy - h, cx + h, cy - g);
        c.drawRoundRect(R, 0.25f * s, 0.25f * s, p);
        R.set(cx - h, cy + g, cx - g, cy + h);
        c.drawRoundRect(R, 0.25f * s, 0.25f * s, p);
        R.set(cx + g, cy + g, cx + h, cy + h);
        c.drawRoundRect(R, 0.25f * s, 0.25f * s, p);
    }

    static void gear(Canvas c, Paint p, float cx, float cy, float s, int color) {
        stroke(p, s, color);
        p.setStrokeWidth(Math.max(2f, s * 0.2f));
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * i / 4.0;
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            c.drawLine(cx + ca * 0.62f * s, cy + sa * 0.62f * s, cx + ca * 0.98f * s, cy + sa * 0.98f * s, p);
        }
        p.setStrokeWidth(Math.max(2f, s * 0.16f));
        c.drawCircle(cx, cy, 0.62f * s, p);
        c.drawCircle(cx, cy, 0.24f * s, p);
    }

    static void search(Canvas c, Paint p, float cx, float cy, float s, int color) {
        stroke(p, s, color);
        c.drawCircle(cx - 0.15f * s, cy - 0.15f * s, 0.6f * s, p);
        c.drawLine(cx + 0.3f * s, cy + 0.3f * s, cx + 0.9f * s, cy + 0.9f * s, p);
    }

    static void enter(Canvas c, Paint p, float cx, float cy, float s, int kind, int color) {
        stroke(p, s, color);
        switch (kind) {
            case ENTER_SEND:
                P.reset();
                P.moveTo(cx - 0.9f * s, cy - 0.8f * s);
                P.lineTo(cx + 0.95f * s, cy);
                P.lineTo(cx - 0.9f * s, cy + 0.8f * s);
                P.lineTo(cx - 0.45f * s, cy);
                P.close();
                p.setStyle(Paint.Style.FILL);
                c.drawPath(P, p);
                break;
            case ENTER_SEARCH:
                search(c, p, cx, cy, s, color);
                break;
            case ENTER_DONE:
                P.reset();
                P.moveTo(cx - 0.8f * s, cy + 0.05f * s);
                P.lineTo(cx - 0.2f * s, cy + 0.65f * s);
                P.lineTo(cx + 0.85f * s, cy - 0.6f * s);
                c.drawPath(P, p);
                break;
            case ENTER_GO:
            case ENTER_NEXT:
                c.drawLine(cx - 0.8f * s, cy, cx + 0.8f * s, cy, p);
                P.reset();
                P.moveTo(cx + 0.3f * s, cy - 0.5f * s);
                P.lineTo(cx + 0.8f * s, cy);
                P.lineTo(cx + 0.3f * s, cy + 0.5f * s);
                c.drawPath(P, p);
                break;
            default: // return arrow
                P.reset();
                P.moveTo(cx + 0.85f * s, cy - 0.7f * s);
                P.lineTo(cx + 0.85f * s, cy + 0.1f * s);
                P.lineTo(cx - 0.8f * s, cy + 0.1f * s);
                c.drawPath(P, p);
                P.reset();
                P.moveTo(cx - 0.3f * s, cy - 0.45f * s);
                P.lineTo(cx - 0.8f * s, cy + 0.1f * s);
                P.lineTo(cx - 0.3f * s, cy + 0.65f * s);
                c.drawPath(P, p);
                break;
        }
    }

    static void close(Canvas c, Paint p, float cx, float cy, float s, int color) {
        stroke(p, s, color);
        c.drawLine(cx - s, cy - s, cx + s, cy + s, p);
        c.drawLine(cx - s, cy + s, cx + s, cy - s, p);
    }
}
