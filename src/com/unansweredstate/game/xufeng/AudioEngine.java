package com.unansweredstate.game.xufeng;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.speech.tts.TextToSpeech;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 音频引擎。
 *
 * 通道：
 *  - cues：SoundPool 短提示音，浏览 / 确认 / 返回 / 切换全部 Synth 程序合成 PCM；
 *  - sfxPool：SoundPool 战斗动作音效（射击 / 爆破 / 护盾 / 抽牌 / 受击 / 格挡）；
 *  - voice / amb / bgm：MediaPlayer 角色台词 / 环境循环 / 背景音乐；
 *  - narration：系统 TTS 播报；真人素材缺失安全回落 TTS。
 *
 * 开关 / 静音只调音量系数，不停播放器；onPause 停 BGM / 环境 / 台词 / 播报，
 * onDestroy 释放 TTS / SoundPool / MediaPlayer。rawId==0 安全跳过不崩溃。
 */
public final class AudioEngine {

    public static final int CUE_TICK = 0;       // 列表浏览（合成，短促高频滑音）
    public static final int CUE_CONFIRM = 1;   // 确认（合成，上扬双音）
    public static final int CUE_CANCEL = 2;    // 返回（合成，下曳双音）
    public static final int CUE_TOGGLE = 3;    // 模式切换（合成，短双音）
    public static final int CUE_BOUNDARY = 4;  // 列表到头（合成，低哑短音）

    private final Context ctx;
    private final Settings settings;
    private final I18n i18n;

    private SoundPool cues;
    private final HashMap<Integer, Integer> cueId = new HashMap<>();
    private final HashMap<Integer, Boolean> cueOk = new HashMap<>();

    private SoundPool sfxPool;
    private final HashMap<String, Integer> sfxId = new HashMap<>();

    private MediaPlayer bgmPlayer, ambPlayer, voicePlayer;
    private String bgmName = "", ambName = "";

    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private final ArrayList<String> pending = new ArrayList<>();

    public AudioEngine(Context c, Settings s, I18n i) {
        ctx = c.getApplicationContext();
        settings = s;
        i18n = i;
        initCues();
        initSfx();
        initTts();
    }

    // ---------------- UI 提示音（程序合成） ----------------

    private void initCues() {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        cues = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build();
        cues.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            @Override public void onLoadComplete(SoundPool sp, int sampleId, int status) {
                for (Integer k : cueId.keySet()) {
                    if (cueId.get(k) == sampleId) cueOk.put(k, status == 0);
                }
            }
        });

        cueId.put(CUE_TICK, loadSynth("c_tick", Synth.norm(Synth.tone(1180, 0.045, 0.5, 26), 0.5)));
        cueId.put(CUE_CONFIRM, loadSynth("c_confirm", Synth.norm(Synth.cat(
                Synth.tone(660, 0.06, 0.5, 12), Synth.silence(0.03),
                Synth.tone(990, 0.08, 0.5, 12)), 0.5)));
        cueId.put(CUE_CANCEL, loadSynth("c_cancel", Synth.norm(Synth.cat(
                Synth.tone(880, 0.06, 0.5, 12), Synth.silence(0.03),
                Synth.tone(550, 0.08, 0.5, 12)), 0.5)));
        cueId.put(CUE_TOGGLE, loadSynth("c_toggle", Synth.norm(Synth.cat(
                Synth.tone(660, 0.05, 0.5, 12), Synth.silence(0.03),
                Synth.tone(990, 0.06, 0.5, 12)), 0.5)));
        cueId.put(CUE_BOUNDARY, loadSynth("c_boundary", Synth.norm(Synth.tone(420, 0.05, 0.4, 20), 0.4)));
    }

    private int loadSynth(String name, double[] pcm) {
        try {
            File dir = new File(ctx.getCacheDir(), "cue");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, name + ".wav");
            if (!f.exists() || f.length() < 44) {
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(Synth.wav(pcm));
                fos.close();
            }
            return cues.load(f.getAbsolutePath(), 1);
        } catch (Throwable e) {
            return 0;
        }
    }

    /** 播放界面提示音；音量走提示音系数 */
    public void cue(int type) {
        if (type < 0 || !cueId.containsKey(type)) return;
        int id = cueId.get(type);
        if (id == 0 || !Boolean.TRUE.equals(cueOk.get(type))) return;
        float v = settings.volCue();
        try {
            cues.play(id, v, v, 5, 0, 1f);
        } catch (Throwable ignored) {
        }
    }

    // ---------------- 战斗动作音效池 ----------------

    private void initSfx() {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        sfxPool = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build();
        String[] names = {
                "sfx_shot", "sfx_explode", "sfx_shield",
                "sfx_card_draw", "sfx_hit", "sfx_armor"
        };
        for (String n : names) {
            int rid = rawId(n);
            if (rid == 0) continue;
            try {
                sfxId.put(n, sfxPool.load(ctx, rid, 1));
            } catch (Throwable ignored) {
            }
        }
    }

    private int rawId(String name) {
        try {
            return ctx.getResources().getIdentifier(name, "raw", ctx.getPackageName());
        } catch (Throwable e) {
            return 0;
        }
    }

    /** 通用动作音效；draw 音受抽牌开关控制，其余受技能音效开关控制 */
    public void sfx(String name) {
        Integer sid = sfxId.get(name);
        if (sid == null) return;
        boolean draw = "sfx_card_draw".equals(name);
        if (draw ? !settings.drawSfxOn() : !settings.sfxOn()) return;
        float v = settings.volSfx();
        try {
            sfxPool.play(sid, v, v, 3, 0, 1f);
        } catch (Throwable ignored) {
        }
    }

    public void playShot() { sfx("sfx_shot"); }
    public void playExplode() { sfx("sfx_explode"); }
    public void playShield() { sfx("sfx_shield"); }
    public void playDraw() { sfx("sfx_card_draw"); }
    public void playHit() { sfx("sfx_hit"); }
    public void playArmor() { sfx("sfx_armor"); }

    // ---------------- 角色配音（按界面语言解析，缺失回落 TTS） ----------------

    /**
     * 播放角色台词。美式界面加载 _us 素材，英式界面加载 _uk 素材；
     * 素材缺失回落系统 TTS 朗读台词底稿。
     */
    public void playVoice(String voiceKey, String lineKey) {
        String fallback = i18n.t(lineKey);
        String lang = settings.uiLang();
        if (lang.startsWith("en")) {
            String suffix = "en-GB".equals(lang) ? "uk" : "us";
            int rid = rawId("voice_" + voiceKey + "_" + suffix);
            if (rid != 0) {
                stopVoicePlayer();
                try {
                    voicePlayer = MediaPlayer.create(ctx, rid);
                    if (voicePlayer == null) { narrate(fallback); return; }
                    voicePlayer.setVolume(settings.volVoice(), settings.volVoice());
                    voicePlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                        @Override public void onCompletion(MediaPlayer mp) {
                            try { mp.release(); } catch (Throwable ignored) {}
                            if (voicePlayer == mp) voicePlayer = null;
                        }
                    });
                    voicePlayer.start();
                    return;
                } catch (Throwable ignored) {
                }
            }
        }
        narrate(fallback);
    }

    /** 停止角色台词播放（onPause 调用） */
    public void stopVoice() { stopVoicePlayer(); }

    private void stopVoicePlayer() {
        if (voicePlayer != null) {
            try { voicePlayer.stop(); } catch (Throwable ignored) {}
            try { voicePlayer.release(); } catch (Throwable ignored) {}
            voicePlayer = null;
        }
    }

    // ---------------- BGM / 环境循环 ----------------

    public void setBgm(String name) {
        if (name == null) return;
        if (name.equals(bgmName) && bgmPlayer != null) return;
        bgmName = name;
        releaseBgm();
        if (!settings.bgmOn()) return;
        int rid = rawId(name);
        if (rid == 0) return;
        try {
            bgmPlayer = MediaPlayer.create(ctx, rid);
            if (bgmPlayer == null) return;
            bgmPlayer.setLooping(true);
            bgmPlayer.setVolume(0.42f * settings.volBgm(), 0.42f * settings.volBgm());
            bgmPlayer.start();
        } catch (Throwable ignored) {
        }
    }

    public void releaseBgm() {
        if (bgmPlayer != null) {
            try { bgmPlayer.stop(); } catch (Throwable ignored) {}
            try { bgmPlayer.release(); } catch (Throwable ignored) {}
            bgmPlayer = null;
        }
    }

    public void setAmb(String name) {
        if (name == null) { stopAmb(); return; }
        if (name.equals(ambName) && ambPlayer != null) return;
        stopAmb();
        ambName = name;
        int rid = rawId(name);
        if (rid == 0) return;
        try {
            ambPlayer = MediaPlayer.create(ctx, rid);
            if (ambPlayer == null) return;
            ambPlayer.setLooping(true);
            ambPlayer.setVolume(0.5f * settings.volSfx(), 0.5f * settings.volSfx());
            ambPlayer.start();
        } catch (Throwable ignored) {
        }
    }

    public void stopAmb() {
        if (ambPlayer != null) {
            try { ambPlayer.stop(); } catch (Throwable ignored) {}
            try { ambPlayer.release(); } catch (Throwable ignored) {}
            ambPlayer = null;
        }
        ambName = "";
    }

    // ---------------- 无障碍播报分流 ----------------

    /**
     * 盲人模式开 / 关播报。
     * 简中 / 繁中走系统 TTS；美式 / 英式英语播真人素材 voice_on/off_us/uk；
     * 素材缺失回落 TTS 英文底稿。
     */
    public void announceAccess(boolean on) {
        String lang = settings.uiLang();
        if ("en-US".equals(lang) || "en-GB".equals(lang)) {
            String suffix = "en-GB".equals(lang) ? "uk" : "us";
            String base = on ? "voice_on_" : "voice_off_";
            int rid = rawId(base + suffix);
            if (rid != 0) {
                stopVoicePlayer();
                try {
                    voicePlayer = MediaPlayer.create(ctx, rid);
                    if (voicePlayer != null) {
                        voicePlayer.setVolume(settings.volVoice(), settings.volVoice());
                        voicePlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                            @Override public void onCompletion(MediaPlayer mp) {
                                try { mp.release(); } catch (Throwable ignored) {}
                                if (voicePlayer == mp) voicePlayer = null;
                            }
                        });
                        voicePlayer.start();
                        return;
                    }
                } catch (Throwable ignored) {
                }
            }
            narrate(i18n.t(on ? "accessibility_on_en" : "accessibility_off_en"));
        } else {
            narrate(i18n.t(on ? "accessibility_on_zh" : "accessibility_off_zh"));
        }
    }

    // ---------------- 旁白 / TTS（词条切片 + 贪心最长匹配） ----------------

    private static final String[] DIGIT_EN = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine"};

    private void initTts() {
        try {
            tts = new TextToSpeech(ctx, new TextToSpeech.OnInitListener() {
                @Override public void onInit(int status) {
                    if (status != TextToSpeech.SUCCESS || tts == null) return;
                    try {
                        tts.setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build());
                    } catch (Throwable ignored) {
                    }
                    try {
                        Locale loc = i18n.ttsLocale();
                        int r = tts.setLanguage(loc);
                        if (r == TextToSpeech.LANG_MISSING_DATA
                                || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                            tts.setLanguage(Locale.getDefault());
                        }
                        tts.setSpeechRate(1.0f);
                        tts.setPitch(1.0f);
                        ttsReady = true;
                    } catch (Throwable ignored) {
                    }
                    if (ttsReady) {
                        String last = pending.isEmpty() ? null : pending.get(pending.size() - 1);
                        pending.clear();
                        if (last != null) narrate(last);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /** 贪心最长匹配：数字逐词切片，其余按整句；播报组件缺失静默降级 */
    public void narrate(String text) {
        if (text == null || text.length() == 0) return;
        if (!settings.announceOn()) return;
        if (!ttsReady || tts == null) {
            pending.add(text);
            if (pending.size() > 3) pending.remove(0);
            return;
        }
        try {
            String[] chunks = splitTokens(text);
            for (int i = 0; i < chunks.length; i++) {
                if (chunks[i].length() == 0) continue;
                tts.speak(chunks[i], i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD,
                        null, "xufeng");
            }
        } catch (Throwable ignored) {
        }
    }

    /** 词条切片：阿拉伯数字逐位转英文词；中文数字交给中文 TTS 原生朗读，其余整段保留 */
    private String[] splitTokens(String text) {
        ArrayList<String> out = new ArrayList<>();
        StringBuilder buf = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch >= '0' && ch <= '9') {
                if (buf.length() > 0) { out.add(buf.toString()); buf.setLength(0); }
                out.add(DIGIT_EN[ch - '0']);
            } else {
                buf.append(ch);
            }
        }
        if (buf.length() > 0) out.add(buf.toString());
        return out.toArray(new String[0]);
    }

    public boolean ttsOk() { return ttsReady; }

    public void stopNarration() {
        try { if (tts != null) tts.stop(); } catch (Throwable ignored) {}
    }

    // ---------------- 释放 ----------------

    public void release() {
        stopVoicePlayer();
        releaseBgm();
        stopAmb();
        stopNarration();
        if (sfxPool != null) {
            try { sfxPool.release(); } catch (Throwable ignored) {}
        }
        if (cues != null) {
            try { cues.release(); } catch (Throwable ignored) {}
        }
        if (tts != null) {
            try { tts.shutdown(); } catch (Throwable ignored) {}
            tts = null;
            ttsReady = false;
        }
    }
}
