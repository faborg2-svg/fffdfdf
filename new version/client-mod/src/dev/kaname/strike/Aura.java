package dev.kaname.strike;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Locale;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

/** Effekte um die ganze Figur. Alles wird aus der Uhrzeit berechnet, es gibt keine gespeicherten Partikel. */
enum Aura implements Wearable {
    FLAMES("Flammen", 0, true, 0xFF7A20, 0xFFE08A),
    SOUL("Seelenfeuer", 0, true, 0x8A3CFF, 0xE0C8FF),
    FROSTFIRE("Eisfeuer", 0, true, 0x2F9CFF, 0xD8F6FF),
    LIGHTNING("Blitze", 1, true, 0x4AC8FF, 0xFFFFFF),
    REDLIGHTNING("Rote Blitze", 1, true, 0xFF2038, 0xFFD0D4),
    PETALS("Kirschblüten", 2, false, 0xFF9CC4, 0xFFE0EC),
    SNOW("Schneefall", 3, false, 0xFFFFFF, 0xDCEBFF),
    ORBIT("Sternenkreis", 4, true, 0xFFD870, 0xFFFFFF),
    SHADOW("Schatten", 5, false, 0x140A20, 0x4A2080),
    CIRCLE("Bannkreis", 6, true, 0xFF3048, 0xFFC0C8),
    BLUECIRCLE("Magiekreis", 6, true, 0x40C8FF, 0xE0F8FF),
    ROYAL("Goldstaub", 7, true, 0xFFC83A, 0xFFF4C0);

    final String id = name().toLowerCase(Locale.ROOT), label;
    private final int kind, a, b;
    private final boolean glow;
    private static int circle, dot;

    Aura(String label, int kind, boolean glow, int a, int b) {
        this.label = label;
        this.kind = kind;
        this.glow = glow;
        this.a = a;
        this.b = b;
    }

    static Aura byId(String id) {
        for (Aura x : values()) if (x.id.equals(id)) return x;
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
        return kind != 2 && kind != 3 && kind != 7;
    }

    private static int make(int size, java.util.function.Consumer<Graphics2D> p) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(size / 2.0, size / 2.0);
        g.scale(size / 200.0, size / 200.0);
        p.accept(g);
        g.dispose();
        return new Cape.Uploaded(img).getGlTextureId();
    }

    /** Einheit ist ein Block. Kopf oben bei y = -0.5, Füße bei y = 1.5. */
    void draw() {
        if (dot == 0) {
            dot = make(64, g -> {
                g.setPaint(new RadialGradientPaint(new Point2D.Double(0, 0), 100, new float[] {0, 0.3f, 1}, new Color[] {Color.WHITE, new Color(255, 255, 255, 150), new Color(255, 255, 255, 0)}));
                g.fillRect(-100, -100, 200, 200);
            });
            circle = make(512, Aura::paintCircle);
        }
        double t = System.currentTimeMillis() % 3600000L / 1000.0;
        if (glow) GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.depthMask(false);
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        if (kind == 6) {
            GlStateManager.bindTexture(circle);
            r.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (int l = 0; l < 2; l++) {
                double s = l == 0 ? 1.35 : 0.8, w = t * (l == 0 ? 0.6 : -0.9), y = 1.485 - l * 0.02;
                for (int q = 0; q < 4; q++) {
                    double e = w + Math.PI / 4 + q * Math.PI / 2;
                    r.pos(Math.cos(e) * s * 1.41, y, Math.sin(e) * s * 1.41).tex(q == 1 || q == 2 ? 0 : 1, q > 1 ? 0 : 1).color(a >> 16 & 255, a >> 8 & 255, a & 255, 235).endVertex();
                }
            }
            Tessellator.getInstance().draw();
        }
        if (kind == 1) bolts(r, t);
        else {
            GlStateManager.bindTexture(dot);
            r.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            int n = new int[] {48, 0, 26, 30, 18, 30, 16, 26}[kind];
            for (int i = 0; i < n; i++) {
                double p = (i * 0.6180339) % 1, q = (i * 0.7548776) % 1, u = p * Math.PI * 2, x, y, z, s, al;
                if (kind == 0) {
                    double k = (t * (0.55 + q * 0.4) + q) % 1, d = 0.52 - k * 0.2;
                    x = Math.cos(u + k) * d;
                    z = Math.sin(u + k) * d;
                    y = 1.45 - k * 1.9;
                    s = 0.15 * (1 - k * 0.7);
                    al = Math.sin(Math.min(1, k * 1.15 + 0.08) * Math.PI) * 0.62;
                } else if (kind == 2 || kind == 3) {
                    double k = (t * (0.16 + q * 0.12) + q) % 1;
                    x = Math.cos(u + t * 0.5 + k * 2) * (0.45 + q * 0.4);
                    z = Math.sin(u + t * 0.5 + k * 2) * (0.45 + q * 0.4);
                    y = -0.8 + k * 2.3;
                    s = kind == 2 ? 0.055 : 0.04;
                    al = Math.sin(k * Math.PI);
                } else if (kind == 4) {
                    double e = u + t * (i % 2 == 0 ? 1.4 : -1.1);
                    x = Math.cos(e) * 0.8;
                    z = Math.sin(e) * 0.8;
                    y = 0.5 + Math.sin(e * (i % 2 == 0 ? 1 : -1) + i) * 0.45;
                    s = 0.075 + 0.035 * Math.sin(t * 5 + i * 2);
                    al = 1;
                } else if (kind == 5) {
                    double k = (t * (0.3 + q * 0.2) + q) % 1;
                    x = Math.cos(u + k * 1.4) * (0.35 + k * 0.35);
                    z = Math.sin(u + k * 1.4) * (0.35 + k * 0.35);
                    y = 1.5 - k * 1.3;
                    s = 0.2 + k * 0.14;
                    al = Math.sin(k * Math.PI) * 0.7;
                } else {
                    double k = (t * (0.3 + q * 0.25) + q) % 1;
                    x = Math.cos(u + k * 2.5) * 0.62;
                    z = Math.sin(u + k * 2.5) * 0.62;
                    y = 1.45 - k * 1.9;
                    s = 0.035 + 0.02 * Math.sin(t * 9 + i);
                    al = Math.sin(k * Math.PI);
                }
                cross(r, x, y, z, s, kind == 0 ? s * 1.7 : s, i % (kind == 0 ? 6 : 3) == 0 ? b : a, (int) (255 * Math.max(0, Math.min(1, al))));
            }
            Tessellator.getInstance().draw();
        }
        GlStateManager.depthMask(true);
        if (glow) GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
    }

    /** Zwei gekreuzte Flächen, dadurch von allen Seiten sichtbar. */
    private static void cross(WorldRenderer r, double x, double y, double z, double s, double tall, int c, int al) {
        int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
        for (int f = 0; f < 2; f++) {
            double dx = f == 0 ? s : 0, dz = f == 0 ? 0 : s;
            r.pos(x - dx, y + tall, z - dz).tex(0, 1).color(cr, cg, cb, al).endVertex();
            r.pos(x + dx, y + tall, z + dz).tex(1, 1).color(cr, cg, cb, al).endVertex();
            r.pos(x + dx, y - tall, z + dz).tex(1, 0).color(cr, cg, cb, al).endVertex();
            r.pos(x - dx, y - tall, z - dz).tex(0, 0).color(cr, cg, cb, al).endVertex();
        }
    }

    private void bolts(WorldRenderer r, double t) {
        GlStateManager.disableTexture2D();
        r.begin(7, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < 7; i++) {
            java.util.Random rnd = new java.util.Random((long) (t * 9 + i * 0.37) * 31 + i);
            if (rnd.nextFloat() < 0.35f) continue;
            double u = rnd.nextDouble() * Math.PI * 2, y = -0.4 + rnd.nextDouble() * 1.3, d = 0.42 + rnd.nextDouble() * 0.14;
            for (int s = 0; s < 6; s++) {
                double nu = u + 0.16 + rnd.nextDouble() * 0.22, ny = y + (rnd.nextDouble() - 0.35) * 0.32, nd = 0.42 + rnd.nextDouble() * 0.2;
                for (int w = 0; w < 2; w++) {
                    double k = w == 0 ? 0.028 : 0.009;
                    int c = w == 0 ? a : b, al = w == 0 ? 110 : 255;
                    double[][] p = {{u, y - k, d}, {u, y + k, d}, {nu, ny + k, nd}, {nu, ny - k, nd}};
                    for (double[] v : p) r.pos(Math.cos(v[0]) * v[2], v[1], Math.sin(v[0]) * v[2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, al).endVertex();
                }
                u = nu;
                y = ny;
                d = nd;
            }
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
    }

    private static void paintCircle(Graphics2D g) {
        g.setColor(Color.WHITE);
        for (double[] c : new double[][] {{94, 3.4}, {86, 1.4}, {62, 2.2}, {30, 2}}) {
            g.setStroke(new BasicStroke((float) c[1]));
            g.draw(new Ellipse2D.Double(-c[0], -c[0], c[0] * 2, c[0] * 2));
        }
        g.setStroke(new BasicStroke(2f));
        for (int s = 0; s < 2; s++) {
            Path2D p = new Path2D.Double();
            for (int i = 0; i < 3; i++) {
                double a = Math.PI * 2 / 3 * i + s * Math.PI / 3;
                if (i == 0) p.moveTo(Math.cos(a) * 62, Math.sin(a) * 62);
                else p.lineTo(Math.cos(a) * 62, Math.sin(a) * 62);
            }
            p.closePath();
            g.draw(p);
        }
        // Zeichen zwischen den äußeren Ringen
        java.util.Random r = new java.util.Random(4);
        AffineTransform old = g.getTransform();
        for (int i = 0; i < 24; i++) {
            g.rotate(Math.PI / 12);
            for (int q = 0; q < 3; q++) g.draw(new Line2D.Double(-4 + r.nextInt(9), -81 + r.nextInt(12), -4 + r.nextInt(9), -81 + r.nextInt(12)));
        }
        g.setTransform(old);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i;
            g.fill(new Ellipse2D.Double(Math.cos(a) * 62 - 5, Math.sin(a) * 62 - 5, 10, 10));
        }
    }

    static final class Layer implements LayerRenderer<AbstractClientPlayer> {
        @Override
        public void doRenderLayer(AbstractClientPlayer p, float swing, float amount, float ticks, float age, float yaw, float pitch, float scale) {
            Cosmetics.Look c = Cosmetics.look(p);
            if (c.aura == null || p.isInvisible() || Cosmetics.far(p)) return;
            GlStateManager.pushMatrix();
            if (c.aura.glow) Glow.begin();
            else Glow.flat();
            c.aura.draw();
            Glow.end(p, ticks);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
