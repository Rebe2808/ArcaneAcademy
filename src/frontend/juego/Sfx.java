package frontend.juego;

import javax.sound.sampled.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Efectos de sonido sintetizados (sin archivos). Si no hay dispositivo de audio, se desactiva en silencio. */
public final class Sfx {
    private static final float RATE = 22050f;
    private static final Map<String, Clip[]> CLIPS = new HashMap<>();
    private static final Map<String, Integer> NEXT = new HashMap<>();
    private static volatile boolean ready;
    public static volatile boolean enabled = true;
    private static final Random R = new Random(3);

    static {
        Thread t = new Thread(Sfx::init, "juego-sfx"); t.setDaemon(true); t.start();
    }

    private static void init() {
        try {
            add("shoot", tone(0.10, 900, 180, 0.55, 14, 0.30));
            add("rifle", tone(0.12, 620, 120, 0.6, 12, 0.34));
            add("shotgun", tone(0.28, 300, 60, 0.9, 7, 0.45));
            add("enemy", tone(0.10, 480, 130, 0.5, 14, 0.22));
            add("heavy", tone(0.08, 260, 90, 0.7, 16, 0.22));
            add("sniper", tone(0.30, 1200, 90, 0.5, 6, 0.5));
            add("explosion", tone(0.85, 160, 30, 1.0, 3.2, 0.7));
            add("boom", tone(1.3, 110, 22, 1.0, 2.2, 0.8));
            add("throw", tone(0.14, 200, 480, 0.1, 10, 0.2));
            add("jump", tone(0.13, 260, 560, 0.0, 9, 0.2));
            add("land", tone(0.07, 140, 60, 0.4, 20, 0.18));
            add("hit", tone(0.07, 420, 140, 0.8, 22, 0.3));
            add("ping", tone(0.06, 2400, 1800, 0.0, 30, 0.12));
            add("hurt", tone(0.22, 300, 90, 0.5, 6, 0.4));
            add("melee", tone(0.10, 150, 300, 0.7, 12, 0.3));
            add("pickup", arp(new double[]{660, 880, 1320}, 0.07, 0.25));
            add("checkpoint", arp(new double[]{440, 554, 659, 880}, 0.09, 0.3));
            add("alert", arp(new double[]{880, 700}, 0.07, 0.2));
            add("roar", tone(1.0, 90, 45, 0.5, 2.0, 0.6));
            add("crate", tone(0.16, 220, 90, 0.9, 12, 0.3));
            add("win", arp(new double[]{523, 659, 784, 1046, 784, 1046}, 0.13, 0.35));
            ready = true;
        } catch (Throwable ignore) { ready = false; }
    }

    private static void add(String name, byte[] data) throws Exception {
        Clip[] cs = new Clip[3];
        AudioFormat f = new AudioFormat(RATE, 16, 1, true, false);
        for (int i = 0; i < cs.length; i++) { cs[i] = AudioSystem.getClip(); cs[i].open(f, data, 0, data.length); }
        CLIPS.put(name, cs);
    }

    /** Barrido de frecuencia + ruido con caída exponencial. */
    private static byte[] tone(double dur, double f0, double f1, double noise, double decay, double vol) {
        int n = (int) (dur * RATE); byte[] b = new byte[n * 2]; double ph = 0, lp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n, f = f0 + (f1 - f0) * t;
            ph += 2 * Math.PI * f / RATE;
            double tone = Math.signum(Math.sin(ph)) * 0.5 + Math.sin(ph) * 0.5;
            double nz = R.nextDouble() * 2 - 1; lp += (nz - lp) * (0.15 + 0.6 * (1 - t));
            double v = (tone * (1 - noise) + lp * noise * 1.6) * Math.exp(-decay * t) * vol;
            short s = (short) (Math.max(-1, Math.min(1, v)) * 30000);
            b[2 * i] = (byte) (s & 0xff); b[2 * i + 1] = (byte) ((s >> 8) & 0xff);
        }
        return b;
    }
    private static byte[] arp(double[] fs, double step, double vol) {
        int per = (int) (step * RATE), n = per * fs.length; byte[] b = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            int k = i / per; double t = (i % per) / (double) per;
            double v = Math.sin(2 * Math.PI * fs[k] * i / RATE) * Math.exp(-3 * t) * vol;
            short s = (short) (v * 30000); b[2 * i] = (byte) (s & 0xff); b[2 * i + 1] = (byte) ((s >> 8) & 0xff);
        }
        return b;
    }

    public static void play(String name) {
        if (!enabled || !ready) return;
        try {
            Clip[] cs = CLIPS.get(name); if (cs == null) return;
            int i = NEXT.merge(name, 1, Integer::sum) % cs.length; Clip c = cs[i];
            if (c.isRunning()) c.stop();
            c.setFramePosition(0); c.start();
        } catch (Throwable ignore) { }
    }
    private Sfx() { }
}
