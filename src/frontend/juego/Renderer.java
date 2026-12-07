package frontend.juego;

import frontend.juego.Sprites.Anim;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;

/** Dibujo del mundo: fondo, geometría, decorado, entidades, partículas, luces y HUD. */
final class Renderer {
    private final Map<BufferedImage, BufferedImage> whites = new IdentityHashMap<>();
    private BufferedImage vignette; private int vw, vh;
    private double vx0, vy0, vx1, vy1;   // área visible en coordenadas del mundo
    private int T;

    private static Color c(int r, int g, int b) { return new Color(r, g, b); }
    private static Color c(int r, int g, int b, int a) { return new Color(r, g, b, a); }
    private static Color rgb(int v, int a) { return new Color((v >> 16) & 255, (v >> 8) & 255, v & 255, Math.max(0, Math.min(255, a))); }
    private boolean vis(double x, double y, double w, double h) { return x < vx1 && x + w > vx0 && y < vy1 && y + h > vy0; }

    void render(Graphics2D g0, MundoJuego w, int pw, int ph) {
        Graphics2D g = (Graphics2D) g0.create();
        T = w.time;
        Camera2D cam = w.camera();
        double s = ph / MundoJuego.VIEW_H * cam.zoom(); w.viewScale = s; w.viewW = pw; w.viewH = ph;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_SPEED);
        Background.draw(g, cam.x(), cam.y(), pw, ph, ph / MundoJuego.VIEW_H, T);
        g.scale(s, s); g.translate(-cam.x(), -cam.y());
        vx0 = cam.x() - 40; vy0 = cam.y() - 40; vx1 = cam.x() + pw / s + 40; vy1 = cam.y() + ph / s + 40;

        for (Decor d : w.decor) if (!d.front && vis(d.x, d.y, d.w, d.h)) drawDecor(g, d);
        for (Hazard h : w.hazards) if (vis(h.x, h.y - 30, h.w, h.h + 60)) drawHazard(g, h, w);
        for (Platform p : w.platforms()) if (p.enabled && vis(p.x, p.y - 4, p.w, p.h + 40)) drawPlatform(g, p);
        for (Platform p : w.platforms()) if (!p.enabled && p.style == Platform.Style.GATE && vis(p.x, p.y, p.w, p.h)) drawGateOpen(g, p);
        for (Ladder l : w.ladders()) if (vis(l.x, l.top, l.w, l.h)) drawLadder(g, l);
        for (Destructible d : w.destructibles()) if (vis(d.x, d.y, d.w, d.h)) drawDestructible(g, d);
        for (Checkpoint cp : w.checkpoints()) if (vis(cp.x() - 30, cp.y() - 90, 60, 90)) drawCheckpoint(g, cp);
        if (w.exit != null) drawExit(g, w);
        for (Pickup k : w.pickups) if (vis(k.x, k.y, k.w, k.h)) drawPickup(g, k);
        for (Enemy e : w.enemies()) if (!e.alive() && vis(e.x - 40, e.y - 40, e.w + 80, e.h + 80)) drawEnemy(g, e, w);
        for (Enemy e : w.enemies()) if (e.alive() && vis(e.x - 60, e.y - 60, e.w + 120, e.h + 120)) drawEnemy(g, e, w);
        if (w.boss != null) drawBoss(g, w.boss, w);
        drawPlayer(g, w);
        for (Projectile p : w.projectiles()) if (vis(p.x() - 20, p.y() - 20, 40, 40) || p.wave) drawProjectile(g, p);
        for (Bomb b : w.bombs()) Sprites.drawBombSprite(g, b.x(), b.y(), b.spin, b.byPlayer, b.fuse(), b.age);
        drawParticles(g, w);
        for (Decor d : w.decor) if (d.front && vis(d.x, d.y, d.w, d.h)) drawDecor(g, d);
        if (w.crosshair) { g.setColor(c(255, 255, 255, 220)); g.setStroke(new BasicStroke(1.5f)); int mx = (int) w.mouseWx, my = (int) w.mouseWy; g.drawOval(mx - 8, my - 8, 16, 16); g.drawLine(mx - 13, my, mx - 4, my); g.drawLine(mx + 4, my, mx + 13, my); g.drawLine(mx, my - 13, mx, my - 4); g.drawLine(mx, my + 4, mx, my + 13); }
        drawLights(g, w);
        g.dispose();

        // ---- pantalla: viñeta, daño, HUD
        Graphics2D sc = (Graphics2D) g0.create();
        drawVignette(sc, pw, ph);
        Player p = w.player;
        if (w.flashRed > 0 || p.flash > 0) { sc.setColor(c(255, 40, 30, Math.min(120, (w.flashRed + p.flash) * 7))); sc.fillRect(0, 0, pw, ph); }
        if (p.hp > 0 && p.hp <= 25 && !p.dead) { int a = (int) (40 + 30 * Math.sin(T * 0.15)); sc.setPaint(new RadialGradientPaint(pw / 2f, ph / 2f, Math.max(pw, ph) * 0.65f, new float[]{0.45f, 1f}, new Color[]{c(200, 0, 0, 0), c(200, 0, 0, a * 2)})); sc.fillRect(0, 0, pw, ph); }
        Hud.draw(sc, w, pw, ph);
        sc.dispose();
    }

    private void drawVignette(Graphics2D g, int pw, int ph) {
        if (vignette == null || vw != pw || vh != ph) {
            vw = pw; vh = ph; vignette = new BufferedImage(Math.max(1, pw), Math.max(1, ph), BufferedImage.TYPE_INT_ARGB);
            Graphics2D v = vignette.createGraphics(); float r = (float) Math.hypot(pw, ph) * 0.62f;
            v.setPaint(new RadialGradientPaint(pw / 2f, ph / 2f, r, new float[]{0.55f, 1f}, new Color[]{c(0, 0, 0, 0), c(0, 0, 0, 150)}));
            v.fillRect(0, 0, pw, ph); v.dispose();
        }
        int bx = (int) (pw * 0.2), by = (int) (ph * 0.2);   // el centro es transparente: solo se copian los bordes
        g.drawImage(vignette, 0, 0, pw, by, 0, 0, pw, by, null);
        g.drawImage(vignette, 0, ph - by, pw, ph, 0, ph - by, pw, ph, null);
        g.drawImage(vignette, 0, by, bx, ph - by, 0, by, bx, ph - by, null);
        g.drawImage(vignette, pw - bx, by, pw, ph - by, pw - bx, by, pw, ph - by, null);
    }

    // ---------------------------------------------------------------- plataformas
    private void drawPlatform(Graphics2D g, Platform p) {
        int x = (int) p.x, y = (int) Math.round(p.y), w = p.w, h = p.h;
        switch (p.style) {
            case CONCRETE -> {
                g.setColor(c(52, 50, 56)); g.fillRect(x, y, w, h);
                g.setColor(c(92, 88, 90)); g.fillRect(x, y, w, 6); g.setColor(c(70, 66, 70)); g.fillRect(x, y + 6, w, 3);
                int x0 = Math.max(x, (int) vx0), x1 = Math.min(x + w, (int) vx1);
                for (int xx = x0 - (x0 % 60); xx < x1; xx += 60) { g.setColor(c(40, 38, 44)); g.fillRect(xx, y + 10, 2, h - 10); }
                g.setColor(c(40, 38, 44)); for (int yy = y + 50; yy < y + h; yy += 50) g.fillRect(x0, yy, x1 - x0, 2);
                g.setColor(c(234, 190, 40)); for (int xx = x0 - (x0 % 40); xx < x1; xx += 40) g.fillRect(xx, y, 20, 3);
            }
            case ROOF -> {
                g.setColor(c(46, 52, 62)); g.fillRect(x, y, w, h); g.setColor(c(110, 120, 134)); g.fillRect(x, y, w, 5);
                g.setColor(c(30, 34, 42)); for (int xx = x - (x % 80) + 80; xx < x + w; xx += 80) if (xx > vx0 - 80 && xx < vx1) g.fillRect(xx, y + 5, 2, h - 5);
                g.setColor(c(255, 190, 60)); for (int xx = x - (x % 160) + 160; xx < x + w; xx += 160) if (xx > vx0 - 20 && xx < vx1) g.fillRect(xx - 4, y + 2, 8, 2);
            }
            case GRATING -> {
                if (w > 40) { int x0 = Math.max(x, (int) vx0 - 8), x1 = Math.min(x + w, (int) vx1 + 8);
                    g.setColor(c(34, 38, 48)); for (int xx = x0 - (x0 % 50); xx < x1; xx += 50) { g.drawLine(xx, y + h, xx + 25, y + h + 22); g.drawLine(xx + 50, y + h, xx + 25, y + h + 22); }
                    g.fillRect(x0, y + h + 20, x1 - x0, 3); }
                g.setColor(c(60, 68, 82)); g.fillRect(x, y, w, h);
                g.setColor(c(150, 160, 176)); g.fillRect(x, y, w, 3);
                g.setColor(c(30, 34, 42)); int x0 = Math.max(x, (int) vx0), x1 = Math.min(x + w, (int) vx1);
                for (int xx = x0 - (x0 % 8); xx < x1; xx += 8) if (xx >= x) g.fillRect(xx + 2, y + 5, 4, 6);
                g.setColor(c(96, 104, 120)); g.fillRect(x, y + h - 2, w, 2);
            }
            case BEAM -> {
                g.setColor(c(40, 36, 30)); g.fillRect(x, y + p.h, w, 3);
                g.setColor(c(178, 130, 44)); g.fillRect(x, y, w, h); g.setColor(c(226, 178, 70)); g.fillRect(x, y, w, 3);
                g.setColor(c(110, 80, 30)); for (int xx = x + 6; xx < x + w - 4; xx += 22) g.fillRect(xx, y + 4, 4, 4);
                g.setColor(c(30, 26, 22)); g.fillRect(x, y + h - 2, w, 2);
            }
            case CONTAINER_RED, CONTAINER_BLUE, CONTAINER_GREEN -> {
                Color base = p.style == Platform.Style.CONTAINER_RED ? c(168, 66, 48) : p.style == Platform.Style.CONTAINER_BLUE ? c(52, 94, 150) : c(66, 128, 88);
                g.setColor(base); g.fillRect(x, y, w, h); g.setColor(base.brighter()); g.fillRect(x, y, w, 4);
                g.setColor(base.darker()); for (int xx = x + 8; xx < x + w - 6; xx += 10) g.fillRect(xx, y + 6, 4, h - 10);
                g.setColor(c(20, 20, 24)); g.fillRect(x, y + h - 4, w, 4); g.fillRect(x, y, 3, h); g.fillRect(x + w - 3, y, 3, h);
                g.setColor(c(230, 230, 230, 200)); g.fillRect(x + 10, y + 10, 16, 4);
            }
            case CONVEYOR -> {
                g.setColor(c(40, 42, 48)); g.fillRect(x, y, w, h); g.setColor(c(86, 92, 104)); g.fillRect(x, y, w, 3);
                double off = (T * p.conveyor * 2.2) % 20; if (off < 0) off += 20;
                int x0 = Math.max(x, (int) vx0), x1 = Math.min(x + w, (int) vx1);
                g.setColor(c(238, 190, 40));
                for (double xx = x - 20 + off; xx < x + w; xx += 20) { int ax = (int) xx; if (ax + 12 < x0 || ax > x1) continue; int lx = Math.max(x, ax), rx = Math.min(x + w, ax + 8); if (rx > lx) g.fillRect(lx, y + 4, rx - lx, 4); }
                g.setColor(c(20, 20, 24)); g.fillRect(x, y + h, w, 3);
                for (int xx = x + 14; xx < x + w; xx += 60) { g.setColor(c(70, 76, 90)); g.fillOval(xx, y + h - 2, 10, 10); }
            }
            case LIFT -> {
                g.setColor(c(30, 30, 34)); g.fillRect(x, y + h, w, 8);
                g.setColor(c(236, 190, 40)); g.fillRect(x, y, w, h); g.setColor(c(30, 30, 34)); for (int xx = x; xx < x + w; xx += 22) g.fillRect(xx, y, 11, h);
                g.setColor(c(255, 240, 160)); g.fillRect(x, y, w, 2);
                g.setColor(c(80, 86, 100)); g.fillRect(x + 6, y + h + 8, 4, 30); g.fillRect(x + w - 10, y + h + 8, 4, 30);
                int ph = (T / 10) % 2; g.setColor(ph == 0 ? c(80, 255, 140) : c(40, 120, 70)); g.fillRect(x + w / 2 - 3, y - 6, 6, 6);
            }
            case GATE -> {
                g.setColor(c(46, 50, 60)); g.fillRect(x, y, w, h); g.setColor(c(236, 60, 50, 220)); for (int yy = y; yy < y + h; yy += 28) g.fillRect(x, yy, w, 12);
                g.setColor(c(255, 255, 255, 60)); g.fillRect(x + 2, y, 3, h);
                Background.drawGlow(g, 0xFF3020, (int) (x - 50), (int) (y + h / 2 - 90), (int) (w + 100), 180);
            }
            case STEEL -> { g.setColor(c(76, 82, 94)); g.fillRect(x, y, w, h); g.setColor(c(130, 138, 152)); g.fillRect(x, y, w, 3); g.setColor(c(40, 44, 54)); g.fillRect(x, y + h - 3, w, 3); }
            case BASIN -> { g.setColor(c(46, 30, 28)); g.fillRect(x, y, w, h); g.setColor(c(96, 54, 40)); g.fillRect(x, y, w, 4); }
            default -> { g.setColor(c(70, 70, 76)); g.fillRect(x, y, w, h); }
        }
    }
    private void drawGateOpen(Graphics2D g, Platform p) {   // compuerta abierta: carriles en el techo
        g.setColor(c(46, 50, 60)); g.fillRect((int) p.x, (int) p.y - 6, p.w, 14); g.setColor(c(80, 255, 140)); g.fillRect((int) p.x + p.w / 2 - 2, (int) p.y - 4, 4, 4);
    }

    private void drawLadder(Graphics2D g, Ladder l) {
        int top = Math.max(l.top, (int) vy0 - 20), bot = Math.min(l.top + l.h, (int) vy1 + 20);
        g.setColor(c(24, 28, 34)); g.fillRect(l.x + 2, top, 5, bot - top); g.fillRect(l.x + l.w - 7, top, 5, bot - top);
        g.setColor(c(176, 184, 198)); g.fillRect(l.x + 3, top, 3, bot - top); g.fillRect(l.x + l.w - 6, top, 3, bot - top);
        g.setColor(c(120, 128, 144)); for (int yy = l.top + 6 + ((top - l.top) / 16) * 16; yy < bot; yy += 16) g.fillRect(l.x + 6, yy, l.w - 12, 4);
        g.setColor(c(236, 190, 40)); g.fillRect(l.x - 2, l.top - 2, 4, 14); g.fillRect(l.x + l.w - 2, l.top - 2, 4, 14);
        if (l.sealed) { g.setColor(c(255, 50, 40, 90 + (int) (50 * Math.sin(T * 0.2)))); g.fillRect(l.x - 6, l.top - 4, l.w + 12, 70); g.setColor(c(255, 120, 100)); g.fillRect(l.x - 6, l.top + 20, l.w + 12, 3); }
    }

    private void drawDestructible(Graphics2D g, Destructible d) {
        int x = d.x, y = d.y, w = d.w, h = d.h; double r = d.ratio();
        switch (d.kind) {
            case CRATE -> {
                g.setColor(c(120, 82, 44)); g.fillRect(x, y, w, h); g.setColor(c(158, 112, 62)); g.fillRect(x + 3, y + 3, w - 6, h - 6);
                g.setColor(c(100, 68, 36)); g.fillRect(x + 3, y + h / 2 - 1, w - 6, 3); g.drawLine(x + 4, y + 4, x + w - 5, y + h - 5); g.drawLine(x + w - 5, y + 4, x + 4, y + h - 5);
                g.setColor(c(60, 40, 22)); g.drawRect(x, y, w - 1, h - 1);
            }
            case METAL_CRATE -> {
                g.setColor(c(76, 94, 76)); g.fillRect(x, y, w, h); g.setColor(c(110, 134, 108)); g.fillRect(x + 3, y + 3, w - 6, h - 6);
                g.setColor(c(52, 64, 52)); g.fillRect(x + 3, y + h / 2 - 1, w - 6, 3); g.fillRect(x + w / 2 - 1, y + 3, 3, h - 6);
                g.setColor(c(220, 220, 200)); for (int[] q : new int[][]{{5, 5}, {w - 9, 5}, {5, h - 9}, {w - 9, h - 9}}) g.fillRect(x + q[0], y + q[1], 3, 3);
                g.setColor(c(236, 190, 40)); g.fillRect(x + w / 2 - 6, y + h / 2 - 6, 12, 12); g.setColor(c(30, 30, 30)); g.fillRect(x + w / 2 - 1, y + h / 2 - 4, 3, 5); g.fillRect(x + w / 2 - 1, y + h / 2 + 3, 3, 2);
                g.setColor(c(30, 38, 30)); g.drawRect(x, y, w - 1, h - 1);
            }
            case BARREL -> {
                g.setColor(c(40, 20, 18)); g.fillRoundRect(x - 1, y - 1, w + 2, h + 2, 8, 8);
                g.setColor(c(190, 54, 40)); g.fillRoundRect(x, y, w, h, 7, 7); g.setColor(c(224, 94, 70)); g.fillRect(x + 4, y + 3, 4, h - 6);
                g.setColor(c(110, 28, 22)); g.fillRect(x, y + 8, w, 3); g.fillRect(x, y + h - 11, w, 3);
                g.setColor(c(250, 220, 60)); Path2D tri = new Path2D.Double(); tri.moveTo(x + w / 2.0, y + 14); tri.lineTo(x + w / 2.0 + 6, y + 25); tri.lineTo(x + w / 2.0 - 6, y + 25); tri.closePath(); g.fill(tri);
                g.setColor(c(30, 20, 20)); g.fillRect(x + w / 2 - 1, y + 17, 2, 4); g.fillRect(x + w / 2 - 1, y + 22, 2, 2);
            }
            case BRICK -> {
                int v = d.variant; g.setColor(c(138 + v * 3, 70 + v * 2, 52)); g.fillRect(x, y, w, h);
                g.setColor(c(86, 44, 34)); for (int yy = 0; yy < h; yy += 10) { g.fillRect(x, y + yy, w, 2); int off = ((yy / 10) % 2) * 10; for (int xx = off; xx < w; xx += 20) g.fillRect(x + xx, y + yy, 2, 10); }
                g.setColor(c(170, 96, 70)); g.fillRect(x, y, w, 2);
                if (r < 0.7) { g.setColor(c(30, 20, 18)); g.drawLine(x + 6, y + 4, x + 16, y + 20); g.drawLine(x + 16, y + 20, x + 12, y + 32); }
                if (r < 0.4) { g.drawLine(x + 30, y + 3, x + 22, y + 18); g.drawLine(x + 22, y + 18, x + 30, y + 36); }
            }
            case STEEL -> {
                g.setColor(c(88, 96, 110)); g.fillRect(x, y, w, h); g.setColor(c(122, 132, 148)); g.fillRect(x + 2, y + 2, w - 4, h - 4);
                g.setColor(c(60, 66, 78)); g.drawRect(x, y, w - 1, h - 1); g.setColor(c(40, 44, 54)); for (int[] q : new int[][]{{4, 4}, {w - 8, 4}, {4, h - 8}, {w - 8, h - 8}}) g.fillRect(x + q[0], y + q[1], 4, 4);
                g.setColor(c(236, 190, 40)); for (int i = 0; i < 4; i++) g.fillRect(x + 8 + i * 8, y + h / 2 - 2, 4, 4);
                if (r < 0.6) { g.setColor(c(20, 20, 24)); g.drawLine(x + 8, y + 6, x + 22, y + 34); }
            }
            default -> { g.setColor(c(100, 108, 120)); g.fillRect(x, y, w, h); }
        }
        if (d.flash > 0) { g.setColor(c(255, 255, 255, 120)); g.fillRect(x, y, w, h); }
        if (d.kind != Destructible.Kind.BARREL && r < 0.5 && d.kind != Destructible.Kind.BRICK) { g.setColor(c(20, 16, 14, 150)); g.drawLine(x + 6, y + 6, x + w / 2, y + h / 2); g.drawLine(x + w / 2, y + h / 2, x + w - 8, y + h - 4); }
    }

    private void drawHazard(Graphics2D g, Hazard h, MundoJuego w) {
        switch (h.type) {
            case LAVA -> {
                g.setColor(c(255, 90, 20)); g.fillRect(h.x, h.y + 6, h.w, h.h - 4);
                g.setColor(c(255, 190, 60)); for (int xx = h.x; xx < h.x + h.w; xx += 6) { int wy = (int) (Math.sin((xx + T * 2.2) * 0.12) * 3); g.fillRect(xx, h.y + 4 + wy, 6, 6); }
                g.setColor(c(120, 20, 10)); for (int xx = h.x + 8; xx < h.x + h.w - 6; xx += 22) g.fillRect(xx + (int) (Math.sin(T * 0.05 + xx) * 3), h.y + 18, 8, 3);
                Background.drawGlow(g, 0xFF6A20, (int) (h.x - 60), (int) (h.y - 70), (int) (h.w + 120), 150);
            }
            case STEAM -> { if (h.warning(T)) { g.setColor(c(230, 240, 255, 50)); g.fillRect(h.x + 6, h.y + h.h - 30, h.w - 12, 30); } }
            case ELECTRIC -> {
                boolean act = h.active(T), warn = h.warning(T);
                if (!act && !warn) return;
                int y0 = h.y + h.h / 2; g.setStroke(new BasicStroke(act ? 2.6f : 1.2f));
                for (int pass = 0; pass < (act ? 3 : 1); pass++) {
                    Path2D p = new Path2D.Double(); p.moveTo(h.x, y0);
                    for (int xx = h.x + 8; xx <= h.x + h.w; xx += 8) p.lineTo(xx, y0 + (Math.sin((T * 1.3 + xx + pass * 40) * 0.9) + (Math.random() - .5)) * (act ? 20 : 6));
                    g.setColor(pass == 0 ? c(150, 230, 255, act ? 255 : 130) : c(255, 255, 255, 180)); g.draw(p);
                }
                if (act) Background.drawGlow(g, 0x70D0FF, (int) (h.x - 40), (int) (y0 - 90), (int) (h.w + 80), 180);
                g.setStroke(new BasicStroke(1f));
            }
        }
    }

    private void drawCheckpoint(Graphics2D g, Checkpoint cp) {
        int x = (int) cp.x(), y = (int) cp.y(); boolean on = cp.activated();
        g.setColor(c(30, 32, 38)); g.fillRect(x - 3, y - 78, 6, 78); g.setColor(c(110, 116, 130)); g.fillRect(x - 3, y - 78, 2, 78);
        g.setColor(on ? c(70, 230, 140) : c(220, 70, 60));
        Path2D f = new Path2D.Double(); double wv = Math.sin(T * 0.12) * 3; f.moveTo(x + 3, y - 76); f.lineTo(x + 40, y - 68 + wv); f.lineTo(x + 3, y - 52); f.closePath(); g.fill(f);
        g.setColor(c(255, 255, 255, 200)); g.fillRect(x + 10, y - 68, 3, 8);
        g.setColor(c(40, 44, 54)); g.fillRect(x - 12, y - 6, 24, 6);
        if (on) Background.drawGlow(g, 0x40FF90, (int) (x - 60), (int) (y - 130), 120, 120);
        if (cp.pulse > 0) { g.setColor(c(120, 255, 190, cp.pulse * 3)); g.setStroke(new BasicStroke(2f)); int r = (60 - cp.pulse) * 2; g.drawOval(x - r, y - 40 - r, r * 2, r * 2); g.setStroke(new BasicStroke(1f)); }
    }

    private void drawExit(Graphics2D g, MundoJuego w) {
        Rectangle r = w.exit.bounds(); boolean on = w.exit.unlocked();
        if (!vis(r.x - 100, r.y - 100, r.width + 200, r.height + 200)) return;
        int cx = r.x + r.width / 2, by = r.y + r.height - 8;
        g.setColor(on ? c(40, 52, 44) : c(40, 40, 46)); g.fillRoundRect(cx - 60, by - 44, 120, 36, 22, 22);
        g.setColor(c(60, 70, 62)); g.fillRect(cx - 100, by - 36, 60, 8); g.fillRect(cx - 108, by - 52, 6, 36);
        g.setColor(on ? c(130, 220, 255) : c(70, 90, 100)); g.fillRoundRect(cx + 18, by - 40, 34, 22, 10, 10);
        g.setColor(c(80, 86, 96)); g.fillRect(cx - 62, by - 12, 124, 4); g.fillRect(cx - 40, by - 8, 4, 8); g.fillRect(cx + 36, by - 8, 4, 8);
        g.setColor(c(30, 32, 36)); int rl = on ? (int) (110 * Math.abs(Math.cos(T * 0.5))) + 12 : 90; g.fillRect(cx - rl, by - 52, rl * 2, 3); g.fillRect(cx - 3, by - 52, 6, 8);
        g.setColor(on ? c(90, 255, 160) : c(255, 80, 70)); g.fillRect(cx + 56, by - 36, 5, 5);
        if (on) { Background.drawGlow(g, 0x70FFB0, (int) (cx - 130), (int) (by - 150), 260, 200); Hud.text(g, "↑  SUBE  ↑", cx, r.y - 20 + (int) (Math.sin(T * 0.1) * 4), new Font(Font.SANS_SERIF, Font.BOLD, 16), c(160, 255, 200), true); }
    }

    private void drawPickup(Graphics2D g, Pickup k) {
        int x = (int) k.x, y = (int) (k.y + Math.sin((k.age + k.hashCode()) * 0.1) * 2), w = k.w, h = k.h; int gl;
        Color base, sym;
        switch (k.type) { case HEALTH -> { base = c(240, 240, 240); sym = c(220, 40, 50); gl = 0xFF6070; } case AMMO -> { base = c(170, 130, 50); sym = c(250, 230, 150); gl = 0xFFD060; } case GRENADES -> { base = c(70, 110, 70); sym = c(220, 230, 200); gl = 0x80FF90; }
            case SMG -> { base = c(60, 100, 180); sym = c(240, 240, 255); gl = 0x70A8FF; } case SHOTGUN -> { base = c(190, 90, 40); sym = c(255, 240, 220); gl = 0xFFA060; } default -> { base = c(220, 60, 100); sym = c(255, 255, 255); gl = 0xFF70A0; } }
        Background.drawGlow(g, gl, (int) (x - 20), (int) (y - 20), (int) (w + 40), (int) (h + 40));
        g.setColor(c(15, 15, 20)); g.fillRect(x - 1, y - 1, w + 2, h + 2); g.setColor(base); g.fillRect(x, y, w, h);
        g.setColor(sym);
        switch (k.type) {
            case HEALTH -> { g.fillRect(x + 9, y + 4, 4, 14); g.fillRect(x + 4, y + 9, 14, 4); }
            case AMMO -> { for (int i = 0; i < 3; i++) { g.fillRect(x + 4 + i * 5, y + 5, 3, 12); } }
            case GRENADES -> { g.fillOval(x + 5, y + 7, 12, 12); g.fillRect(x + 9, y + 3, 4, 5); }
            case SMG -> { g.fillRect(x + 3, y + 7, 16, 4); g.fillRect(x + 8, y + 11, 3, 6); g.fillRect(x + 3, y + 11, 4, 3); }
            case SHOTGUN -> { g.fillRect(x + 2, y + 8, 18, 3); g.fillRect(x + 2, y + 11, 7, 3); g.fillRect(x + 4, y + 14, 5, 3); }
            default -> { g.fillOval(x + 4, y + 5, 7, 7); g.fillOval(x + 11, y + 5, 7, 7); Path2D t = new Path2D.Double(); t.moveTo(x + 4, y + 10); t.lineTo(x + 18, y + 10); t.lineTo(x + 11, y + 18); t.closePath(); g.fill(t); }
        }
    }

    // ---------------------------------------------------------------- personajes
    private BufferedImage white(BufferedImage src) {
        return whites.computeIfAbsent(src, im -> {
            BufferedImage o = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int yy = 0; yy < im.getHeight(); yy++) for (int xx = 0; xx < im.getWidth(); xx++) { int a = im.getRGB(xx, yy) >>> 24; if (a > 0) o.setRGB(xx, yy, (a << 24) | 0xFFFFFF); }
            return o;
        });
    }
    private void blit(Graphics2D g, BufferedImage im, double cx, double feet, int facing, boolean flash, double rot, float alpha) {
        int x0 = (int) Math.round(cx) - Sprites.AX, y0 = (int) Math.round(feet) - Sprites.AY;
        AffineTransform old = g.getTransform(); Composite oc = g.getComposite();
        if (rot != 0) g.rotate(rot, cx, feet - 22);
        if (alpha < 1f) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        BufferedImage use = im;
        if (facing >= 0) g.drawImage(use, x0, y0, null); else g.drawImage(use, x0 + Sprites.CW, y0, -Sprites.CW, Sprites.CH, null);
        if (flash) { BufferedImage wi = white(im); g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f * alpha)); if (facing >= 0) g.drawImage(wi, x0, y0, null); else g.drawImage(wi, x0 + Sprites.CW, y0, -Sprites.CW, Sprites.CH, null); }
        g.setTransform(old); g.setComposite(oc);
    }

    private void drawPlayer(Graphics2D g, MundoJuego w) {
        Player p = w.player;
        g.setColor(c(0, 0, 0, 70)); if (p.grounded && !p.dead) g.fillOval((int) p.cx() - 11, (int) p.feet() - 3, 22, 6);
        if (p.invuln > 0 && !p.dead && (p.invuln / 3) % 2 == 0 && p.hurtTimer == 0) return;
        BufferedImage im;
        double rot = 0;
        if (p.dead) { im = Sprites.frame(Sprites.PLAYER, Anim.HURT, 0, 0, Sprites.Held.NONE); rot = Math.min(1.5, p.deadTime * 0.1) * -p.facing; }
        else {
            Anim a = p.anim; int fr = p.frame; double aim = p.aimLocal;
            Sprites.Held held = (p.climbing && p.fireVisual == 0) ? Sprites.Held.NONE : p.held();
            if (a == Anim.MELEE || a == Anim.HURT) held = Sprites.Held.NONE;
            if (a == Anim.CLIMB && held != Sprites.Held.NONE) a = Anim.IDLE;
            im = Sprites.frame(Sprites.PLAYER, a, fr, aim, held);
        }
        blit(g, im, p.cx(), p.feet() + (p.landTimer > 3 ? 1 : 0), p.facing, p.flash > 0, rot, 1f);
        if (p.meleeTimer > 8) { g.setColor(c(255, 255, 255, 140)); g.setStroke(new BasicStroke(3f)); int cx = (int) p.cx() + p.facing * 24, cy = (int) p.cy() - 6; g.drawArc(cx - 16, cy - 20, 32, 40, p.facing > 0 ? -60 : 120, 120); g.setStroke(new BasicStroke(1f)); }
    }

    private void drawEnemy(Graphics2D g, Enemy e, MundoJuego w) {
        if (e.type == Enemy.Type.DRONE) { drawDrone(g, e); return; }
        if (e.type == Enemy.Type.TURRET) { drawTurret(g, e); return; }
        float alpha = e.alive() ? 1f : (e.deadTime > 110 ? Math.max(0f, 1f - (e.deadTime - 110) / 40f) : 1f);
        if (e.alive()) { g.setColor(c(0, 0, 0, 60)); if (e.grounded) g.fillOval((int) e.cx() - 11, (int) e.feet() - 3, 22, 6); }
        Anim a; int fr;
        if (!e.alive()) { a = Anim.HURT; fr = 0; }
        else { a = e.animForDraw(); fr = a == Anim.RUN ? ((int) (e.x * 0.19) & 7) : a == Anim.IDLE ? (e.animT / 30) & 1 : 0; }
        double aim = (e.state == Enemy.State.ATTACK || e.type == Enemy.Type.BOMBER) ? e.aimLocal : 0;
        Sprites.Held held = e.alive() ? e.held() : Sprites.Held.NONE;
        if (a == Anim.HURT) held = Sprites.Held.NONE;
        BufferedImage im = Sprites.frame(e.look(), a, fr, aim, held);
        double sc = 1;   // los pesados ya vienen escalados por su Look
        blit(g, im, e.cx(), e.feet(), e.facing, e.flash > 0, e.alive() ? 0 : e.rot, alpha);
        if (!e.alive()) return;
        // indicadores
        if (e.state == Enemy.State.ALERT && e.stateTime < e.reaction + 20) { Hud.text(g, "!", (int) e.cx() - 3, (int) e.y - 8, new Font(Font.SANS_SERIF, Font.BOLD, 22), c(255, 220, 60), false); }
        if (e.type == Enemy.Type.KAMIKAZE && e.state == Enemy.State.ATTACK && (e.animT / 3) % 2 == 0) { g.setColor(c(255, 40, 30)); g.fillRect((int) e.cx() - 2 + e.facing * 2, (int) e.y + 22, 5, 5); Background.drawGlow(g, 0xFF3020, (int) ((int) e.cx() - 24), (int) ((int) e.y + 4), 48, 48); }
        if (e.type == Enemy.Type.HEAVY && e.windup > 0) { Background.drawGlow(g, 0xFF4030, (int) ((int) e.cx() + e.facing * 20 - 34), (int) ((int) e.y + 4), 68, 68); }
        if (e.type == Enemy.Type.SNIPER && e.charge > 0) {
            double[] m = Sprites.muzzle(e.look(), e.held(), e.aimLocal); double mx = e.cx() + m[0] * e.facing, my = e.feet() + m[1];
            int al = Math.min(255, 40 + e.charge * 3); g.setColor(c(255, 40, 40, al)); g.setStroke(new BasicStroke(e.charge > 55 ? 2f : 1f));
            g.drawLine((int) mx, (int) my, (int) (mx + Math.cos(e.aim) * 1100), (int) (my + Math.sin(e.aim) * 1100)); g.setStroke(new BasicStroke(1f));
        }
        if (e.maxHp >= 40 && e.hp < e.maxHp) { g.setColor(c(0, 0, 0, 160)); g.fillRect((int) e.x - 4, (int) e.y - 14, e.w + 8, 5); g.setColor(c(230, 70, 60)); g.fillRect((int) e.x - 3, (int) e.y - 13, (int) ((e.w + 6) * e.hp / (double) e.maxHp), 3); }
    }
    private void drawDrone(Graphics2D g, Enemy e) {
        AffineTransform old = g.getTransform(); g.rotate(e.rot, e.cx(), e.cy());
        int x = (int) e.x, y = (int) e.y; float al = e.alive() ? 1f : 0.9f;
        g.setColor(c(16, 14, 22)); g.fillRoundRect(x + 2, y + 6, 34, 15, 10, 10);
        g.setColor(e.flash > 0 ? Color.WHITE : c(74, 82, 100)); g.fillRoundRect(x + 4, y + 8, 30, 11, 8, 8); g.setColor(c(110, 120, 142)); g.fillRect(x + 8, y + 9, 22, 2);
        g.setColor(c(16, 14, 22)); g.fillOval(x + 12, y + 12, 14, 12); g.setColor(e.alive() ? c(255, 50, 40) : c(60, 20, 20)); g.fillOval(x + 15, y + 15, 8, 6);
        if (e.alive()) Background.drawGlow(g, 0xFF3020, (int) (x + 6), (int) (y + 8), 26, 26);
        g.setColor(c(30, 32, 40)); g.fillRect(x + 17, y + 2, 4, 6);
        int rl = 14 + (int) (Math.abs(Math.sin(T * 1.7 + e.hoverX)) * 6); g.setColor(c(150, 156, 170, 200)); g.fillRect(x + 19 - rl, y, rl * 2, 3);
        g.setColor(c(60, 66, 80)); g.fillRect(x - 2, y + 12, 6, 3); g.fillRect(x + 34, y + 12, 6, 3);
        if (e.alive()) { g.setColor(c(100, 200, 255, 140)); g.fillRect(x + 1, y + 15, 3, 4 + (T / 3) % 3 * 2); g.fillRect(x + 35, y + 15, 3, 4 + (T / 3) % 3 * 2); }
        g.setTransform(old);
        if (e.alive() && e.state == Enemy.State.ALERT && e.stateTime < 40) Hud.text(g, "!", (int) e.cx() - 3, (int) e.y - 6, new Font(Font.SANS_SERIF, Font.BOLD, 20), c(255, 220, 60), false);
    }
    private void drawTurret(Graphics2D g, Enemy e) {
        int x = (int) e.x, y = (int) e.y, cx = (int) e.cx(), py = y + 14;
        g.setColor(c(16, 14, 22)); g.fillRect(x - 1, y + 17, e.w + 2, 18); g.setColor(c(86, 92, 104)); g.fillRect(x + 1, y + 19, e.w - 2, 14); g.setColor(c(236, 190, 40)); for (int i = 0; i < 4; i++) g.fillRect(x + 4 + i * 9, y + 27, 5, 4);
        AffineTransform old = g.getTransform(); g.rotate(e.aim, cx, py);
        g.setColor(c(16, 14, 22)); g.fillRect(cx - 4, py - 5, 32, 10); g.setColor(e.flash > 0 ? Color.WHITE : c(62, 68, 80)); g.fillRect(cx - 3, py - 4, 30, 8); g.setColor(c(30, 32, 40)); g.fillRect(cx + 18, py - 3, 10, 6);
        g.setTransform(old);
        g.setColor(c(16, 14, 22)); g.fillOval(cx - 11, py - 11, 22, 22); g.setColor(e.flash > 0 ? Color.WHITE : c(96, 104, 120)); g.fillOval(cx - 9, py - 9, 18, 18);
        g.setColor(e.state == Enemy.State.ATTACK ? c(255, 50, 40) : c(60, 220, 120)); g.fillOval(cx - 3, py - 3, 6, 6);
        if (e.hp < e.maxHp) { g.setColor(c(0, 0, 0, 160)); g.fillRect(x, y - 8, e.w, 5); g.setColor(c(230, 70, 60)); g.fillRect(x + 1, y - 7, (int) ((e.w - 2) * e.hp / (double) e.maxHp), 3); }
    }

    // ---------------------------------------------------------------- jefe
    private void drawBoss(Graphics2D g, Boss b, MundoJuego w) {
        if (b.state == Boss.State.DORMANT) {   // dormido: silueta apagada, en cuclillas
            drawTitan(g, b, 0.0, false, true); return;
        }
        drawTitan(g, b, 0.0, b.flash > 0, false);
    }
    private void drawTitan(Graphics2D g, Boss b, double off, boolean flash, boolean dormant) {
        int cx = (int) b.cx(), fy = (int) b.feet(); int f = b.facing; double ph = b.legPhase;
        double crouch = b.state == Boss.State.SLAM_WIND ? 18 : dormant ? 30 : b.state == Boss.State.INTRO ? Math.max(0, b.timer / 5.0) : 0;
        if (b.state == Boss.State.CHARGE_WIND) crouch = 8;
        double jump = b.state == Boss.State.SLAM_AIR ? -4 : 0;
        Color steel = flash ? Color.WHITE : c(64, 72, 88), steelD = flash ? c(230, 230, 230) : c(40, 46, 58), steelL = flash ? Color.WHITE : c(104, 114, 134), acc = flash ? Color.WHITE : c(224, 120, 36), out = c(14, 12, 20);
        g.setColor(c(0, 0, 0, 80)); if (b.grounded) g.fillOval(cx - 56, fy - 6, 112, 12);
        AffineTransform old = g.getTransform();
        if (f < 0) { g.translate(cx * 2, 0); g.scale(-1, 1); }
        // piernas
        for (int i = 0; i < 2; i++) {
            double s = Math.sin(ph + i * Math.PI) * 14, lift = Math.max(0, Math.cos(ph + i * Math.PI)) * 10;
            int lx = cx - 30 + i * 52 + (int) (i == 0 ? -4 : 4);
            int footX = (int) (lx + s), footY = (int) (fy - lift);
            g.setColor(out); g.fillRect(lx - 11, fy - 98 + (int) crouch, 24, 54 - (int) crouch / 2); g.fillRect(footX - 22, footY - 20, 50, 22);
            g.setColor(i == 0 ? steelD : steel); g.fillRect(lx - 9, fy - 96 + (int) crouch, 20, 52 - (int) crouch / 2);
            g.setColor(steelL); g.fillRect(lx - 9, fy - 96 + (int) crouch, 4, 50);
            g.setColor(i == 0 ? steelD : steel); g.fillRect(footX - 20, footY - 18, 46, 18); g.setColor(acc); g.fillRect(footX - 20, footY - 4, 46, 4);
            g.setColor(c(120, 130, 150)); g.drawLine(lx, fy - 70 + (int) crouch / 2, footX, footY - 18);   // pistón
        }
        // torso
        int ty = (int) (fy - 148 + crouch + jump);
        g.setColor(out); g.fillRect(cx - 52, ty - 2, 104, 76); g.fillRect(cx - 62, ty + 8, 14, 36); g.fillRect(cx + 48, ty + 8, 14, 36);
        g.setColor(steel); g.fillRect(cx - 50, ty, 100, 72); g.setColor(steelL); g.fillRect(cx - 50, ty, 100, 5); g.fillRect(cx - 50, ty, 5, 72);
        g.setColor(steelD); g.fillRect(cx - 50, ty + 56, 100, 16);
        g.setColor(acc); g.fillRect(cx - 50, ty + 52, 100, 4); for (int i = 0; i < 5; i++) g.fillRect(cx - 42 + i * 20, ty + 60, 10, 6);
        // núcleo
        boolean ex = b.exposed;
        g.setColor(out); g.fillOval(cx - 4, ty + 14, 40, 40);
        g.setColor(ex ? c(120, 240, 255) : c(110, 30, 26)); g.fillOval(cx - 1, ty + 17, 34, 34);
        g.setColor(ex ? Color.WHITE : (T / 10 % 2 == 0 ? c(210, 60, 40) : c(150, 36, 30))); g.fillOval(cx + 8, ty + 26, 16, 16);
        if (ex) Background.drawGlow(g, 0x60E8FF, (int) (cx - 46), (int) (ty - 6), 110, 110); else if (!dormant) Background.drawGlow(g, 0xFF3020, (int) (cx - 30), (int) (ty + 4), 78, 78);
        if (!ex) { g.setColor(steelD); g.fillRect(cx - 4, ty + 28 - 2, 40, 5); g.fillRect(cx + 14, ty + 12, 4, 44); }   // rejilla cerrada
        // hombros y cañones
        for (int i = 0; i < 2; i++) {
            int sx = i == 0 ? cx - 56 : cx + 56; int sy = ty + 22;
            g.setColor(out); g.fillOval(sx - 17, sy - 17, 34, 34); g.setColor(i == 0 ? steelD : steelL); g.fillOval(sx - 15, sy - 15, 30, 30); g.setColor(acc); g.fillOval(sx - 5, sy - 5, 10, 10);
        }
        // cañón principal (brazo delantero)
        AffineTransform t2 = g.getTransform(); double ang = b.state == Boss.State.BARRAGE ? Math.max(-1.2, Math.min(1.2, b.cannonAng * (f < 0 ? -1 : 1) + (f < 0 ? Math.PI : 0) * 0)) : 0.25;
        if (f < 0 && b.state == Boss.State.BARRAGE) { double wa = b.cannonAng; ang = Math.PI - wa; while (ang > Math.PI) ang -= 2 * Math.PI; ang = Math.max(-1.2, Math.min(1.2, ang)); }
        else if (b.state == Boss.State.BARRAGE) ang = Math.max(-1.2, Math.min(1.2, b.cannonAng));
        g.translate(cx + 56, ty + 22); g.rotate(ang);
        g.setColor(out); g.fillRect(-4, -11, 68, 22); g.setColor(steel); g.fillRect(-2, -9, 64, 18); g.setColor(steelL); g.fillRect(-2, -9, 64, 4); g.setColor(c(24, 26, 32)); g.fillRect(52, -7, 14, 14);
        if (b.state == Boss.State.BARRAGE && (b.timer / 3) % 2 == 0) { g.setColor(c(255, 120, 60, 220)); g.fillOval(60, -9, 20, 18); }
        g.setTransform(t2);
        // brazo trasero con mortero
        g.setColor(out); g.fillRect(cx - 78, ty + 4, 28, 14); g.setColor(steelD); g.fillRect(cx - 76, ty + 6, 24, 10);
        g.setColor(out); g.fillRect(cx - 50, ty - 30, 16, 34); g.fillRect(cx - 26, ty - 22, 14, 26); g.setColor(steelD); g.fillRect(cx - 48, ty - 28, 12, 32); g.fillRect(cx - 24, ty - 20, 10, 24);
        if (b.state == Boss.State.MORTAR) { g.setColor(c(255, 140, 60, 200)); g.fillRect(cx - 48, ty - 34, 12, 8); }
        // cabeza
        int hy = ty - 26;
        g.setColor(out); g.fillRoundRect(cx - 4, hy - 2, 52, 32, 16, 16); g.setColor(steel); g.fillRoundRect(cx - 2, hy, 48, 28, 14, 14); g.setColor(steelL); g.fillRect(cx + 4, hy + 2, 30, 4);
        g.setColor(c(14, 10, 16)); g.fillRect(cx + 14, hy + 10, 32, 10);
        boolean angry = b.state == Boss.State.CHARGE_WIND || b.state == Boss.State.CHARGE || b.phase == 3; g.setColor(angry ? c(255, 70, 40) : c(255, 170, 60)); g.fillRect(cx + 22, hy + 12, 22, 5);
        Background.drawGlow(g, angry ? 0xFF3010 : 0xFFA030, (int) (cx + 10), (int) (hy - 6), 60, 50);
        g.setColor(c(120, 130, 150)); g.fillRect(cx + 20, hy - 14, 3, 14); g.setColor(c(255, 60, 50)); g.fillRect(cx + 19, hy - 17, 5, 5);
        // chimeneas traseras
        g.setColor(out); g.fillRect(cx - 58, ty - 50, 12, 22); g.setColor(steelD); g.fillRect(cx - 56, ty - 48, 8, 20);
        // telegrafía
        if (b.state == Boss.State.SLAM_WIND) { Background.drawGlow(g, 0xFF4020, (int) (cx - 90), (int) (fy - 70), 180, 90); }
        g.setTransform(old);
        if (b.state == Boss.State.CHARGE_WIND) { g.setColor(c(255, 60, 40, 80 + (int) (60 * Math.sin(T * 0.6)))); g.fillRect(cx + (b.facing > 0 ? 70 : -70 - 600), fy - 8, 600, 8); }
        if (b.state == Boss.State.SLAM_WIND && b.timer < 38) { g.setColor(c(255, 60, 40, 90)); g.fillOval(cx - 60, fy - 8, 120, 14); }
    }

    // ---------------------------------------------------------------- proyectiles y partículas
    private void drawProjectile(Graphics2D g, Projectile p) {
        int x = (int) p.x(), y = (int) p.y();
        if (p.wave) {
            for (int i = -10; i <= 10; i += 5) { double h = 16 + Math.sin(T * 0.5 + i) * 6 + (10 - Math.abs(i)); g.setColor(c(255, 170, 50, 230)); Path2D f = new Path2D.Double(); f.moveTo(x + i - 6, p.groundY); f.lineTo(x + i, p.groundY - h); f.lineTo(x + i + 6, p.groundY); f.closePath(); g.fill(f); g.setColor(c(255, 240, 160)); g.fillRect(x + i - 1, (int) (p.groundY - h * 0.5), 3, (int) (h * 0.5)); }
            Background.drawGlow(g, 0xFF8020, (int) (x - 50), (int) ((int) p.groundY - 50), 100, 70); return;
        }
        switch (p.kind()) {
            case PLAYER, PELLET -> {
                g.setStroke(new BasicStroke(p.kind() == Projectile.Kind.PELLET ? 2f : 2.6f)); double len = 1.6;
                g.setColor(c(255, 190, 80, 160)); g.drawLine((int) p.px, (int) p.py, (int) (p.x - p.vx * len * 0.5), (int) (p.y - p.vy * len * 0.5));
                g.setColor(c(255, 255, 220)); g.drawLine((int) (p.x - p.vx * 0.9), (int) (p.y - p.vy * 0.9), x, y); g.setStroke(new BasicStroke(1f));
            }
            case ENEMY -> { g.setStroke(new BasicStroke(3f)); g.setColor(c(255, 90, 40, 190)); g.drawLine((int) (p.x - p.vx * 1.4), (int) (p.y - p.vy * 1.4), x, y); g.setColor(c(255, 230, 190)); g.fillOval(x - 2, y - 2, 5, 5); g.setStroke(new BasicStroke(1f)); }
            case SNIPER -> { g.setStroke(new BasicStroke(3f)); g.setColor(c(255, 60, 60, 220)); g.drawLine((int) (p.x - p.vx * 2.4), (int) (p.y - p.vy * 2.4), x, y); g.setColor(Color.WHITE); g.drawLine((int) (p.x - p.vx * 1.2), (int) (p.y - p.vy * 1.2), x, y); g.setStroke(new BasicStroke(1f)); }
            case ENERGY -> {
                int r = 8 + (T / 3) % 2; Background.drawGlow(g, 0xFF3050, (int) (x - 28), (int) (y - 28), 56, 56);
                g.setColor(c(255, 80, 90)); g.fillOval(x - r, y - r, r * 2, r * 2); g.setColor(c(255, 230, 230)); g.fillOval(x - r / 2, y - r / 2, r, r);
            }
        }
    }

    private void drawParticles(Graphics2D g, MundoJuego w) {
        for (Particle p : w.particles()) {
            if (p.x < vx0 || p.x > vx1 || p.y < vy0 || p.y > vy1) continue;
            double t = p.t(); int x = (int) p.x, y = (int) p.y; int sz = Math.max(1, (int) Math.round(p.size));
            switch (p.type) {
                case SPARK -> { g.setColor(rgb(p.rgb, (int) (255 * (1 - t * t)))); g.setStroke(new BasicStroke(2f)); g.drawLine(x, y, (int) (x - p.vx * 1.3), (int) (y - p.vy * 1.3)); g.setStroke(new BasicStroke(1f)); }
                case SMOKE, STEAM -> { g.setColor(rgb(p.rgb, (int) ((p.type == Particle.Type.STEAM ? 110 : 120) * (1 - t)))); g.fillOval(x - sz, y - sz, sz * 2, sz * 2); }
                case FIRE -> { int col = t < 0.35 ? 0xFFE070 : t < 0.7 ? p.rgb : 0x8A2A18; g.setColor(rgb(col, (int) (230 * (1 - t * 0.7)))); g.fillOval(x - sz, y - sz, sz * 2, sz * 2); }
                case DEBRIS -> { g.setColor(rgb(p.rgb, (int) (255 * (1 - t * t)))); g.fillRect(x - sz / 2, y - sz / 2, sz, sz); }
                case SHELL -> { g.setColor(rgb(p.rgb, (int) (255 * (1 - t)))); g.fillRect(x, y, 3, 2); }
                case RING -> { g.setColor(rgb(p.rgb, (int) (200 * (1 - t)))); g.setStroke(new BasicStroke(3f)); g.drawOval((int) (x - p.size), (int) (y - p.size), (int) (p.size * 2), (int) (p.size * 2)); g.setStroke(new BasicStroke(1f)); }
                case FLASH -> { g.setColor(rgb(p.rgb, 255)); g.fillOval(x - sz / 2, y - sz / 2, sz, sz); g.setColor(c(255, 255, 255)); g.fillOval(x - sz / 4, y - sz / 4, Math.max(2, sz / 2), Math.max(2, sz / 2)); }
                case EMBER -> { g.setColor(rgb(p.rgb, (int) (255 * (1 - t)))); g.fillRect(x, y, 2, 2); }
            }
        }
    }

    private void drawLights(Graphics2D g, MundoJuego w) {
        for (MundoJuego.Glow gl : w.glows) {
            if (!vis(gl.x - gl.r, gl.y - gl.r, gl.r * 2, gl.r * 2)) continue;
            float a = gl.life / (float) gl.max; Composite oc = g.getComposite(); g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, a * 1.2f)));
            Background.drawGlow(g, gl.rgb, (int) ((int) (gl.x - gl.r)), (int) ((int) (gl.y - gl.r)), (int) ((int) (gl.r * 2)), (int) ((int) (gl.r * 2))); g.setComposite(oc);
        }
    }

    // ---------------------------------------------------------------- decorado
    private void drawDecor(Graphics2D g, Decor d) {
        int x = d.x, y = d.y, w = d.w, h = d.h; int v = d.variant;
        switch (d.type) {
            case ROOM -> {
                int x0 = Math.max(x, (int) vx0), x1 = Math.min(x + w, (int) vx1), y0 = Math.max(y, (int) vy0), y1 = Math.min(y + h, (int) vy1);
                boolean foundry = v >= 2; Color base = foundry ? c(46 + (v & 1) * 4, 33, 32) : c(34 + (v & 1) * 4, 39, 50), line = foundry ? c(32, 22, 22) : c(24, 28, 38);
                g.setColor(base); g.fillRect(x0, y0, x1 - x0, y1 - y0);
                g.setColor(line); for (int xx = x0 - (x0 % 90); xx < x1; xx += 90) g.fillRect(xx, y0, 3, y1 - y0);
                g.fillRect(x0, y + h / 3, x1 - x0, 3); g.fillRect(x0, y + h * 2 / 3, x1 - x0, 3);
                g.setColor(foundry ? c(60, 42, 38) : c(44, 50, 64)); g.fillRect(x0, y + h - 40, x1 - x0, 40);
                g.setColor(c(234, 190, 40, 120)); for (int xx = x0 - (x0 % 50); xx < x1; xx += 50) g.fillRect(xx, y + h - 14, 25, 6);
                if (foundry) for (int i = 0; i < 7; i++) { g.setColor(c(255, 110, 30, 6 + i * 6)); g.fillRect(x0, y + h - 140 + i * 20, x1 - x0, 20); }
            }
            case WINDOW -> {
                g.setColor(c(14, 14, 20)); g.fillRect(x - 5, y - 5, w + 10, h + 10);
                g.setColor(c(14, 22, 48)); g.fillRect(x, y, w, h / 2); g.setColor(c(30, 32, 54)); g.fillRect(x, y + h / 2, w, h / 4); g.setColor(c(62, 48, 56)); g.fillRect(x, y + h * 3 / 4, w, h - h * 3 / 4);
                java.util.Random r = new java.util.Random(x * 13L + y);
                g.setColor(c(255, 220, 140, 180)); for (int i = 0; i < 9; i++) g.fillRect(x + r.nextInt(w - 4), y + h / 2 + r.nextInt(h / 2 - 4), 2, 3);
                g.setColor(c(14, 14, 20)); g.fillRect(x + w / 2 - 2, y, 4, h); g.fillRect(x, y + h / 2 - 2, w, 4);
            }
            case COLUMN -> {
                Color c0 = v == 1 ? c(62, 42, 40) : c(52, 58, 72); g.setColor(c0); g.fillRect(x, y, w, h); g.setColor(c0.brighter()); g.fillRect(x, y, 3, h); g.setColor(c0.darker()); g.fillRect(x + w - 4, y, 4, h);
                g.setColor(c(30, 32, 40)); for (int yy = y + 40; yy < y + h; yy += 70) g.fillRect(x, yy, w, 4);
            }
            case LAMP -> {
                int col = v == 1 ? 0xFF9040 : v == 3 ? 0xB8D0FF : 0xFFE0A0;
                g.setColor(c(20, 20, 26)); g.fillRect(x + w / 2 - 2, y - 14, 4, 14); g.setColor(c(60, 64, 76)); g.fillRoundRect(x, y, w, 8, 6, 6);
                g.setColor(rgb(col, 255)); g.fillRect(x + 4, y + 7, w - 8, 3);
                Background.drawGlow(g, col, (int) (x - 90), (int) (y - 60), (int) (w + 180), 260);
            }
            case PIPE_H -> { g.setColor(c(24, 26, 34)); g.fillRect(x, y - 1, w, h + 2); g.setColor(v % 3 == 0 ? c(120, 70, 50) : c(70, 78, 92)); g.fillRect(x, y, w, h); g.setColor(c(150, 156, 170, 120)); g.fillRect(x, y + 2, w, 2);
                g.setColor(c(30, 32, 40)); for (int xx = x - (x % 220) + 220; xx < x + w; xx += 220) if (xx > vx0 - 20 && xx < vx1) g.fillRect(xx, y - 3, 8, h + 6); }
            case TANK -> {
                g.setColor(c(24, 26, 34)); g.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 24, 24); g.setColor(v == 0 ? c(96, 106, 126) : c(110, 80, 70)); g.fillRoundRect(x, y, w, h, 22, 22);
                g.setColor(c(255, 255, 255, 40)); g.fillRect(x + 10, y + 8, 12, h - 16); g.setColor(c(40, 44, 54)); g.fillRect(x, y + h / 3, w, 4); g.fillRect(x, y + h * 2 / 3, w, 4);
                g.setColor(c(236, 190, 40)); g.fillRect(x + w / 2 - 8, y + h / 2 - 8, 16, 16);
            }
            case CHIMNEY -> {
                int top = w * 3 / 4; Path2D p = new Path2D.Double(); p.moveTo(x, y + h); p.lineTo(x + (w - top) / 2.0, y); p.lineTo(x + (w + top) / 2.0, y); p.lineTo(x + w, y + h); p.closePath();
                g.setColor(c(52, 40, 40)); g.fill(p); g.setColor(c(90, 66, 60)); g.fillRect(x + w / 6, y, 8, h);
                g.setColor(c(176, 40, 32)); for (int i = 0; i < 3; i++) g.fillRect(x + (w - top) / 2 - 2 + i * 2, y + 20 + i * 90, top + 4 - i * 4, 22);
                g.setColor(c(24, 18, 20)); g.fillRect(x + (w - top) / 2, y - 4, top, 8);
                if (vis(x, y - 200, w, 200)) { g.setColor(c(80, 76, 80, 90)); for (int i = 0; i < 4; i++) g.fillOval(x + w / 2 - 30 + (int) (Math.sin(T * 0.02 + i) * 14), y - 24 - i * 34, 60 + i * 12, 40); }
            }
            case SIGN -> {
                g.setColor(c(14, 14, 18)); g.fillRoundRect(x - 3, y - 3, w + 6, h + 6, 8, 8); g.setColor(c(236, 190, 40)); g.fillRoundRect(x, y, w, h, 6, 6); g.setColor(c(20, 20, 24)); g.fillRoundRect(x + 3, y + 3, w - 6, h - 6, 4, 4);
                Font f = new Font(Font.SANS_SERIF, Font.BOLD, 15); g.setFont(f); g.setColor(c(255, 226, 120)); FontMetrics fm = g.getFontMetrics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                if (d.text != null) g.drawString(d.text, x + (w - fm.stringWidth(d.text)) / 2, y + h / 2 + 5);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
                g.setColor(c(40, 44, 54)); g.fillRect(x + 10, y - 20, 4, 18); g.fillRect(x + w - 14, y - 20, 4, 18);
            }
            case VENT -> {
                if (v == 9) { g.setColor(c(20, 20, 26)); g.fillRect(x, y, w, h); g.setColor(c(100, 108, 124)); g.fillRect(x + 2, y + 2, w - 4, h - 4); g.setColor(c(30, 32, 40)); for (int xx = x + 6; xx < x + w - 4; xx += 7) g.fillRect(xx, y + 4, 3, h - 8); return; }
                g.setColor(c(24, 26, 34)); g.fillRect(x, y, w, h); g.setColor(c(58, 64, 78)); g.fillRect(x + 2, y + 2, w - 4, h - 4); g.setColor(c(24, 26, 34)); for (int yy = y + 7; yy < y + h - 4; yy += 8) g.fillRect(x + 5, yy, w - 10, 3);
            }
            case GEAR -> {
                AffineTransform old = g.getTransform(); double cx = x + w / 2.0, cy = y + h / 2.0; g.rotate(T * 0.006 * (v % 2 == 0 ? 1 : -1), cx, cy);
                g.setColor(c(30, 26, 28)); g.fillOval(x + 10, y + 10, w - 20, h - 20); for (int i = 0; i < 12; i++) { g.rotate(Math.PI / 6, cx, cy); g.fillRect((int) cx - 8, y, 16, 22); }
                g.setColor(c(46, 36, 34)); g.fillOval(x + 28, y + 28, w - 56, h - 56); g.setColor(c(30, 26, 28)); g.fillOval((int) cx - 12, (int) cy - 12, 24, 24); g.setTransform(old);
            }
            case LAVAFALL -> { }
            case CRANE -> {
                g.setColor(c(28, 30, 38)); g.fillRect(x, y, w, 14); g.setColor(c(40, 44, 56)); for (int xx = x; xx < x + w; xx += 36) { g.drawLine(xx, y + 14, xx + 18, y + h * 0 + 44); g.drawLine(xx + 36, y + 14, xx + 18, y + 44); }
                g.fillRect(x, y + 44, w, 6); int hx = x + (int) (w * (0.3 + 0.25 * Math.sin(T * 0.004 + v))); g.setColor(c(30, 32, 40)); g.fillRect(hx, y + 14, 2, h - 20); g.fillRect(hx - 10, y + h - 10, 22, 10);
                g.setColor(c(236, 190, 40)); g.fillRect(x + w - 18, y - 30, 18, 44);
            }
            case RAIL -> {
                g.setColor(c(18, 18, 24, v == 3 ? 200 : 255)); int x0 = Math.max(x, (int) vx0 - 20), x1 = Math.min(x + w, (int) vx1 + 20);
                g.fillRect(x0, y, x1 - x0, 4); g.fillRect(x0, y + h / 2, x1 - x0, 3);
                for (int xx = x0 - (x0 % 60); xx < x1; xx += 60) g.fillRect(xx, y, 4, h);
            }
            case PILE -> { g.setColor(c(30, 28, 34)); java.util.Random r = new java.util.Random(x + y); for (int i = 0; i < 12; i++) { int bw = 30 + r.nextInt(50), bh = 24 + r.nextInt(40); g.fillRect(x + r.nextInt(Math.max(1, w - bw)), y + h - bh - r.nextInt(h / 2), bw, bh); } }
            case HELIPAD -> { g.setColor(c(50, 56, 66)); g.fillRect(x, y, w, h); g.setColor(c(236, 190, 40)); for (int xx = x; xx < x + w; xx += 24) g.fillRect(xx, y + 2, 12, 3);
                g.setColor(c(236, 236, 240)); g.fillRect(x + w / 2 - 22, y - 1, 5, 3); }
            default -> { }
        }
    }
}
