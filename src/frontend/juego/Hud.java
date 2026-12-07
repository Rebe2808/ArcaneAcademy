package frontend.juego;

import java.awt.*;
import java.awt.geom.Path2D;

/** Interfaz: salud, vidas, arma, granadas, minimapa vertical de la torre, barra del jefe, carteles y pantallas finales. */
final class Hud {
    private static final Font F_BIG = new Font(Font.SANS_SERIF, Font.BOLD, 44), F_MED = new Font(Font.SANS_SERIF, Font.BOLD, 20),
            F_SM = new Font(Font.SANS_SERIF, Font.BOLD, 14), F_XS = new Font(Font.SANS_SERIF, Font.PLAIN, 13);

    static void text(Graphics2D g, String s, int x, int y, Font f, Color c, boolean center) {
        g.setFont(f); FontMetrics m = g.getFontMetrics(); int w = m.stringWidth(s); int tx = center ? x - w / 2 : x;
        g.setColor(new Color(0, 0, 0, 170)); g.drawString(s, tx + 2, y + 2); g.setColor(c); g.drawString(s, tx, y);
    }

    static void draw(Graphics2D g, MundoJuego w, int pw, int ph) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Player p = w.player; double u = Math.max(0.8, Math.min(1.6, ph / 720.0));
        g.scale(u, u); int sw = (int) (pw / u), sh = (int) (ph / u);

        // --- panel superior izquierdo
        g.setColor(new Color(8, 10, 18, 170)); g.fillRoundRect(12, 12, 292, 96, 14, 14);
        g.setColor(new Color(255, 255, 255, 40)); g.drawRoundRect(12, 12, 292, 96, 14, 14);
        text(g, "SALUD", 24, 34, F_SM, new Color(200, 210, 225), false);
        int bx = 84, by = 20, bw = 206, bh = 18; double hp = p.hp / (double) Math.max(1, p.maxHp);
        g.setColor(new Color(30, 14, 16)); g.fillRoundRect(bx, by, bw, bh, 8, 8);
        Color hc = hp > 0.5 ? new Color(70, 220, 120) : hp > 0.25 ? new Color(240, 200, 60) : new Color(240, 70, 60);
        if (hp <= 0.25 && (w.time / 8) % 2 == 0) hc = new Color(255, 140, 120);
        g.setColor(hc); g.fillRoundRect(bx, by, (int) (bw * hp), bh, 8, 8);
        g.setColor(new Color(0, 0, 0, 90)); for (int i = 1; i < 10; i++) g.fillRect(bx + i * bw / 10, by, 2, bh);
        g.setColor(new Color(255, 255, 255, 120)); g.drawRoundRect(bx, by, bw, bh, 8, 8);
        // vidas
        text(g, "VIDAS", 24, 60, F_SM, new Color(200, 210, 225), false);
        for (int i = 0; i < Math.max(p.vidas(), 0); i++) heart(g, 84 + i * 24, 47, new Color(240, 70, 90));
        // arma y granadas
        text(g, p.weapon.label, 24, 88, F_SM, new Color(255, 225, 140), false);
        String am = p.weapon.infinite() ? "∞" : String.valueOf(Math.max(0, p.ammo)); text(g, am, 112, 88, F_SM, Color.WHITE, false);
        for (int i = 0; i < p.grenades; i++) { g.setColor(new Color(40, 44, 50)); g.fillOval(160 + i * 15, 76, 11, 11); g.setColor(new Color(110, 160, 110)); g.fillRect(163 + i * 15, 78, 3, 3); g.setColor(new Color(255, 190, 70)); g.fillRect(164 + i * 15, 73, 3, 3); }

        // --- puntuación
        g.setColor(new Color(8, 10, 18, 170)); g.fillRoundRect(sw - 232, 12, 220, 62, 14, 14);
        text(g, String.format("%07d", w.score()), sw - 22 - g.getFontMetrics(F_MED).stringWidth("0000000"), 38, F_MED, new Color(255, 230, 150), false);
        text(g, "BAJAS " + w.kills() + "/" + w.totalEnemies, sw - 222, 62, F_SM, new Color(210, 220, 235), false);
        int secs = w.time / 60; text(g, String.format("%d:%02d", secs / 60, secs % 60), sw - 70, 62, F_SM, new Color(210, 220, 235), false);

        minimap(g, w, sw, sh);

        // --- barra del jefe
        Boss b = w.boss;
        if (b != null && b.state != Boss.State.DORMANT) {
            int bwid = 560, x0 = sw / 2 - bwid / 2, y0 = sh - 56;
            g.setColor(new Color(8, 10, 18, 200)); g.fillRoundRect(x0 - 10, y0 - 26, bwid + 20, 56, 14, 14);
            text(g, "TITÁN-9", sw / 2, y0 - 6, F_SM, new Color(255, 190, 120), true);
            g.setColor(new Color(40, 14, 14)); g.fillRoundRect(x0, y0, bwid, 16, 8, 8);
            g.setColor(b.exposed && (w.time / 6) % 2 == 0 ? new Color(120, 230, 255) : new Color(230, 70, 50)); g.fillRoundRect(x0, y0, (int) (bwid * b.ratio()), 16, 8, 8);
            g.setColor(new Color(0, 0, 0, 120)); g.fillRect(x0 + bwid / 3, y0, 2, 16); g.fillRect(x0 + 2 * bwid / 3, y0, 2, 16);
            g.setColor(new Color(255, 255, 255, 130)); g.drawRoundRect(x0, y0, bwid, 16, 8, 8);
            if (b.exposed && b.state != Boss.State.DYING) text(g, "¡NÚCLEO EXPUESTO!", sw / 2, y0 + 28, F_SM, new Color(130, 235, 255), true);
        }

        // --- cartel central
        if (w.bannerTime > 0) {
            double a = Math.min(1, Math.min(w.bannerTime / 25.0, (240 - Math.min(240, w.bannerTime)) / 12.0 + 0.0)); if (w.bannerTime > 215) a = Math.min(1, (260 - w.bannerTime) / 20.0 + 0.0);
            a = Math.max(0, Math.min(1, Math.min(w.bannerTime / 25.0, 1.0)));
            Composite old = g.getComposite(); g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) a));
            g.setColor(new Color(0, 0, 0, 120)); g.fillRect(0, (int) (sh * 0.2) - 44, sw, 72);
            text(g, w.banner, sw / 2, (int) (sh * 0.2) + 8, F_BIG, new Color(255, 236, 190), true);
            g.setComposite(old);
        }
        if (w.hintTime > 0) {
            double a = Math.min(1, w.hintTime / 30.0); Composite old = g.getComposite(); g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) a));
            g.setFont(F_SM); int tw = g.getFontMetrics().stringWidth(w.hint);
            g.setColor(new Color(8, 10, 18, 205)); g.fillRoundRect(sw / 2 - tw / 2 - 18, sh - 128, tw + 36, 34, 14, 14);
            text(g, w.hint, sw / 2, sh - 105, F_SM, new Color(235, 240, 250), true);
            g.setComposite(old);
        }
        if (w.state == MundoJuego.State.GAME_OVER) { overlay(g, sw, sh, "MISIÓN FALLIDA", "ENTER · reintentar el nivel      ESC · salir", new Color(255, 90, 80)); resumenFinal(g, w, sw, sh, sh / 2 + 80); }
        else if (w.state == MundoJuego.State.VICTORY) victory(g, w, sw, sh);
        else if (w.paused) overlay(g, sw, sh, "PAUSA", "P · continuar      M · sonido      ESC · salir", new Color(255, 236, 190));
        g.scale(1 / u, 1 / u);
    }

    private static void overlay(Graphics2D g, int sw, int sh, String title, String sub, Color c) {
        g.setColor(new Color(0, 0, 0, 160)); g.fillRect(0, 0, sw, sh);
        text(g, title, sw / 2, sh / 2 - 10, F_BIG, c, true); text(g, sub, sw / 2, sh / 2 + 34, F_MED, new Color(220, 226, 238), true);
    }
    private static void victory(Graphics2D g, MundoJuego w, int sw, int sh) {
        int a = Math.min(190, w.victoryTimer * 4); g.setColor(new Color(0, 0, 0, a)); g.fillRect(0, 0, sw, sh);
        if (w.victoryTimer < 30) return;
        text(g, "¡TORRE CONQUISTADA!", sw / 2, sh / 2 - 90, F_BIG, new Color(150, 255, 190), true);
        int secs = w.time / 60;
        text(g, "Puntos: " + w.score(), sw / 2, sh / 2 - 36, F_MED, Color.WHITE, true);
        text(g, "Bajas: " + w.kills() + " / " + w.totalEnemies + "      Caídas: " + w.deaths() + "      Tiempo: " + String.format("%d:%02d", secs / 60, secs % 60), sw / 2, sh / 2 - 4, F_MED, Color.WHITE, true);
        if (w.victoryTimer > 90 && (w.time / 30 + w.victoryTimer / 30) % 2 == 0) text(g, "ENTER · continuar", sw / 2, sh / 2 + 56, F_MED, new Color(255, 236, 190), true);
        resumenFinal(g, w, sw, sh, sh / 2 + 100);
    }
    /** Bajas por tipo (HashMap de Partida) y los 5 mejores puntajes (arreglo ordenado, ranking.txt). */
    private static void resumenFinal(Graphics2D g, MundoJuego w, int sw, int sh, int y) {
        StringBuilder bajas = new StringBuilder();
        for (backend.TipoEnemigo t : backend.TipoEnemigo.values()) {
            int n = w.partida().getBajas(t);
            if (n > 0 && t != backend.TipoEnemigo.JEFE) bajas.append(t.getNombre()).append(" x").append(n).append("   ");
        }
        if (bajas.length() > 0) text(g, bajas.toString().trim(), sw / 2, y, F_SM, new Color(210, 225, 240), true);
        if (w.ranking == null) return;
        int pos = backend.GestorAlgoritmos.busquedaBinaria(w.ranking, w.score());          // busqueda binaria: arreglo ordenado
        text(g, "MEJORES PUNTAJES" + (pos >= 0 ? "   (tu puesto: " + (w.ranking.length - pos) + ")" : ""), sw / 2, y + 30, F_SM, new Color(255, 225, 120), true);
        for (int i = 0; i < Math.min(5, w.ranking.length); i++) {
            int v = w.ranking[w.ranking.length - 1 - i];
            text(g, (i + 1) + ".  " + String.format("%07d", v), sw / 2, y + 54 + i * 20, F_SM, v == w.score() ? new Color(150, 255, 190) : Color.WHITE, true);
        }
    }
    private static void heart(Graphics2D g, int x, int y, Color c) {
        g.setColor(Color.BLACK); g.fillOval(x - 1, y - 1, 12, 12); g.fillOval(x + 7, y - 1, 12, 12);
        g.setColor(c); g.fillOval(x, y, 10, 10); g.fillOval(x + 8, y, 10, 10);
        Path2D t = new Path2D.Double(); t.moveTo(x - 0.5, y + 6); t.lineTo(x + 18.5, y + 6); t.lineTo(x + 9, y + 18); t.closePath(); g.fill(t);
    }
    private static void minimap(Graphics2D g, MundoJuego w, int sw, int sh) {
        int mx = sw - 34, my = (int) (sh * 0.22), mh = (int) (sh * 0.5), mw = 14;
        g.setColor(new Color(8, 10, 18, 170)); g.fillRoundRect(mx - 8, my - 22, mw + 16, mh + 44, 12, 12);
        // piso a piso
        for (int t = 0; t <= 10; t++) {
            double f = (MundoJuego.WORLD_HEIGHT - LevelBuilder.Y(t)) / (double) (MundoJuego.WORLD_HEIGHT - LevelBuilder.Y(10) + 0.0);
            int yy = my + mh - (int) (mh * Math.min(1, f * 0.9 + 0.0));
            g.setColor(t >= 10 ? new Color(255, 120, 90) : t >= 7 ? new Color(120, 170, 220) : t >= 4 ? new Color(230, 130, 60) : new Color(150, 155, 170));
            g.fillRect(mx, yy, mw, 3);
        }
        for (Checkpoint c : w.checkpoints()) { double f = (MundoJuego.WORLD_HEIGHT - c.y()) / (MundoJuego.WORLD_HEIGHT - 800.0 + 0.0) * 0.9; int yy = my + mh - (int) (mh * f); g.setColor(c.activated() ? new Color(90, 255, 160) : new Color(130, 130, 140)); g.fillOval(mx - 6, yy - 3, 5, 5); }
        double f = (MundoJuego.WORLD_HEIGHT - w.player.cy()) / (MundoJuego.WORLD_HEIGHT - 800.0 + 0.0) * 0.9; int py = my + mh - (int) (mh * Math.max(0, Math.min(1, f)));
        g.setColor(new Color(90, 255, 160)); Path2D tri = new Path2D.Double(); tri.moveTo(mx + mw + 7, py); tri.lineTo(mx + mw + 1, py - 4); tri.lineTo(mx + mw + 1, py + 4); tri.closePath(); g.fill(tri);
        g.setColor(w.bossDefeated ? new Color(90, 255, 160) : new Color(255, 90, 70)); g.fillOval(mx + 2, my - 16, 10, 10);
        text(g, "☠", mx + 3, my - 7, F_XS, Color.WHITE, false);
    }
}
