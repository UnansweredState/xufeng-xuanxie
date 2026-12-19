package com.unansweredstate.game.xufeng;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 多语言框架。
 *
 * 界面语言 4 种：简中底表 ZH_CN，覆盖表 ZH_TW / EN_US / EN_GB；
 * 缺失键回退简中，绝不返回空串。
 * 配音语言 22 种：只做选项列表与选择持久化，不切换真实音色。
 */
public final class I18n {

    public static final String PREF = "xufeng_settings";

    /** 界面语言：BCP-47 代码 */
    public static final String[] UI_CODE = {"zh-rCN", "zh-rTW", "en-US", "en-GB"};
    /** 界面语言：显示名 */
    public static final String[] UI_DISPLAY = {"简体中文", "繁體中文", "American English", "British English"};

    /** 配音语言：BCP-47 代码（中文排第一） */
    public static final String[] VOICE_CODE = {
            "zh", "ja", "uz", "he", "id", "ko", "ar", "fa", "vi", "my", "pt",
            "ro", "tr", "sq", "es", "hu", "bg", "cs", "pl", "it", "lt", "de"
    };
    /** 配音语言：显示名 */
    public static final String[] VOICE_DISPLAY = {
            "中文", "日语", "乌兹别克语", "希伯来语", "印度尼西亚语", "韩语", "阿拉伯语", "波斯语",
            "越南语", "缅甸语", "葡萄牙语", "罗马尼亚语", "土耳其语", "阿尔巴尼亚语", "西班牙语",
            "匈牙利语", "保加利亚语", "捷克语", "波兰语", "意大利语", "立陶宛语", "德语"
    };

    private final SharedPreferences sp;
    private String uiLang = "zh-rCN";
    private String voiceLang = "zh";
    private Map<String, String> dict = new HashMap<>();

    public I18n(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
        uiLang = sp.getString("ui_lang", "zh-rCN");
        voiceLang = sp.getString("voice_lang", "zh");
        rebuild();
    }

    public String getUiLang() { return uiLang; }
    public String getVoiceLang() { return voiceLang; }

    public int uiLangIndex() {
        for (int i = 0; i < UI_CODE.length; i++) if (UI_CODE[i].equals(uiLang)) return i;
        return 0;
    }

    public int voiceLangIndex() {
        for (int i = 0; i < VOICE_CODE.length; i++) if (VOICE_CODE[i].equals(voiceLang)) return i;
        return 0;
    }

    public void setUiLang(String code) {
        uiLang = code == null ? "zh-rCN" : code;
        sp.edit().putString("ui_lang", uiLang).apply();
        rebuild();
    }

    public void setVoiceLang(String code) {
        voiceLang = code == null ? "zh" : code;
        sp.edit().putString("voice_lang", voiceLang).apply();
    }

    private void rebuild() {
        dict = new HashMap<>();
        for (Map.Entry<String, String> e : ZH_CN.entrySet()) dict.put(e.getKey(), e.getValue());
        Map<String, String> ov = null;
        if ("zh-rTW".equals(uiLang)) ov = ZH_TW;
        else if ("en-US".equals(uiLang)) ov = EN_US;
        else if ("en-GB".equals(uiLang)) ov = EN_GB;
        if (ov != null) {
            for (Map.Entry<String, String> e : ov.entrySet()) dict.put(e.getKey(), e.getValue());
        }
    }

    /** 取本地化文本；缺失键回退简中，绝不返回空串 */
    public String t(String key) {
        String v = dict.get(key);
        if (v == null || v.length() == 0) v = ZH_CN.get(key);
        return v == null ? key : v;
    }

    /** TTS 用 Locale：简中 / 繁中 / 美式 / 英式分别解析，失败回退默认 */
    public Locale ttsLocale() {
        if ("zh-rCN".equals(uiLang)) return Locale.CHINA;
        if ("zh-rTW".equals(uiLang)) return Locale.TAIWAN;
        if ("en-US".equals(uiLang)) return Locale.US;
        if ("en-GB".equals(uiLang)) return Locale.UK;
        String code = uiLang;
        if (code.startsWith("zh")) return Locale.CHINA;
        try {
            String[] parts = code.split("-");
            if (parts.length >= 2) return new Locale(parts[0], parts[1]);
            return new Locale(code);
        } catch (Throwable ignored) {
            return Locale.getDefault();
        }
    }

    // ---------------- 字典 ----------------

    static final Map<String, String> ZH_CN = new HashMap<>();
    static final Map<String, String> ZH_TW = new HashMap<>();
    static final Map<String, String> EN_US = new HashMap<>();
    static final Map<String, String> EN_GB = new HashMap<>();

    static {
        // 界面主文案
        ZH_CN.put("app_title", "墟锋玄械争战");
        ZH_CN.put("menu_start", "开始游戏");
        ZH_CN.put("menu_help", "游戏帮助");
        ZH_CN.put("menu_options", "设置");
        ZH_CN.put("menu_contact", "联系作者");
        ZH_CN.put("menu_feedback", "反馈");
        ZH_CN.put("feedback_title", "反馈");
        ZH_CN.put("feedback_nickname", "昵称/称呼");
        ZH_CN.put("feedback_type", "反馈类型");
        ZH_CN.put("feedback_type_bug", "bug 建议");
        ZH_CN.put("feedback_type_experience", "体验问题");
        ZH_CN.put("feedback_type_other", "其他");
        ZH_CN.put("feedback_desc", "问题描述");
        ZH_CN.put("feedback_contact", "联系方式（选填）");
        ZH_CN.put("feedback_submit", "提交");
        ZH_CN.put("feedback_thanks", "感谢你的反馈");
        ZH_CN.put("opt_system", "系统");
        ZH_CN.put("opt_audio", "音频");
        ZH_CN.put("opt_tutorial", "教程");
        ZH_CN.put("opt_back", "返回上一级");
        ZH_CN.put("opt_access", "盲人模式");
        ZH_CN.put("opt_ui_lang", "界面语言");
        ZH_CN.put("opt_voice_lang", "配音语言");
        ZH_CN.put("opt_difficulty", "对局难度");
        ZH_CN.put("opt_max_rounds", "每局回合上限");
        ZH_CN.put("opt_reset", "重置游戏数据");
        ZH_CN.put("opt_bgm", "背景音乐");
        ZH_CN.put("opt_sfx", "技能音效");
        ZH_CN.put("opt_draw_sfx", "卡牌抽牌音效");
        ZH_CN.put("opt_announce", "播报语音");
        ZH_CN.put("tut_battle", "基础对战教学");
        ZH_CN.put("tut_style", "卡牌流派说明");
        ZH_CN.put("tut_gesture", "盲人模式手势教程");
        ZH_CN.put("camp_east", "星环玄械队");
        ZH_CN.put("camp_west", "联邦炽械军");
        ZH_CN.put("hero_choose", "选择驾驶员");
        ZH_CN.put("camp_choose", "选择阵营");
        ZH_CN.put("battle_title", "锋牌推演");
        ZH_CN.put("result_win", "推演胜利");
        ZH_CN.put("result_lose", "推演失败");
        ZH_CN.put("player_hp", "我方装甲");
        ZH_CN.put("enemy_hp", "敌军装甲");
        ZH_CN.put("round", "回合");
        ZH_CN.put("shield", "护盾");
        ZH_CN.put("your_turn", "我方行动");
        ZH_CN.put("enemy_turn", "敌军行动");
        ZH_CN.put("contact_copied", "邮箱已复制");
        ZH_CN.put("reset_confirm", "确认重置");
        ZH_CN.put("reset_cancel", "取消");
        ZH_CN.put("reset_title", "重置游戏数据");
        ZH_CN.put("reset_msg", "确定要清空全部对战进度吗？");
        ZH_CN.put("difficulty_easy", "简单");
        ZH_CN.put("difficulty_normal", "普通");
        ZH_CN.put("difficulty_hard", "困难");
        ZH_CN.put("year_2647", "2647 年");
        ZH_CN.put("accessibility_on_zh", "无障碍模式已开启，游戏将会进行全程语音播报。");
        ZH_CN.put("accessibility_off_zh", "无障碍模式已关闭，若想重新开启，请再次单指双击。");
        ZH_CN.put("accessibility_on_en", "Accessibility mode has been activated. The game will provide full voice announcements.");
        ZH_CN.put("accessibility_off_en", "Accessibility mode has been deactivated. If you want to turn it on again, please double-tap with one finger.");

        // 教程正文
        ZH_CN.put("tut_battle_body", "每回合先抽取一张卡牌。浏览手牌，选择攻击、防御或战术卡，确认打出。先将敌军装甲归零者获胜。若回合数耗尽，装甲占比更高者获胜；平局判定我方胜。");
        ZH_CN.put("tut_style_body", "攻击卡以磁轨炮、等离子炮、电磁狙击等热兵器造成直接伤害。防御卡生成能量护盾，优先吸收伤害。战术卡提供星阵锁定、灵能干扰、机甲蓄力、相位阻隔等战场效果。");
        ZH_CN.put("tut_gesture_body", "任意位置单指双击切换盲人模式。左滑浏览上一项，右滑浏览下一项；单指下滑确认，单指上滑返回。滑块条目双击进入调节，右滑加、左滑减，双击保存。");

        // 类型与播报
        ZH_CN.put("type_attack", "攻击");
        ZH_CN.put("type_defense", "防御");
        ZH_CN.put("type_tactic", "战术");
        ZH_CN.put("announce_damage", "造成 %d 点伤害");
        ZH_CN.put("announce_multi", "两段各 %d 点伤害");
        ZH_CN.put("announce_shield", "获得 %d 点护盾");
        ZH_CN.put("announce_lock", "敌军下次攻击伤害降低 40%");
        ZH_CN.put("announce_jam", "敌军下次攻击落空");
        ZH_CN.put("announce_charge", "己方下次攻击伤害翻倍");
        ZH_CN.put("announce_reflect", "反弹少量伤害给敌军");
        ZH_CN.put("announce_miss", "攻击落空");
        ZH_CN.put("announce_round", "第 %d 回合");
        ZH_CN.put("announce_pierce", "穿甲打击");
        ZH_CN.put("sel_of", "%1$d / %2$d");

        // 卡牌名
        ZH_CN.put("card_rail", "磁轨速射炮");
        ZH_CN.put("card_pulse", "玄能脉冲弹");
        ZH_CN.put("card_barrier", "量子封界屏障");
        ZH_CN.put("card_lock", "星阵锁定");
        ZH_CN.put("card_jam", "灵能干扰");
        ZH_CN.put("card_chain", "连锁脉冲阵列");
        ZH_CN.put("card_plasma", "等离子主炮");
        ZH_CN.put("card_sniper", "电磁狙击炮");
        ZH_CN.put("card_nuclear", "核能爆破弹");
        ZH_CN.put("card_charge", "机甲冲锋");
        ZH_CN.put("card_void", "虚空炸裂");
        ZH_CN.put("card_armorshield", "装甲护盾");
        ZH_CN.put("card_phase", "相位阻隔力场");
        ZH_CN.put("card_piercer", "制导穿甲弹");

        // 驾驶员名与定位
        ZH_CN.put("pilot_lingshu", "凌枢");
        ZH_CN.put("pilot_suyanci", "苏砚辞");
        ZH_CN.put("pilot_shenzhaoheng", "沈昭珩");
        ZH_CN.put("pilot_karen", "Karen Vey");
        ZH_CN.put("pilot_rainer", "Rainer Thorne");
        ZH_CN.put("pilot_iris", "Iris Voss");
        ZH_CN.put("pilot_neris", "Neris");
        ZH_CN.put("role_balance", "均衡");
        ZH_CN.put("role_jam", "干扰");
        ZH_CN.put("role_heavy", "重火力");
        ZH_CN.put("role_assault", "突击");
        ZH_CN.put("role_fortress", "固守");
        ZH_CN.put("role_sniper", "狙击");
        ZH_CN.put("role_boss", "敌方主脑");

        // 角色台词（真人素材缺失时回落 TTS 的英文底稿）
        ZH_CN.put("line_lingshu", "Station officer Ling Shu. Railgun systems online. Holding the line.");
        ZH_CN.put("line_suyanci", "Su Yanci here. Signal jamming field deployed. Their attack rhythm is broken.");
        ZH_CN.put("line_shenzhaoheng", "Shen Zhaoheng. Focused pulse array charging. Target locked, fire at will.");
        ZH_CN.put("line_karen", "Karen Vey. Plasma cannon primed. Breaching through the front line.");
        ZH_CN.put("line_rainer", "Rainer Thorne. Fortress armor up. Hold the position, no retreat.");
        ZH_CN.put("line_iris", "Iris Voss. Electromagnetic scope settled. The core unit will not escape.");
        ZH_CN.put("line_neris", "Neris. The dead satellites approach your world. Resistance is futile.");

        // ---------------- 繁体中文覆盖 ----------------
        ZH_TW.put("menu_options", "設定");
        ZH_TW.put("opt_system", "系統");
        ZH_TW.put("opt_audio", "音訊");
        ZH_TW.put("opt_tutorial", "教學");
        ZH_TW.put("opt_back", "返回上一級");
        ZH_TW.put("opt_access", "盲人模式");
        ZH_TW.put("opt_ui_lang", "介面語言");
        ZH_TW.put("opt_voice_lang", "配音語言");
        ZH_TW.put("opt_difficulty", "對局難度");
        ZH_TW.put("opt_max_rounds", "每局回合上限");
        ZH_TW.put("opt_reset", "重置遊戲資料");
        ZH_TW.put("opt_bgm", "背景音樂");
        ZH_TW.put("opt_sfx", "技能音效");
        ZH_TW.put("opt_draw_sfx", "卡牌抽牌音效");
        ZH_TW.put("opt_announce", "播報語音");
        ZH_TW.put("tut_battle", "基礎對戰教學");
        ZH_TW.put("tut_style", "卡牌流派說明");
        ZH_TW.put("tut_gesture", "盲人模式手勢教學");
        ZH_TW.put("camp_east", "星環玄械隊");
        ZH_TW.put("camp_west", "聯邦熾械軍");
        ZH_TW.put("hero_choose", "選擇駕駛員");
        ZH_TW.put("camp_choose", "選擇陣營");
        ZH_TW.put("result_win", "推演勝利");
        ZH_TW.put("result_lose", "推演失敗");
        ZH_TW.put("player_hp", "我方裝甲");
        ZH_TW.put("enemy_hp", "敵軍裝甲");
        ZH_TW.put("shield", "護盾");
        ZH_TW.put("your_turn", "我方行動");
        ZH_TW.put("enemy_turn", "敵軍行動");
        ZH_TW.put("contact_copied", "郵箱已複製");
        ZH_TW.put("reset_confirm", "確認重置");
        ZH_TW.put("reset_cancel", "取消");
        ZH_TW.put("reset_title", "重置遊戲資料");
        ZH_TW.put("reset_msg", "確定要清空全部對戰進度嗎？");
        ZH_TW.put("difficulty_easy", "簡單");
        ZH_TW.put("difficulty_normal", "普通");
        ZH_TW.put("difficulty_hard", "困難");
        ZH_TW.put("accessibility_on_zh", "無障礙模式已開啟，遊戲將會進行全程語音播報。");
        ZH_TW.put("accessibility_off_zh", "無障礙模式已關閉，若想重新開啟，請再次單指雙擊。");
        ZH_TW.put("tut_battle_body", "每回合先抽取一張卡牌。瀏覽手牌，選擇攻擊、防禦或戰術卡，確認打出。先將敵軍裝甲歸零者獲勝。若回合數耗盡，裝甲占比更高者獲勝；平局判定我方勝。");
        ZH_TW.put("tut_style_body", "攻擊卡以磁軌炮、等離子炮、電磁狙擊等熱兵器造成直接傷害。防禦卡生成能量護盾，優先吸收傷害。戰術卡提供星陣鎖定、靈能干擾、機甲蓄力、相位阻隔等戰場效果。");
        ZH_TW.put("tut_gesture_body", "任意位置單指雙擊切換盲人模式。左滑瀏覽上一項，右滑瀏覽下一項；單指下滑確認，單指上滑返回。滑塊條目雙擊進入調節，右滑加、左滑減，雙擊儲存。");
        ZH_TW.put("type_attack", "攻擊");
        ZH_TW.put("type_defense", "防禦");
        ZH_TW.put("type_tactic", "戰術");
        ZH_TW.put("announce_shield", "獲得 %d 點護盾");
        ZH_TW.put("announce_lock", "敵軍下次攻擊傷害降低 40%");
        ZH_TW.put("announce_jam", "敵軍下次攻擊落空");
        ZH_TW.put("announce_charge", "己方下次攻擊傷害翻倍");
        ZH_TW.put("announce_reflect", "反彈少量傷害給敵軍");
        ZH_TW.put("announce_miss", "攻擊落空");
        ZH_TW.put("announce_round", "第 %d 回合");
        ZH_TW.put("announce_pierce", "穿甲打擊");
        ZH_TW.put("card_rail", "磁軌速射炮");
        ZH_TW.put("card_pulse", "玄能脈衝彈");
        ZH_TW.put("card_barrier", "量子封界屏障");
        ZH_TW.put("card_lock", "星陣鎖定");
        ZH_TW.put("card_jam", "靈能干擾");
        ZH_TW.put("card_chain", "連鎖脈衝陣列");
        ZH_TW.put("card_plasma", "等離子主炮");
        ZH_TW.put("card_sniper", "電磁狙擊炮");
        ZH_TW.put("card_nuclear", "核能爆破彈");
        ZH_TW.put("card_charge", "機甲衝鋒");
        ZH_TW.put("card_void", "虛空炸裂");
        ZH_TW.put("card_armorshield", "裝甲護盾");
        ZH_TW.put("card_phase", "相位阻隔力場");
        ZH_TW.put("card_piercer", "制導穿甲彈");
        ZH_TW.put("pilot_lingshu", "凌樞");
        ZH_TW.put("pilot_suyanci", "蘇硯辭");
        ZH_TW.put("pilot_shenzhaoheng", "沈昭珩");
        ZH_TW.put("role_balance", "均衡");
        ZH_TW.put("role_jam", "干擾");
        ZH_TW.put("role_heavy", "重火力");
        ZH_TW.put("role_assault", "突擊");
        ZH_TW.put("role_fortress", "固守");
        ZH_TW.put("role_sniper", "狙擊");
        ZH_TW.put("role_boss", "敵方主腦");
        ZH_TW.put("menu_feedback", "回饋");
        ZH_TW.put("feedback_title", "回饋");
        ZH_TW.put("feedback_nickname", "暱稱/稱呼");
        ZH_TW.put("feedback_type", "回饋類型");
        ZH_TW.put("feedback_type_bug", "bug 建議");
        ZH_TW.put("feedback_type_experience", "體驗問題");
        ZH_TW.put("feedback_type_other", "其他");
        ZH_TW.put("feedback_desc", "問題描述");
        ZH_TW.put("feedback_contact", "聯絡方式（選填）");
        ZH_TW.put("feedback_submit", "提交");
        ZH_TW.put("feedback_thanks", "感謝你的回饋");

        // ---------------- 美式英语 ----------------
        EN_US.put("menu_start", "Start Game");
        EN_US.put("menu_help", "Game Help");
        EN_US.put("menu_options", "Settings");
        EN_US.put("menu_contact", "Contact Author");
        EN_US.put("opt_system", "System");
        EN_US.put("opt_audio", "Audio");
        EN_US.put("opt_tutorial", "Tutorial");
        EN_US.put("opt_back", "Go Back");
        EN_US.put("opt_access", "Accessibility Mode");
        EN_US.put("opt_ui_lang", "Interface Language");
        EN_US.put("opt_voice_lang", "Voice Language");
        EN_US.put("opt_difficulty", "Match Difficulty");
        EN_US.put("opt_max_rounds", "Max Rounds Per Match");
        EN_US.put("opt_reset", "Reset Game Data");
        EN_US.put("opt_bgm", "Background Music");
        EN_US.put("opt_sfx", "Skill Sound Effects");
        EN_US.put("opt_draw_sfx", "Card Draw Sound");
        EN_US.put("opt_announce", "Announcement Voice");
        EN_US.put("tut_battle", "Basic Battle Tutorial");
        EN_US.put("tut_style", "Card Style Explanation");
        EN_US.put("tut_gesture", "Accessibility Gesture Tutorial");
        EN_US.put("camp_east", "Star-Ring Arcane Arsenal");
        EN_US.put("camp_west", "Federal Blaze Armada");
        EN_US.put("hero_choose", "Choose Your Pilot");
        EN_US.put("camp_choose", "Choose Your Faction");
        EN_US.put("battle_title", "Edge-Card Simulation");
        EN_US.put("result_win", "Simulation Victory");
        EN_US.put("result_lose", "Simulation Defeat");
        EN_US.put("player_hp", "Our Armor");
        EN_US.put("enemy_hp", "Enemy Armor");
        EN_US.put("round", "Round");
        EN_US.put("shield", "Shield");
        EN_US.put("your_turn", "Your Turn");
        EN_US.put("enemy_turn", "Enemy Turn");
        EN_US.put("contact_copied", "Email copied to clipboard");
        EN_US.put("reset_confirm", "Reset");
        EN_US.put("reset_cancel", "Cancel");
        EN_US.put("reset_title", "Reset Game Data");
        EN_US.put("reset_msg", "Are you sure you want to clear all battle progress?");
        EN_US.put("difficulty_easy", "Easy");
        EN_US.put("difficulty_normal", "Normal");
        EN_US.put("difficulty_hard", "Hard");
        EN_US.put("year_2647", "Year 2647");
        EN_US.put("accessibility_on_zh", "Accessibility mode has been activated. The game will provide full voice announcements.");
        EN_US.put("accessibility_off_zh", "Accessibility mode has been deactivated. If you want to turn it on again, please double-tap with one finger.");
        EN_US.put("accessibility_on_en", "Accessibility mode has been activated. The game will provide full voice announcements.");
        EN_US.put("accessibility_off_en", "Accessibility mode has been deactivated. If you want to turn it on again, please double-tap with one finger.");
        EN_US.put("tut_battle_body", "Each turn begins with a card draw. Browse your hand, choose an attack, defense or tactic card, and confirm to play it. The side that reduces the enemy armor to zero first wins. If the round limit is reached, the side with the higher armor ratio wins; a tie is awarded to the player.");
        EN_US.put("tut_style_body", "Attack cards deal direct damage with railguns, plasma cannons and EM sniper rounds. Defense cards generate energy shields that absorb damage first. Tactic cards provide effects such as array lock, spectral jamming, mech charge and phase field.");
        EN_US.put("tut_gesture_body", "Double-tap anywhere with one finger to toggle accessibility mode. Swipe left for the previous item, swipe right for the next; swipe down to confirm, swipe up to go back. On a slider row, double-tap to adjust, swipe right to increase, swipe left to decrease, and double-tap to save.");
        EN_US.put("type_attack", "Attack");
        EN_US.put("type_defense", "Defense");
        EN_US.put("type_tactic", "Tactic");
        EN_US.put("announce_damage", "Deals %d damage");
        EN_US.put("announce_multi", "Two hits of %d each");
        EN_US.put("announce_shield", "Gains %d shield");
        EN_US.put("announce_lock", "Enemy next attack damage reduced by 40%");
        EN_US.put("announce_jam", "Enemy next attack misses");
        EN_US.put("announce_charge", "Our next attack damage doubled");
        EN_US.put("announce_reflect", "Reflects a small amount of damage to the enemy");
        EN_US.put("announce_miss", "Attack missed");
        EN_US.put("announce_round", "Round %d");
        EN_US.put("announce_pierce", "Armor-piercing strike");
        EN_US.put("card_rail", "Rail Accelerator");
        EN_US.put("card_pulse", "Pulse Blast");
        EN_US.put("card_barrier", "Quantum Barrier");
        EN_US.put("card_lock", "Array Lock");
        EN_US.put("card_jam", "Spectral Jam");
        EN_US.put("card_chain", "Chain Pulse Array");
        EN_US.put("card_plasma", "Plasma Main Gun");
        EN_US.put("card_sniper", "EM Sniper Cannon");
        EN_US.put("card_nuclear", "Nuclear Shell");
        EN_US.put("card_charge", "Mech Charge");
        EN_US.put("card_void", "Void Breach");
        EN_US.put("card_armorshield", "Armored Shield");
        EN_US.put("card_phase", "Phase Field");
        EN_US.put("card_piercer", "Guided Piercer");
        EN_US.put("role_balance", "Balanced");
        EN_US.put("role_jam", "Jammer");
        EN_US.put("role_heavy", "Heavy Fire");
        EN_US.put("role_assault", "Assault");
        EN_US.put("role_fortress", "Fortress");
        EN_US.put("role_sniper", "Sniper");
        EN_US.put("role_boss", "Enemy Mastermind");
        EN_US.put("menu_feedback", "Feedback");
        EN_US.put("feedback_title", "Feedback");
        EN_US.put("feedback_nickname", "Nickname");
        EN_US.put("feedback_type", "Type");
        EN_US.put("feedback_type_bug", "Bug suggestion");
        EN_US.put("feedback_type_experience", "Experience issue");
        EN_US.put("feedback_type_other", "Other");
        EN_US.put("feedback_desc", "Description");
        EN_US.put("feedback_contact", "Contact (optional)");
        EN_US.put("feedback_submit", "Submit");
        EN_US.put("feedback_thanks", "Thank you for your feedback");

        // ---------------- 英式英语（与美式当前文案一致） ----------------
        EN_GB.putAll(EN_US);
    }
}
