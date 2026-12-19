package com.unansweredstate.game.xufeng;

/**
 * 程序化 PCM / WAV 合成工具。只负责生成样本，不做实时播放；
 * 短音在启动时生成一次 WAV，交给 SoundPool 低延迟并发播放。
 */
public final class Synth {

    public static final int SR = 44100;

    private Synth() {}

    /** 单音：freq Hz，durSec 秒，amp 幅度，decay 指数衰减系数（<=0 不衰减） */
    public static double[] tone(double freq, double durSec, double amp, double decay) {
        int n = Math.max(16, (int) (durSec * SR));
        double[] b = new double[n];
        int k = Math.min((int) (0.004 * SR), Math.max(1, n / 8));
        for (int i = 0; i < n; i++) {
            double t = i / (double) SR;
            double env = decay > 0 ? Math.exp(-decay * t) : 1.0;
            if (i < k) env *= i / (double) k;
            int tail = n - 1 - i;
            if (tail < k) env *= tail / (double) k;
            b[i] = Math.sin(2 * Math.PI * freq * t) * env * amp;
        }
        return b;
    }

    public static double[] silence(double durSec) {
        return new double[Math.max(1, (int) (durSec * SR))];
    }

    public static double[] cat(double[]... parts) {
        int n = 0;
        for (double[] p : parts) n += p.length;
        double[] out = new double[n];
        int o = 0;
        for (double[] p : parts) {
            System.arraycopy(p, 0, out, o, p.length);
            o += p.length;
        }
        return out;
    }

    /** 归一化到指定峰值 */
    public static double[] norm(double[] pcm, double peak) {
        double m = 0;
        for (double v : pcm) m = Math.max(m, Math.abs(v));
        if (m <= 1e-9) return pcm;
        double k = peak / m;
        for (int i = 0; i < pcm.length; i++) pcm[i] *= k;
        return pcm;
    }

    /** 转 16bit 单声道 WAV 字节 */
    public static byte[] wav(double[] pcm) {
        int n = pcm.length;
        int dataLen = n * 2;
        byte[] out = new byte[44 + dataLen];
        writeStr(out, 0, "RIFF");
        writeInt(out, 4, 36 + dataLen);
        writeStr(out, 8, "WAVE");
        writeStr(out, 12, "fmt ");
        writeInt(out, 16, 16);
        writeShort(out, 20, 1);
        writeShort(out, 22, 1);
        writeInt(out, 24, SR);
        writeInt(out, 28, SR * 2);
        writeShort(out, 32, 2);
        writeShort(out, 34, 16);
        writeStr(out, 36, "data");
        writeInt(out, 40, dataLen);
        int o = 44;
        for (int i = 0; i < n; i++) {
            double v = pcm[i];
            if (v > 1) v = 1;
            if (v < -1) v = -1;
            short s = (short) Math.round(v * 32767);
            out[o++] = (byte) (s & 0xFF);
            out[o++] = (byte) ((s >> 8) & 0xFF);
        }
        return out;
    }

    private static void writeStr(byte[] b, int o, String s) {
        for (int i = 0; i < s.length(); i++) b[o + i] = (byte) s.charAt(i);
    }

    private static void writeInt(byte[] b, int o, int v) {
        b[o] = (byte) (v & 0xFF);
        b[o + 1] = (byte) ((v >> 8) & 0xFF);
        b[o + 2] = (byte) ((v >> 16) & 0xFF);
        b[o + 3] = (byte) ((v >> 24) & 0xFF);
    }

    private static void writeShort(byte[] b, int o, int v) {
        b[o] = (byte) (v & 0xFF);
        b[o + 1] = (byte) ((v >> 8) & 0xFF);
    }
}
