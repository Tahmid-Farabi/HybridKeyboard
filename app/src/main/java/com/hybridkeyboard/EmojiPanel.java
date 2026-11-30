package com.hybridkeyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.OverScroller;

import java.util.ArrayList;
import java.util.List;

/** Emoji picker: category tabs, scrolling grid, recents, offline search results. */
final class EmojiPanel extends View {
    interface Listener {
        void onEmoji(String text);
        void onBackToLetters();
        void onEmojiDelete();
        void onSearchOpen();
        void onSearchClose();
    }

    private static final String[] TAB_ICONS =
            {"🕒", "😀", "👋", "🐻", "🍔", "⚽", "🚗",
                    "💡", "🔣", "🏁"};
    // tab 0 = recents, tabs 1..9 = EmojiDb.GROUPS in the order smileys, people, animals, food, activities, travel,
    // objects, symbols, flags

    private final float dp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ic = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final OverScroller scroller;
    private final int slop;
    private VelocityTracker vt;

    private Listener listener;
    private EmojiDb db;
    private final List<String> recents = new ArrayList<>();
    private List<String> current = new ArrayList<>();
    private int tab = 1;
    private boolean searchMode;
    private String query = "";
    private float scrollY;
    private float downX, downY, lastY;
    private boolean dragging;
    private int cols = 8;
    private int pressedTab = -1;
    private int pressedBottom = -1;

    EmojiPanel(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        p.setTextAlign(Paint.Align.CENTER);
        scroller = new OverScroller(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setClickable(true);
    }

    void setListener(Listener l) { listener = l; }

    void setDb(EmojiDb d) {
        db = d;
        selectTab(recents.isEmpty() ? 1 : 0);
    }

    void setRecents(String joined) {
        recents.clear();
        if (joined != null) {
            for (String s : joined.split(" ")) if (!s.isEmpty()) recents.add(s);
        }
        if (tab == 0 && !searchMode) selectTab(0);
    }

    String recentsString() {
        StringBuilder b = new StringBuilder();
        for (String s : recents) {
            if (b.length() > 0) b.append(' ');
            b.append(s);
        }
        return b.toString();
    }

    void addRecent(String e) {
        recents.remove(e);
        recents.add(0, e);
        while (recents.size() > 32) recents.remove(recents.size() - 1);
    }

    boolean isSearch() { return searchMode; }

    void setSearchMode(boolean on) {
        searchMode = on;
        scrollY = 0;
        if (on) setQuery(""); else selectTab(recents.isEmpty() ? 1 : tab);
        requestLayout();
        invalidate();
    }

    void setQuery(String q) {
        query = q;
        current = new ArrayList<>();
        if (db != null && !q.trim().isEmpty()) {
            for (EmojiDb.Entry e : db.search(q, 120)) current.add(e.text);
        }
        scrollY = 0;
        invalidate();
    }

    private void selectTab(int t) {
        tab = t;
        scrollY = 0;
        scroller.forceFinished(true);
        current = new ArrayList<>();
        if (t == 0) {
            current.addAll(recents);
        } else if (db != null) {
            for (EmojiDb.Entry e : db.group(EmojiDb.GROUPS[t - 1])) current.add(e.text);
        }
        invalidate();
    }

    // ---------------------------------------------------------------- geometry

    private float topBar() { return 44 * dp; }
    private float bottomBar() { return searchMode ? 0 : 46 * dp; }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        float height = searchMode ? 44 * dp + 2 * (width / 8f) + 4 * dp : 44 * dp + 46 * dp + 4.2f * (width / 8f);
        setMeasuredDimension(width, (int) height);
    }

    private float cell() { return getWidth() / (float) cols; }

    private float contentHeight() {
        int rows = (current.size() + cols - 1) / cols;
        return rows * cell();
    }

    private float viewportHeight() { return getHeight() - topBar() - bottomBar(); }

    private float maxScroll() { return Math.max(0, contentHeight() - viewportHeight()); }

    // ---------------------------------------------------------------- drawing

    @Override protected void onDraw(Canvas c) {
        float w = getWidth();
        float top = topBar();
        // grid (clipped)
        c.save();
        c.clipRect(0, top, w, getHeight() - bottomBar());
        float cs = cell();
        p.setTextSize(cs * 0.6f);
        p.setColor(Theme.TEXT);
        p.setStyle(Paint.Style.FILL);
        int first = Math.max(0, (int) (scrollY / cs));
        int last = Math.min((current.size() + cols - 1) / cols, (int) ((scrollY + viewportHeight()) / cs) + 1);
        for (int row = first; row < last; row++) {
            for (int col = 0; col < cols; col++) {
                int i = row * cols + col;
                if (i >= current.size()) break;
                float cx = col * cs + cs / 2f;
                float cy = top + row * cs - scrollY + cs / 2f;
                c.drawText(current.get(i), cx, cy - (p.ascent() + p.descent()) / 2f, p);
            }
        }
        if (current.isEmpty()) {
            p.setTextSize(14 * dp);
            p.setColor(Theme.TEXT_HINT);
            String msg = searchMode ? (query.isEmpty() ? "Type to search emoji" : "No emoji found")
                    : (tab == 0 ? "No recent emoji yet" : "");
            c.drawText(msg, w / 2f, top + viewportHeight() / 2f, p);
        }
        c.restore();

        if (searchMode) {
            // search field
            r.set(8 * dp, 6 * dp, w - 8 * dp, topBar() - 4 * dp);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Theme.KEY);
            c.drawRoundRect(r, 16 * dp, 16 * dp, p);
            Icons.search(c, ic, r.left + 20 * dp, r.centerY(), 7 * dp, Theme.TEXT_HINT);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTextSize(16 * dp);
            boolean empty = query.isEmpty();
            p.setColor(empty ? Theme.TEXT_HINT : Theme.TEXT);
            c.drawText(empty ? "Search emoji" : query, r.left + 38 * dp, r.centerY() - (p.ascent() + p.descent()) / 2f, p);
            p.setTextAlign(Paint.Align.CENTER);
            Icons.close(c, ic, r.right - 20 * dp, r.centerY(), 6 * dp, Theme.TEXT_HINT);
        } else {
            // tabs
            float tw = w / (TAB_ICONS.length + 1);
            Icons.search(c, ic, tw / 2f, topBar() / 2f, 8 * dp, Theme.TEXT_HINT);
            p.setTextSize(20 * dp);
            for (int i = 0; i < TAB_ICONS.length; i++) {
                float cx = tw * (i + 1) + tw / 2f;
                p.setColor(Theme.TEXT);
                c.drawText(TAB_ICONS[i], cx, topBar() / 2f - (p.ascent() + p.descent()) / 2f - 2 * dp, p);
                if (i == tab) {
                    p.setColor(Theme.ACCENT);
                    r.set(cx - tw * 0.3f, topBar() - 4 * dp, cx + tw * 0.3f, topBar() - 1.5f * dp);
                    c.drawRoundRect(r, 2 * dp, 2 * dp, p);
                }
            }
            // bottom bar
            float y0 = getHeight() - bottomBar();
            p.setColor(Theme.BACKGROUND);
            c.drawRect(0, y0, w, getHeight(), p);
            r.set(8 * dp, y0 + 4 * dp, 8 * dp + 64 * dp, getHeight() - 4 * dp);
            p.setColor(pressedBottom == 0 ? Theme.KEY_PRESSED : Theme.KEY_FUNC);
            c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, p);
            p.setColor(Theme.TEXT);
            p.setTextSize(16 * dp);
            c.drawText("ABC", r.centerX(), r.centerY() - (p.ascent() + p.descent()) / 2f, p);
            r.set(w - 8 * dp - 64 * dp, y0 + 4 * dp, w - 8 * dp, getHeight() - 4 * dp);
            p.setColor(pressedBottom == 1 ? Theme.KEY_PRESSED : Theme.KEY_FUNC);
            c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, p);
            Icons.backspace(c, ic, r.centerX(), r.centerY(), 10 * dp, Theme.TEXT);
        }
    }

    // ---------------------------------------------------------------- touch

    @Override public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollY = Math.max(0, Math.min(maxScroll(), scroller.getCurrY()));
            invalidate();
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (vt == null) vt = VelocityTracker.obtain();
        vt.addMovement(e);
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                scroller.forceFinished(true);
                downX = x;
                downY = y;
                lastY = y;
                dragging = false;
                if (!searchMode && y > getHeight() - bottomBar()) {
                    pressedBottom = x < getWidth() / 2f ? 0 : 1;
                    if (pressedBottom == 1 && listener != null) listener.onEmojiDelete();
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(y - downY) > slop && y > topBar() && pressedBottom < 0) dragging = true;
                if (dragging) {
                    scrollY = Math.max(0, Math.min(maxScroll(), scrollY - (y - lastY)));
                    lastY = y;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
                vt.computeCurrentVelocity(1000);
                float vy = vt.getYVelocity();
                recycleVt();
                if (dragging) {
                    scroller.fling(0, (int) scrollY, 0, (int) -vy, 0, 0, 0, (int) maxScroll());
                    invalidate();
                } else {
                    tap(x, y);
                }
                pressedBottom = -1;
                dragging = false;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                recycleVt();
                pressedBottom = -1;
                dragging = false;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void recycleVt() {
        if (vt != null) {
            vt.recycle();
            vt = null;
        }
    }

    private void tap(float x, float y) {
        if (listener == null) return;
        float w = getWidth();
        if (y < topBar()) {
            if (searchMode) {
                if (x > w - 44 * dp) listener.onSearchClose();
                return;
            }
            float tw = w / (TAB_ICONS.length + 1);
            int i = (int) (x / tw);
            if (i == 0) listener.onSearchOpen();
            else if (i - 1 < TAB_ICONS.length) selectTab(i - 1);
            return;
        }
        if (!searchMode && y > getHeight() - bottomBar()) {
            if (x < w / 2f) listener.onBackToLetters();
            return;
        }
        float cs = cell();
        int col = (int) (x / cs);
        int row = (int) ((y - topBar() + scrollY) / cs);
        int i = row * cols + col;
        if (col >= 0 && col < cols && i >= 0 && i < current.size()) {
            String em = current.get(i);
            addRecent(em);
            listener.onEmoji(em);
        }
    }
}
