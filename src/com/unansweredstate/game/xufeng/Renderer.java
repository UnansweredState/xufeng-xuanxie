package com.unansweredstate.game.xufeng;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;

import java.util.ArrayList;
import java.util.List;

/**
 * 纯 Canvas 自绘渲染：菜单 / 阵营 / 驾驶员 / 对战 / 结果 / 帮助 / 选项。
 * 热区只存坐标矩形，在 GameView.onTouchEvent 里判定，不生成任何系统无障碍节点。
 * 坐标随屏幕尺寸换算，不写死像素。
 */
public final class Renderer {

    private int w, h;
    private final float density;

    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint();
    private final Paint fillPaint = new Paint();
    private final Paint strokePaint = new Paint();
    private final Paint rectPaint = new Paint();

    public final List<RectF> rowRects = new ArrayList<>();
    public final List<RectF> cardRects = new ArrayList<>();

    public Renderer(android.content.Context c) {
        density = c.getResources().getDisplayMetrics().density;
        bgPaint.setColor(Color.parseColor("#0A0E14"));
    }

    public void setSize(int w, int hh) {
        this.w = w;
        this.h = hh;
    }

    private float fontSize() { return 18f * density; }
    private int textColor() { return Color.parseColor("#E8ECF0"); }
    private int accentColor() { return Color.parseColor("#FFD479"); }
    private int dimColor() { return Color.parseColor("#8A929C"); }

    public void draw(Canvas c, Game g) {
        c.drawRect(0, 0, w, h, bgPaint);
        rowRects.clear();
        cardRects.clear();

        switch (g.state) {
            case Game.ST_MENU: drawMenu(c, g); break;
            case Game.ST_CAMP: drawCamp(c, g); break;
            case Game.ST_HERO: drawHero(c, g); break;
            case Game.ST_BATTLE: drawBattle(c, g); break;
            case Game.ST_RESULT: drawResult(c, g); break;
            case Game.ST_HELP: drawHelp(c, g); break;
            case Game.ST_OPTIONS: drawOptions(c, g); break;
            default: break;
        }
    }

    private void setupText(Paint p, float size, int color) {
        p.setTextSize(size);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        p.setStrokeWidth(2f * density);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    private void text(Canvas c, String s, float x, float y, Paint p) {
        p.setTextAlign(Paint.Align.LEFT);
        c.drawText(s, x, y, p);
    }

    // ---------------- 主菜单 ----------------

    private void drawMenu(Canvas c, Game g) {
        setupText(textPaint, fontSize() * 1.3f, accentColor());
        text(c, g.i18n.t("app_title"), w * 0.08f, h * 0.14f, textPaint);
        setupText(textPaint, fontSize() * 0.7f, dimColor());
        text(c, g.i18n.t("year_2647"), w * 0.08f, h * 0.21f, textPaint);

        float y = h * 0.34f;
        float rowH = h * 0.12f;
        for (int i = 0; i < g.menuCount(); i++) {
            RectF r = new RectF(w * 0.08f, y - rowH * 0.7f, w * 0.92f, y + rowH * 0.3f);
            rowRects.add(r);
            boolean sel = g.sel == i;
            if (sel) {
                rectPaint.setColor(Color.parseColor("#1E2833"));
                c.drawRoundRect(r, 8 * density, 8 * density, rectPaint);
                strokePaint.setColor(accentColor());
                strokePaint.setStrokeWidth(2f * density);
                c.drawRoundRect(r, 8 * density, 8 * density, strokePaint);
            }
            setupText(textPaint, fontSize(), sel ? accentColor() : textColor());
            text(c, (sel ? "▶ " : "　 ") + g.menuLabel(i), w * 0.1f, y, textPaint);
            y += rowH;
        }
    }

    // ---------------- 阵营 ----------------

    private void drawCamp(Canvas c, Game g) {
        setupText(textPaint, fontSize() * 1.15f, accentColor());
        text(c, g.i18n.t("camp_choose"), w * 0.08f, h * 0.16f, textPaint);

        String[] labels = {g.i18n.t("camp_east"), g.i18n.t("camp_west")};
        float y = h * 0.34f;
        float rowH = h * 0.14f;
        for (int i = 0; i < labels.length; i++) {
            RectF r = new RectF(w * 0.08f, y - rowH * 0.7f, w * 0.92f, y + rowH * 0.3f);
            rowRects.add(r);
            boolean sel = g.sel == i;
            if (sel) {
                rectPaint.setColor(Color.parseColor("#1E2833"));
                c.drawRoundRect(r, 8 * density, 8 * density, rectPaint);
                strokePaint.setColor(accentColor());
                strokePaint.setStrokeWidth(2f * density);
                c.drawRoundRect(r, 8 * density, 8 * density, strokePaint);
            }
            setupText(textPaint, fontSize(), sel ? accentColor() : textColor());
            text(c, (sel ? "▶ " : "　 ") + labels[i], w * 0.1f, y, textPaint);
            y += rowH;
        }
    }

    // ---------------- 驾驶员 ----------------

    private void drawHero(Canvas c, Game g) {
        setupText(textPaint, fontSize() * 1.15f, accentColor());
        text(c, g.i18n.t("hero_choose"), w * 0.08f, h * 0.16f, textPaint);

        List<Pilot> heroes = g.currentHeroes();
        float y = h * 0.32f;
        float rowH = h * 0.14f;
        for (int i = 0; i < heroes.size(); i++) {
            Pilot p = heroes.get(i);
            RectF r = new RectF(w * 0.08f, y - rowH * 0.7f, w * 0.92f, y + rowH * 0.3f);
            rowRects.add(r);
            boolean sel = g.sel == i;
            if (sel) {
                rectPaint.setColor(Color.parseColor("#1E2833"));
                c.drawRoundRect(r, 8 * density, 8 * density, rectPaint);
                strokePaint.setColor(accentColor());
                strokePaint.setStrokeWidth(2f * density);
                c.drawRoundRect(r, 8 * density, 8 * density, strokePaint);
            }
            setupText(textPaint, fontSize(), sel ? accentColor() : textColor());
            text(c, (sel ? "▶ " : "　 ") + g.i18n.t(p.nameKey), w * 0.1f, y, textPaint);
            setupText(textPaint, fontSize() * 0.75f, dimColor());
            text(c, g.i18n.t(p.roleKey), w * 0.1f, y + rowH * 0.55f, textPaint);
            y += rowH;
        }
    }

    // ---------------- 对战 ----------------

    private void drawBattle(Canvas c, Game g) {
        // 顶部：敌军状态
        Pilot enemy = g.enemyPilot != null ? g.enemyPilot : Pilot.enemy();
        setupText(textPaint, fontSize(), accentColor());
        text(c, g.i18n.t("enemy_hp") + " · " + g.i18n.t(enemy.nameKey), w * 0.08f, h * 0.08f, textPaint);

        drawArmorBar(c, w * 0.08f, h * 0.11f, w * 0.84f, h * 0.045f,
                g.enemyArmor, Color.parseColor("#C04545"));
        setupText(textPaint, fontSize() * 0.75f, dimColor());
        text(c, g.i18n.t("shield") + "：" + g.enemyShield, w * 0.08f, h * 0.19f, textPaint);

        // 中部：回合 / 我方状态
        setupText(textPaint, fontSize(), textColor());
        String roundText = g.i18n.t("round") + " " + g.round + " / " + g.settings.maxRounds();
        text(c, roundText, w * 0.08f, h * 0.30f, textPaint);

        Pilot me = g.playerPilot;
        String meName = me != null ? g.i18n.t(me.nameKey) : g.i18n.t("player_hp");
        setupText(textPaint, fontSize(), accentColor());
        text(c, g.i18n.t("player_hp") + " · " + meName, w * 0.08f, h * 0.40f, textPaint);
        drawArmorBar(c, w * 0.08f, h * 0.43f, w * 0.84f, h * 0.045f,
                g.playerArmor, Color.parseColor("#4590C0"));
        setupText(textPaint, fontSize() * 0.75f, dimColor());
        text(c, g.i18n.t("shield") + "：" + g.playerShield, w * 0.08f, h * 0.51f, textPaint);

        // 状态标识
        StringBuilder mods = new StringBuilder();
        if (g.playerCharged) mods.append(g.i18n.t("announce_charge")).append("　");
        if (g.enemyLocked) mods.append(g.i18n.t("announce_lock")).append("　");
        if (g.enemyJammed) mods.append(g.i18n.t("announce_jam"));
        if (mods.length() > 0) {
            setupText(textPaint, fontSize() * 0.75f, Color.parseColor("#9FD8A8"));
            text(c, mods.toString(), w * 0.08f, h * 0.58f, textPaint);
        }

        // 手牌横排
        int n = g.hand.size();
        float cardW = w * 0.22f;
        float cardGap = w * 0.02f;
        float total = n * cardW + (n - 1) * cardGap;
        float startX = (w - total) / 2f;
        float cardTop = h * 0.64f;
        float cardH = h * 0.18f;
        for (int i = 0; i < n; i++) {
            Card card = g.hand.get(i);
            float x = startX + i * (cardW + cardGap);
            RectF r = new RectF(x, cardTop, x + cardW, cardTop + cardH);
            cardRects.add(r);
            boolean sel = g.sel == i;
            rectPaint.setColor(sel ? Color.parseColor("#26323E") : Color.parseColor("#161C24"));
            c.drawRoundRect(r, 8 * density, 8 * density, rectPaint);
            if (sel) {
                strokePaint.setColor(accentColor());
                strokePaint.setStrokeWidth(2f * density);
                c.drawRoundRect(r, 8 * density, 8 * density, strokePaint);
            }
            setupText(textPaint, fontSize() * 0.72f, sel ? accentColor() : textColor());
            drawWrapped(c, g.i18n.t(card.nameKey), x + cardW * 0.08f, cardTop + cardH * 0.28f, cardW * 0.84f, fontSize() * 0.68f);
            setupText(textPaint, fontSize() * 0.65f, dimColor());
            String stat = card.type == Card.TYPE_ATTACK ? g.i18n.t("type_attack") + " " + card.value
                    : card.type == Card.TYPE_DEFENSE ? g.i18n.t("type_defense") + " " + card.value
                    : g.i18n.t("type_tactic");
            text(c, stat, x + cardW * 0.08f, cardTop + cardH * 0.82f, textPaint);
        }

        drawSubtitle(c, g);
    }

    private void drawArmorBar(Canvas c, float x, float y, float bw, float bh, int armor, int color) {
        fillPaint.setColor(Color.parseColor("#1C232C"));
        c.drawRoundRect(x, y, x + bw, y + bh, 4 * density, 4 * density, fillPaint);
        float ratio = Math.max(0f, Math.min(1f, armor / 100f));
        if (ratio > 0) {
            fillPaint.setColor(color);
            c.drawRoundRect(x, y, x + bw * ratio, y + bh, 4 * density, 4 * density, fillPaint);
        }
        setupText(textPaint, fontSize() * 0.7f, textColor());
        text(c, String.valueOf(armor), x + bw + w * 0.02f, y + bh * 0.85f, textPaint);
    }

    // ---------------- 结果 ----------------

    private void drawResult(Canvas c, Game g) {
        boolean win = g.subtitle != null && g.subtitle.equals(g.i18n.t("result_win"));
        setupText(textPaint, fontSize() * 1.3f, win ? Color.parseColor("#9FD8A8") : Color.parseColor("#E08A8A"));
        text(c, g.i18n.t(win ? "result_win" : "result_lose"), w * 0.08f, h * 0.28f, textPaint);

        RectF r = new RectF(w * 0.08f, h * 0.46f, w * 0.92f, h * 0.58f);
        rowRects.add(r);
        rectPaint.setColor(Color.parseColor("#1E2833"));
        c.drawRoundRect(r, 8 * density, 8 * density, rectPaint);
        setupText(textPaint, fontSize(), accentColor());
        text(c, g.i18n.t("opt_back"), w * 0.12f, h * 0.53f, textPaint);
    }

    // ---------------- 帮助 / 教程 ----------------

    private void drawHelp(Canvas c, Game g) {
        if (g.helpBody < 0) {
            setupText(textPaint, fontSize() * 1.15f, accentColor());
            text(c, g.i18n.t("menu_help"), w * 0.08f, h * 0.14f, textPaint);
            float y = h * 0.30f;
            float rowH = h * 0.13f;
            String[] keys = {"tut_battle", "tut_style", "tut_gesture"};
            for (int i = 0; i < keys.length; i++) {
                RectF r = new RectF(w * 0.08f, y - rowH * 0.7f, w * 0.92f, y + rowH * 0.3f);
                rowRects.add(r);
                boolean sel = g.sel == i;
                if (sel) {
                    rectPaint.setColor(Color.parseColor("#1E2833"));
                    c.drawRoundRect(r, 8 * density, 8 * density, rectPaint);
                    strokePaint.setColor(accentColor());
                    strokePaint.setStrokeWidth(2f * density);
                    c.drawRoundRect(r, 8 * density, 8 * density, strokePaint);
                }
                setupText(textPaint, fontSize(), sel ? accentColor() : textColor());
                text(c, (sel ? "▶ " : "　 ") + g.i18n.t(keys[i]), w * 0.1f, y, textPaint);
                y += rowH;
            }
        } else {
            String bodyKey = new String[]{"tut_battle_body", "tut_style_body", "tut_gesture_body"}[g.helpBody];
            setupText(textPaint, fontSize() * 1.1f, accentColor());
            text(c, g.i18n.t(new String[]{"tut_battle", "tut_style", "tut_gesture"}[g.helpBody]), w * 0.08f, h * 0.12f, textPaint);
            setupText(textPaint, fontSize(), textColor());
            drawWrapped(c, g.i18n.t(bodyKey), w * 0.08f, h * 0.24f, w * 0.84f, fontSize());
        }
    }

    // ---------------- 选项 ----------------

    private void drawOptions(Canvas c, Game g) {
        String title = g.optionsEntry ? g.i18n.t("menu_options") : g.i18n.t(g.entryLabel(g.panel));
        setupText(textPaint, fontSize() * 1.15f, accentColor());
        text(c, title, w * 0.08f, h * 0.12f, textPaint);

        float y = h * 0.24f;
        float rowH = h * 0.115f;
        int n = g.optionsEntry ? g.entryCount() : g.rowCount();
        for (int i = 0; i < n; i++) {
            RectF r = new RectF(w * 0.08f, y - rowH * 0.7f, w * 0.92f, y + rowH * 0.3f);
            rowRects.add(r);
            boolean sel = g.sel == i;
            if (sel) {
                rectPaint.setColor(g.adjustMode ? Color.parseColor("#332B1E") : Color.parseColor("#1E2833"));
                c.drawRoundRect(r, 8 * density, 8 * density, rectPaint);
                strokePaint.setColor(accentColor());
                strokePaint.setStrokeWidth(2f * density);
                c.drawRoundRect(r, 8 * density, 8 * density, strokePaint);
            }
            setupText(textPaint, fontSize(), sel ? accentColor() : textColor());
            String label = g.optionsEntry ? g.entryLabel(i) : g.rowLabel(g.row(i));
            text(c, (sel ? "▶ " : "　 ") + label, w * 0.1f, y, textPaint);
            y += rowH;
        }
    }

    // ---------------- 字幕栏 ----------------

    private void drawSubtitle(Canvas c, Game g) {
        if (g.subtitle == null || g.subtitle.length() == 0) return;
        float barTop = h * 0.86f;
        rectPaint.setColor(Color.parseColor("#141A20"));
        c.drawRect(0, barTop, w, h, rectPaint);
        setupText(textPaint, fontSize() * 0.75f, accentColor());
        text(c, g.speaker, w * 0.08f, barTop + h * 0.04f, textPaint);
        setupText(textPaint, fontSize() * 0.85f, textColor());
        drawWrapped(c, g.subtitle, w * 0.08f, barTop + h * 0.09f, w * 0.84f, fontSize() * 0.85f);
    }

    private void drawWrapped(Canvas c, String s, float x, float y, float maxW, float size) {
        if (s == null || s.length() == 0) return;
        setupText(textPaint, size, textColor());
        StringBuilder line = new StringBuilder();
        float yy = y;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            line.append(ch);
            if (textPaint.measureText(line.toString()) > maxW || ch == '\n') {
                text(c, line.toString(), x, yy, textPaint);
                line.setLength(0);
                yy += size * 1.35f;
            }
        }
        if (line.length() > 0) text(c, line.toString(), x, yy, textPaint);
    }

    // ---------------- 命中 ----------------

    public int hitRow(float x, float y) {
        for (int i = 0; i < rowRects.size(); i++) {
            if (rowRects.get(i).contains(x, y)) return i;
        }
        return -1;
    }

    public int hitCard(float x, float y) {
        for (int i = 0; i < cardRects.size(); i++) {
            if (cardRects.get(i).contains(x, y)) return i;
        }
        return -1;
    }
}
