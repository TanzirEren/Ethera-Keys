package com.ethera.keys;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Canvas-drawn keyboard: themes, key preview, long-press alternates, glide trail, space-swipe, key repeat. */
public class KeyboardCanvasView extends View {

    public interface Listener {
        void onPress(Layouts.Key k);
        void onKey(Layouts.Key k);
        void onText(String s);
        void onDelete(int repeatIdx);
        boolean onLongPress(Layouts.Key k);
        void onSpaceSwipe(int steps);
        void onGlide(String path);
    }

    private Listener listener;
    private List<List<Layouts.Key>> rows = new ArrayList<>();
    private KeyboardTheme th = KeyboardTheme.presets().get(0);
    private Bitmap bgBmp;
    private Shader bgShader;
    private final Prefs prefs;
    private final float density;
    private float rowH;
    private int shift;
    private String spaceLabel = "";
    private int enterIcon = R.drawable.ic_enter;
    private boolean glideOn;

    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBg = new Paint();
    private final Paint pTrail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmp = new RectF();
    private final SparseArray<Drawable> icons = new SparseArray<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    // touch state
    private Layouts.Key downKey;
    private int activeId = -1;
    private float downX, downY, lastSpaceX;
    private boolean longShown, repeating, gliding, spaceSwiped, longHandled;
    private int repeatIdx;
    private String[] popupAlts;
    private float popupLeft, popupCw;
    private int popupSel;
    private final StringBuilder glidePath = new StringBuilder();
    private Layouts.Key lastGlideKey;
    private final Path trail = new Path();

    public KeyboardCanvasView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        prefs = Prefs.get(c);
        rowH = dp(44);
        pText.setTextAlign(Paint.Align.CENTER);
        pTrail.setStyle(Paint.Style.STROKE);
        pTrail.setStrokeCap(Paint.Cap.ROUND);
        pTrail.setStrokeJoin(Paint.Join.ROUND);
        pStroke.setStyle(Paint.Style.STROKE);
        setLayerType(LAYER_TYPE_NONE, null);
    }

    private float dp(float v) { return v * density; }
    private float sp(float v) { return v * density; }

    // ------------------------------------------------------------------ setters
    public void setListener(Listener l) { listener = l; }
    public void setGlideEnabled(boolean g) { glideOn = g; }
    public void setShift(int s) { shift = s; invalidate(); }
    public void setSpaceLabel(String s) { spaceLabel = s == null ? "" : s; invalidate(); }
    public void setEnterIcon(int res) { enterIcon = res; invalidate(); }

    public void setRowHeightDp(float h) {
        rowH = dp(h);
        requestLayout();
        invalidate();
    }

    public void setTheme(KeyboardTheme t, Bitmap bg) {
        th = t;
        bgBmp = bg;
        rebuildShader();
        invalidate();
    }

    public void setLayout(List<List<Layouts.Key>> r) {
        rows = r;
        cancelAll();
        downKey = null;
        requestLayout();
        layoutKeys();
        invalidate();
    }

    public int rowCount() { return rows.size(); }

    private void rebuildShader() {
        int h = Math.max(1, getHeight());
        bgShader = new LinearGradient(0, 0, 0, h, th.bg1, th.bg2, Shader.TileMode.CLAMP);
    }

    // ------------------------------------------------------------------ layout
    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = (int) (rows.size() * rowH + dp(8));
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        rebuildShader();
        layoutKeys();
    }

    private void layoutKeys() {
        if (getWidth() <= 0) return;
        float padX = dp(3), padTop = dp(4), usable = getWidth() - 2 * padX;
        for (int ri = 0; ri < rows.size(); ri++) {
            List<Layouts.Key> row = rows.get(ri);
            float sum = 0;
            for (Layouts.Key k : row) sum += k.w;
            float x = padX;
            for (Layouts.Key k : row) {
                k.wd = usable * k.w / sum;
                k.x = x;
                x += k.wd;
                k.y = padTop + ri * rowH;
                k.ht = rowH;
            }
        }
    }

    private Layouts.Key keyAt(float x, float y) {
        if (rows.isEmpty()) return null;
        int ri = (int) ((y - dp(4)) / rowH);
        ri = Math.max(0, Math.min(rows.size() - 1, ri));
        Layouts.Key best = null;
        float bestD = Float.MAX_VALUE;
        for (Layouts.Key k : rows.get(ri)) {
            if (k.type == Layouts.T_GAP) continue;
            float d = x < k.x ? k.x - x : (x > k.x + k.wd ? x - (k.x + k.wd) : 0);
            if (d < bestD) { bestD = d; best = k; }
        }
        return best;
    }

    // ------------------------------------------------------------------ drawing
    private static int withAlpha(int color, int pct) {
        int a = Color.alpha(color) * pct / 100;
        return (color & 0x00FFFFFF) | (a << 24);
    }

    private Drawable icon(int res) {
        Drawable d = icons.get(res);
        if (d == null) {
            d = getContext().getDrawable(res).mutate();
            icons.put(res, d);
        }
        return d;
    }

    private void drawIcon(Canvas c, int res, float cx, float cy, int color, float sizeDp) {
        Drawable d = icon(res);
        int s = (int) dp(sizeDp);
        d.setBounds((int) cx - s / 2, (int) cy - s / 2, (int) cx + s / 2, (int) cy + s / 2);
        d.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        d.draw(c);
    }

    @Override
    protected void onDraw(Canvas c) {
        int W = getWidth(), H = getHeight();
        if (th.useImage && bgBmp != null) {
            float s = Math.max(W / (float) bgBmp.getWidth(), H / (float) bgBmp.getHeight());
            Matrix m = new Matrix();
            m.postScale(s, s);
            m.postTranslate((W - bgBmp.getWidth() * s) / 2f, (H - bgBmp.getHeight() * s) / 2f);
            c.drawBitmap(bgBmp, m, null);
            pBg.setShader(null);
            pBg.setColor(Color.argb(th.dim * 255 / 100, 0, 0, 0));
            c.drawRect(0, 0, W, H, pBg);
        } else {
            pBg.setShader(bgShader);
            c.drawRect(0, 0, W, H, pBg);
        }
        float inset = dp(th.gap) / 2f;
        float rad = dp(th.radius);
        float scale = prefs.i("key_text_scale") / 100f;
        boolean hints = prefs.b("key_hints");

        for (List<Layouts.Key> row : rows) {
            for (Layouts.Key k : row) {
                if (k.type == Layouts.T_GAP) continue;
                tmp.set(k.x + inset, k.y + inset, k.x + k.wd - inset, k.y + k.ht - inset);
                boolean pr = k == downKey && !gliding;
                boolean shiftOn = k.code == Layouts.C_SHIFT && shift > 0;
                int base;
                if (k.type == Layouts.T_ENTER || shiftOn) base = th.accent;
                else if (k.type == Layouts.T_SPECIAL || k.type == Layouts.T_FN) base = th.special;
                else base = th.key;
                if (pr) base = (k.type == Layouts.T_ENTER || shiftOn) ? KeyboardTheme.blend(th.accent, 0xFF000000, 0.25f) : th.keyPressed;
                if (th.shadow > 0 && !pr) {
                    pFill.setColor(Color.argb(55, 0, 0, 0));
                    c.drawRoundRect(tmp.left, tmp.top + dp(th.shadow * 0.5f), tmp.right, tmp.bottom + dp(th.shadow * 0.5f), rad, rad, pFill);
                }
                pFill.setColor(withAlpha(base, (pr || k.type == Layouts.T_ENTER || shiftOn) ? 100 : th.alpha));
                c.drawRoundRect(tmp, rad, rad, pFill);
                if (th.borderW > 0) {
                    pStroke.setStrokeWidth(dp(th.borderW / 10f));
                    pStroke.setColor(th.border);
                    c.drawRoundRect(tmp, rad, rad, pStroke);
                }
                int fg = (k.type == Layouts.T_ENTER || shiftOn) ? th.accentText : th.text;
                float cx = tmp.centerX(), cy = tmp.centerY();
                if (k.type == Layouts.T_ENTER) {
                    drawIcon(c, enterIcon, cx, cy, fg, 20);
                } else if (k.code == Layouts.C_SHIFT) {
                    drawIcon(c, shift == 2 ? R.drawable.ic_caps : R.drawable.ic_shift, cx, cy, fg, 20);
                } else if (k.icon != 0) {
                    int col = k.code == Layouts.C_NOTE ? th.accent : fg;
                    drawIcon(c, k.icon, cx, cy, col, 19);
                } else if (k.type == Layouts.T_SPACE) {
                    if (!spaceLabel.isEmpty()) {
                        pText.setColor(th.hint);
                        pText.setTextSize(sp(12));
                        pText.setFakeBoldText(false);
                        c.drawText(spaceLabel, cx, cy - (pText.ascent() + pText.descent()) / 2f, pText);
                    }
                } else if (k.label != null) {
                    String lab = k.label;
                    if (k.isLetter() && shift > 0) lab = lab.toUpperCase(Locale.ROOT);
                    float size = sp(th.textSp * scale * (k.type == Layouts.T_CHAR ? 1f : 0.7f));
                    if (lab.codePointCount(0, lab.length()) > 2) size *= 0.8f;
                    pText.setTextSize(size);
                    pText.setColor(fg);
                    pText.setFakeBoldText(false);
                    float tw = pText.measureText(lab), maxW = tmp.width() - dp(4);
                    if (tw > maxW) pText.setTextSize(size * maxW / tw);
                    c.drawText(lab, cx, cy - (pText.ascent() + pText.descent()) / 2f, pText);
                }
                if (hints && k.hint != null && k.type == Layouts.T_CHAR) {
                    pText.setTextSize(sp(9));
                    pText.setColor(th.hint);
                    pText.setTextAlign(Paint.Align.RIGHT);
                    c.drawText(k.hint, tmp.right - dp(4), tmp.top + dp(11), pText);
                    pText.setTextAlign(Paint.Align.CENTER);
                }
            }
        }
        drawPopups(c, W);
        if (gliding) {
            pTrail.setColor(withAlpha(th.accent, 70));
            pTrail.setStrokeWidth(dp(6));
            c.drawPath(trail, pTrail);
        }
    }

    private void drawPopups(Canvas c, int W) {
        Layouts.Key k = downKey;
        if (k == null || gliding) return;
        float rad = dp(12);
        if (longShown && popupAlts != null) {
            float h = dp(50), top = k.y - h - dp(4);
            tmp.set(popupLeft, top, popupLeft + popupCw * popupAlts.length, top + h);
            pFill.setColor(th.popup | 0xFF000000);
            c.drawRoundRect(tmp, rad, rad, pFill);
            pStroke.setStrokeWidth(dp(1));
            pStroke.setColor(th.border);
            c.drawRoundRect(tmp, rad, rad, pStroke);
            pText.setTextSize(sp(22));
            for (int i = 0; i < popupAlts.length; i++) {
                float l = popupLeft + i * popupCw;
                if (i == popupSel) {
                    RectF r = new RectF(l + dp(2), top + dp(2), l + popupCw - dp(2), top + h - dp(2));
                    pFill.setColor(th.accent);
                    c.drawRoundRect(r, rad - dp(2), rad - dp(2), pFill);
                    pText.setColor(th.accentText);
                } else pText.setColor(th.popupText);
                c.drawText(popupAlts[i], l + popupCw / 2f, top + h / 2f - (pText.ascent() + pText.descent()) / 2f, pText);
            }
        } else if (!longShown && prefs.b("popup") && k.type == Layouts.T_CHAR && k.label != null && !k.label.isEmpty()) {
            float w = Math.max(k.wd * 1.15f, dp(46)), h = dp(54);
            float cx = k.x + k.wd / 2f;
            float left = Math.max(dp(2), Math.min(getWidth() - w - dp(2), cx - w / 2f));
            float bottom = k.y - dp(2);
            tmp.set(left, bottom - h, left + w, bottom);
            pFill.setColor(th.popup | 0xFF000000);
            c.drawRoundRect(tmp, rad, rad, pFill);
            pStroke.setStrokeWidth(dp(1));
            pStroke.setColor(th.border);
            c.drawRoundRect(tmp, rad, rad, pStroke);
            String lab = k.label;
            if (k.isLetter() && shift > 0) lab = lab.toUpperCase(Locale.ROOT);
            pText.setTextSize(sp(28));
            pText.setColor(th.popupText);
            c.drawText(lab, tmp.centerX(), tmp.centerY() - (pText.ascent() + pText.descent()) / 2f, pText);
        }
    }

    // ------------------------------------------------------------------ touch
    private final Runnable longRun = new Runnable() {
        @Override public void run() {
            Layouts.Key k = downKey;
            if (k == null || longShown || gliding || spaceSwiped) return;
            if (k.alts != null && k.alts.length > 0 && prefs.b("popup_alts")) {
                longShown = true;
                popupAlts = k.alts;
                popupCw = Math.max(dp(40), k.wd);
                float total = popupCw * popupAlts.length;
                float cx = k.x + k.wd / 2f;
                popupLeft = cx - popupCw / 2f;
                if (popupLeft + total > getWidth() - dp(2)) popupLeft = getWidth() - dp(2) - total;
                if (popupLeft < dp(2)) popupLeft = dp(2);
                popupSel = Math.max(0, Math.min(popupAlts.length - 1, (int) ((cx - popupLeft) / popupCw)));
                if (listener != null) listener.onPress(k);
                invalidate();
            } else if (k.code != Layouts.C_DEL && listener != null && listener.onLongPress(k)) {
                longHandled = true;
                invalidate();
            }
        }
    };

    private final Runnable repeatRun = new Runnable() {
        @Override public void run() {
            if (downKey == null || downKey.code != Layouts.C_DEL) return;
            repeating = true;
            repeatIdx++;
            if (listener != null) listener.onDelete(repeatIdx);
            handler.postDelayed(this, prefs.i("repeat_ms"));
        }
    };

    private void cancelAll() {
        handler.removeCallbacks(longRun);
        handler.removeCallbacks(repeatRun);
    }

    private void startPress(float x, float y) {
        cancelAll();
        downKey = keyAt(x, y);
        if (downKey == null) return;
        downX = x; downY = y; lastSpaceX = x;
        longShown = false; repeating = false; gliding = false; spaceSwiped = false; longHandled = false;
        repeatIdx = 0;
        glidePath.setLength(0);
        trail.reset();
        trail.moveTo(x, y);
        lastGlideKey = null;
        if (downKey.isLetter()) { glidePath.append(downKey.label.toLowerCase(Locale.ROOT)); lastGlideKey = downKey; }
        if (listener != null) listener.onPress(downKey);
        if (downKey.code == Layouts.C_DEL) {
            if (listener != null) listener.onDelete(0);
            handler.postDelayed(repeatRun, prefs.i("long_press_ms"));
        } else {
            handler.postDelayed(longRun, prefs.i("long_press_ms"));
        }
        invalidate();
    }

    private void tapNow(Layouts.Key k) {
        if (listener == null || k == null) return;
        if (k.code == Layouts.C_DEL) return;
        listener.onKey(k);
    }

    private void endPress(boolean cancelled) {
        cancelAll();
        Layouts.Key k = downKey;
        if (k == null) return;
        downKey = null;
        if (!cancelled && listener != null) {
            if (longShown && popupAlts != null) {
                if (popupSel >= 0 && popupSel < popupAlts.length) listener.onText(popupAlts[popupSel]);
            } else if (gliding) {
                if (glidePath.length() >= 2) listener.onGlide(glidePath.toString());
            } else if (repeating || k.code == Layouts.C_DEL || spaceSwiped || longHandled) {
                // already handled
            } else {
                tapNow(k);
            }
        }
        longShown = false; gliding = false; popupAlts = null; trail.reset();
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activeId = e.getPointerId(0);
                startPress(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_POINTER_DOWN: {
                int i = e.getActionIndex();
                // fast typing: commit the pending key immediately, then follow the new finger
                if (downKey != null && !longShown && !repeating && !gliding && !spaceSwiped && !longHandled
                        && downKey.code != Layouts.C_DEL) {
                    Layouts.Key k = downKey;
                    cancelAll();
                    downKey = null;
                    tapNow(k);
                } else {
                    endPress(true);
                }
                activeId = e.getPointerId(i);
                startPress(e.getX(i), e.getY(i));
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                int i = e.findPointerIndex(activeId);
                if (i < 0 || downKey == null) return true;
                onMove(e.getX(i), e.getY(i));
                return true;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                int i = e.getActionIndex();
                if (e.getPointerId(i) == activeId) endPress(false);
                return true;
            }
            case MotionEvent.ACTION_UP:
                endPress(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                endPress(true);
                return true;
        }
        return true;
    }

    private void onMove(float x, float y) {
        Layouts.Key k = downKey;
        if (longShown && popupAlts != null) {
            int sel = (int) Math.floor((x - popupLeft) / popupCw);
            sel = Math.max(0, Math.min(popupAlts.length - 1, sel));
            if (sel != popupSel) { popupSel = sel; invalidate(); }
            return;
        }
        float dist = (float) Math.hypot(x - downX, y - downY);
        if (k.code == Layouts.C_SPACE && prefs.b("space_swipe")) {
            float step = dp(prefs.i("space_sens"));
            if (spaceSwiped || Math.abs(x - downX) > dp(14)) {
                if (!spaceSwiped) { spaceSwiped = true; cancelAll(); lastSpaceX = downX; }
                int steps = (int) ((x - lastSpaceX) / step);
                if (steps != 0) {
                    lastSpaceX += steps * step;
                    if (listener != null) listener.onSpaceSwipe(steps);
                }
            }
            return;
        }
        Layouts.Key nk = keyAt(x, y);
        if (glideOn && k.isLetter() || gliding) {
            if (nk != null && nk.isLetter() && nk != lastGlideKey) {
                glidePath.append(nk.label.toLowerCase(Locale.ROOT));
                lastGlideKey = nk;
            }
            if (!gliding && dist > dp(34) && glidePath.length() >= 2) {
                gliding = true;
                cancelAll();
            }
            if (gliding) {
                trail.lineTo(x, y);
                invalidate();
                return;
            }
        }
        if (nk != null && nk != k && dist <= dp(34) && k.code != Layouts.C_DEL) {
            downKey = nk;
            cancelAll();
            handler.postDelayed(longRun, prefs.i("long_press_ms"));
            if (listener != null) listener.onPress(nk);
            invalidate();
        }
    }
}
