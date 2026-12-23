package dev.kaname.strike;

import java.util.Locale;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/**
 * Hüte aus einfachen Formen. Maße in Skin-Pixeln, der Nullpunkt liegt am Hals, oben am Kopf ist y = -8.
 * Jeder Hut wird einmal in eine Display-Liste gezeichnet und kostet danach fast nichts mehr.
 */
enum Hat implements Wearable {
    CROWN("Goldkrone", false, true) {
        void build(Mesh m) {
            crown(m, 0xFFC83A, 0xE0301E, 0x2E6BFF);
        }
    },
    DARKCROWN("Dunkle Krone", false, true) {
        void build(Mesh m) {
            crown(m, 0x2A2530, 0xFF2038, 0xB060FF);
        }
    },
    HALO("Heiligenschein", true, false) {
        void build(Mesh m) {
            m.ring(0, -12.5f, 0, 4.3f, 0.62f, 28, 0xFFF0A0);
        }
    },
    HORNS("Dämonenhörner", false, true) {
        void build(Mesh m) {
            for (int s = -1; s <= 1; s += 2) m.tube(new float[][] {{s * 2.6f, -7.6f, -1.2f, 1.25f}, {s * 4.4f, -9.6f, -1f, 1.05f}, {s * 5.4f, -12f, -0.4f, 0.75f}, {s * 5f, -14.4f, 0.4f, 0.4f}, {s * 4f, -16.2f, 0.8f, 0.02f}}, 8, 0x3A0A10, 0xD8263A);
        }
    },
    ONIHORNS("Oni-Hörner", false, false) {
        void build(Mesh m) {
            for (int s = -1; s <= 1; s += 2) m.tube(new float[][] {{s * 1.9f, -7f, -4f, 0.85f}, {s * 2.3f, -9f, -5f, 0.65f}, {s * 2.3f, -11.4f, -5.2f, 0.02f}}, 7, 0xB01824, 0xF6E8D0);
        }
    },
    RAMHORNS("Widderhörner", false, true) {
        void build(Mesh m) {
            for (int s = -1; s <= 1; s += 2) {
                float[][] p = new float[12][];
                for (int i = 0; i < 12; i++) {
                    double a = Math.toRadians(-110 + i * 33);
                    float r = 3.5f - i * 0.17f;
                    p[i] = new float[] {s * (4.4f + i * 0.16f), -5.2f + (float) Math.sin(a) * r, 0.6f + (float) Math.cos(a) * r, 1.35f - i * 0.115f};
                }
                m.tube(p, 8, 0x4A3A2C, 0xD9C6A0);
            }
        }
    },
    RONIN("Ronin-Hut", false, true) {
        void build(Mesh m) {
            m.cone(0, -7.2f, 0, 9.2f, -12.2f, 0.5f, 24, 0x8A6A34, 0xD8B66A);
            m.cone(0, -7.2f, 0, 9.2f, -7.9f, 7f, 24, 0x5A4420, 0x6A5228);
            m.box(-0.25f, -8f, -4.6f, 0.25f, 0.6f, -4.3f, 0x9E1420);
        }
    },
    STRAW("Strohhut", false, false) {
        void build(Mesh m) {
            m.cone(0, -7.4f, 0, 7.6f, -7.9f, 7.4f, 24, 0xB88A34, 0xE8C25A);
            m.cone(0, -7.9f, 0, 7.4f, -7.95f, 4.6f, 24, 0xE8C25A, 0xE8C25A);
            m.cone(0, -7.4f, 0, 7.6f, -7.35f, 0f, 24, 0xB88A34, 0xB88A34);
            m.cone(0, -7.9f, 0, 5f, -9.2f, 4.9f, 24, 0xC8202C, 0xD8303C);
            m.cone(0, -9.2f, 0, 4.9f, -11f, 4f, 24, 0xE8C25A, 0xF2D27A);
            m.cone(0, -11f, 0, 4f, -11.7f, 0f, 24, 0xF2D27A, 0xF8E09A);
        }
    },
    WITCH("Hexenhut", false, true) {
        void build(Mesh m) {
            m.cone(0, -7.7f, 0, 8f, -8.1f, 7.6f, 24, 0x120A1C, 0x24163A);
            m.cone(0, -8.1f, 0, 7.6f, -8.15f, 0f, 24, 0x24163A, 0x24163A);
            m.cone(0, -7.7f, 0, 8f, -7.65f, 0f, 24, 0x120A1C, 0x120A1C);
            m.tube(new float[][] {{0, -8f, 0, 4.7f}, {0, -9.4f, 0, 4.4f}}, 16, 0x7A2BE0, 0x8E44F0);
            m.tube(new float[][] {{0, -9.4f, 0, 4.4f}, {0.2f, -12f, 0.3f, 3.1f}, {0.8f, -14.8f, 1.1f, 1.8f}, {2.2f, -17f, 2.6f, 0.85f}, {4.2f, -17.6f, 3.6f, 0.05f}}, 16, 0x24163A, 0x3A2460);
            m.box(-1.2f, -9.5f, -4.9f, 1.2f, -7.9f, -4.6f, 0xFFC83A);
        }
    },
    TOPHAT("Zylinder", false, false) {
        void build(Mesh m) {
            m.cone(0, -7.8f, 0, 6.8f, -8.3f, 6.8f, 24, 0x0E0E14, 0x1C1C26);
            m.cone(0, -8.3f, 0, 6.8f, -8.31f, 0f, 24, 0x1C1C26, 0x1C1C26);
            m.cone(0, -7.8f, 0, 6.8f, -7.79f, 0f, 24, 0x0A0A10, 0x0A0A10);
            m.cone(0, -8.3f, 0, 4.6f, -10f, 4.65f, 24, 0xB01824, 0xC8202C);
            m.cone(0, -10f, 0, 4.6f, -15.5f, 5f, 24, 0x14141C, 0x24242E);
            m.cone(0, -15.5f, 0, 5f, -15.6f, 0f, 24, 0x2C2C38, 0x2C2C38);
        }
    },
    CATEARS("Katzenohren", false, false) {
        void build(Mesh m) {
            ears(m, 0x1A1A22, 0xFF8AB4, 3.6f);
        }
    },
    FOXEARS("Fuchsohren", false, true) {
        void build(Mesh m) {
            ears(m, 0xE8701C, 0xFFF0DC, 5.2f);
        }
    },
    PIRATE("Piratenhut", false, true) {
        void build(Mesh m) {
            m.cone(0, -7.6f, 0, 4.9f, -11f, 4.2f, 20, 0x14131A, 0x26242E);
            m.cone(0, -11f, 0, 4.2f, -11.6f, 0f, 20, 0x26242E, 0x26242E);
            for (int s = 0; s < 3; s++) m.flap(s * 120 - 90, 7.6f, 0x1A1922, 0xE0B040);
            m.box(-1.3f, -11.6f, -6.3f, 1.3f, -9.6f, -6f, 0xF2EEE4);
            m.box(-0.8f, -9.6f, -6.3f, 0.8f, -8.9f, -6f, 0xF2EEE4);
            m.box(-0.9f, -11f, -6.42f, -0.25f, -10.3f, -6.3f, 0x101014);
            m.box(0.25f, -11f, -6.42f, 0.9f, -10.3f, -6.3f, 0x101014);
        }
    },
    SANTA("Weihnachtsmütze", false, false) {
        void build(Mesh m) {
            m.tube(new float[][] {{0, -7f, 0, 5.3f}, {0, -8.9f, 0, 5.3f}}, 18, 0xF4F6FA, 0xFFFFFF);
            m.cone(0, -8.9f, 0, 5.3f, -8.91f, 0f, 18, 0xFFFFFF, 0xFFFFFF);
            m.tube(new float[][] {{0, -8.8f, 0, 4.8f}, {0.4f, -11.6f, 0.4f, 3.6f}, {1.8f, -13.6f, 1f, 2.3f}, {4.2f, -13.4f, 1.6f, 1.3f}, {6f, -11.4f, 1.8f, 0.6f}}, 16, 0xB81420, 0xE02838);
            m.ball(6.3f, -10.6f, 1.8f, 1.35f, 0xFFFFFF);
        }
    },
    HEADPHONES("Kopfhörer", false, false) {
        void build(Mesh m) {
            float[][] p = new float[11][];
            for (int i = 0; i < 11; i++) {
                double a = Math.PI * i / 10;
                p[i] = new float[] {(float) Math.cos(a) * 5.1f, -4.4f - (float) Math.sin(a) * 4.9f, 0, 0.55f};
            }
            m.tube(p, 8, 0x1A1D26, 0x1A1D26);
            for (int s = -1; s <= 1; s += 2) {
                m.disc(s * 4.4f, s * 6.1f, -4f, 0, 2.3f, 0x20242E);
                m.disc(s * 6.1f, s * 6.3f, -4f, 0, 1.5f, 0x36E0FF);
            }
        }
    },
    HEADBAND("Ninja-Stirnband", false, false) {
        void build(Mesh m) {
            m.box(-4.65f, -7.2f, -4.65f, 4.65f, -5.5f, 4.65f, 0x18233E);
            m.box(-2.9f, -7.35f, -4.95f, 2.9f, -5.35f, -4.6f, 0xAEB8C8);
            m.box(-0.3f, -7f, -5.05f, 0.3f, -5.7f, -4.9f, 0x3A4456);
            m.box(-1.4f, -6.6f, -5.05f, 1.4f, -6.1f, -4.9f, 0x3A4456);
            m.tube(new float[][] {{0.4f, -6.2f, 4.6f, 0.6f}, {1.4f, -4.4f, 6.6f, 0.55f}, {2.4f, -1.4f, 7.6f, 0.4f}, {2.8f, 1.6f, 8f, 0.05f}}, 5, 0x18233E, 0x24345A);
            m.tube(new float[][] {{-0.4f, -6.2f, 4.6f, 0.6f}, {-0.9f, -3.8f, 6.8f, 0.55f}, {-1.2f, -0.6f, 7.9f, 0.4f}, {-0.8f, 2.6f, 8.6f, 0.05f}}, 5, 0x18233E, 0x24345A);
        }
    };

    final String id = name().toLowerCase(Locale.ROOT), label;
    private final boolean floating, special;
    private int list;

    Hat(String label, boolean floating, boolean special) {
        this.label = label;
        this.floating = floating;
        this.special = special;
    }

    abstract void build(Mesh m);

    static Hat byId(String id) {
        for (Hat h : values()) if (h.id.equals(id)) return h;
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

    /** Eine Einheit ist ein Skin-Pixel. */
    void draw() {
        if (list == 0) {
            list = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(list, GL11.GL_COMPILE);
            WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
            r.begin(7, DefaultVertexFormats.POSITION_COLOR);
            build(new Mesh(r));
            Tessellator.getInstance().draw();
            GL11.glEndList();
        }
        if (floating) GlStateManager.translate(0f, (float) Math.sin(System.currentTimeMillis() % 100000 / 420.0) * 0.45f, 0f);
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(7425);
        GlStateManager.callList(list);
        GlStateManager.shadeModel(7424);
        GlStateManager.enableTexture2D();
        // Die Liste hat die Farbe geändert, ohne dass Minecraft davon weiß.
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static int head;

    /** Einfacher Kopf für das Menü. */
    static void head() {
        if (head == 0) {
            head = GLAllocation.generateDisplayLists(1);
            GL11.glNewList(head, GL11.GL_COMPILE);
            WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
            r.begin(7, DefaultVertexFormats.POSITION_COLOR);
            Mesh m = new Mesh(r);
            m.box(-4, -8, -4, 4, 0, 4, 0xC99A7C);
            m.box(-4.06f, -8.06f, -4.06f, 4.06f, -5.9f, 4.06f, 0x4A3428);
            for (int s = -1; s <= 1; s += 2) {
                m.box(s * 2 - 1, -4, -4.05f, s * 2 + 1, -3, -4, 0xFFFFFF);
                m.box(s * 1.5f - 0.5f, -4, -4.08f, s * 1.5f + 0.5f, -3, -4, 0x35507E);
            }
            Tessellator.getInstance().draw();
            GL11.glEndList();
        }
        GlStateManager.disableTexture2D();
        GlStateManager.callList(head);
        GlStateManager.enableTexture2D();
        GlStateManager.resetColor();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void crown(Mesh m, int metal, int gem, int gem2) {
        int n = 20;
        m.cone(0, -7.7f, 0, 4.9f, -9.3f, 5f, n, metal, metal);
        m.cone(0, -7.7f, 0, 4.4f, -9.3f, 4.5f, n, Mesh.dark(metal), Mesh.dark(metal));
        m.cone(0, -9.3f, 0, 5f, -9.31f, 4.5f, n, metal, metal);
        for (int i = 0; i < 8; i++) {
            m.spike(i * 45, 4.75f, -9.2f, i % 2 == 0 ? 3.6f : 2.4f, 1.55f, metal);
            double a = Math.toRadians(i * 45);
            m.ball((float) Math.sin(a) * 5.05f, -8.5f, (float) -Math.cos(a) * 5.05f, 0.5f, i % 2 == 0 ? gem : gem2);
            if (i % 2 == 0) m.ball((float) Math.sin(a) * 5.25f, -12.9f, (float) -Math.cos(a) * 5.25f, 0.45f, metal);
        }
    }

    private static void ears(Mesh m, int fur, int inner, float h) {
        for (int s = -1; s <= 1; s += 2) {
            m.ear(s * 2.7f, -7.9f, -0.6f, 1.9f, h, 0.8f, fur);
            m.ear(s * 2.7f, -7.95f, -1.12f, 1.15f, h * 0.68f, 0.32f, inner);
        }
    }

    /** Baut Flächen mit einfacher Schattierung nach ihrer Richtung. */
    static final class Mesh {
        private final WorldRenderer r;

        Mesh(WorldRenderer r) {
            this.r = r;
        }

        static int dark(int c) {
            return (c >> 16 & 255) * 11 / 20 << 16 | (c >> 8 & 255) * 11 / 20 << 8 | (c & 255) * 11 / 20;
        }

        /** Viereck, Farben oben und unten. n ist die Richtung der Fläche. */
        private void quad(float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz, int c1, int c2) {
            float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6f, light = 0.72f - 0.24f * ny / l - 0.13f * nz / l + 0.07f * nx / l;
            put(a, c1, light);
            put(b, c1, light);
            put(c, c2, light);
            put(d, c2, light);
        }

        private void put(float[] p, int c, float light) {
            r.pos(p[0], p[1], p[2]).color(Math.min(255, (int) ((c >> 16 & 255) * light)), Math.min(255, (int) ((c >> 8 & 255) * light)), Math.min(255, (int) ((c & 255) * light)), 255).endVertex();
        }

        private static float[] v(double x, double y, double z) {
            return new float[] {(float) x, (float) y, (float) z};
        }

        void box(float x0, float y0, float z0, float x1, float y1, float z1, int c) {
            float[] a = v(x0, y0, z0), b = v(x1, y0, z0), d = v(x0, y1, z0), e = v(x1, y1, z0), f = v(x0, y0, z1), g = v(x1, y0, z1), h = v(x0, y1, z1), i = v(x1, y1, z1);
            quad(a, b, e, d, 0, 0, -1, c, c);
            quad(f, g, i, h, 0, 0, 1, c, c);
            quad(a, f, h, d, -1, 0, 0, c, c);
            quad(b, g, i, e, 1, 0, 0, c, c);
            quad(a, b, g, f, 0, -1, 0, c, c);
            quad(d, e, i, h, 0, 1, 0, c, c);
        }

        void cone(float cx, float y0, float cz, float r0, float y1, float r1, int n, int c0, int c1) {
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n, m = (a + b) / 2;
                float flat = Math.abs(r0 - r1), tall = Math.abs(y1 - y0);
                quad(v(cx + Math.cos(a) * r0, y0, cz + Math.sin(a) * r0), v(cx + Math.cos(b) * r0, y0, cz + Math.sin(b) * r0), v(cx + Math.cos(b) * r1, y1, cz + Math.sin(b) * r1), v(cx + Math.cos(a) * r1, y1, cz + Math.sin(a) * r1),
                    (float) Math.cos(m) * tall, (y1 < y0 ? -1 : 1) * flat, (float) Math.sin(m) * tall, c0, c1);
            }
        }

        /** Schlauch entlang von Punkten: x, y, z, Radius. */
        void tube(float[][] p, int n, int c0, int c1) {
            float[][][] rings = new float[p.length][n][];
            for (int i = 0; i < p.length; i++) {
                float[] a = p[Math.max(0, i - 1)], b = p[Math.min(p.length - 1, i + 1)];
                double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
                dx /= l;
                dy /= l;
                dz /= l;
                // Zwei Richtungen quer zum Schlauch
                double ux = Math.abs(dz) < 0.9 ? -dy : 0, uy = Math.abs(dz) < 0.9 ? dx : -dz, uz = Math.abs(dz) < 0.9 ? 0 : dy, ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
                ux /= ul;
                uy /= ul;
                uz /= ul;
                double wx = dy * uz - dz * uy, wy = dz * ux - dx * uz, wz = dx * uy - dy * ux;
                for (int q = 0; q < n; q++) {
                    double t = Math.PI * 2 * q / n, c = Math.cos(t) * p[i][3], s = Math.sin(t) * p[i][3];
                    rings[i][q] = v(p[i][0] + ux * c + wx * s, p[i][1] + uy * c + wy * s, p[i][2] + uz * c + wz * s);
                }
            }
            for (int i = 0; i + 1 < p.length; i++) for (int q = 0; q < n; q++) {
                float[] a = rings[i][q], b = rings[i][(q + 1) % n], c = rings[i + 1][(q + 1) % n], d = rings[i + 1][q];
                quad(a, b, c, d, (a[0] + b[0]) / 2 - p[i][0], (a[1] + b[1]) / 2 - p[i][1], (a[2] + b[2]) / 2 - p[i][2], mix(c0, c1, i / (float) (p.length - 1)), mix(c0, c1, (i + 1f) / (p.length - 1)));
            }
        }

        private static int mix(int a, int b, float t) {
            return Draw.mix(a, b, t) & 0xFFFFFF;
        }

        void ring(float cx, float cy, float cz, float radius, float thick, int n, int c) {
            for (int i = 0; i < n; i++) for (int q = 0; q < 6; q++) {
                double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n, s = Math.PI / 3 * q, t = Math.PI / 3 * (q + 1);
                quad(v(cx + Math.cos(a) * (radius + Math.cos(s) * thick), cy + Math.sin(s) * thick, cz + Math.sin(a) * (radius + Math.cos(s) * thick)), v(cx + Math.cos(b) * (radius + Math.cos(s) * thick), cy + Math.sin(s) * thick, cz + Math.sin(b) * (radius + Math.cos(s) * thick)),
                    v(cx + Math.cos(b) * (radius + Math.cos(t) * thick), cy + Math.sin(t) * thick, cz + Math.sin(b) * (radius + Math.cos(t) * thick)), v(cx + Math.cos(a) * (radius + Math.cos(t) * thick), cy + Math.sin(t) * thick, cz + Math.sin(a) * (radius + Math.cos(t) * thick)), 0, -1, 0, c, c);
            }
        }

        void ball(float x, float y, float z, float s, int c) {
            for (int i = 0; i < 4; i++) for (int q = 0; q < 8; q++) {
                double a = Math.PI * i / 4 - Math.PI / 2, b = Math.PI * (i + 1) / 4 - Math.PI / 2, u = Math.PI / 4 * q, w = Math.PI / 4 * (q + 1), m = (a + b) / 2, k = (u + w) / 2;
                quad(v(x + Math.cos(a) * Math.cos(u) * s, y + Math.sin(a) * s, z + Math.cos(a) * Math.sin(u) * s), v(x + Math.cos(a) * Math.cos(w) * s, y + Math.sin(a) * s, z + Math.cos(a) * Math.sin(w) * s),
                    v(x + Math.cos(b) * Math.cos(w) * s, y + Math.sin(b) * s, z + Math.cos(b) * Math.sin(w) * s), v(x + Math.cos(b) * Math.cos(u) * s, y + Math.sin(b) * s, z + Math.cos(b) * Math.sin(u) * s), (float) (Math.cos(m) * Math.cos(k)), (float) Math.sin(m), (float) (Math.cos(m) * Math.sin(k)), c, c);
            }
        }

        /** Zacke auf einem Kreis, 0 Grad zeigt nach vorne. */
        void spike(double degrees, float radius, float y, float h, float w, int c) {
            double a = Math.toRadians(degrees), sx = Math.sin(a), sz = -Math.cos(a), tx = Math.cos(a), tz = Math.sin(a);
            for (int side = 0; side < 2; side++) {
                double d = radius + (side == 0 ? 0.25 : -0.25);
                float[] tip = v(sx * (d + 0.5), y - h, sz * (d + 0.5));
                quad(v(sx * d - tx * w, y, sz * d - tz * w), v(sx * d + tx * w, y, sz * d + tz * w), tip, tip, (float) sx * (side == 0 ? 1 : -1), -0.3f, (float) sz * (side == 0 ? 1 : -1), side == 0 ? c : dark(c), side == 0 ? c : dark(c));
            }
        }

        void ear(float x, float y, float z, float w, float h, float depth, int c) {
            float[] tip = v(x, y - h, z + depth * 0.5f);
            float[] a = v(x - w, y, z), b = v(x + w, y, z), d = v(x + w, y, z + depth * 2), e = v(x - w, y, z + depth * 2);
            quad(a, b, tip, tip, 0, 0, -1, c, c);
            quad(e, d, tip, tip, 0, 0, 1, c, c);
            quad(a, e, tip, tip, -1, 0, 0, c, c);
            quad(b, d, tip, tip, 1, 0, 0, c, c);
        }

        /** Hochgeklappte Krempe vom Dreispitz. */
        void flap(double degrees, float radius, int c, int edge) {
            double a = Math.toRadians(degrees);
            int n = 10;
            for (int i = 0; i < n; i++) {
                double u = a - 1.05 + 2.1 * i / n, w = a - 1.05 + 2.1 * (i + 1) / n;
                double ru = radius * (0.72 + 0.28 * Math.abs(i / (double) n - 0.5) * 2), rw = radius * (0.72 + 0.28 * Math.abs((i + 1) / (double) n - 0.5) * 2);
                float hu = -11.4f + (float) Math.abs(i / (double) n - 0.5) * 4.6f, hw = -11.4f + (float) Math.abs((i + 1) / (double) n - 0.5) * 4.6f;
                quad(v(Math.cos(u) * 4.9, -7.7, Math.sin(u) * 4.9), v(Math.cos(w) * 4.9, -7.7, Math.sin(w) * 4.9), v(Math.cos(w) * rw, hw, Math.sin(w) * rw), v(Math.cos(u) * ru, hu, Math.sin(u) * ru), (float) Math.cos(u), 0.2f, (float) Math.sin(u), c, c);
                quad(v(Math.cos(u) * ru, hu, Math.sin(u) * ru), v(Math.cos(w) * rw, hw, Math.sin(w) * rw), v(Math.cos(w) * rw, hw - 0.5, Math.sin(w) * rw), v(Math.cos(u) * ru, hu - 0.5, Math.sin(u) * ru), (float) Math.cos(u), -0.6f, (float) Math.sin(u), edge, edge);
            }
        }

        /** Scheibe zwischen zwei x-Werten, für Kopfhörer. */
        void disc(float x0, float x1, float cy, float cz, float s, int c) {
            int n = 16;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n;
                float[] p = v(x0, cy + Math.sin(a) * s, cz + Math.cos(a) * s), q = v(x0, cy + Math.sin(b) * s, cz + Math.cos(b) * s), u = v(x1, cy + Math.sin(b) * s, cz + Math.cos(b) * s), w = v(x1, cy + Math.sin(a) * s, cz + Math.cos(a) * s), m = v(x1, cy, cz);
                quad(p, q, u, w, 0, (float) Math.sin(a), (float) Math.cos(a), c, c);
                quad(w, u, m, m, x1 - x0, 0, 0, c, c);
            }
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
            if (c.hat == null || p.isInvisible() || Cosmetics.far(p)) return;
            GlStateManager.pushMatrix();
            if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
            ((ModelBiped) renderer.getMainModel()).bipedHead.postRender(scale);
            if (c.hat.floating) Glow.begin();
            else Glow.flat();
            GlStateManager.translate(0f, -0.5f - c.hatHeight * 0.0625f, 0f);
            GlStateManager.scale(0.0625f * c.hatSize, 0.0625f * c.hatSize, 0.0625f * c.hatSize);
            GlStateManager.translate(0f, 8f, 0f);
            c.hat.draw();
            Glow.end(p, ticks);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
