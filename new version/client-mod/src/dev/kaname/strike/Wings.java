package dev.kaname.strike;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;

import static dev.kaname.strike.Kind.*;

/** Flügel. Ein Bild pro Flügel, das beim Schlagen gebogen wird. */
enum Wings implements Wearable {
    ANGEL("Engel", 1.25f, 0.10f, 0, 0) {
        void paint(Graphics2D g, float t) {
            feathers(g, 0xFFFFFF, 0xC9D6EA, 0x8FA3C4);
        }
    },
    DEMON("Dämon", 1.3f, 0.12f, 0, 0) {
        void paint(Graphics2D g, float t) {
            bat(g, 0x3A0A14, 0xB01E36, 0x14060A, 5, 0);
        }
    },
    BUTTERFLY("Falter", 1.15f, 0.22f, GLOW, 0) {
        void paint(Graphics2D g, float t) {
            lobe(g, 6, 118, 96, -28, 270, 0, 226, 112, 0x1C2F9E, 0x47C6FF, 0x0C1030, 0xEAF7FF);
            lobe(g, 6, 126, 170, 120, 236, 214, 120, 238, 0x5B1FA8, 0xE77BFF, 0x0C1030, 0xEAF7FF);
        }
    },
    PHOENIX("Phönix", 1.4f, 0.11f, GLOW, 0) {
        void paint(Graphics2D g, float t) {
            feathers(g, 0xFFE27A, 0xFF7A1F, 0xB3200F);
        }
    },
    CRYSTAL("Kristall", 1.3f, 0.08f, GLOW, 0) {
        void paint(Graphics2D g, float t) {
            shards(g, 0x25C7AE, 0xCDFFF6, 0xE9FFFB);
        }
    },
    RAVEN("Rabe", 1.35f, 0.11f, 0, 0) {
        void paint(Graphics2D g, float t) {
            feathers(g, 0x2C303B, 0x0B0C10, 0x59647A);
        }
    },
    FALLEN("Gefallener Engel", 1.45f, 0.09f, SPECIAL, 0xB040FF) {
        void paint(Graphics2D g, float t) {
            feathers(g, 0x3A2460, 0x0C0814, 0xA05CFF);
        }
    },
    ARCHDEMON("Erzdämon", 1.65f, 0.09f, SPECIAL, 0xFF3A1A) {
        void paint(Graphics2D g, float t) {
            bat(g, 0x070406, 0x7A0716, 0x050304, 6, 0xFF2A1A);
        }
    },
    BLOODMOON("Blutmond", 1.5f, 0.1f, GLOW | SPECIAL, 0xFF1030) {
        void paint(Graphics2D g, float t) {
            bat(g, 0x4A0210, 0xFF1838, 0x1A0006, 6, 0xFF9AA8);
        }
    },
    NIGHTDRAGON("Nachtdrache", 1.6f, 0.085f, SPECIAL, 0) {
        void paint(Graphics2D g, float t) {
            bat(g, 0x0A0E1E, 0x33308A, 0x05060C, 6, 0x7A6CFF);
        }
    },
    BONES("Knochen", 1.45f, 0.1f, SPECIAL, 0) {
        void paint(Graphics2D g, float t) {
            bones(g);
        }
    },
    HELLFIRE("Höllenfeuer", 1.55f, 0.1f, GLOW | SPECIAL | MOVING, 0xFFB040) {
        void paint(Graphics2D g, float t) {
            fire(g, t, new int[] {0x5A0808, 0xC42410, 0xFF7A1C, 0xFFE07A});
        }
    },
    SOULFIRE("Seelenfeuer", 1.55f, 0.1f, GLOW | SPECIAL | MOVING, 0xA060FF) {
        void paint(Graphics2D g, float t) {
            fire(g, t, new int[] {0x16052E, 0x4A1596, 0x9A4DFF, 0xE8CCFF});
        }
    },
    VOID("Leere", 1.5f, 0.08f, GLOW | SPECIAL, 0x8A3CFF) {
        void paint(Graphics2D g, float t) {
            shards(g, 0x14051F, 0x7A2BE0, 0xC79BFF);
        }
    },
    PIXEL_DEMON("Pixel-Dämon", 1.35f, 0.12f, PIXEL, 0) {
        void paint(Graphics2D g, float t) {
            bat(g, 0x2A0610, 0xC01C34, 0x0C0406, 5, 0);
        }
    },
    PIXEL_ANGEL("Pixel-Engel", 1.3f, 0.11f, PIXEL, 0) {
        void paint(Graphics2D g, float t) {
            feathers(g, 0xFFFFFF, 0xB8C8E4, 0x7F93B8);
        }
    },
    PIXEL_FIRE("Pixel-Inferno", 1.45f, 0.1f, PIXEL | GLOW | SPECIAL | MOVING, 0) {
        void paint(Graphics2D g, float t) {
            fire(g, t, new int[] {0x7A0C08, 0xE03A12, 0xFF9A20, 0xFFF0A0});
        }
    },
    SERAPH("Seraph", 1.5f, 0.08f, GLOW | SPECIAL, 0xFFE9A0) {
        void paint(Graphics2D g, float t) {
            layered(g, 0xFFFDF2, 0xF3D27A, 0xB88A2C);
        }
    },
    BLACKGOLD("Schwarzgold", 1.45f, 0.1f, SPECIAL, 0xFFC84A) {
        void paint(Graphics2D g, float t) {
            feathers(g, 0x3A3222, 0x0B0A0C, 0xFFC23C);
        }
    },
    BLOSSOM("Kirschblüte", 1.35f, 0.11f, 0, 0xFFB6D4) {
        void paint(Graphics2D g, float t) {
            feathers(g, 0xFFF0F6, 0xFF9CC4, 0xC2487E);
        }
    },
    BLOODDRAGON("Blutdrache", 1.6f, 0.085f, SPECIAL, 0xFF6A20) {
        void paint(Graphics2D g, float t) {
            dragon(g, 0x2A0508, 0xB3161C, 0x1A0406, 0xFF8A30);
        }
    },
    FROSTDRAGON("Frostdrache", 1.6f, 0.085f, GLOW | SPECIAL, 0xBFF0FF) {
        void paint(Graphics2D g, float t) {
            dragon(g, 0x0C2A4A, 0x67C8F2, 0x0A1C33, 0xE8FBFF);
        }
    },
    GOLDDRAGON("Golddrache", 1.6f, 0.085f, SPECIAL, 0xFFD870) {
        void paint(Graphics2D g, float t) {
            dragon(g, 0x4A2A06, 0xE8A92C, 0x2B1804, 0xFFF0B0);
        }
    },
    MECHA("Mecha", 1.45f, 0.06f, SPECIAL, 0) {
        void paint(Graphics2D g, float t) {
            mecha(g);
        }
    },
    NEON("Neon", 1.4f, 0.1f, GLOW, 0) {
        void paint(Graphics2D g, float t) {
            neon(g, 0xFF2E88, 0x36E0FF);
        }
    },
    NEBULA("Sternennebel", 1.5f, 0.09f, GLOW | SPECIAL, 0xE0D0FF) {
        void paint(Graphics2D g, float t) {
            nebula(g);
        }
    },
    THUNDER("Donnerschwingen", 1.55f, 0.1f, GLOW | SPECIAL | MOVING, 0x9FE8FF) {
        void paint(Graphics2D g, float t) {
            bolts(g, t, 0x35B8FF);
        }
    },
    SHADOW("Schattenrauch", 1.5f, 0.09f, SPECIAL | MOVING, 0x6A3AB0) {
        void paint(Graphics2D g, float t) {
            smoke(g, t);
        }
    },
    MOTH("Totenfalter", 1.25f, 0.18f, SPECIAL, 0) {
        void paint(Graphics2D g, float t) {
            lobe(g, 6, 118, 96, -28, 270, 0, 226, 112, 0x1A1210, 0x6B4A33, 0x0A0606, 0xE8D8B8);
            lobe(g, 6, 126, 170, 120, 236, 214, 120, 238, 0x140D0C, 0xA06A34, 0x0A0606, 0xE8D8B8);
            for (int[] e : new int[][] {{150, 62, 24}, {128, 176, 18}}) {
                g.setColor(new Color(0xF2E6C8));
                g.fill(new Ellipse2D.Double(e[0] - e[2], e[1] - e[2], e[2] * 2, e[2] * 2));
                g.setColor(new Color(0x9E1420));
                g.fill(new Ellipse2D.Double(e[0] - e[2] * .7, e[1] - e[2] * .7, e[2] * 1.4, e[2] * 1.4));
                g.setColor(new Color(0x0A0606));
                g.fill(new Ellipse2D.Double(e[0] - e[2] * .32, e[1] - e[2] * .32, e[2] * .64, e[2] * .64));
            }
        }
    },
    FAIRY("Fee", 1.2f, 0.26f, GLOW, 0xD8FFF0) {
        void paint(Graphics2D g, float t) {
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
            lobe(g, 6, 118, 60, 10, 250, -60, 236, 60, 0x7DF0D0, 0xE8D8FF, 0xFFFFFF, 0xFFFFFF);
            lobe(g, 6, 126, 120, 110, 200, 200, 130, 214, 0xB8A0FF, 0xD0FFF0, 0xFFFFFF, 0xFFFFFF);
            g.setComposite(old);
        }
    },
    SPIDER("Spinnenbeine", 1.5f, 0.07f, SPECIAL, 0) {
        void paint(Graphics2D g, float t) {
            legs(g);
        }
    },
    SCYTHES("Blutsensen", 1.5f, 0.09f, GLOW | SPECIAL, 0xFF2040) {
        void paint(Graphics2D g, float t) {
            scythes(g);
        }
    },
    COLDFIRE("Eisfeuer", 1.55f, 0.1f, GLOW | SPECIAL | MOVING, 0x90E8FF) {
        void paint(Graphics2D g, float t) {
            fire(g, t, new int[] {0x04204A, 0x0E63C4, 0x45C4FF, 0xE8FCFF});
        }
    },
    PHANTOM("Phantom", 1.5f, 0.1f, GLOW | SPECIAL, 0x7CFFB8) {
        void paint(Graphics2D g, float t) {
            bat(g, 0x04251C, 0x2BD98C, 0x04160F, 6, 0xC8FFE4);
        }
    },
    PIXEL_DRAGON("Pixel-Drache", 1.55f, 0.09f, PIXEL | SPECIAL, 0) {
        void paint(Graphics2D g, float t) {
            dragon(g, 0x10142C, 0x5A48D8, 0x080A16, 0xB4A8FF);
        }
    },
    PIXEL_ICE("Pixel-Frost", 1.45f, 0.1f, PIXEL | GLOW | MOVING, 0) {
        void paint(Graphics2D g, float t) {
            fire(g, t, new int[] {0x0A2A5A, 0x1F7AD8, 0x6AD4FF, 0xF0FDFF});
        }
    };

    private static final int STRIPS = 10, FRAMES = 12;
    final String id = name().toLowerCase(Locale.ROOT), label;
    final boolean special;
    private final float size, speed;
    private final int flags, embers;
    private final Frame[] frames;

    Wings(String label, float size, float speed, int flags, int embers) {
        this.label = label;
        this.size = size;
        this.speed = speed;
        this.flags = flags;
        this.embers = embers;
        special = (flags & Kind.SPECIAL) != 0;
        frames = new Frame[(flags & Kind.MOVING) != 0 ? 12 : 1];
    }

    /** Rechter Flügel auf 256x256, Ansatz am linken Rand. t läuft von 0 bis 1. */
    abstract void paint(Graphics2D g, float t);

    static Wings byId(String id) {
        for (Wings w : values()) if (w.id.equals(id)) return w;
        return null;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public boolean special() {
        return special;
    }

    /** Ein fertiges Bild mit seiner echten Größe. Einheiten wie beim Zeichnen, der Ansatz liegt bei 0,120. */
    static final class Frame {
        BufferedImage image;
        int texture;
        float x0, y0, x1, y1;
    }

    Frame frame() {
        int i = (int) (System.currentTimeMillis() / 75 % frames.length);
        Frame f = frames[i];
        if (f == null) {
            f = frames[i] = render(i / (float) frames.length);
            Cape.Uploaded t = new Cape.Uploaded(f.image, (flags & Kind.PIXEL) == 0);
            f.texture = t.getGlTextureId();
            f.image = null;
        }
        return f;
    }

    /** Malt auf eine große Fläche und schneidet danach genau auf das Motiv zu. So kann keine Spitze fehlen. */
    Frame render(float t) {
        final int left = 80, top = 150, size = 520;
        float s = frames.length > 1 ? 1f : 1.8f;
        BufferedImage big = new BufferedImage(Math.round(size * s), Math.round(size * s), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(s, s);
        g.translate(left, top);
        paint(g, t);
        g.dispose();
        int n = big.getWidth(), x0 = n, y0 = n, x1 = 0, y1 = 0;
        int[] data = big.getRGB(0, 0, n, n, null, 0, n);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) if (data[y * n + x] >>> 24 > 6) {
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            y0 = Math.min(y0, y);
            y1 = Math.max(y1, y);
        }
        x0 = Math.max(0, x0 - 2);
        y0 = Math.max(0, y0 - 2);
        x1 = Math.min(n, x1 + 3);
        y1 = Math.min(n, y1 + 3);
        Frame f = new Frame();
        f.image = new BufferedImage(x1 - x0, y1 - y0, BufferedImage.TYPE_INT_ARGB);
        f.image.createGraphics().drawImage(big, -x0, -y0, null);
        if ((flags & Kind.PIXEL) != 0) f.image = pixelate(f.image, 7.2f * s);
        f.x0 = x0 / s - left;
        f.x1 = x1 / s - left;
        f.y0 = y0 / s - top;
        f.y1 = y1 / s - top;
        return f;
    }

    /** Verkleinert auf ein grobes Raster mit harten Kanten und wenigen Farbstufen. */
    private static BufferedImage pixelate(BufferedImage src, float cell) {
        int nw = Math.max(1, Math.round(src.getWidth() / cell)), nh = Math.max(1, Math.round(src.getHeight() / cell));
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) {
            int ax = x * src.getWidth() / nw, bx = Math.max(ax + 1, (x + 1) * src.getWidth() / nw), ay = y * src.getHeight() / nh, by = Math.max(ay + 1, (y + 1) * src.getHeight() / nh);
            long r = 0, g = 0, b = 0, a = 0;
            for (int py = ay; py < by; py++) for (int px = ax; px < bx; px++) {
                int p = src.getRGB(px, py), al = p >>> 24;
                a += al;
                r += (p >> 16 & 255) * al;
                g += (p >> 8 & 255) * al;
                b += (p & 255) * al;
            }
            if (a < 100L * (bx - ax) * (by - ay)) continue;
            int q = 24;
            out.setRGB(x, y, 0xFF000000 | (int) Math.min(255, r / a / q * q + q / 2) << 16 | (int) Math.min(255, g / a / q * q + q / 2) << 8 | (int) Math.min(255, b / a / q * q + q / 2));
        }
        return out;
    }

    /** Passt den Flügel in ein Feld im Menü ein. */
    void thumb(float x, float y, float box) {
        Frame f = frame();
        float w = f.x1 - f.x0, h = f.y1 - f.y0, k = box / Math.max(w, h);
        Draw.texture(f.texture, x + (box - w * k) / 2, y + (box - h * k) / 2, w * k, h * k, 0, 0, 1, 1);
    }

    /* ---------- Pinsel ---------- */
    static double[][] tips(int fingers) {
        double[][] tips = new double[fingers][];
        for (int i = 0; i < fingers; i++) {
            double k = i / (double) (fingers - 1), a = Math.toRadians(-32 + k * 132), r = 158 - 40 * k + (i % 2) * 10;
            tips[i] = new double[] {108 + Math.cos(a) * r, 46 + Math.sin(a) * r * 1.18};
        }
        return tips;
    }

    /** Flughaut zwischen den Fingern, auf Wunsch mit ausgefranstem Rand. */
    static Path2D membrane(double[][] tips, boolean ragged) {
        Path2D p = new Path2D.Double();
        p.moveTo(4, 118);
        p.quadTo(56, 44, 108, 40);
        p.quadTo(150, -4, tips[0][0], tips[0][1]);
        for (int i = 1; i < tips.length; i++) {
            double[] a = tips[i - 1], b = tips[i];
            double mx = (a[0] + b[0]) / 2 - 30, my = (a[1] + b[1]) / 2 - 18;
            if (!ragged) {
                p.quadTo(mx, my, b[0], b[1]);
                continue;
            }
            for (int n = 1; n < 6; n++) {
                double q = n / 6.0, x = (1 - q) * (1 - q) * a[0] + 2 * q * (1 - q) * mx + q * q * b[0], y = (1 - q) * (1 - q) * a[1] + 2 * q * (1 - q) * my + q * q * b[1];
                p.lineTo(x + (n % 2 == 0 ? 7 : -5), y + (n % 2 == 0 ? 8 : -4));
            }
            p.lineTo(b[0], b[1]);
        }
        p.quadTo(44, 172, 4, 134);
        p.closePath();
        return p;
    }

    static void lobe(Graphics2D g, double x, double y, double ax, double ay, double bx, double by, double cx, double cy, int a, int b, int line, int dots) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y);
        p.curveTo(ax, ay, bx, by, cx, cy);
        p.quadTo((x + cx) / 2, (y + cy) / 2 + 22, x, y);
        g.setPaint(new GradientPaint((float) x, (float) y, new Color(b), (float) cx, (float) cy, new Color(a)));
        g.fill(p);
        Shape clip = g.getClip();
        g.clip(p);
        g.setColor(new Color(line));
        g.setStroke(new BasicStroke(3));
        for (int i = 0; i < 6; i++) g.draw(new QuadCurve2D.Double(x, y, (ax + x) / 2 + i * 20, (ay + y) / 2 + i * 10, ax + (cx - ax) * i / 4.0, ay + (cy - ay) * i / 4.0));
        g.setStroke(new BasicStroke(line == 0xFFFFFF ? 5 : 24));
        g.draw(p);
        g.setColor(new Color(dots));
        for (int i = 0; i < 9; i++) g.fill(new Ellipse2D.Double(ax + 40 + (cx - ax - 40) * i / 8.0 + Math.sin(i * 1.3) * 5, ay + 46 + (cy - ay - 46) * i / 8.0, 6, 6));
        g.setClip(clip);
    }

    /** Drei Flügelpaare übereinander. */
    static void layered(Graphics2D g, int light, int mid, int dark) {
        AffineTransform old = g.getTransform();
        g.translate(0, 34);
        g.rotate(Math.toRadians(38), 14, 116);
        g.scale(0.72, 0.72);
        feathers(g, mid, dark, 0x7A5410);
        g.setTransform(old);
        g.translate(0, 10);
        g.rotate(Math.toRadians(14), 14, 116);
        g.scale(0.88, 0.88);
        feathers(g, light, mid, dark);
        g.setTransform(old);
        g.rotate(Math.toRadians(-14), 14, 116);
        feathers(g, 0xFFFFFF, light, mid);
        g.setTransform(old);
    }

    /** Drachenflügel mit Schuppen, Stacheln und Krallen. */
    static void dragon(Graphics2D g, int inner, int outer, int bone, int edge) {
        bat(g, inner, outer, bone, 5, edge);
        double[][] tips = tips(5);
        Shape clip = g.getClip();
        g.clip(membrane(tips, true));
        Color e = new Color(edge);
        g.setColor(new Color(e.getRed(), e.getGreen(), e.getBlue(), 46));
        g.setStroke(new BasicStroke(1.5f));
        for (int row = 0; row < 24; row++) for (int col = 0; col < 22; col++) g.draw(new Arc2D.Double(col * 14 + row % 2 * 7 - 8, row * 11 - 30, 14, 14, 200, 140, Arc2D.OPEN));
        g.setClip(clip);
        // Stacheln auf dem Arm und am ersten Finger
        double[][] spine = {{26, 96, -118}, {44, 76, -112}, {64, 60, -104}, {84, 48, -98}, {132, 12, -76}, {162, -12, -70}, {194, -30, -64}};
        for (int i = 0; i < spine.length; i++) {
            double l = 24 - Math.abs(i - 3) * 2.2;
            spike(g, spine[i][0], spine[i][1], spine[i][2], l, 7, bone, edge);
        }
        for (int i = 0; i < tips.length; i++) spike(g, tips[i][0], tips[i][1], -32 + i * 33, 26, 7, 0xD8CFC4, 0xFFFFFF);
    }

    private static void spike(Graphics2D g, double x, double y, double degrees, double length, double width, int from, int to) {
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(Math.toRadians(degrees));
        Path2D p = new Path2D.Double();
        p.moveTo(-6, -width);
        p.quadTo(length * 0.5, -width * 0.5, length, width * 0.4);
        p.quadTo(length * 0.4, width * 0.8, -6, width);
        p.closePath();
        g.setPaint(new GradientPaint(0, 0, new Color(from), (float) length, 0, new Color(to)));
        g.fill(p);
        g.setTransform(old);
    }

    static void mecha(Graphics2D g) {
        double[][] plates = {{-56, 236, 30}, {-34, 232, 28}, {-12, 206, 26}, {11, 168, 24}, {35, 126, 21}, {60, 92, 18}};
        for (int i = plates.length - 1; i >= 0; i--) {
            AffineTransform old = g.getTransform();
            g.translate(26, 112 + i * 3);
            g.rotate(Math.toRadians(plates[i][0]));
            double l = plates[i][1], w = plates[i][2];
            Path2D p = new Path2D.Double();
            p.moveTo(14, -w * 0.3);
            p.lineTo(l * 0.32, -w * 0.72);
            p.lineTo(l * 0.86, -w * 0.5);
            p.lineTo(l, w * 0.18);
            p.lineTo(l * 0.8, w * 0.42);
            p.lineTo(14, w * 0.36);
            p.closePath();
            g.setPaint(new GradientPaint(0, (float) -w, new Color(0xC9D2DE), 0, (float) w * 0.6f, new Color(0x3A4456)));
            g.fill(p);
            g.setColor(new Color(0x141A24));
            g.setStroke(new BasicStroke(3));
            g.draw(p);
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Line2D.Double(l * 0.34, -w * 0.66, l * 0.4, w * 0.36));
            g.draw(new Line2D.Double(l * 0.66, -w * 0.55, l * 0.7, w * 0.36));
            g.setColor(new Color(0, 220, 255, 90));
            g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(l * 0.44, -w * 0.08, l * 0.84, -w * 0.02));
            g.setColor(new Color(0xC8FBFF));
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(l * 0.44, -w * 0.08, l * 0.84, -w * 0.02));
            g.setTransform(old);
        }
        for (int[] c : new int[][] {{26, 0x141A24}, {21, 0x8A96A8}, {13, 0x141A24}, {9, 0x36E0FF}, {4, 0xFFFFFF}}) {
            g.setColor(new Color(c[1]));
            g.fill(new Ellipse2D.Double(26 - c[0], 120 - c[0], c[0] * 2, c[0] * 2));
        }
    }

    /** Leuchtröhren: jede Feder als Umriss, innen weiß, außen farbiger Schein. */
    static void neon(Graphics2D g, int a, int b) {
        for (int i = 0; i < 9; i++) {
            double k = i / 8.0, len = 214 - 126 * k;
            AffineTransform old = g.getTransform();
            g.translate(16 + 70 * Math.pow(1 - k, 1.1), 114 - 50 * (1 - k));
            g.rotate(Math.toRadians(-38 + k * 122));
            len *= 0.82;
            Path2D p = new Path2D.Double();
            p.moveTo(0, 0);
            p.curveTo(len * 0.3, -15, len * 0.8, -13, len, 0);
            p.curveTo(len * 0.75, 12, len * 0.3, 12, 0, 0);
            Color c = new Color(Draw.mix(a, b, (float) k) & 0xFFFFFF);
            for (int w = 0; w < 4; w++) {
                g.setColor(w == 3 ? Color.WHITE : new Color(c.getRed(), c.getGreen(), c.getBlue(), new int[] {38, 90, 230}[w]));
                g.setStroke(new BasicStroke(new float[] {13, 8, 4.4f, 1.7f}[w], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(p);
            }
            g.setTransform(old);
        }
    }

    static void nebula(Graphics2D g) {
        double[][] tips = tips(6);
        Path2D p = membrane(tips, false);
        g.setPaint(new GradientPaint(10, 40, new Color(0x0B0A2A), 220, 220, new Color(0x240B42)));
        g.fill(p);
        Shape clip = g.getClip();
        g.clip(p);
        int[][] clouds = {{120, 20, 95, 0x7A3CFF}, {210, 60, 80, 0x2A9DFF}, {150, 130, 90, 0xFF4FA8}, {60, 120, 70, 0x3CE0E0}, {190, 170, 80, 0x8A4CFF}, {110, 200, 60, 0xFF8AC0}};
        for (int[] c : clouds) {
            Color k = new Color(c[3]);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(c[0], c[1]), c[2], new float[] {0, 1}, new Color[] {new Color(k.getRed(), k.getGreen(), k.getBlue(), 165), new Color(k.getRed(), k.getGreen(), k.getBlue(), 0)}));
            g.fill(new Ellipse2D.Double(c[0] - c[2], c[1] - c[2], c[2] * 2, c[2] * 2));
        }
        java.util.Random r = new java.util.Random(8);
        for (int i = 0; i < 190; i++) {
            double x = r.nextDouble() * 300, y = r.nextDouble() * 300 - 60, d = r.nextDouble() < 0.1 ? 3.4 : 0.8 + r.nextDouble() * 1.3;
            g.setColor(new Color(255, 255, 255, 130 + r.nextInt(125)));
            g.fill(new Ellipse2D.Double(x, y, d, d));
        }
        g.setClip(clip);
        for (int w = 0; w < 2; w++) {
            g.setColor(w == 0 ? new Color(150, 110, 255, 90) : new Color(0xE6DCFF));
            g.setStroke(new BasicStroke(w == 0 ? 8 : 2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(p);
            for (double[] t : tips) g.draw(new QuadCurve2D.Double(108, 40, (108 + t[0]) / 2 + 12, (40 + t[1]) / 2 - 10, t[0], t[1]));
        }
    }

    static void bolts(Graphics2D g, float t, int color) {
        int seed = Math.round(t * 12);
        Color c = new Color(color);
        g.setPaint(new GradientPaint(10, 110, new Color(c.getRed(), c.getGreen(), c.getBlue(), 120), 240, 60, new Color(c.getRed(), c.getGreen(), c.getBlue(), 18)));
        g.fill(membrane(tips(6), false));
        for (int i = 0; i < 8; i++) {
            java.util.Random r = new java.util.Random(i * 31 + (seed + i) / 3 * 7);
            double k = i / 7.0, a = Math.toRadians(-52 + k * 128), len = 226 - 110 * k, x = 12, y = 112 + k * 12;
            Path2D p = new Path2D.Double();
            p.moveTo(x, y);
            int n = 11;
            for (int q = 1; q <= n; q++) {
                double d = len * q / n, off = q == n ? 0 : (r.nextDouble() - 0.5) * 15, bend = a + Math.sin(q / (double) n * Math.PI) * -0.22;
                p.lineTo(x + Math.cos(bend) * d - Math.sin(bend) * off, y + Math.sin(bend) * d + Math.cos(bend) * off);
                if (q == 5 || q == 8) {
                    Point2D at = p.getCurrentPoint();
                    p.lineTo(at.getX() + Math.cos(a + 0.55) * 22, at.getY() + Math.sin(a + 0.55) * 22);
                    p.moveTo(at.getX(), at.getY());
                }
            }
            for (int w = 0; w < 3; w++) {
                g.setColor(w == 2 ? new Color(0xF2FDFF) : new Color(c.getRed(), c.getGreen(), c.getBlue(), w == 0 ? 60 : 190));
                g.setStroke(new BasicStroke(new float[] {13, 6, 2.2f}[w], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(p);
            }
        }
    }

    static void smoke(Graphics2D g, float t) {
        // Dunkle Flughaut als Kern, der Rauch löst sich an den Rändern
        Path2D wing = membrane(tips(6), true);
        g.setPaint(new GradientPaint(10, 60, new Color(8, 5, 14, 250), 230, 190, new Color(58, 24, 104, 215)));
        g.fill(wing);
        for (int w = 0; w < 2; w++) {
            g.setColor(w == 0 ? new Color(130, 70, 230, 60) : new Color(170, 110, 255, 190));
            g.setStroke(new BasicStroke(w == 0 ? 12 : 2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(wing);
            for (double[] e : tips(6)) g.draw(new QuadCurve2D.Double(108, 40, (108 + e[0]) / 2 + 12, (40 + e[1]) / 2 - 10, e[0], e[1]));
        }
        java.util.Random r = new java.util.Random(5);
        for (int i = 0; i < 90; i++) {
            double lane = r.nextDouble(), k = (r.nextDouble() + t) % 1, a = Math.toRadians(-54 + lane * 132), len = 222 - 96 * lane;
            double d = 10 + k * len, x = 10 + Math.cos(a) * d + Math.sin(k * 7 + i) * 7, y = 114 + Math.sin(a) * d - k * 14, s = 15 + 20 * Math.sin(k * Math.PI);
            int alpha = (int) (Math.sin(Math.min(1, k * 1.15) * Math.PI) * (i % 4 == 0 ? 90 : 120));
            Color c = i % 4 == 0 ? new Color(0x7A3CD0) : new Color(0x0C0812);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), (float) s, new float[] {0, 1}, new Color[] {new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, alpha)), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
            g.fill(new Ellipse2D.Double(x - s, y - s, s * 2, s * 2));
        }
    }

    /** Vier gegliederte Spinnenbeine mit scharfen Enden. */
    static void legs(Graphics2D g) {
        double[][] legs = {{62, -8, 176, -62, 236, 20}, {78, 40, 196, 4, 262, 92}, {76, 96, 178, 92, 236, 176}, {60, 144, 138, 168, 170, 250}};
        for (int i = 3; i >= 0; i--) {
            double[] l = legs[i];
            for (int pass = 0; pass < 2; pass++) {
                double[][] pts = {{12, 118 + i * 4}, {l[0], l[1]}, {l[2], l[3]}, {l[4], l[5]}};
                double[] w = {9, 10, 7, 0.5};
                double o = pass == 0 ? 3.4 : 0;
                for (int s = 0; s < 3; s++) {
                    double dx = pts[s + 1][0] - pts[s][0], dy = pts[s + 1][1] - pts[s][1], n = Math.hypot(dx, dy), nx = -dy / n, ny = dx / n, a = w[s] + o, b = w[s + 1] + o;
                    Path2D p = new Path2D.Double();
                    p.moveTo(pts[s][0] + nx * a, pts[s][1] + ny * a);
                    p.quadTo(pts[s][0] + dx / 2 + nx * a * 1.3, pts[s][1] + dy / 2 + ny * a * 1.3, pts[s + 1][0] + nx * b, pts[s + 1][1] + ny * b);
                    p.lineTo(pts[s + 1][0] - nx * b + (s == 2 ? dx / n * o * 2 : 0), pts[s + 1][1] - ny * b + (s == 2 ? dy / n * o * 2 : 0));
                    p.quadTo(pts[s][0] + dx / 2 - nx * a, pts[s][1] + dy / 2 - ny * a, pts[s][0] - nx * a, pts[s][1] - ny * a);
                    p.closePath();
                    if (pass == 0) g.setColor(new Color(0x9E1428));
                    else g.setPaint(new GradientPaint((float) pts[s][0], (float) pts[s][1], new Color(0x0B090D), (float) pts[s + 1][0], (float) pts[s + 1][1], new Color(s == 2 ? 0x7A0F20 : 0x2C2430)));
                    g.fill(p);
                    double j = w[s + 1] * 1.12 + o;
                    if (s < 2) g.fill(new Ellipse2D.Double(pts[s + 1][0] - j, pts[s + 1][1] - j, j * 2, j * 2));
                }
            }
        }
    }

    /** Fächer aus gebogenen Sensenklingen. */
    static void scythes(Graphics2D g) {
        for (int i = 5; i >= 0; i--) {
            double k = i / 5.0, len = 238 - 116 * k;
            AffineTransform old = g.getTransform();
            g.translate(14, 114 + i * 3);
            g.rotate(Math.toRadians(-46 + k * 112));
            Path2D p = new Path2D.Double();
            p.moveTo(6, 7);
            p.curveTo(len * 0.3, -34, len * 0.74, -40, len, 10);
            p.curveTo(len * 0.72, -14, len * 0.34, -4, 6, 16);
            p.closePath();
            g.setColor(new Color(255, 20, 50, 70));
            g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(p);
            g.setPaint(new GradientPaint(0, 0, new Color(0x16060A), (float) len, 0, new Color(0xD3122E)));
            g.fill(p);
            g.setColor(new Color(0xFFB8C0));
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new CubicCurve2D.Double(6, 7, len * 0.3, -34, len * 0.74, -40, len, 10));
            g.setTransform(old);
        }
    }

    /** Fledermaus- oder Drachenflügel. edge zeichnet leuchtende Adern und Risse am Rand. */
    static void bat(Graphics2D g, int inner, int outer, int bone, int fingers, int edge) {
        double[][] tips = tips(fingers);
        Path2D p = membrane(tips, edge != 0);
        g.setPaint(new GradientPaint(10, 70, new Color(inner), 215, 205, new Color(outer)));
        g.fill(p);
        if (edge != 0) {
            Shape clip = g.getClip();
            g.clip(p);
            Color e = new Color(edge);
            g.setStroke(new BasicStroke(7));
            g.setColor(new Color(e.getRed(), e.getGreen(), e.getBlue(), 70));
            g.draw(p);
            g.setStroke(new BasicStroke(2.6f));
            g.setColor(e);
            g.draw(p);
            java.util.Random r = new java.util.Random(6);
            g.setStroke(new BasicStroke(1.4f));
            g.setColor(new Color(e.getRed(), e.getGreen(), e.getBlue(), 150));
            for (int i = 0; i < 14; i++) {
                double x = 108, y = 44, a = Math.toRadians(-25 + i * 9.5);
                Path2D v = new Path2D.Double();
                v.moveTo(x, y);
                for (int n = 0; n < 8; n++) {
                    a += r.nextDouble() * 0.5 - 0.25;
                    v.lineTo(x += Math.cos(a) * 19, y += Math.sin(a) * 21);
                }
                g.draw(v);
            }
            g.setClip(clip);
        }
        g.setColor(new Color(bone));
        for (double[] t : tips) {
            g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new QuadCurve2D.Double(108, 40, (108 + t[0]) / 2 + 12, (40 + t[1]) / 2 - 10, t[0] - 2, t[1]));
        }
        g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Double(8, 124, 54, 52, 108, 40));
        // Kralle am Gelenk
        Path2D c = new Path2D.Double();
        c.moveTo(98, 42);
        c.quadTo(96, 16, 116, 6);
        c.quadTo(110, 24, 118, 40);
        c.closePath();
        g.setColor(edge == 0 ? new Color(bone) : new Color(0xD8CFC4));
        g.fill(c);
    }

    static void bones(Graphics2D g) {
        Color light = new Color(0xE9E0CB), dark = new Color(0x5A4E3C);
        double[][] ends = {{246, 22}, {250, 92}, {222, 158}, {168, 208}, {102, 226}};
        Path2D skin = new Path2D.Double();
        skin.moveTo(108, 44);
        for (double[] e : ends) skin.lineTo(108 + (e[0] - 108) * 0.62, 44 + (e[1] - 44) * 0.62);
        skin.lineTo(30, 150);
        skin.closePath();
        g.setColor(new Color(20, 14, 18, 150));
        g.fill(skin);
        double[][] lines = new double[6][];
        lines[0] = new double[] {8, 124, 108, 44, 3};
        for (int i = 0; i < 5; i++) lines[i + 1] = new double[] {108, 44, ends[i][0], ends[i][1], 3};
        for (double[] l : lines) for (int n = 0; n < l[4]; n++) {
            double a = n / l[4], b = (n + 1) / l[4], bend = Math.sin(a * Math.PI) * -12, bend2 = Math.sin(b * Math.PI) * -12;
            double x1 = l[0] + (l[2] - l[0]) * a, y1 = l[1] + (l[3] - l[1]) * a + bend, x2 = l[0] + (l[2] - l[0]) * b, y2 = l[1] + (l[3] - l[1]) * b + bend2;
            float w = l == lines[0] ? 11 : 7.5f - n * 1.4f;
            for (int pass = 0; pass < 2; pass++) {
                g.setColor(pass == 0 ? dark : light);
                float o = pass == 0 ? 3 : 0;
                g.setStroke(new BasicStroke(w + o, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(x1, y1, x2, y2));
                double k = w * 0.85 + o / 2;
                g.fill(new Ellipse2D.Double(x1 - k, y1 - k, k * 2, k * 2));
            }
        }
    }

    /** Flammenzungen entlang des Flügelbogens. */
    static void fire(Graphics2D g, float t, int[] colors) {
        for (int layer = 0; layer < colors.length; layer++) {
            g.setColor(new Color(colors[layer]));
            double k = 1 - layer * 0.21;
            for (int i = 0; i < 13; i++) {
                double q = i / 12.0, x = 14 + 112 * Math.pow(1 - q, 0.9), y = 112 - 74 * Math.sin((1 - q) * Math.PI * 0.55);
                double w = t * Math.PI * 2, len = (92 + 62 * Math.sin((1 - q * 0.8) * Math.PI * 0.62) + 13 * Math.sin(w + i * 1.9)) * k, wide = (19 + 3 * Math.sin(w * 2 + i)) * k;
                AffineTransform old = g.getTransform();
                g.translate(x, y);
                g.rotate(Math.toRadians(-36 + q * 128) + Math.sin(w + i * 0.8) * 0.07);
                Path2D p = new Path2D.Double();
                p.moveTo(-12, 0);
                p.curveTo(len * 0.25, -wide * 1.5, len * 0.6, -wide * 0.2 + Math.sin(w + i) * 5, len, Math.sin(w + i * 2) * 8);
                p.curveTo(len * 0.6, wide * 0.7, len * 0.25, wide * 1.4, -12, 0);
                g.fill(p);
                g.setTransform(old);
            }
        }
    }

    static void shards(Graphics2D g, int a, int b, int line) {
        double[][] shards = {{-58, 232, 26}, {-36, 232, 24}, {-14, 206, 22}, {8, 168, 20}, {30, 126, 18}, {52, 92, 15}};
        for (int i = 0; i < shards.length; i++) {
            AffineTransform old = g.getTransform();
            g.translate(14, 116 + i * 4);
            g.rotate(Math.toRadians(shards[i][0] * 0.95 + 12));
            double l = shards[i][1], w = shards[i][2];
            Path2D p = new Path2D.Double();
            p.moveTo(12 + i * 3, 0);
            p.lineTo(l * 0.55, -w);
            p.lineTo(l, 0);
            p.lineTo(l * 0.5, w * 0.55);
            p.closePath();
            g.setPaint(new GradientPaint(10, 0, new Color(a & 0xFFFFFF | 0xB0000000, true), (float) l, 0, new Color(b & 0xFFFFFF | 0xEB000000, true)));
            g.fill(p);
            g.setColor(new Color(line));
            g.setStroke(new BasicStroke(2.4f));
            g.draw(p);
            g.draw(new Line2D.Double(14 + i * 3, 0, l, 0));
            g.setTransform(old);
        }
    }

    static void feathers(Graphics2D g, int light, int mid, int dark) {
        // Drei Reihen von außen nach innen: lange Schwungfedern, Deckfedern, Flaum am Knochen.
        int[] count = {11, 9, 8};
        double[] length = {150, 92, 50}, width = {15, 13, 11};
        for (int row = 0; row < 3; row++) for (int i = count[row] - 1; i >= 0; i--) {
            double k = i / (double) (count[row] - 1);
            double x = 14 + 112 * Math.pow(1 - k, 0.9), y = 112 - 74 * Math.sin((1 - k) * Math.PI * 0.55);
            double angle = -34 + k * 128, len = length[row] * (0.55 + 0.45 * Math.sin((1 - k * 0.8) * Math.PI * 0.62));
            AffineTransform old = g.getTransform();
            g.translate(x, y);
            g.rotate(Math.toRadians(angle));
            Path2D p = new Path2D.Double();
            p.moveTo(-4, 0);
            p.curveTo(len * 0.3, -width[row], len * 0.85, -width[row] * 0.8, len, 0);
            p.curveTo(len * 0.8, width[row] * 0.9, len * 0.3, width[row], -4, 0);
            g.setPaint(new GradientPaint(0, 0, new Color(row == 0 ? mid : light), (float) len, 0, new Color(row == 0 ? light : mid)));
            g.fill(p);
            g.setColor(new Color(dark & 0xFFFFFF | 0x90000000, true));
            g.setStroke(new BasicStroke(1.6f));
            g.draw(p);
            g.draw(new Line2D.Double(0, 0, len * 0.9, 0));
            g.setTransform(old);
        }
    }

    /* ---------- Zeichnen ---------- */
    /** Zeichnet beide Flügel. Ursprung ist die Mitte vom Rücken, 1 Einheit = 1 Block. */
    void draw(float time, float power, float zoom) {
        Frame f = frame();
        GlStateManager.bindTexture(f.texture);
        float flap = (float) Math.sin(time * speed) * power, size = this.size * zoom;
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        r.begin(7, DefaultVertexFormats.POSITION_TEX);
        for (int side = -1; side <= 1; side += 2) {
            float unit = size / 256f, span = (f.x1 - f.x0) / 256f, x = 0.03f + f.x0 * unit, z = 0, w = (f.x1 - f.x0) * unit / STRIPS;
            for (int i = 0; i < STRIPS; i++) {
                double a = Math.toRadians(34 - flap * 20 - i * span * (3.2 + Math.sin(time * speed - i * 0.25) * power * 2.4));
                float nx = x + (float) Math.cos(a) * w, nz = z + (float) Math.sin(a) * w, u = i / (float) STRIPS, u2 = (i + 1f) / STRIPS;
                float top = (f.y0 - 120) * unit, bottom = (f.y1 - 120) * unit;
                r.pos(x * side, bottom, z).tex(u, 1).endVertex();
                r.pos(nx * side, bottom, nz).tex(u2, 1).endVertex();
                r.pos(nx * side, top, nz).tex(u2, 0).endVertex();
                r.pos(x * side, top, z).tex(u, 0).endVertex();
                x = nx;
                z = nz;
            }
        }
        Tessellator.getInstance().draw();
        if (embers != 0) embers(size);
    }

    /** Glut, die von den Flügeln aufsteigt. */
    private void embers(float size) {
        double t = System.currentTimeMillis() / 1000.0;
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        r.begin(7, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 18; i++) {
            double k = (t * (0.35 + i % 5 * 0.06) + i * 0.377) % 1, side = i % 2 == 0 ? 1 : -1;
            double x = side * size * (0.15 + (i * 0.6180) % 1 * 0.75) + Math.sin(t * 2 + i) * 0.04, y = size * (0.35 - k * 0.95), z = 0.12 + (i % 4) * 0.06, s = 0.012 * (1.3 - k);
            int a = (int) (230 * Math.sin(k * Math.PI)), c = embers;
            r.pos(x - s, y + s, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
            r.pos(x + s, y + s, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
            r.pos(x + s, y - s, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
            r.pos(x - s, y - s, z).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    static final class Layer implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer renderer;

        Layer(RenderPlayer renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(AbstractClientPlayer p, float swing, float amount, float ticks, float age, float yaw, float pitch, float scale) {
            Cosmetics.Look c = Cosmetics.look(p);
            if (c.wings == null || p.isInvisible() || Cosmetics.far(p)) return;
            GlStateManager.pushMatrix();
            if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
            ((ModelBiped) renderer.getMainModel()).bipedBody.postRender(scale);
            GlStateManager.translate(0f, 0.22f - c.wingHeight, c.cape == null ? 0.14f : 0.2f);
            if ((c.wings.flags & Kind.GLOW) != 0) Glow.begin();
            else Glow.flat();
            c.wings.draw(age * (p.onGround ? 1f : 2.6f) * c.wingSpeed, p.onGround ? 0.55f : 1.15f, c.wingSize);
            Glow.end(p, ticks);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}

/** Eigenschaften der Flügel. Eigene Klasse, weil ein Enum seine eigenen Konstanten noch nicht kennt. */
final class Kind {
    static final int GLOW = 1, SPECIAL = 2, PIXEL = 4, MOVING = 8;
}
