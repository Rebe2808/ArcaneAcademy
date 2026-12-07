package frontend.juego;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Fondo con parallax: cielo que cambia con la altitud (humo del patio → noche estrellada), siluetas de fábricas y mar de nubes. */
final class Background {
    private static final int TILE = 1400;
    private static BufferedImage far, mid, near, clouds;
    private static final Map<Integer, BufferedImage> GLOWS = new HashMap<>();
    private static final Map<Long, BufferedImage> SIZED = new HashMap<>(), SCALED = new HashMap<>();

    private static synchronized void init() {
        if (far != null) return;
        far = skyline(1, 0x1c2438, 0x2a3450, 170, 330, 0.55);
        mid = skyline(2, 0x151b2c, 0x3a3c52, 220, 460, 0.8);
        near = skyline(3, 0x0e1220, 0x4a3a40, 260, 520, 1.0);
        clouds = clouds();
    }

    /** Resplandor radial cacheado por color. */
    static BufferedImage glow(int rgb) {
        return GLOWS.computeIfAbsent(rgb, k -> {
            int s = 128; BufferedImage im = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            g.setPaint(new RadialGradientPaint(s / 2f, s / 2f, s / 2f, new float[]{0f, 0.35f, 1f},
                    new Color[]{new Color((k >> 16) & 255, (k >> 8) & 255, k & 255, 210), new Color((k >> 16) & 255, (k >> 8) & 255, k & 255, 70), new Color((k >> 16) & 255, (k >> 8) & 255, k & 255, 0)}));
            g.fillRect(0, 0, s, s); g.dispose(); return im;
        });
    }

    /** Brillo precalculado al tamaño pedido (evita reescalar cada frame). */
    static void drawGlow(Graphics2D g, int rgb, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        if (w > 640 || h > 640) { g.drawImage(glow(rgb), x, y, w, h, null); return; }
        long key = ((long) rgb << 40) | ((long) w << 20) | h;
        BufferedImage im = SIZED.get(key);
        if (im == null) {
            if (SIZED.size() > 400) SIZED.clear();
            im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D gg = im.createGraphics();
            gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); gg.drawImage(glow(rgb), 0, 0, w, h, null); gg.dispose(); SIZED.put(key, im);
        }
        g.drawImage(im, x, y, null);
    }
    private static BufferedImage scaled(BufferedImage src, int w, int h) {
        long key = ((long) System.identityHashCode(src) << 32) | ((long) w << 16) | h;
        BufferedImage im = SCALED.get(key);
        if (im == null) {
            if (SCALED.size() > 10) SCALED.clear();
            im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D gg = im.createGraphics();
            gg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); gg.drawImage(src, 0, 0, w, h, null); gg.dispose(); SCALED.put(key, im);
        }
        return im;
    }

    private static BufferedImage skyline(long seed, int body, int lit, int minH, int maxH, double density) {
        BufferedImage im = new BufferedImage(TILE, maxH + 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics(); Random r = new Random(seed * 77);
        int base = im.getHeight();
        int x = -20;
        while (x < TILE) {
            int w = 60 + r.nextInt(150), h = minH + r.nextInt(maxH - minH);
            boolean stack = r.nextDouble() < 0.22;
            g.setColor(new Color(body));
            if (stack) {   // chimenea
                int cw = 26 + r.nextInt(18); g.fillRect(x + w / 2 - cw / 2, base - h - 80, cw, h + 80);
                g.setColor(new Color(0xb02820)); g.fillRect(x + w / 2 - cw / 2, base - h - 80, cw, 8); g.setColor(new Color(0xd8d8d8)); g.fillRect(x + w / 2 - cw / 2, base - h - 64, cw, 8);
                g.setColor(new Color(0xff3020)); g.fillRect(x + w / 2 - 2, base - h - 90, 4, 4);
                g.setColor(new Color(body));
            }
            g.fillRect(x, base - h, w, h);
            if (r.nextBoolean()) { g.fillRect(x + 8, base - h - 14, w - 24, 14); }
            // tanques / dientes de sierra
            if (r.nextDouble() < 0.3) for (int k = 0; k < w - 10; k += 22) { int[] px = {x + k, x + k + 22, x + k + 22}; int[] py = {base - h, base - h - 18, base - h}; g.fillPolygon(px, py, 3); }
            // ventanas encendidas
            for (int wy = base - h + 14; wy < base - 16; wy += 20) for (int wx = x + 8; wx < x + w - 10; wx += 14)
                if (r.nextDouble() < 0.16 * density) { g.setColor(new Color(lit | 0x000000, false)); g.setColor(new Color((lit >> 16) & 255, (lit >> 8) & 255, lit & 255, 170 + r.nextInt(70))); g.fillRect(wx, wy, 6, 8); }
            x += w - 8 + r.nextInt(14);
        }
        g.dispose(); return im;
    }
    private static BufferedImage clouds() {
        int w = 1600, h = 460; BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Random r = new Random(5);
        for (int layer = 0; layer < 3; layer++) for (int i = 0; i < 46; i++) {
            double cx = r.nextDouble() * w, cy = 80 + layer * 70 + r.nextDouble() * 60, rx = 90 + r.nextDouble() * 170, ry = 34 + r.nextDouble() * 50;
            int a = 70 - layer * 10;
            for (int wrap = -1; wrap <= 1; wrap++) {
                g.setPaint(new RadialGradientPaint((float) (cx + wrap * w), (float) cy, (float) rx, new float[]{0f, 1f},
                        new Color[]{new Color(90 + layer * 12, 100 + layer * 12, 130 + layer * 10, a + 40), new Color(60, 70, 100, 0)}));
                g.fill(new Ellipse2D.Double(cx + wrap * w - rx, cy - ry * 1.2, rx * 2, ry * 2.4));
            }
        }
        g.setPaint(new GradientPaint(0, h - 160, new Color(48, 56, 86, 0), 0, h, new Color(40, 48, 78, 255))); g.fillRect(0, h - 160, w, 160);
        g.dispose(); return im;
    }

    private static Color lerp(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    private static Color skyAt(double worldY) {
        // 5000 (suelo, humo naranja) -> 3200 (anochecer) -> 1500 (noche azul) -> 0 (espacio)
        Color c0 = new Color(78, 46, 40), c1 = new Color(30, 30, 56), c2 = new Color(14, 22, 52), c3 = new Color(6, 8, 26);
        if (worldY > 3200) return lerp(c1, c0, (worldY - 3200) / 1800.0);
        if (worldY > 1500) return lerp(c2, c1, (worldY - 1500) / 1700.0);
        return lerp(c3, c2, worldY / 1500.0);
    }

    static void draw(Graphics2D g, double camX, double camY, int pw, int ph, double s, int time) {
        init();
        double vh = ph / s;
        // cielo
        Color top = skyAt(camY), bot = skyAt(camY + vh);
        int bands = 48; for (int i = 0; i < bands; i++) { g.setColor(lerp(top, bot, (i + 0.5) / bands)); int y0 = i * ph / bands; g.fillRect(0, y0, pw, (i + 1) * ph / bands - y0 + 1); }
        // estrellas y luna según altitud
        double star = Math.max(0, Math.min(1, (3600 - camY) / 2200.0));
        if (star > 0.02) {
            Random r = new Random(99);
            for (int i = 0; i < 160; i++) {
                double sx = r.nextDouble() * 3000, sy = r.nextDouble() * 2200; double f = 0.04 + r.nextDouble() * 0.06;
                double px = ((sx - camX * f) % pw + pw) % pw, py = sy * ph / 1100.0 - camY * f * s * 0.6;
                py = ((py % (ph * 2)) + ph * 2) % (ph * 2); if (py > ph) continue;
                double tw = 0.6 + 0.4 * Math.sin(time * 0.05 + i);
                g.setColor(new Color(255, 255, 255, (int) (star * 190 * tw * (0.4 + r.nextDouble() * 0.6)))); int sz = i % 11 == 0 ? 3 : 2; g.fillRect((int) px, (int) py, sz, sz);
            }
            int mx = (int) (pw * 0.78 - camX * 0.01), my = (int) (ph * 0.2 + (camY - 800) * 0.02 * s);
            drawGlow(g, 0x9fb4e8, mx - 190, my - 190, 380, 380);
            g.setColor(new Color(230, 236, 250, (int) (star * 255))); g.fillOval(mx - 46, my - 46, 92, 92);
            g.setColor(new Color(190, 200, 225, (int) (star * 200))); g.fillOval(mx - 20, my - 14, 18, 18); g.fillOval(mx + 10, my + 10, 12, 12);
        }
        // siluetas (parallax)
        layer(g, far, camX, camY, pw, ph, s, 0.05, 0.08, 0.80);
        layer(g, mid, camX, camY, pw, ph, s, 0.10, 0.14, 0.92);
        layer(g, near, camX, camY, pw, ph, s, 0.18, 0.22, 1.04);
        // humo del suelo
        double haze = Math.max(0, Math.min(1, (camY - 3400) / 1600.0));
        if (haze > 0) { g.setPaint(new GradientPaint(0, ph * 0.3f, new Color(120, 70, 50, 0), 0, ph, new Color(150, 80, 50, (int) (haze * 110)))); g.fillRect(0, 0, pw, ph); }
        // mar de nubes (solo en los pisos altos)
        double center = camY + vh * 0.5; double calpha = Math.max(0, Math.min(1, (2000 - center) / 500.0));
        if (calpha > 0.01) {
            double cs = s * 1.5; double cy = ph * 0.5 + (1500 - center) * 0.35 * s;
            if (cy < ph) {
                int cw = (int) (clouds.getWidth() * cs), chh = (int) (clouds.getHeight() * cs);
                Composite oc = g.getComposite(); g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) calpha));
                double off = -((camX * 0.2 + time * 0.25) * s) % cw; if (off > 0) off -= cw;
                BufferedImage sc2 = scaled(clouds, cw, chh); for (double x = off; x < pw; x += cw) g.drawImage(sc2, (int) x, (int) cy, null);
                if (cy + chh < ph) { g.setColor(new Color(40, 48, 78)); g.fillRect(0, (int) (cy + chh), pw, (int) (ph - cy - chh) + 1); }
                g.setComposite(oc);
            }
        }
    }

    private static void layer(Graphics2D g, BufferedImage im, double camX, double camY, int pw, int ph, double s, double fx, double fy, double anchor) {
        double vh = ph / s, camGround = MundoJuego.WORLD_HEIGHT - vh;
        double sc = s * 1.15; int w = (int) (im.getWidth() * sc), h = (int) (im.getHeight() * sc);
        double bottom = ph * anchor + (camGround - camY) * fy * s;
        if (bottom <= 0 || bottom - h >= ph) return;
        double off = -(camX * fx * s) % w; if (off > 0) off -= w;
        BufferedImage si = scaled(im, w, h); for (double x = off; x < pw; x += w) g.drawImage(si, (int) x, (int) (bottom - h), null);
        if (bottom < ph) { g.setColor(new Color(im == far ? 0x1c2438 : im == mid ? 0x151b2c : 0x0e1220)); g.fillRect(0, (int) bottom, pw, ph - (int) bottom + 1); }
    }
}
