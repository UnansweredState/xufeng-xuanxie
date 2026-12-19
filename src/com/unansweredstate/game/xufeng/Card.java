package com.unansweredstate.game.xufeng;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 卡牌数据模型与牌组。全部为热兵器 / 能量屏障 / 电磁战术，无冷兵器。
 * 14 张卡池，开局随机抽 12 张成牌组。
 */
public final class Card {

    public static final int TYPE_ATTACK = 0;
    public static final int TYPE_DEFENSE = 1;
    public static final int TYPE_TACTIC = 2;

    public static final int F_LOCK = 1;       // 敌军下次攻击 -40%
    public static final int F_JAM = 2;        // 敌军下次攻击落空
    public static final int F_CHARGE = 4;     // 己方下次攻击翻倍
    public static final int F_REFLECT = 8;    // 防御并反弹少量伤害
    public static final int F_PIERCE = 16;    // 穿甲，无视部分护盾

    public final String id;
    public final String nameKey;
    public final int type;
    /** 攻击总伤害 / 防御护盾值 */
    public final int value;
    /** 攻击段数（1 为单发） */
    public final int hits;
    public final int flags;

    public Card(String id, String nameKey, int type, int value, int hits, int flags) {
        this.id = id;
        this.nameKey = nameKey;
        this.type = type;
        this.value = value;
        this.hits = hits;
        this.flags = flags;
    }

    public boolean hasFlag(int f) { return (flags & f) != 0; }

    /** 攻击每段伤害 */
    public int perHit() { return hits > 0 ? value / hits : value; }

    /** 14 张卡池（纯热兵器科幻） */
    public static List<Card> pool() {
        List<Card> p = new ArrayList<>();
        p.add(new Card("rail", "card_rail", TYPE_ATTACK, 12, 1, 0));
        p.add(new Card("pulse", "card_pulse", TYPE_ATTACK, 16, 1, 0));
        p.add(new Card("barrier", "card_barrier", TYPE_DEFENSE, 14, 1, 0));
        p.add(new Card("lock", "card_lock", TYPE_TACTIC, 0, 1, F_LOCK));
        p.add(new Card("jam", "card_jam", TYPE_TACTIC, 0, 1, F_JAM));
        p.add(new Card("chain", "card_chain", TYPE_ATTACK, 16, 2, 0));
        p.add(new Card("plasma", "card_plasma", TYPE_ATTACK, 18, 1, 0));
        p.add(new Card("sniper", "card_sniper", TYPE_ATTACK, 22, 1, F_PIERCE));
        p.add(new Card("nuclear", "card_nuclear", TYPE_ATTACK, 26, 1, 0));
        p.add(new Card("charge", "card_charge", TYPE_TACTIC, 0, 1, F_CHARGE));
        p.add(new Card("void", "card_void", TYPE_ATTACK, 24, 1, 0));
        p.add(new Card("armorshield", "card_armorshield", TYPE_DEFENSE, 18, 1, 0));
        p.add(new Card("phase", "card_phase", TYPE_DEFENSE, 12, 1, F_REFLECT));
        p.add(new Card("piercer", "card_piercer", TYPE_ATTACK, 15, 1, F_PIERCE));
        return p;
    }

    /** 随机 12 张成牌组（允许重复抽取） */
    public static List<Card> randomDeck() {
        List<Card> pool = pool();
        List<Card> deck = new ArrayList<>();
        Collections.shuffle(pool);
        for (int i = 0; i < 12; i++) {
            deck.add(pool.get(i % pool.size()));
        }
        Collections.shuffle(deck);
        return deck;
    }
}
