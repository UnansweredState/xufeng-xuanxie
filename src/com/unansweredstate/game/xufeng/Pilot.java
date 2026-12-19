package com.unansweredstate.game.xufeng;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色 / 驾驶员数据。东方 3 人、西方 3 人、敌方主脑 1 人。
 * 真人配音素材名：voice_<voiceKey>_us / voice_<voiceKey>_uk。
 */
public final class Pilot {

    public final String id;
    public final String nameKey;
    /** 0=东方星环玄械队，1=西方联邦炽械军，-1=敌方 */
    public final int camp;
    public final String roleKey;
    public final String voiceKey;
    public final String lineKey;

    public Pilot(String id, String nameKey, int camp, String roleKey, String voiceKey, String lineKey) {
        this.id = id;
        this.nameKey = nameKey;
        this.camp = camp;
        this.roleKey = roleKey;
        this.voiceKey = voiceKey;
        this.lineKey = lineKey;
    }

    public static List<Pilot> east() {
        List<Pilot> l = new ArrayList<>();
        l.add(new Pilot("lingshu", "pilot_lingshu", 0, "role_balance", "lingshu", "line_lingshu"));
        l.add(new Pilot("suyanci", "pilot_suyanci", 0, "role_jam", "suyanci", "line_suyanci"));
        l.add(new Pilot("shenzhaoheng", "pilot_shenzhaoheng", 0, "role_heavy", "shenzhaoheng", "line_shenzhaoheng"));
        return l;
    }

    public static List<Pilot> west() {
        List<Pilot> l = new ArrayList<>();
        l.add(new Pilot("karen", "pilot_karen", 1, "role_assault", "karen", "line_karen"));
        l.add(new Pilot("rainer", "pilot_rainer", 1, "role_fortress", "rainer", "line_rainer"));
        l.add(new Pilot("iris", "pilot_iris", 1, "role_sniper", "iris", "line_iris"));
        return l;
    }

    public static Pilot enemy() {
        return new Pilot("neris", "pilot_neris", -1, "role_boss", "neris", "line_neris");
    }
}
