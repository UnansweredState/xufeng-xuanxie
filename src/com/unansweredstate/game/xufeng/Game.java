package com.unansweredstate.game.xufeng;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * 游戏状态机与对战逻辑。纯原生 Canvas 自绘，无 WebView 承载玩法。
 *
 * 状态：主菜单 / 选阵营 / 选驾驶员 / 对战 / 结果 / 帮助 / 设置。
 * 盲人模式：左右滑动浏览，下滑确认，上滑返回；循环项双击进入调节。
 */
public final class Game {

    public static final int ST_MENU = 0;
    public static final int ST_CAMP = 1;
    public static final int ST_HERO = 2;
    public static final int ST_BATTLE = 3;
    public static final int ST_RESULT = 4;
    public static final int ST_HELP = 5;
    public static final int ST_OPTIONS = 6;

    public static final int PANEL_SYSTEM = 0;
    public static final int PANEL_AUDIO = 1;
    public static final int PANEL_TUTORIAL = 2;

    private static final int R_ACTION = 0;
    private static final int R_CHECK = 1;
    private static final int R_CYCLE = 2;

    public final Context ctx;
    public final Settings settings;
    public final I18n i18n;
    public final AudioEngine audio;

    public int state = ST_MENU;
    public int panel = PANEL_SYSTEM;
    public int sel = 0;
    public boolean optionsEntry = true;
    public boolean adjustMode = false;

    // ---- 对战数据 ----
    public List<Card> deck = new ArrayList<>();
    public List<Card> hand = new ArrayList<>();
    public List<Card> enemyDeck = new ArrayList<>();
    public int playerArmor = 100;
    public int enemyArmor = 100;
    public int playerShield = 0;
    public int enemyShield = 0;
    public int round = 1;
    public boolean playerCharged = false;
    public boolean enemyLocked = false;
    public boolean enemyJammed = false;
    public boolean playerReflect = false;
    public Pilot playerPilot;
    public Pilot enemyPilot;
    public int selectedCamp = 0;

    public String speaker = "";
    public String subtitle = "";
    public int helpBody = -1; // 0 基础对战 1 流派 2 手势

    /** 重置进度确认弹窗回调 */
    public Runnable onRequestReset;
    /** 反馈 WebView 页回调（独立模块，与自绘主界面隔离） */
    public Runnable onRequestFeedback;
    /** 复制联系邮箱回调 */
    public Runnable onRequestCopyContact;
    /** 退出游戏回调 */
    public Runnable onExitGame;

    private final List<Row> rows = new ArrayList<>();

    private static final class Row {
        final String key;
        final int type;
        Row(String key, int type) { this.key = key; this.type = type; }
    }

    private static final String[] MENU_KEYS = {"menu_start", "menu_help", "menu_options", "menu_feedback", "menu_contact"};
    private static final String[] HELP_KEYS = {"tut_battle", "tut_style", "tut_gesture"};
    private static final String[] HELP_BODY_KEYS = {"tut_battle_body", "tut_style_body", "tut_gesture_body"};
    private static final String[] PANEL_KEYS = {"opt_system", "opt_audio", "opt_tutorial"};

    public Game(Context c) {
        ctx = c;
        settings = new Settings(c);
        i18n = new I18n(c);
        audio = new AudioEngine(c, settings, i18n);
        rebuildRows();
    }

    // ---------------- 菜单动作 ----------------

    public String menuLabel(int i) { return i18n.t(MENU_KEYS[((i % MENU_KEYS.length) + MENU_KEYS.length) % MENU_KEYS.length]); }
    public int menuCount() { return MENU_KEYS.length; }

    public void startGame() {
        state = ST_CAMP;
        sel = 0;
        selectedCamp = 0;
        audio.setBgm("bgm_menu");
        audio.setAmb("amb_station");
        audio.narrate(i18n.t("camp_choose"));
    }

    public void openHelp() {
        state = ST_HELP;
        helpBody = -1;
        sel = 0;
    }

    public void openOptions() {
        state = ST_OPTIONS;
        optionsEntry = true;
        panel = PANEL_SYSTEM;
        sel = 0;
        adjustMode = false;
        rebuildRows();
    }

    public int entryCount() { return PANEL_KEYS.length; }
    public String entryLabel(int i) { return i18n.t(PANEL_KEYS[((i % PANEL_KEYS.length) + PANEL_KEYS.length) % PANEL_KEYS.length]); }

    public void enterPanel(int i) {
        panel = ((i % PANEL_KEYS.length) + PANEL_KEYS.length) % PANEL_KEYS.length;
        optionsEntry = false;
        sel = 0;
        adjustMode = false;
        rebuildRows();
        audio.narrate(entryLabel(panel));
    }

    /** 上滑返回：按层级回退 */
    public void back() {
        audio.cue(AudioEngine.CUE_CANCEL);
        if (adjustMode) { adjustMode = false; return; }
        switch (state) {
            case ST_OPTIONS:
                if (!optionsEntry) {
                    optionsEntry = true;
                    sel = 0;
                    rebuildRows();
                } else {
                    state = ST_MENU;
                }
                break;
            case ST_HELP:
                if (helpBody >= 0) helpBody = -1;
                else state = ST_MENU;
                break;
            case ST_CAMP:
                state = ST_MENU;
                break;
            case ST_HERO:
                state = ST_CAMP;
                break;
            case ST_RESULT:
                state = ST_MENU;
                break;
            case ST_BATTLE:
                state = ST_MENU;
                audio.setBgm("bgm_menu");
                audio.setAmb("amb_station");
                break;
            default:
                state = ST_MENU;
        }
        sel = Math.min(sel, Math.max(0, rowSafeCount() - 1));
    }

    private int rowSafeCount() {
        if (state == ST_OPTIONS) return optionsEntry ? entryCount() : rows.size();
        if (state == ST_MENU) return menuCount();
        if (state == ST_HELP) return HELP_KEYS.length;
        return rows.size();
    }

    // ---------------- 选项行构建 ----------------

    private void rebuildRows() {
        rows.clear();
        switch (panel) {
            case PANEL_SYSTEM:
                rows.add(new Row("opt_access", R_CHECK));
                rows.add(new Row("opt_ui_lang", R_CYCLE));
                rows.add(new Row("opt_voice_lang", R_CYCLE));
                rows.add(new Row("opt_difficulty", R_CYCLE));
                rows.add(new Row("opt_max_rounds", R_CYCLE));
                rows.add(new Row("menu_feedback", R_ACTION));
                rows.add(new Row("opt_reset", R_ACTION));
                rows.add(new Row("opt_back", R_ACTION));
                break;
            case PANEL_AUDIO:
                rows.add(new Row("opt_bgm", R_CHECK));
                rows.add(new Row("opt_sfx", R_CHECK));
                rows.add(new Row("opt_draw_sfx", R_CHECK));
                rows.add(new Row("opt_announce", R_CHECK));
                break;
            case PANEL_TUTORIAL:
                rows.add(new Row("tut_battle", R_ACTION));
                rows.add(new Row("tut_style", R_ACTION));
                rows.add(new Row("tut_gesture", R_ACTION));
                rows.add(new Row("opt_back", R_ACTION));
                break;
        }
        if (sel >= rows.size()) sel = Math.max(0, rows.size() - 1);
    }

    public int rowCount() { return rows.size(); }
    public Row row(int i) { return rows.get(i); }

    public String rowLabel(Row r) {
        String name = i18n.t(r.key);
        switch (r.type) {
            case R_CHECK:
                return name + "：" + (getCheck(r) ? "●" : "○");
            case R_CYCLE:
                return name + "：" + cycleLabel(r);
            default:
                return name;
        }
    }

    private boolean getCheck(Row r) {
        switch (r.key) {
            case "opt_access": return settings.blindOn();
            case "opt_bgm": return settings.bgmOn();
            case "opt_sfx": return settings.sfxOn();
            case "opt_draw_sfx": return settings.drawSfxOn();
            case "opt_announce": return settings.announceOn();
            default: return false;
        }
    }

    private void setCheck(Row r, boolean v) {
        switch (r.key) {
            case "opt_access": settings.setBlindOn(v); audio.announceAccess(v); break;
            case "opt_bgm": settings.setBgmOn(v); if (v) audio.setBgm(state == ST_BATTLE ? "bgm_battle" : "bgm_menu"); break;
            case "opt_sfx": settings.setSfxOn(v); break;
            case "opt_draw_sfx": settings.setDrawSfxOn(v); break;
            case "opt_announce": settings.setAnnounceOn(v); break;
        }
    }

    private String cycleLabel(Row r) {
        switch (r.key) {
            case "opt_ui_lang": return I18n.UI_DISPLAY[i18n.uiLangIndex()];
            case "opt_voice_lang": return I18n.VOICE_DISPLAY[i18n.voiceLangIndex()];
            case "opt_difficulty": return i18n.t(new String[]{"difficulty_easy", "difficulty_normal", "difficulty_hard"}[settings.difficulty()]);
            case "opt_max_rounds": return String.valueOf(Settings.MAX_ROUNDS_OPTIONS[settings.maxRoundsIdx()]);
            default: return "";
        }
    }

    private void cycle(Row r) {
        switch (r.key) {
            case "opt_ui_lang":
                i18n.setUiLang(I18n.UI_CODE[(i18n.uiLangIndex() + 1) % I18n.UI_CODE.length]);
                break;
            case "opt_voice_lang":
                i18n.setVoiceLang(I18n.VOICE_CODE[(i18n.voiceLangIndex() + 1) % I18n.VOICE_CODE.length]);
                break;
            case "opt_difficulty":
                settings.setDifficulty((settings.difficulty() + 1) % 3);
                break;
            case "opt_max_rounds":
                settings.setMaxRoundsIdx((settings.maxRoundsIdx() + 1) % 4);
                break;
        }
    }

    /** 确认：入口进面板；勾选框翻转；循环项进入调节；动作行执行 */
    public void confirmRow() {
        audio.cue(AudioEngine.CUE_CONFIRM);
        if (state == ST_OPTIONS && optionsEntry) { enterPanel(sel); return; }
        if (rows.isEmpty()) return;
        Row r = rows.get(sel);
        switch (r.type) {
            case R_ACTION:
                actionRow(r);
                break;
            case R_CHECK:
                setCheck(r, !getCheck(r));
                audio.narrate(rowLabel(r));
                break;
            case R_CYCLE:
                adjustMode = !adjustMode;
                audio.narrate(rowLabel(r));
                break;
        }
    }

    private void actionRow(Row r) {
        switch (r.key) {
            case "opt_back": back(); return;
            case "opt_reset": requestReset(); return;
            case "menu_feedback": if (onRequestFeedback != null) onRequestFeedback.run(); return;
            case "tut_battle": showHelpBody(0); return;
            case "tut_style": showHelpBody(1); return;
            case "tut_gesture": showHelpBody(2); return;
            default: break;
        }
    }

    public void showHelpBody(int idx) {
        helpBody = idx;
        audio.narrate(i18n.t(HELP_BODY_KEYS[idx]));
    }

    /** 打开反馈 WebView 独立模块 */
    public void requestFeedback() {
        if (onRequestFeedback != null) onRequestFeedback.run();
    }

    /** 浏览移动：dir -1 上一项 / +1 下一项 */
    public void browse(int dir) {
        int n = rowSafeCount();
        int prev = sel;
        sel = ((sel + dir) % n + n) % n;
        if (sel == prev) { audio.cue(AudioEngine.CUE_BOUNDARY); return; }
        audio.cue(AudioEngine.CUE_TICK);
        audio.narrate(currentLabel());
    }

    /** 调节模式下左右改值 */
    public void adjustValue(int dir) {
        if (!adjustMode || rows.isEmpty()) return;
        Row r = rows.get(sel);
        if (r.type != R_CYCLE) return;
        // 循环下拉：右滑下一项、左滑上一项
        if (dir > 0) cycle(r); else {
            // 反向回退一格
            switch (r.key) {
                case "opt_ui_lang":
                    i18n.setUiLang(I18n.UI_CODE[((i18n.uiLangIndex() - 1) + I18n.UI_CODE.length) % I18n.UI_CODE.length]);
                    break;
                case "opt_voice_lang":
                    i18n.setVoiceLang(I18n.VOICE_CODE[((i18n.voiceLangIndex() - 1) + I18n.VOICE_CODE.length) % I18n.VOICE_CODE.length]);
                    break;
                case "opt_difficulty":
                    settings.setDifficulty(((settings.difficulty() - 1) + 3) % 3);
                    break;
                case "opt_max_rounds":
                    settings.setMaxRoundsIdx(((settings.maxRoundsIdx() - 1) + 4) % 4);
                    break;
            }
        }
        audio.cue(AudioEngine.CUE_TICK);
        audio.narrate(rowLabel(r));
    }

    private String currentLabel() {
        switch (state) {
            case ST_MENU: return menuLabel(sel);
            case ST_CAMP: return i18n.t(selectedCamp == 0 ? "camp_east" : "camp_west");
            case ST_HERO: {
                Pilot p = currentHeroes().get(sel);
                return i18n.t(p.nameKey) + "，" + i18n.t(p.roleKey);
            }
            case ST_BATTLE:
                if (!hand.isEmpty()) return cardLabel(hand.get(sel));
                return subtitle;
            case ST_HELP: return i18n.t(HELP_KEYS[sel]);
            case ST_OPTIONS: return optionsEntry ? entryLabel(sel) : rowLabel(rows.get(sel));
            default: return "";
        }
    }

    /** 朗读当前焦点项 */
    public void speakCurrent() {
        String s = currentLabel();
        if (s.length() > 0) audio.narrate(s);
    }

    // ---------------- 选阵营 / 驾驶员 ----------------

    public List<Pilot> currentHeroes() {
        return selectedCamp == 0 ? Pilot.east() : Pilot.west();
    }

    public void chooseCamp() {
        audio.cue(AudioEngine.CUE_CONFIRM);
        selectedCamp = sel;
        state = ST_HERO;
        sel = 0;
        audio.narrate(i18n.t(selectedCamp == 0 ? "camp_east" : "camp_west"));
    }

    public void chooseHero() {
        List<Pilot> heroes = currentHeroes();
        if (sel < 0 || sel >= heroes.size()) return;
        audio.cue(AudioEngine.CUE_CONFIRM);
        playerPilot = heroes.get(sel);
        enemyPilot = Pilot.enemy();
        startBattle();
    }

    // ---------------- 对战 ----------------

    private void drawCard(List<Card> from, List<Card> to) {
        if (from.isEmpty()) from.addAll(Card.randomDeck());
        to.add(from.remove(0));
        audio.playDraw();
    }

    public void startBattle() {
        deck = Card.randomDeck();
        enemyDeck = Card.randomDeck();
        hand = new ArrayList<>();
        for (int i = 0; i < 4; i++) drawCard(deck, hand);
        playerArmor = 100;
        enemyArmor = 100;
        playerShield = 0;
        enemyShield = 0;
        round = 1;
        playerCharged = false;
        enemyLocked = false;
        enemyJammed = false;
        playerReflect = false;
        enemyCharged = false;
        sel = 0;
        state = ST_BATTLE;
        audio.setBgm("bgm_battle");
        audio.setAmb("amb_battle");
        audio.playVoice(playerPilot.voiceKey, playerPilot.lineKey);
        subtitle = tWithArg("announce_round", String.valueOf(round)) + "，" + i18n.t("your_turn");
        speaker = i18n.t("battle_title");
        audio.narrate(subtitle);
    }

    private String tWithArg(String key, String arg) {
        String s = i18n.t(key);
        return s.replace("%1$d", arg).replace("%d", arg);
    }

    /** 卡牌播报名 + 类型 + 数值 / 效果 */
    public String cardLabel(Card c) {
        String name = i18n.t(c.nameKey);
        String type;
        String detail;
        if (c.type == Card.TYPE_ATTACK) {
            type = i18n.t("type_attack");
            detail = c.hits > 1
                    ? String.format(i18n.t("announce_multi"), c.perHit())
                    : String.format(i18n.t("announce_damage"), c.value);
            if (c.hasFlag(Card.F_PIERCE)) detail += "，" + i18n.t("announce_pierce");
        } else if (c.type == Card.TYPE_DEFENSE) {
            type = i18n.t("type_defense");
            detail = String.format(i18n.t("announce_shield"), c.value);
            if (c.hasFlag(Card.F_REFLECT)) detail += "，" + i18n.t("announce_reflect");
        } else {
            type = i18n.t("type_tactic");
            if (c.hasFlag(Card.F_LOCK)) detail = i18n.t("announce_lock");
            else if (c.hasFlag(Card.F_JAM)) detail = i18n.t("announce_jam");
            else detail = i18n.t("announce_charge");
        }
        return name + "，" + type + "，" + detail;
    }

    /** 打出当前选中手牌 */
    public void playSelectedCard() {
        if (state != ST_BATTLE || hand.isEmpty()) return;
        audio.cue(AudioEngine.CUE_CONFIRM);
        Card c = hand.get(sel);
        hand.remove(sel);
        if (sel >= hand.size()) sel = Math.max(0, hand.size() - 1);
        applyPlayerCard(c);
        if (enemyArmor <= 0) { finishBattle(true); return; }
        enemyTurn();
        if (playerArmor <= 0) { finishBattle(false); return; }
        round++;
        if (round > settings.maxRounds()) { finishBattle(playerArmor >= enemyArmor); return; }
        drawCard(deck, hand);
        subtitle = tWithArg("announce_round", String.valueOf(round)) + "，" + i18n.t("your_turn");
        audio.narrate(subtitle);
    }

    private void applyPlayerCard(Card c) {
        List<String> parts = new ArrayList<>();
        parts.add(i18n.t(c.nameKey));
        if (c.type == Card.TYPE_ATTACK) {
            int per = c.perHit();
            if (playerCharged) {
                per *= 2;
                playerCharged = false;
                parts.add(i18n.t("announce_charge"));
            }
            for (int h = 0; h < c.hits; h++) {
                damageEnemy(per, c.hasFlag(Card.F_PIERCE));
            }
            audio.playShot();
            audio.playExplode();
            parts.add(String.format(i18n.t("announce_damage"), c.value));
        } else if (c.type == Card.TYPE_DEFENSE) {
            playerShield += c.value;
            if (c.hasFlag(Card.F_REFLECT)) playerReflect = true;
            audio.playShield();
            audio.playArmor();
            parts.add(String.format(i18n.t("announce_shield"), c.value));
        } else {
            if (c.hasFlag(Card.F_LOCK)) { enemyLocked = true; parts.add(i18n.t("announce_lock")); }
            else if (c.hasFlag(Card.F_JAM)) { enemyJammed = true; parts.add(i18n.t("announce_jam")); }
            else if (c.hasFlag(Card.F_CHARGE)) { playerCharged = true; parts.add(i18n.t("announce_charge")); }
            audio.playShield();
        }
        subtitle = joinParts(parts);
        speaker = i18n.t("your_turn");
        audio.narrate(subtitle);
    }

    private void damageEnemy(int dmg, boolean pierce) {
        int toShield = pierce ? dmg / 2 : dmg;
        int shieldHit = Math.min(enemyShield, toShield);
        enemyShield -= shieldHit;
        int through = dmg - shieldHit;
        enemyArmor = Math.max(0, enemyArmor - through);
    }

    private void damagePlayer(int dmg, boolean pierce) {
        int toShield = pierce ? dmg / 2 : dmg;
        int shieldHit = Math.min(playerShield, toShield);
        playerShield -= shieldHit;
        int through = dmg - shieldHit;
        playerArmor = Math.max(0, playerArmor - through);
        if (playerReflect && through > 0) {
            playerReflect = false;
            int reflect = 4;
            enemyArmor = Math.max(0, enemyArmor - reflect);
        }
    }

    private void enemyTurn() {
        subtitle = i18n.t("enemy_turn");
        speaker = i18n.t("enemy_hp");
        audio.narrate(subtitle);

        Card c = chooseEnemyCard();
        if (c == null) return;

        if (enemyJammed) {
            enemyJammed = false;
            audio.playHit();
            subtitle = i18n.t("announce_miss");
            audio.narrate(subtitle);
            return;
        }

        if (c.type == Card.TYPE_ATTACK) {
            double coeff = difficultyCoeff();
            int per = c.perHit();
            if (enemyLocked) {
                per = (int) Math.round(per * 0.6);
                enemyLocked = false;
            }
            if (enemyCharged) {
                per *= 2;
                enemyCharged = false;
            }
            per = (int) Math.round(per * coeff);
            for (int h = 0; h < c.hits; h++) {
                damagePlayer(per, c.hasFlag(Card.F_PIERCE));
            }
            audio.playShot();
            audio.playHit();
            audio.playArmor();
            subtitle = i18n.t("pilot_neris") + "，" + String.format(i18n.t("announce_damage"), c.value);
        } else if (c.type == Card.TYPE_DEFENSE) {
            enemyShield += c.value;
            audio.playShield();
            subtitle = i18n.t("pilot_neris") + "，" + String.format(i18n.t("announce_shield"), c.value);
        } else {
            String effect;
            if (c.hasFlag(Card.F_LOCK)) { enemyLocked = true; effect = i18n.t("announce_lock"); }
            else if (c.hasFlag(Card.F_JAM)) { enemyJammed = true; effect = i18n.t("announce_jam"); }
            else { enemyCharged = true; effect = i18n.t("announce_charge"); }
            audio.playShield();
            subtitle = i18n.t("pilot_neris") + "，" + effect;
        }
        audio.narrate(subtitle);
    }

    private boolean enemyCharged = false;

    private double difficultyCoeff() {
        switch (settings.difficulty()) {
            case 0: return 0.85;
            case 2: return 1.2;
            default: return 1.0;
        }
    }

    /** AI 出牌：简单偏防御，普通均衡，困难偏进攻 */
    private Card chooseEnemyCard() {
        if (enemyDeck.isEmpty()) enemyDeck.addAll(Card.randomDeck());
        boolean wantAttack;
        switch (settings.difficulty()) {
            case 0: wantAttack = Math.random() < 0.4; break;
            case 2: wantAttack = Math.random() < 0.7; break;
            default: wantAttack = Math.random() < 0.5;
        }
        Card fallback = null;
        for (int i = 0; i < enemyDeck.size(); i++) {
            Card c = enemyDeck.get(i);
            boolean attack = c.type == Card.TYPE_ATTACK;
            if (attack == wantAttack) {
                enemyDeck.remove(i);
                return c;
            }
            if (fallback == null) fallback = c;
        }
        if (fallback != null) enemyDeck.remove(fallback);
        return fallback;
    }

    private void finishBattle(boolean win) {
        state = ST_RESULT;
        if (win) settings.addWin(); else settings.addLoss();
        audio.setBgm("bgm_menu");
        audio.setAmb("amb_station");
        subtitle = i18n.t(win ? "result_win" : "result_lose");
        audio.narrate(subtitle);
    }

    private String joinParts(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append("，");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    // ---------------- 重置进度 ----------------

    public void requestReset() {
        if (onRequestReset != null) onRequestReset.run();
        else {
            settings.resetProgress();
            audio.narrate(i18n.t("reset_confirm"));
        }
    }

    public void copyContact() {
        if (onRequestCopyContact != null) onRequestCopyContact.run();
    }

    // ---------------- 帧更新 ----------------

    public void update(float dt) {
        // 本游戏无实时物理帧，状态在事件回调中推进
    }
}
