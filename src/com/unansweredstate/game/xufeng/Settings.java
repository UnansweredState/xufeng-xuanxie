package com.unansweredstate.game.xufeng;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 设置与进度持久化。开关只存布尔；难度 / 回合上限存索引。
 * 静音 / 开关只调音量系数，不停播放器。
 */
public final class Settings {

    private final SharedPreferences sp;

    public Settings(Context ctx) {
        sp = ctx.getApplicationContext()
                .getSharedPreferences("xufeng_settings", Context.MODE_PRIVATE);
    }

    // ---- 无障碍盲人模式：默认开启，静默恢复 ----
    public boolean blindOn() { return sp.getBoolean("blind_mode_on", true); }
    public void setBlindOn(boolean on) { sp.edit().putBoolean("blind_mode_on", on).apply(); }

    // ---- 界面语言 / 配音语言 ----
    public String uiLang() { return sp.getString("ui_lang", "zh-rCN"); }
    public void setUiLang(String code) { sp.edit().putString("ui_lang", code).apply(); }

    public String voiceLang() { return sp.getString("voice_lang", "zh"); }
    public void setVoiceLang(String code) { sp.edit().putString("voice_lang", code).apply(); }

    // ---- 对局难度：0 简单 1 普通 2 困难 ----
    public int difficulty() { return sp.getInt("difficulty", 1); }
    public void setDifficulty(int v) { sp.edit().putInt("difficulty", Math.max(0, Math.min(2, v))).apply(); }

    // ---- 回合上限索引：0=10 1=15 2=20 3=25，默认 15 ----
    public int maxRoundsIdx() { return sp.getInt("max_rounds_idx", 1); }
    public void setMaxRoundsIdx(int v) { sp.edit().putInt("max_rounds_idx", Math.max(0, Math.min(3, v))).apply(); }

    public static final int[] MAX_ROUNDS_OPTIONS = {10, 15, 20, 25};
    public int maxRounds() { return MAX_ROUNDS_OPTIONS[maxRoundsIdx()]; }

    // ---- 音频开关 ----
    public boolean bgmOn() { return sp.getBoolean("bgm_on", true); }
    public void setBgmOn(boolean on) { sp.edit().putBoolean("bgm_on", on).apply(); }

    public boolean sfxOn() { return sp.getBoolean("sfx_on", true); }
    public void setSfxOn(boolean on) { sp.edit().putBoolean("sfx_on", on).apply(); }

    public boolean drawSfxOn() { return sp.getBoolean("draw_sfx_on", true); }
    public void setDrawSfxOn(boolean on) { sp.edit().putBoolean("draw_sfx_on", on).apply(); }

    public boolean announceOn() { return sp.getBoolean("announce_on", true); }
    public void setAnnounceOn(boolean on) { sp.edit().putBoolean("announce_on", on).apply(); }

    // ---- 音量系数 ----
    public float volBgm() { return sp.getFloat("vol_bgm", 0.8f); }
    public void setVolBgm(float v) { sp.edit().putFloat("vol_bgm", clamp(v)).apply(); }

    public float volSfx() { return sp.getFloat("vol_sfx", 0.85f); }
    public void setVolSfx(float v) { sp.edit().putFloat("vol_sfx", clamp(v)).apply(); }

    public float volVoice() { return sp.getFloat("vol_voice", 0.85f); }
    public void setVolVoice(float v) { sp.edit().putFloat("vol_voice", clamp(v)).apply(); }

    public float volCue() { return sp.getFloat("vol_cue", 0.8f); }
    public void setVolCue(float v) { sp.edit().putFloat("vol_cue", clamp(v)).apply(); }

    // ---- 对战进度 ----
    public int wins() { return sp.getInt("wins", 0); }
    public void addWin() { sp.edit().putInt("wins", wins() + 1).apply(); }

    public int losses() { return sp.getInt("losses", 0); }
    public void addLoss() { sp.edit().putInt("losses", losses() + 1).apply(); }

    /** 重置对战进度（保留语言 / 难度 / 开关 / 音量偏好） */
    public void resetProgress() {
        sp.edit().putInt("wins", 0).putInt("losses", 0).apply();
    }

    private static float clamp(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }
}
