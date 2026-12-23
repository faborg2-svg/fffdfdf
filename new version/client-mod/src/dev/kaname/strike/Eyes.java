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

/**
 * Augen, die vor dem Skin schweben: Augapfel, drehende Iris und Lid liegen in drei Ebenen hintereinander.
 * Dadurch wirken sie räumlich, wenn man um die Figur herumgeht.
 */
enum Eyes implements Wearable {
    TOMOE("Drei Tomoe", 0xFF2030, 0xF4F0F0, false) {
        void iris(Graphics2D g, float t) {
            disc(g, 0xE0142A, 0x7A0512, 0x1A0205);
            g.setColor(new Color(0x14020A));
            g.setStroke(new BasicStroke(2.2f));
            g.draw(new Ellipse2D.Double(-34, -34, 68, 68));
            for (int i = 0; i < 3; i++) comma(g, t * Math.PI * 2 + i * Math.PI * 2 / 3, 34, 9.5);
            pupil(g, 12, 0x0A0104);
        }
    },
    PINWHEEL("Windrad", 0xFF1A30, 0xF4F0F0, false) {
        void iris(Graphics2D g, float t) {
            disc(g, 0xE0142A, 0x8A0615, 0x1A0205);
            for (int i = 0; i < 3; i++) {
                AffineTransform old = g.getTransform();
                g.rotate(t * Math.PI * 2 + i * Math.PI * 2 / 3);
                Path2D p = new Path2D.Double();
                p.moveTo(0, 0);
                p.curveTo(14, -30, 44, -40, 50, -12);
                p.curveTo(38, -24, 26, -10, 24, 8);
                p.quadTo(10, 10, 0, 0);
                g.setColor(new Color(0x12020A));
                g.fill(p);
                g.setTransform(old);
            }
            pupil(g, 13, 0x12020A);
            pupil(g, 5, 0xE0142A);
        }
    },
    RINGS("Ringauge", 0xB48CFF, 0xB9A3DC, false) {
        void iris(Graphics2D g, float t) {
            disc(g, 0xCDB9EE, 0x9A80C8, 0x4A3870);
            g.setColor(new Color(0x2E2148));
            g.setStroke(new BasicStroke(2.6f));
            for (int i = 0; i < 4; i++) {
                double r = 15 + ((i + t) % 4) * 10;
                g.draw(new Ellipse2D.Double(-r, -r, r * 2, r * 2));
            }
            pupil(g, 6, 0x1C122E);
        }
    },
    PEARL("Weißauge", 0xDDE8FF, 0xF6F8FF, false) {
        void iris(Graphics2D g, float t) {
            disc(g, 0xFFFFFF, 0xCFDAF2, 0x93A3C6);
            g.setColor(new Color(0xA9B8DA));
            g.setStroke(new BasicStroke(1.3f));
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12 + t * Math.PI * 2;
                g.draw(new Line2D.Double(Math.cos(a) * 20, Math.sin(a) * 20, Math.cos(a) * 42, Math.sin(a) * 42));
            }
        }
    },
    REPTILE("Drachenauge", 0xFFB020, 0x1C1206, true) {
        void iris(Graphics2D g, float t) {
            disc(g, 0xFFD34A, 0xD9540F, 0x3A1003);
            fibers(g, 0xFFF0A0);
            slit(g, 0x0A0402, 9 + 3 * Math.sin(t * Math.PI * 2));
        }
    },
    ABYSS("Abgrund", 0xFF1020, 0x08060A, true) {
        void iris(Graphics2D g, float t) {
            disc(g, 0xFF3038, 0x8A0010, 0x14000A);
            fibers(g, 0xFF8A6A);
            slit(g, 0x050003, 6 + 3 * Math.sin(t * Math.PI * 2));
        }
    },
    FROST("Frost", 0x5AD8FF, 0xE9FAFF, false) {
        void iris(Graphics2D g, float t) {
            disc(g, 0xC9F6FF, 0x2FA4E0, 0x0B3A66);
            for (int i = 0; i < 6; i++) {
                AffineTransform old = g.getTransform();
                g.rotate(i * Math.PI / 3 + t * Math.PI * 2);
                g.setColor(new Color(0xF4FEFF));
                g.fill(new Polygon(new int[] {0, 4, 0, -4}, new int[] {-14, -26, -44, -26}, 4));
                g.setTransform(old);
            }
            pupil(g, 9, 0x06263F);
        }
    };

    private static final int FRAMES = 24;
    final String id = name().toLowerCase(Locale.ROOT), label;
    final boolean special = true;
    private final int glow, white;
    /** Schlitzpupillen drehen sich nicht, sondern atmen. */
    private final boolean still;
    private ResourceLocation ball, lid;
    private final ResourceLocation[] iris = new ResourceLocation[FRAMES];
    private static ResourceLocation halo;

    Eyes(String label, int glow, int white, boolean still) {
        this.label = label;
        this.glow = glow;
        this.white = white;
        this.still = still;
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

    /** Iris mit Radius 50 um den Nullpunkt. */
    abstract void iris(Graphics2D g, float t);

    static Eyes byId(String id) {
        for (Eyes e : values()) if (e.id.equals(id)) return e;
        return null;
    }

    /* ---------- Texturen ---------- */
    private interface Painter {
        void paint(Graphics2D g);
    }

    private static ResourceLocation make(String name, int w, int h, Painter p) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        p.paint(g);
        g.dispose();
        ResourceLocation l = new ResourceLocation("kanamestrike", "eyes/" + name);
        Minecraft.getMinecraft().getTextureManager().loadTexture(l, new Cape.Uploaded(img));
        return l;
    }

    /** Mandelform auf 192x128, die innere Ecke liegt links. */
    private static Path2D almond() {
        Path2D p = new Path2D.Double();
        p.moveTo(8, 84);
        p.curveTo(40, 22, 128, 4, 186, 44);
        p.curveTo(168, 104, 74, 136, 8, 84);
        p.closePath();
        return p;
    }

    private void prepare() {
        if (ball != null) return;
        ball = make(id + "/ball", 192, 128, g -> {
            Shape a = almond();
            g.setPaint(new RadialGradientPaint(new Point2D.Double(98, 68), 100, new float[] {0.3f, 1}, new Color[] {new Color(white), new Color(white).darker().darker()}));
            g.fill(a);
            g.clip(a);
            g.setPaint(new GradientPaint(0, 16, new Color(0, 0, 0, 170), 0, 58, new Color(0, 0, 0, 0)));
            g.fillRect(0, 0, 192, 64);
        });
        lid = make(id + "/lid", 192, 128, g -> {
            g.setColor(new Color(0x0C080C));
            g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(almond());
            Path2D p = new Path2D.Double();
            p.moveTo(4, 86);
            p.curveTo(36, 12, 126, -8, 190, 36);
            p.curveTo(134, 12, 52, 26, 4, 86);
            g.fill(p);
            g.draw(p);
        });
        if (halo == null) halo = make("halo", 64, 64, g -> {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(32, 32), 32, new float[] {0, 0.35f, 1}, new Color[] {new Color(255, 255, 255, 190), new Color(255, 255, 255, 70), new Color(255, 255, 255, 0)}));
            g.fillRect(0, 0, 64, 64);
        });
    }

    private ResourceLocation frame(int i) {
        if (iris[i] == null) iris[i] = make(id + "/" + i, 128, 128, g -> {
            g.translate(64, 64);
            g.scale(1.24, 1.24);
            iris(g, i / (float) FRAMES);
            g.setColor(new Color(255, 255, 255, 215));
            g.fill(new Ellipse2D.Double(-26, -30, 15, 12));
        });
        return iris[i];
    }

    /* ---------- Zeichnen ---------- */
    /** Beide Augen. px ist die Größe eines Skin-Pixels, der Nullpunkt liegt am Hals in der Mitte. */
    void draw(Look l, float px, float z, float dir) {
        prepare();
        long now = System.currentTimeMillis();
        float open = 1;
        if (l.blink) {
            float b = now % 4300 / 130f;
            if (b < 2) open = Math.max(0.06f, Math.abs(b - 1));
        }
        float turn = now / 1000f * l.spin / 3f % 1f;
        TextureManagerBind.bind(ball);
        for (int side = -1; side <= 1; side += 2) quad(l, side, px, z, l.w, l.h * open, open, 0xFFFFFFFF);
        float r = Math.min(l.h * 0.5f, l.w * 0.36f) * 0.86f;
        TextureManagerBind.bind(frame(Math.min(FRAMES - 1, (int) ((still ? now % 3000 / 3000f : turn) * FRAMES))));
        for (int side = -1; side <= 1; side += 2) plane(side * l.gap * px, l.y * px + l.h * 0.03f * px, z + dir * 0.05f * px, r * px * side, r * px * open);
        TextureManagerBind.bind(lid);
        for (int side = -1; side <= 1; side += 2) quad(l, side, px, z + dir * 0.12f * px, l.w, l.h * open, open, 0xFFFFFFFF);
        if (!l.glow) return;
        float p = 0.32f + 0.14f * (float) Math.sin(now / 420.0);
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.color((glow >> 16 & 255) / 255f, (glow >> 8 & 255) / 255f, (glow & 255) / 255f, p);
        TextureManagerBind.bind(halo);
        for (int side = -1; side <= 1; side += 2) plane(side * l.gap * px, l.y * px, z + dir * 0.16f * px, l.w * 0.8f * px, l.h * px);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.depthMask(true);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    private static void quad(Look l, int side, float px, float z, float w, float h, float open, int color) {
        plane(side * l.gap * px, l.y * px, z, w * px / 2 * side, h * px / 2);
    }

    /** Rechteck um x,y. Ein negatives w spiegelt das Bild für das andere Auge. */
    private static void plane(float x, float y, float z, float w, float h) {
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        r.begin(7, DefaultVertexFormats.POSITION_TEX);
        r.pos(x - w, y + h, z).tex(0, 1).endVertex();
        r.pos(x + w, y + h, z).tex(1, 1).endVertex();
        r.pos(x + w, y - h, z).tex(1, 0).endVertex();
        r.pos(x - w, y - h, z).tex(0, 0).endVertex();
        Tessellator.getInstance().draw();
    }

    private static final class TextureManagerBind {
        static void bind(ResourceLocation l) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(l);
        }
    }

    /** Einstellungen der Augen in Skin-Pixeln. Reist als kurzer Text mit der Online-Meldung mit. */
    static final class Look {
        float y = -3.5f, gap = 2f, w = 2.7f, h = 1.9f, depth = 0.15f, spin = 1f;
        boolean glow = true, blink = true;

        static Look own() {
            Look l = new Look();
            l.y = -Settings.range("eyes.y", 3.5f, 0.5f, 7.5f);
            l.gap = Settings.range("eyes.gap", 2f, 1f, 3.5f);
            l.w = Settings.range("eyes.w", 2.7f, 1f, 5f);
            l.h = Settings.range("eyes.h", 1.9f, 0.6f, 4f);
            l.depth = Settings.range("eyes.depth", 0.15f, 0f, 1.5f);
            l.spin = Settings.range("eyes.spin", 1f, 0f, 4f);
            l.glow = Settings.on("eyes.glow", true);
            l.blink = Settings.on("eyes.blink", true);
            return l;
        }

        String pack() {
            return String.format(Locale.ROOT, "%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%d,%d", y, gap, w, h, depth, spin, glow ? 1 : 0, blink ? 1 : 0);
        }

        static Look parse(String s) {
            Look l = new Look();
            try {
                String[] p = s.split(",");
                l.y = clamp(p[0], -7.5f, -0.5f);
                l.gap = clamp(p[1], 1f, 3.5f);
                l.w = clamp(p[2], 1f, 5f);
                l.h = clamp(p[3], 0.6f, 4f);
                l.depth = clamp(p[4], 0f, 1.5f);
                l.spin = clamp(p[5], 0f, 4f);
                l.glow = p[6].equals("1");
                l.blink = p[7].equals("1");
            } catch (RuntimeException e) {
                return new Look();
            }
            return l;
        }

        private static float clamp(String s, float min, float max) {
            return Math.max(min, Math.min(max, Float.parseFloat(s)));
        }
    }

    static final class Layer implements LayerRenderer<AbstractClientPlayer> {
        private final RenderPlayer renderer;

        Layer(RenderPlayer renderer) {
            this.renderer = renderer;
        }

        @Override
        public void doRenderLayer(AbstractClientPlayer p, float swing, float amount, float ticks, float age, float yaw, float pitch, float scale) {
            Cosmetics.Look c = Cosmetics.look(p);
            if (c.eyes == null || p.isInvisible() || Cosmetics.far(p)) return;
            GlStateManager.pushMatrix();
            if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
            ((ModelBiped) renderer.getMainModel()).bipedHead.postRender(scale);
            Glow.begin();
            // Der Hut vom Skin steht 0,5 Pixel vor dem Gesicht, die Augen müssen knapp davor liegen.
            c.eyes.draw(c.eyeLook, 0.0625f, -(4.53f + c.eyeLook.depth) * 0.0625f, -1f);
            Glow.end(p, ticks);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    /* ---------- Pinsel ---------- */
    static void disc(Graphics2D g, int inner, int outer, int rim) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(0, 0), 50, new float[] {0.15f, 0.9f}, new Color[] {new Color(inner), new Color(outer)}));
        g.fill(new Ellipse2D.Double(-50, -50, 100, 100));
        g.setColor(new Color(rim));
        g.setStroke(new BasicStroke(6));
        g.draw(new Ellipse2D.Double(-47, -47, 94, 94));
    }

    static void pupil(Graphics2D g, double r, int color) {
        g.setColor(new Color(color));
        g.fill(new Ellipse2D.Double(-r, -r, r * 2, r * 2));
    }

    /** Kommaform, ein altes japanisches Zeichen. */
    static void comma(Graphics2D g, double angle, double radius, double s) {
        AffineTransform old = g.getTransform();
        g.rotate(angle);
        g.translate(radius, 0);
        Path2D p = new Path2D.Double();
        p.append(new Ellipse2D.Double(-s, -s, s * 2, s * 2), false);
        p.moveTo(s, 0);
        p.curveTo(s * 1.1, -s * 1.6, -s * 0.2, -s * 2.7, -s * 1.7, -s * 2.5);
        p.curveTo(-s * 0.7, -s * 2, -s * 0.6, -s * 1.2, -s, 0);
        p.closePath();
        p.setWindingRule(Path2D.WIND_NON_ZERO);
        g.fill(p);
        g.setTransform(old);
    }

    static void fibers(Graphics2D g, int color) {
        Color c = new Color(color);
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 120));
        g.setStroke(new BasicStroke(1.4f));
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20, k = 40 + 3 * Math.sin(i * 2.3);
            g.draw(new Line2D.Double(Math.cos(a) * 12, Math.sin(a) * 12, Math.cos(a) * k, Math.sin(a) * k));
        }
    }

    static void slit(Graphics2D g, int color, double w) {
        Path2D p = new Path2D.Double();
        p.moveTo(0, -45);
        p.quadTo(w * 1.6, 0, 0, 45);
        p.quadTo(-w * 1.6, 0, 0, -45);
        g.setColor(new Color(color));
        g.fill(p);
    }
}
