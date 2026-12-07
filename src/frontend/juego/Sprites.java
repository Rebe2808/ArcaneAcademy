package frontend.juego;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Fábrica de sprites pixel-art procedurales. Un único "esqueleto" humanoide (piernas con rodilla, torso, brazos,
 * cabeza, arma orientable) genera todos los personajes con paletas y equipo distintos. Los cuadros se dibujan una
 * vez a 1:1 con contorno oscuro y se guardan en caché por (aspecto, animación, cuadro, ángulo de apuntado).
 */
public final class Sprites {
    public static final int CW = 100, CH = 90, AX = 50, AY = 82;      // lienzo y ancla (pies, centro)
    static final Color OUT = new Color(16, 14, 22);

    public enum Anim { IDLE, RUN, JUMP, FALL, CLIMB, HURT, MELEE, CROUCH }
    public enum Held { NONE, RIFLE, SMG, SHOTGUN, MINIGUN, SNIPER, BOMB }
    public enum Head { BANDANA, HELMET, HEAVY, GOGGLES, HOOD, WRAP }

    /** Aspecto de un personaje: paleta + equipo. */
    public static final class Look {
        private static int counter;
        final int id = counter++;
        Color skin = new Color(226, 172, 128), shirt, shirtDark, vest, pants, pantsDark, boots = new Color(36, 32, 36),
                belt = new Color(70, 50, 30), accent, metal = new Color(70, 76, 88), wood = new Color(110, 72, 44);
        Head head = Head.HELMET; double s = 1; int vestStyle;
        Look palette(int shirt, int vest, int pants, int accent) {
            this.shirt = new Color(shirt); this.shirtDark = this.shirt.darker(); this.vest = new Color(vest);
            this.pants = new Color(pants); this.pantsDark = this.pants.darker(); this.accent = new Color(accent); return this;
        }
    }

    public static final Look PLAYER = new Look().palette(0x3a4a34, 0x2c3138, 0x4f5c3a, 0xd8332f);
    public static final Look GRUNT = new Look().palette(0x56667d, 0x3a4658, 0x3c4658, 0xe0c24a);
    public static final Look HEAVY = new Look().palette(0x59505a, 0x7a3b30, 0x3a3640, 0xf0a020);
    public static final Look BOMBER = new Look().palette(0x8a5a30, 0x5c3a22, 0x4a4234, 0xf07a20);
    public static final Look SNIPER = new Look().palette(0x3e5236, 0x2c3c2a, 0x34442c, 0xd04040);
    public static final Look KAMIKAZE = new Look().palette(0xb8b0a0, 0x7a2a22, 0x504a44, 0xff3030);
    static {
        PLAYER.head = Head.BANDANA; PLAYER.vestStyle = 1; PLAYER.skin = new Color(222, 168, 122);
        GRUNT.head = Head.HELMET; GRUNT.vestStyle = 1;
        HEAVY.head = Head.HEAVY; HEAVY.s = 1.22; HEAVY.vestStyle = 2; HEAVY.skin = new Color(190, 140, 110);
        BOMBER.head = Head.GOGGLES; BOMBER.vestStyle = 4; BOMBER.skin = new Color(206, 150, 108);
        SNIPER.head = Head.HOOD; SNIPER.vestStyle = 1;
        KAMIKAZE.head = Head.WRAP; KAMIKAZE.vestStyle = 3; KAMIKAZE.skin = new Color(176, 128, 96);
    }

    private static final Map<Long, BufferedImage> CACHE = new HashMap<>();

    // ------------------------------------------------------------------ API pública

    /** Cuadro de animación. {@code aim} es el ángulo de apuntado relativo a "mirar a la derecha". */
    public static BufferedImage frame(Look look, Anim anim, int frame, double aim, Held held) {
        int aq = (int) Math.round(Math.max(-1.7, Math.min(1.7, aim)) / 0.12);
        long key = ((long) look.id << 40) | ((long) anim.ordinal() << 32) | ((long) (frame & 0xff) << 24) | ((long) (aq + 64) << 8) | held.ordinal();
        BufferedImage img = CACHE.get(key);
        if (img == null) {
            img = new BufferedImage(CW, CH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            for (int pass = 0; pass < 2; pass++) draw(g, pass, look, anim, frame, aq * 0.12, held);
            g.dispose();
            CACHE.put(key, img);
        }
        return img;
    }
    public static int frameCount(Anim a) {
        return switch (a) { case RUN -> 8; case IDLE -> 2; case CLIMB -> 4; case MELEE -> 3; default -> 1; };
    }
    /** Longitud efectiva del arma desde la mano, para colocar el cañón. */
    public static double gunLength(Held h, double s) {
        double l = switch (h) { case RIFLE -> 19; case SMG -> 15; case SHOTGUN -> 21; case MINIGUN -> 27; case SNIPER -> 31; case BOMB -> 4; default -> 0; };
        return l * s;
    }
    /** Posición del hombro respecto al ancla (pies), mirando a la derecha. */
    public static double[] shoulder(Look look) { return new double[]{3 * look.s, -32 * look.s}; }
    /** Posición de la boca del cañón respecto al ancla (pies) mirando a la derecha; aim en radianes locales. */
    public static double[] muzzle(Look look, Held held, double aim) {
        double[] sh = shoulder(look);
        double hx = sh[0] + Math.cos(aim) * 7 * look.s, hy = sh[1] + Math.sin(aim) * 7 * look.s;
        double len = gunLength(held, look.s);
        return new double[]{hx + Math.cos(aim) * len, hy + Math.sin(aim) * len + 1};
    }

    // ------------------------------------------------------------------ primitivas con contorno en dos pasadas

    private static void seg(Graphics2D g, int pass, double x1, double y1, double x2, double y2, double w, Color c) {
        g.setColor(pass == 0 ? OUT : c);
        g.setStroke(new BasicStroke((float) (pass == 0 ? w + 2 : w), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }
    private static void box(Graphics2D g, int pass, double x, double y, double w, double h, Color c) {
        if (pass == 0) { g.setColor(OUT); g.fill(new Rectangle2D.Double(x - 1, y - 1, w + 2, h + 2)); }
        else { g.setColor(c); g.fill(new Rectangle2D.Double(x, y, w, h)); }
    }
    private static void ell(Graphics2D g, int pass, double cx, double cy, double rx, double ry, Color c) {
        if (pass == 0) { g.setColor(OUT); g.fill(new Ellipse2D.Double(cx - rx - 1, cy - ry - 1, rx * 2 + 2, ry * 2 + 2)); }
        else { g.setColor(c); g.fill(new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2)); }
    }
    private static Color shade(Color c, double f) {
        return new Color(Math.min(255, (int) (c.getRed() * f)), Math.min(255, (int) (c.getGreen() * f)), Math.min(255, (int) (c.getBlue() * f)));
    }

    // ------------------------------------------------------------------ pose de piernas

    /** Ángulos {muslo, pantorrilla} (0 = vertical hacia abajo, positivo = hacia delante). */
    private static double[] leg(Anim a, int frame, int which) {
        switch (a) {
            case RUN: {
                double ph = frame / 8.0 * Math.PI * 2 + which * Math.PI;
                double thigh = 0.95 * Math.sin(ph);
                double flex = 1.35 * Math.max(0, Math.cos(ph));
                return new double[]{thigh, thigh - flex};
            }
            case JUMP: return which == 0 ? new double[]{0.75, -0.25} : new double[]{-0.35, -1.15};
            case FALL: return which == 0 ? new double[]{0.45, 0.15} : new double[]{-0.30, -0.10};
            case CLIMB: {
                boolean up = ((frame + which) & 1) == 0;
                int ph = (frame + which * 2) % 4;
                return ph < 2 ? new double[]{1.15, -0.1} : new double[]{0.05, 0.0};
            }
            case HURT: return which == 0 ? new double[]{0.35, 0.1} : new double[]{-0.45, -0.2};
            case MELEE: return which == 0 ? new double[]{0.7, 0.5} : new double[]{-0.55, -0.55};
            case CROUCH: return which == 0 ? new double[]{1.1, -0.9} : new double[]{0.6, -1.3};
            default: return which == 0 ? new double[]{0.08, 0.0} : new double[]{-0.1, -0.05};
        }
    }

    // ------------------------------------------------------------------ dibujo del humanoide

    private static void draw(Graphics2D g, int pass, Look L, Anim anim, int frame, double aim, Held held) {
        final double s = L.s;
        final double L1 = 10 * s, L2 = 10 * s;
        double[] lA = leg(anim, frame, 0), lB = leg(anim, frame, 1);   // A = pierna delantera, B = trasera
        double extA = L1 * Math.cos(lA[0]) + L2 * Math.cos(lA[1]);
        double extB = L1 * Math.cos(lB[0]) + L2 * Math.cos(lB[1]);
        double hipY, hipX = AX;
        boolean air = anim == Anim.JUMP || anim == Anim.FALL || anim == Anim.HURT;
        if (anim == Anim.CLIMB) {
            hipY = AY - 20 * s + ((frame & 1) == 0 ? 0 : 1);
        } else if (air) {
            hipY = AY - Math.max(extA, extB) - (anim == Anim.JUMP ? 2 : 0);
        } else {
            hipY = AY - Math.max(extA, extB);
        }
        double lean = switch (anim) { case RUN -> 3.0; case MELEE -> 3 + frame; case HURT -> -3.5; case JUMP -> 1.5; case FALL -> 0.5; case CROUCH -> 4; default -> 0.5; };
        double breath = anim == Anim.IDLE && frame == 1 ? 1 : 0;
        double torsoLen = 15 * s;
        double nx = hipX + lean * s, ny = hipY - torsoLen + (anim == Anim.CROUCH ? 2 : 0) + breath * 0.0;
        double hx = nx + 1.5 * s + lean * 0.15, hy = ny - 6.5 * s + breath * 0.6;
        double sx = nx, sy = ny + 3 * s;                     // hombro

        // pierna trasera
        drawLeg(g, pass, hipX - 1, hipY, lB, L1, L2, L.pantsDark, shade(L.boots, 0.8), s);
        // brazo trasero (colgando o hacia el agarre del arma)
        double ax = Math.cos(aim), ay = Math.sin(aim);
        double hand1x = sx + ax * 7 * s, hand1y = sy + ay * 7 * s;           // mano del arma
        boolean armed = held != Held.NONE && held != Held.BOMB && anim != Anim.MELEE;
        if (armed) {
            double gl = gunLength(held, s);
            double gx = hand1x + ax * gl * 0.42, gy = hand1y + ay * gl * 0.42;
            seg(g, pass, sx - 1, sy, gx, gy, 3.2 * s, L.shirtDark);
        } else if (anim == Anim.CLIMB) {
            double up = ((frame & 1) == 0) ? -14 : -8;
            seg(g, pass, sx - 1, sy, sx + 4, sy + up, 3.2 * s, L.shirtDark);
        } else if (anim == Anim.RUN) {
            double sw = Math.sin(frame / 8.0 * Math.PI * 2);
            seg(g, pass, sx - 1, sy, sx - 1 - sw * 7, sy + 11 * s, 3.2 * s, L.shirtDark);
        } else if (anim == Anim.JUMP || anim == Anim.HURT) {
            seg(g, pass, sx - 1, sy, sx - 9, sy - (anim == Anim.JUMP ? 9 : 2), 3.2 * s, L.shirtDark);
        } else {
            seg(g, pass, sx - 1, sy, sx - 2, sy + 11 * s, 3.2 * s, L.shirtDark);
        }
        // torso
        seg(g, pass, hipX, hipY, nx, ny, 9.5 * s, L.shirt);
        switch (L.vestStyle) {
            case 1 -> { seg(g, pass, hipX + 0.5, hipY - 2, nx + 0.5, ny + 1, 7 * s, L.vest); box(g, pass, hipX + 1, hipY - 8 * s, 4 * s, 3 * s, shade(L.vest, 1.4)); }
            case 2 -> { seg(g, pass, hipX + 0.5, hipY - 2, nx + 0.5, ny + 1, 11 * s, L.vest); box(g, pass, nx - 4 * s, ny + 3, 9 * s, 3, L.accent); }
            case 3 -> { for (int i = 0; i < 3; i++) box(g, pass, hipX - 4 + i * 3.2, hipY - 12 * s, 2.4, 9 * s, L.accent); box(g, pass, hipX - 5, hipY - 7 * s, 10, 2, L.belt); }
            case 4 -> { seg(g, pass, nx - 4, ny + 1, hipX + 4, hipY - 3, 2.2, L.belt); ell(g, pass, hipX + 3, hipY - 4, 2.2, 2.2, new Color(30, 30, 34)); }
            default -> { }
        }
        box(g, pass, hipX - 4.5 * s, hipY - 3.5, 9 * s, 3, L.belt);
        // mochila trasera de los pesados / francotirador
        if (L.head == Head.HEAVY) box(g, pass, hipX - 9 * s, ny + 1, 5, 11 * s, new Color(60, 60, 66));
        if (L.head == Head.HOOD) box(g, pass, hipX - 8, ny + 2, 4, 9, new Color(50, 66, 46));
        // pierna delantera
        drawLeg(g, pass, hipX + 1, hipY, lA, L1, L2, L.pants, L.boots, s);
        // cabeza
        drawHead(g, pass, L, hx, hy, anim, frame);
        // brazo con arma
        if (anim == Anim.MELEE) {
            double ext = frame == 0 ? -5 : frame == 1 ? 15 : 8;
            double fy = sy + (frame == 1 ? 0 : 2);
            seg(g, pass, sx, sy, sx + ext * s, fy, 3.6 * s, L.shirt);
            ell(g, pass, sx + (ext + 1) * s, fy, 3.2 * s, 3.2 * s, L.skin);
        } else if (held == Held.BOMB) {
            double a2 = Math.min(aim, -0.9);
            double bx = sx + Math.cos(a2) * 9 * s, by = sy + Math.sin(a2) * 9 * s;
            seg(g, pass, sx, sy, bx, by, 3.6 * s, L.shirt);
            ell(g, pass, bx, by - 3, 4.2, 4.2, new Color(34, 34, 40));
            if (pass == 1) { g.setColor(new Color(255, 190, 60)); g.fill(new Rectangle2D.Double(bx + 1, by - 8, 2, 2)); }
        } else if (armed) {
            seg(g, pass, sx, sy, hand1x, hand1y, 3.8 * s, L.shirt);
            AffineTransform old = g.getTransform();
            g.translate(hand1x, hand1y); g.rotate(aim);
            drawGun(g, pass, held, L);
            g.setTransform(old);
            ell(g, pass, hand1x, hand1y, 2.2 * s, 2.2 * s, L.skin);
        } else if (anim == Anim.CLIMB) {
            double up = ((frame & 1) == 0) ? -8 : -14;
            seg(g, pass, sx, sy, sx + 4, sy + up, 3.6 * s, L.shirt);
        } else if (anim == Anim.RUN) {
            double sw = Math.sin(frame / 8.0 * Math.PI * 2);
            seg(g, pass, sx, sy, sx + sw * 7 + 1, sy + 11 * s, 3.6 * s, L.shirt);
            ell(g, pass, sx + sw * 7 + 1, sy + 11 * s, 2, 2, L.skin);
        } else if (anim == Anim.JUMP || anim == Anim.HURT) {
            seg(g, pass, sx, sy, sx + 10, sy - (anim == Anim.JUMP ? 10 : 6), 3.6 * s, L.shirt);
        } else {
            seg(g, pass, sx, sy, sx + 2, sy + 11 * s, 3.6 * s, L.shirt);
            ell(g, pass, sx + 2, sy + 11 * s, 2, 2, L.skin);
        }
    }

    private static void drawLeg(Graphics2D g, int pass, double hx, double hy, double[] a, double l1, double l2, Color pants, Color boot, double s) {
        double kx = hx + Math.sin(a[0]) * l1, ky = hy + Math.cos(a[0]) * l1;
        double fx = kx + Math.sin(a[1]) * l2, fy = ky + Math.cos(a[1]) * l2;
        seg(g, pass, hx, hy, kx, ky, 4.6 * s, pants);
        seg(g, pass, kx, ky, fx, fy - 1, 4.2 * s, pants);
        box(g, pass, fx - 3 * s, fy - 3.5 * s, 8 * s, 4 * s, boot);
    }

    private static void drawHead(Graphics2D g, int pass, Look L, double hx, double hy, Anim anim, int frame) {
        double s = L.s;
        ell(g, pass, hx, hy, 5.6 * s, 6 * s, L.skin);
        if (pass == 0) {
            if (L.head == Head.HEAVY) ell(g, pass, hx, hy, 7 * s, 7 * s, L.shirt);
            if (L.head == Head.BANDANA) { seg(g, pass, hx - 5, hy - 3, hx - 12, hy - 2 + (frame % 2), 2.6, L.accent); }
            return;
        }
        switch (L.head) {
            case BANDANA -> {
                g.setColor(new Color(24, 20, 20)); g.fill(new Rectangle2D.Double(hx - 6, hy - 7, 12, 4));       // pelo
                g.setColor(L.accent); g.fill(new Rectangle2D.Double(hx - 6, hy - 4, 12, 3));                    // pañuelo
                double wave = (frame % 2) + (anim == Anim.RUN ? 2 : 0);
                seg(g, pass, hx - 5, hy - 3, hx - 12, hy - 2 + wave, 2.4, L.accent);
                seg(g, pass, hx - 5, hy - 2.5, hx - 11, hy + 1 + wave, 2.0, shade(L.accent, 0.8));
                g.setColor(new Color(14, 14, 18)); g.fill(new Rectangle2D.Double(hx + 0.5, hy - 1.2, 6, 2.4));   // gafas
                g.setColor(new Color(160, 210, 255)); g.fill(new Rectangle2D.Double(hx + 4, hy - 1.2, 1.2, 1));
                g.setColor(new Color(120, 70, 60)); g.fill(new Rectangle2D.Double(hx + 2, hy + 3, 3, 1));
            }
            case HELMET -> {
                g.setColor(L.vest); g.fill(new java.awt.geom.Arc2D.Double(hx - 7, hy - 9, 14, 13, 0, 180, java.awt.geom.Arc2D.PIE));
                g.setColor(shade(L.vest, 1.3)); g.fill(new Rectangle2D.Double(hx - 7, hy - 3, 14, 2));
                g.setColor(L.accent); g.fill(new Rectangle2D.Double(hx - 1, hy - 8, 2, 4));
                g.setColor(new Color(20, 20, 24)); g.fill(new Rectangle2D.Double(hx + 1, hy - 1.5, 5, 2));
                g.setColor(new Color(255, 80, 80)); g.fill(new Rectangle2D.Double(hx + 4.5, hy - 1.5, 1.4, 2));
            }
            case HEAVY -> {
                g.setColor(L.shirt); g.fill(new Ellipse2D.Double(hx - 6.8 * s, hy - 7 * s, 13.6 * s, 14 * s));
                g.setColor(shade(L.shirt, 1.25)); g.fill(new Rectangle2D.Double(hx - 6 * s, hy - 6 * s, 12 * s, 2));
                g.setColor(new Color(15, 12, 14)); g.fill(new Rectangle2D.Double(hx - 1, hy - 2.2, 8, 3.4));
                g.setColor(new Color(255, 60, 40)); g.fill(new Rectangle2D.Double(hx + 3, hy - 1.4, 3.4, 1.6));
                g.setColor(L.accent); g.fill(new Rectangle2D.Double(hx - 6 * s, hy + 2 * s, 12 * s, 2));
            }
            case GOGGLES -> {
                g.setColor(new Color(90, 56, 34)); g.fill(new java.awt.geom.Arc2D.Double(hx - 6.5, hy - 8, 13, 12, 0, 180, java.awt.geom.Arc2D.PIE));
                g.setColor(new Color(40, 36, 36)); g.fill(new Rectangle2D.Double(hx - 6, hy - 3, 12, 2));
                g.setColor(new Color(20, 20, 24)); g.fill(new Ellipse2D.Double(hx + 0.5, hy - 3.2, 6, 5));
                g.setColor(new Color(255, 200, 80)); g.fill(new Ellipse2D.Double(hx + 1.8, hy - 2, 3.4, 2.6));
                g.setColor(new Color(30, 24, 20)); g.fill(new Rectangle2D.Double(hx + 1, hy + 3, 5, 2));
            }
            case HOOD -> {
                g.setColor(L.vest); g.fill(new Ellipse2D.Double(hx - 7, hy - 7.5, 12, 14));
                g.setColor(shade(L.vest, 0.6)); g.fill(new Rectangle2D.Double(hx + 0, hy + 1, 7, 5));
                g.setColor(new Color(15, 15, 18)); g.fill(new Rectangle2D.Double(hx + 1.5, hy - 2.5, 5.5, 2.6));
                g.setColor(new Color(255, 70, 70)); g.fill(new Rectangle2D.Double(hx + 5, hy - 2, 1.6, 1.6));
            }
            case WRAP -> {
                g.setColor(L.shirt); g.fill(new Rectangle2D.Double(hx - 6, hy - 7, 12, 4));
                g.setColor(L.accent); g.fill(new Rectangle2D.Double(hx - 6, hy - 4, 12, 2.4));
                seg(g, pass, hx - 5, hy - 4, hx - 11, hy - 1 + (frame & 1), 2, L.accent);
                g.setColor(new Color(250, 250, 250)); g.fill(new Rectangle2D.Double(hx + 1.5, hy - 1.4, 3.6, 2.8));
                g.setColor(new Color(10, 10, 10)); g.fill(new Rectangle2D.Double(hx + 3.6, hy - 0.8, 1.6, 1.8));
                g.setColor(new Color(60, 30, 20)); g.fill(new Rectangle2D.Double(hx + 1, hy + 3, 4, 1.6));
            }
        }
    }

    /** Dibuja el arma en coordenadas locales: +x hacia delante, origen en la mano. */
    private static void drawGun(Graphics2D g, int pass, Held h, Look L) {
        Color gun = L.metal, dark = shade(L.metal, 0.6), wood = L.wood;
        switch (h) {
            case RIFLE -> {
                box(g, pass, -6, -1.5, 7, 4, wood); box(g, pass, 0, -2, 9, 4, gun);
                box(g, pass, 9, -1, 9, 2, dark); box(g, pass, 3, 2, 3, 5, dark); box(g, pass, 5, -3.5, 3, 1.5, dark);
            }
            case SMG -> {
                box(g, pass, -4, -1.5, 5, 3.5, wood); box(g, pass, 0, -2, 8, 4.5, gun);
                box(g, pass, 8, -1, 6, 2, dark); box(g, pass, 3, 2, 2.6, 7, dark);
            }
            case SHOTGUN -> {
                box(g, pass, -7, -1.5, 8, 4.5, wood); box(g, pass, 0, -2, 10, 3.6, gun);
                box(g, pass, 10, -1.6, 11, 3, dark); box(g, pass, 8, 1.4, 7, 2.8, wood);
            }
            case MINIGUN -> {
                box(g, pass, -5, -3, 9, 7, gun); box(g, pass, 4, -3.4, 6, 7.4, dark);
                box(g, pass, 10, -3, 17, 1.8, new Color(150, 150, 160)); box(g, pass, 10, -0.4, 17, 1.8, new Color(120, 120, 130)); box(g, pass, 10, 2.2, 17, 1.8, new Color(150, 150, 160));
                box(g, pass, -2, 4, 8, 6, new Color(110, 90, 40));
            }
            case SNIPER -> {
                box(g, pass, -8, -1.5, 9, 4, wood); box(g, pass, 0, -2, 10, 3.6, gun);
                box(g, pass, 10, -1, 21, 2, dark); box(g, pass, 4, -5.5, 9, 3, new Color(30, 30, 36));
                if (pass == 1) { g.setColor(new Color(255, 60, 60)); g.fill(new Rectangle2D.Double(12, -5, 1.6, 1.6)); }
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ pequeños sprites de objetos (dibujo directo)

    public static void drawBombSprite(Graphics2D g, double x, double y, double rot, boolean player, int fuse, int tick) {
        AffineTransform old = g.getTransform();
        g.translate(x, y); g.rotate(rot);
        g.setColor(OUT); g.fill(new Ellipse2D.Double(-6.5, -6.5, 13, 13));
        g.setColor(player ? new Color(60, 90, 60) : new Color(44, 44, 52)); g.fill(new Ellipse2D.Double(-5.5, -5.5, 11, 11));
        g.setColor(player ? new Color(110, 150, 100) : new Color(90, 90, 104)); g.fill(new Rectangle2D.Double(-3.5, -4, 2.5, 2.5));
        g.setColor(OUT); g.fill(new Rectangle2D.Double(-1.5, -9, 3, 4));
        boolean blink = fuse < 40 ? (tick / 3) % 2 == 0 : (tick / 8) % 2 == 0;
        g.setColor(blink ? new Color(255, 80, 50) : new Color(255, 200, 90)); g.fill(new Rectangle2D.Double(-1, -10, 2, 2));
        g.setTransform(old);
    }

    private Sprites() { }
}
