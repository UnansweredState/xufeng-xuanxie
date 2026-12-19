package com.unansweredstate.game.xufeng;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

/**
 * 游戏视图：主循环 + 触摸分发 + 系统读屏屏蔽。
 *
 * 所有画面与热区都由本 View 自绘；热区只存坐标矩形，onTouchEvent 里判定。
 * 系统读屏树只暴露：本空白焦点 + 主容器里的 1dp 空 EditText（在 MainActivity 装配）。
 *
 * 盲人模式手势：任意位置单指双击切换；左滑上一项、右滑下一项；
 * 单指下滑确认；单指上滑返回；循环项双击进入 / 保存调节。
 */
public final class GameView extends View {

    private final Game game;
    private final Renderer renderer;
    private final Handler h = new Handler(Looper.getMainLooper());
    private long lastNano;
    private boolean running;

    private final float density;
    private final float tapSlop;
    private final float swipeDist;

    // ---- 手势追踪 ----
    private boolean active;
    private long downT;
    private float downX, downY;
    private boolean moved;

    private boolean pendingDbl;
    private long lastTapT;
    private float lastTapX, lastTapY;
    private float lastTapUpX, lastTapUpY;

    private static final long TAP_MAX_MS = 300;
    private static final long DBL_MS = 320;

    public GameView(Context c, Game g) {
        super(c);
        game = g;
        renderer = new Renderer(c);
        density = c.getResources().getDisplayMetrics().density;
        tapSlop = 12 * density;
        swipeDist = 34 * density;

        setKeepScreenOn(true);
        setFocusable(false);
        setClickable(false);
        setContentDescription(null);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    // ---------------- 生命周期 ----------------

    public void resume() {
        if (running) return;
        running = true;
        lastNano = System.nanoTime();
        h.post(tick);
    }

    public void pause() {
        running = false;
        h.removeCallbacks(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            long now = System.nanoTime();
            float dt = (now - lastNano) / 1000000000f;
            lastNano = now;
            if (dt > 0.12f) dt = 0.12f;
            if (dt < 0) dt = 0;
            game.update(dt);
            invalidate();
            if (running) h.postDelayed(this, game.settings.blindOn() ? 40 : 16);
        }
    };

    @Override protected void onSizeChanged(int w, int hh, int ow, int oh) {
        super.onSizeChanged(w, hh, ow, oh);
        renderer.setSize(w, hh);
    }

    @Override protected void onDraw(Canvas canvas) {
        renderer.draw(canvas, game);
    }

    // ---------------- 无障碍屏蔽 ----------------

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(View.class.getName());
        info.setText(null);
        info.setContentDescription("");
        info.setCheckable(false);
        info.setClickable(false);
        info.setFocusable(false);
        info.setScrollable(false);
        info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
        info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_LONG_CLICK);
        info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_FOCUS);
    }

    @Override
    public AccessibilityNodeProvider getAccessibilityNodeProvider() {
        return null;
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent event) {
        return false;
    }

    // ---------------- 触摸 ----------------

    @Override public boolean onTouchEvent(MotionEvent e) {
        long t = e.getEventTime();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                active = true;
                downT = t;
                downX = e.getX();
                downY = e.getY();
                moved = false;
                pendingDbl = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.hypot(e.getX() - downX, e.getY() - downY) > tapSlop) moved = true;
                return true;
            case MotionEvent.ACTION_UP:
                up(e.getX(), e.getY(), t);
                active = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                active = false;
                return true;
        }
        return super.onTouchEvent(e);
    }

    private void up(float x, float y, long t) {
        float total = (float) Math.hypot(x - downX, y - downY);
        long dur = t - downT;

        boolean tap = total <= tapSlop && dur <= TAP_MAX_MS;
        if (tap) {
            boolean dbl = t - lastTapT <= DBL_MS
                    && Math.hypot(x - lastTapX, y - lastTapY) <= 70 * density;
            lastTapT = t;
            lastTapX = x;
            lastTapY = y;
            lastTapUpX = x;
            lastTapUpY = y;
            if (dbl) {
                pendingDbl = false;
                onDoubleTap();
            } else {
                pendingDbl = true;
                h.postDelayed(new Runnable() {
                    @Override public void run() {
                        if (pendingDbl) {
                            pendingDbl = false;
                            onSingleTap();
                        }
                    }
                }, DBL_MS);
            }
            return;
        }

        // 滑动：0 上 1 下 2 左 3 右
        if (Math.max(Math.abs(x - downX), Math.abs(y - downY)) >= swipeDist) {
            int dir;
            if (Math.abs(x - downX) > Math.abs(y - downY) * 1.15f) {
                dir = x > downX ? 3 : 2;
            } else {
                dir = y > downY ? 1 : 0;
            }
            onSwipe(dir);
        }
    }

    // ---------------- 手势 → 游戏动作 ----------------

    /** 单指双击：切换盲人模式；选项循环项双击进入 / 保存调节 */
    private void onDoubleTap() {
        haptic();
        if (game.settings.blindOn() && game.state == Game.ST_OPTIONS && !game.optionsEntry) {
            game.confirmRow();
            return;
        }
        toggleBlind();
    }

    private void toggleBlind() {
        boolean on = !game.settings.blindOn();
        game.settings.setBlindOn(on);
        game.audio.cue(AudioEngine.CUE_TOGGLE);
        game.audio.announceAccess(on);
    }

    /** 单指轻点：盲人模式朗读当前项；明眼模式点按热区 */
    private void onSingleTap() {
        haptic();
        if (game.settings.blindOn()) {
            game.speakCurrent();
        } else {
            sightedTap();
        }
    }

    private void onSwipe(int dir) {
        haptic();
        if (game.settings.blindOn()) {
            blindSwipe(dir);
        }
        // 明眼模式：手势还给游戏，点按热区即可
    }

    private void blindSwipe(int dir) {
        // 调节态：左右改值
        if (game.adjustMode && (dir == 2 || dir == 3)) {
            game.adjustValue(dir == 3 ? 1 : -1);
            return;
        }
        switch (game.state) {
            case Game.ST_MENU:
            case Game.ST_CAMP:
            case Game.ST_HERO:
            case Game.ST_HELP:
                if (dir == 2) game.browse(-1);
                else if (dir == 3) game.browse(1);
                else if (dir == 0) game.back();
                else blindConfirm();
                break;
            case Game.ST_OPTIONS:
                if (dir == 2) game.browse(-1);
                else if (dir == 3) game.browse(1);
                else if (dir == 0) game.back();
                else game.confirmRow();
                break;
            case Game.ST_BATTLE:
                if (dir == 2) game.browse(-1);
                else if (dir == 3) game.browse(1);
                else if (dir == 0) game.back();
                else game.playSelectedCard();
                break;
            case Game.ST_RESULT:
                game.back();
                break;
            default:
                break;
        }
    }

    private void blindConfirm() {
        switch (game.state) {
            case Game.ST_MENU: menuAction(game.sel); break;
            case Game.ST_CAMP: game.chooseCamp(); break;
            case Game.ST_HERO: game.chooseHero(); break;
            case Game.ST_BATTLE: game.playSelectedCard(); break;
            case Game.ST_RESULT: game.back(); break;
            case Game.ST_HELP: confirmHelp(); break;
            case Game.ST_OPTIONS: game.confirmRow(); break;
            default: break;
        }
    }

    private void confirmHelp() {
        if (game.helpBody < 0) game.showHelpBody(game.sel);
        else game.back();
    }

    private void menuAction(int i) {
        game.audio.cue(AudioEngine.CUE_CONFIRM);
        switch (i) {
            case 0: game.startGame(); break;
            case 1: game.openHelp(); break;
            case 2: game.openOptions(); break;
            case 3: game.requestFeedback(); break;
            case 4: game.copyContact(); break;
            default: break;
        }
    }

    /** 明眼模式：点按热区 */
    private void sightedTap() {
        switch (game.state) {
            case Game.ST_MENU: {
                int i = renderer.hitRow(lastTapUpX, lastTapUpY);
                if (i >= 0) { game.sel = i; menuAction(i); }
                return;
            }
            case Game.ST_CAMP: {
                int i = renderer.hitRow(lastTapUpX, lastTapUpY);
                if (i >= 0) { game.sel = i; game.chooseCamp(); }
                return;
            }
            case Game.ST_HERO: {
                int i = renderer.hitRow(lastTapUpX, lastTapUpY);
                if (i >= 0) { game.sel = i; game.chooseHero(); }
                return;
            }
            case Game.ST_BATTLE: {
                int i = renderer.hitCard(lastTapUpX, lastTapUpY);
                if (i >= 0) {
                    if (game.sel == i) game.playSelectedCard();
                    else { game.sel = i; game.speakCurrent(); }
                }
                return;
            }
            case Game.ST_RESULT:
                game.back();
                return;
            case Game.ST_HELP: {
                if (game.helpBody >= 0) { game.back(); return; }
                int i = renderer.hitRow(lastTapUpX, lastTapUpY);
                if (i >= 0) { game.sel = i; confirmHelp(); }
                return;
            }
            case Game.ST_OPTIONS: {
                int i = renderer.hitRow(lastTapUpX, lastTapUpY);
                if (i >= 0) { game.sel = i; game.confirmRow(); }
                return;
            }
            default:
                break;
        }
    }

    private void haptic() {
        try {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        } catch (Throwable ignored) {
        }
    }
}
