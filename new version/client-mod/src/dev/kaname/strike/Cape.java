package dev.kaname.strike;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.*;
import java.util.List;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

/** Umhänge. Werden beim ersten Benutzen gezeichnet; animierte bestehen aus mehreren Bildern in einer Schleife. */
enum Cape implements Wearable {
    KANAME("Kaname", 1, 1f, 16, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x1A2338, 0x0A0E18);
            slash(g, -30, 118, 30, 0xD0283C);
            slash(g, 4, 118, 5, 0xD0283C);
            g.setFont(Face.awt("BarlowCondensed-BoldItalic", 104f));
            g.setColor(Color.WHITE);
            g.drawString("K", 24, 92);
        }
    },
    MOON("Herbstmond", 1, 1f, 16, false) {
        void paint(Graphics2D g, float t) {
            art(g, "moon", 790);
        }
    },
    SAKURA("Sakura", 1, 1f, 16, false) {
        void paint(Graphics2D g, float t) {
            art(g, "sakura", 760);
        }
    },
    STORM("Gewitter", 1, 1f, 16, false) {
        void paint(Graphics2D g, float t) {
            art(g, "storm", 790);
        }
    },
    WAVES("Wellen", 1, 1f, 16, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x16336B, 0x0B1B3E);
            for (int row = 0; row < 18; row++) for (int col = -1; col < 6; col++) {
                double cx = col * 24 + (row % 2) * 12, cy = 8 + row * 10;
                for (int r = 13; r > 0; r -= 4) {
                    g.setColor(new Color(r == 13 ? 0x122B5C : 0x16336B));
                    g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                    g.setColor(new Color(0xE8D9B0));
                    g.setStroke(new BasicStroke(1.1f));
                    g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
                }
            }
        }
    },
    PETALS("Blütenregen", 60, 6f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x2A1646, 0xD0699B);
            falling(g, t, 0xFFC4DC, 26);
        }
    },
    LEAVES("Herbstlaub", 60, 6f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x0B1430, 0x331021);
            g.setColor(new Color(0xF1E9D2));
            g.fill(new Ellipse2D.Double(50, 14, 36, 36));
            falling(g, t, 0xE23B4E, 24);
        }
    },
    FLAMES("Flammen", 60, 2.4f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x12070A, 0x3A0A08);
            int[] colors = {0x8E1B10, 0xD9431A, 0xFF9A2B, 0xFFE27A};
            for (int l = 0; l < 4; l++) {
                Path2D p = new Path2D.Double();
                p.moveTo(-2, 162);
                for (int x = -2; x <= 102; x += 2) {
                    double a = x * 0.0628 * (2 + l) + l * 2, w = Math.PI * 2 * t;
                    double tongue = Math.pow(Math.abs(Math.sin(a * 0.75 + Math.sin(w + l) * 0.5)), 1.5) * 34 + Math.sin(a * 2 + w * (l + 1)) * 7;
                    p.lineTo(x, 82 + l * 21 - tongue);
                }
                p.lineTo(102, 162);
                g.setColor(new Color(colors[l]));
                g.fill(p);
            }
            Random r = new Random(4);
            for (int i = 0; i < 16; i++) {
                double y = 160 - ((r.nextDouble() + t) % 1) * 170, s = 1 + r.nextDouble() * 1.6;
                g.setColor(new Color(255, 190, 90, 200));
                g.fill(new Ellipse2D.Double(r.nextDouble() * 100 + Math.sin(t * Math.PI * 2 + i) * 4, y, s, s));
            }
        }
    },
    LIGHTNING("Blitze", 60, 4f, 12, true) {
        void paint(Graphics2D g, float t) {
            int f = Math.round(t * 20);
            boolean flash = f == 2 || f == 4 || f == 12;
            shade(g, flash ? 0x1F5A61 : 0x0A2229, flash ? 0x0F343B : 0x050F13);
            for (int b = 0; b < 3; b++) {
                float age = ((t + b * 0.37f) % 1f) * 3f;
                if (age > 1) continue;
                Random r = new Random(11 + b * 7);
                Path2D p = new Path2D.Double();
                double x = 22 + b * 28, y = -4;
                p.moveTo(x, y);
                while (y < 160) p.lineTo(x += r.nextDouble() * 26 - 13, y += 9 + r.nextDouble() * 11);
                g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(37, 199, 174, Math.round(90 * (1 - age))));
                g.draw(p);
                g.setStroke(new BasicStroke(1.8f));
                g.setColor(new Color(225, 255, 250, Math.round(255 * (1 - age))));
                g.draw(p);
            }
        }
    },
    GALAXY("Galaxie", 60, 8f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x080A22, 0x1A0B33);
            double w = t * Math.PI * 2;
            int[][] clouds = {{120, 60, 220}, {40, 120, 230}, {230, 70, 160}};
            for (int i = 0; i < 3; i++) {
                double x = 50 + Math.sin(w + i * 2.1) * 26, y = 40 + i * 40 + Math.cos(w + i) * 14;
                Color c = new Color(clouds[i][0], clouds[i][1], clouds[i][2], 150);
                g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), 52, new float[] {0, 1}, new Color[] {c, new Color(c.getRGB() & 0xFFFFFF, true)}));
                g.fillRect(0, 0, 100, 160);
            }
            Random r = new Random(3);
            for (int i = 0; i < 70; i++) {
                double x = r.nextDouble() * 100, y = (r.nextDouble() * 160 + t * 160) % 160, s = 0.6 + r.nextDouble() * 1.4;
                g.setColor(new Color(255, 255, 255, 120 + (int) (120 * Math.abs(Math.sin(w + i)))));
                g.fill(new Ellipse2D.Double(x, y, s, s));
            }
        }
    },
    PULSE("Schnitt", 60, 4f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x182136, 0x0A0E18);
            for (int i = 0; i < 4; i++) slash(g, -110 + ((i / 4f + t) % 1f) * 260, 160, 16, i % 2 == 0 ? 0xD0283C : 0x34405C);
        }
    },
    RAINBOW("Regenbogen", 60, 5f, 12, false) {
        void paint(Graphics2D g, float t) {
            for (int y = 0; y < 160; y += 2) for (int x = 0; x < 100; x += 4) {
                float h = y / 160f - t + (float) Math.sin(x * 0.0628) * 0.06f;
                g.setColor(new Color(Color.HSBtoRGB(h - (float) Math.floor(h), 0.62f, 0.95f)));
                g.fillRect(x, y, 4, 2);
            }
        }
    },
    NINJA("Abtrünniger", 48, 6f, 16, true) {
        void paint(Graphics2D g, float t) {
            scene(g, "ninja", t, 0);
            pulse(g, 45, 39.5, 4.5f, 0xFF2030, t, 0.5f);
            pulse(g, 54, 40, 4.5f, 0xFF2030, t, 0.5f);
            feathers(g, t, 0x0A0A0E, 12);
        }
    },
    FOX("Neunschwanz", 48, 4f, 16, true) {
        void paint(Graphics2D g, float t) {
            scene(g, "fox", t, 1.5f);
            pulse(g, 38, 60, 8, 0xFFE27A, t, 0.6f);
            pulse(g, 56, 60, 8, 0xFFE27A, t, 0.6f);
            embers(g, t, 0xFFB347, 26);
        }
    },
    PIRATE("Kapitän", 48, 6f, 16, true) {
        void paint(Graphics2D g, float t) {
            scene(g, "pirate", t, 0.7f);
            pulse(g, 34, 14, 34, 0xFFD98A, t, 0.35f);
            embers(g, t, 0xE8F6FF, 16);
        }
    },
    ONI("Oni-Samurai", 48, 4.5f, 16, true) {
        void paint(Graphics2D g, float t) {
            scene(g, "oni", t, 0.5f);
            pulse(g, 57.5, 39, 7, 0xFF1A1A, t, 0.75f);
            pulse(g, 50, 118, 34, 0xFF2A10, (t + 0.5f) % 1f, 0.35f);
            embers(g, t, 0xFF5A2A, 28);
        }
    },
    DRAGON("Schwarzer Drache", 48, 5f, 16, true) {
        void paint(Graphics2D g, float t) {
            scene(g, "dragon", t, 0.6f);
            float flash = Math.max(0, (float) Math.sin(t * Math.PI * 6)) * (t < 0.34f ? 0.28f : 0);
            g.setColor(new Color(0.75f, 0.55f, 1f, flash));
            g.fillRect(0, 0, 100, 160);
            pulse(g, 42.5, 60, 11, 0xB070FF, t, 0.8f);
            pulse(g, 57.5, 59.5, 11, 0xB070FF, t, 0.8f);
        }
    },
    CLOUDS("Rote Wolken", 60, 9f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x15151B, 0x08080B);
            Random r = new Random(5);
            for (int i = 0; i < 6; i++) {
                double y = 14 + i * 26, x = ((r.nextDouble() * 170 + t * 170) % 170) - 35, k = 0.75 + r.nextDouble() * 0.5;
                Area a = new Area(new Ellipse2D.Double(x - 24 * k, y - 6 * k, 48 * k, 14 * k));
                a.add(new Area(new Ellipse2D.Double(x - 16 * k, y - 14 * k, 20 * k, 20 * k)));
                a.add(new Area(new Ellipse2D.Double(x - 2 * k, y - 11 * k, 18 * k, 17 * k)));
                a.add(new Area(new Ellipse2D.Double(x - 32 * k, y - 1 * k, 24 * k, 8 * k)));
                g.setColor(new Color(0xF4EEEE));
                g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(a);
                g.setColor(new Color(0xB3121F));
                g.fill(a);
            }
        }
    },
    TOMOE("Blutauge", 60, 5f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x1A0508, 0x050203);
            pulse(g, 50, 72, 62, 0xC01020, t, 0.55f);
            AffineTransform old = g.getTransform();
            g.translate(50, 72);
            g.scale(0.62, 0.62);
            Eyes.TOMOE.iris(g, t);
            g.setTransform(old);
            embers(g, t, 0xE0203A, 18);
        }
    },
    PIRATEFLAG("Piratenflagge", 60, 3.5f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x1B1C22, 0x0A0A0D);
            AffineTransform old = g.getTransform();
            double w = t * Math.PI * 2;
            g.translate(50 + Math.sin(w) * 1.5, 70 + Math.cos(w) * 1.5);
            g.rotate(Math.sin(w) * 0.04);
            for (int s = -1; s <= 1; s += 2) {
                AffineTransform in = g.getTransform();
                g.rotate(s * 0.72);
                g.setColor(new Color(0xD9DEE6));
                g.fill(new Rectangle2D.Double(-2.2, -52, 4.4, 84));
                g.setColor(new Color(0xB3121F));
                g.fill(new Rectangle2D.Double(-2.6, 34, 5.2, 18));
                g.setColor(new Color(0xD8A93A));
                g.fill(new Rectangle2D.Double(-8, 31, 16, 3.6));
                g.setTransform(in);
            }
            g.setColor(new Color(0xF2EEE4));
            g.fill(new Ellipse2D.Double(-24, -30, 48, 44));
            g.fill(new RoundRectangle2D.Double(-14, 4, 28, 20, 9, 9));
            g.setColor(new Color(0x101014));
            g.fill(new Ellipse2D.Double(-17, -14, 13, 14));
            g.fill(new Ellipse2D.Double(4, -14, 13, 14));
            g.fill(new Polygon(new int[] {0, -4, 4}, new int[] {1, 9, 9}, 3));
            g.setStroke(new BasicStroke(1.8f));
            for (int i = -2; i <= 2; i++) g.draw(new Line2D.Double(i * 5, 13, i * 5, 23));
            g.setColor(new Color(0xFF2A2A));
            g.fill(new Ellipse2D.Double(8.5 + Math.sin(w), -9, 4, 4));
            g.setTransform(old);
            // Falten, die durch den Stoff laufen
            for (int y = 0; y < 160; y += 2) {
                double f = Math.sin(y * 0.0785 - w * 1);
                g.setColor(f > 0 ? new Color(1f, 1f, 1f, (float) f * 0.09f) : new Color(0f, 0f, 0f, (float) -f * 0.3f));
                g.fillRect(0, y, 100, 2);
            }
        }
    },
    BLADES("Drei Klingen", 48, 5f, 16, true) {
        void paint(Graphics2D g, float t) {
            scene(g, "blades", t, 0);
            arcs(g, t, 0x7CFFB0, 3, 0.8f);
            embers(g, t, 0x9CFFC4, 16);
        }
    },
    REAPER("Seelenernter", 48, 5f, 16, true) {
        void paint(Graphics2D g, float t) {
            scene(g, "reaper", t, 0.8f);
            pulse(g, 44, 57.5, 8, 0x4AC8FF, t, 0.8f);
            pulse(g, 52.6, 57.5, 8, 0x4AC8FF, t, 0.8f);
            embers(g, t, 0x7CD8FF, 28);
        }
    },
    SLASH("Klingensturm", 48, 2.6f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x06140F, 0x02070A);
            arcs(g, t, 0x35E08A, 7, 1f);
            embers(g, t, 0xB8FFD8, 14);
        }
    },
    AURORA("Nordlicht", 60, 9f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x050A1E, 0x0B2233);
            stars(g, t, 40, 0);
            double w = t * Math.PI * 2;
            int[] c = {0x2BFFA0, 0x36D8FF, 0xB45CFF};
            for (int b = 0; b < 3; b++) for (int x = 0; x < 100; x += 2) {
                double y = 30 + b * 20 + Math.sin(x * 0.0628 * 1.0 + w + b * 2) * 9 + Math.sin(x * 0.1257 - w + b) * 5, h = 44 + 14 * Math.sin(x * 0.188 + w * 2 + b);
                Color k = new Color(c[b]);
                g.setPaint(new GradientPaint(0, (float) (y - h * 0.3), new Color(k.getRed(), k.getGreen(), k.getBlue(), 0), 0, (float) y, new Color(k.getRed(), k.getGreen(), k.getBlue(), 120), false));
                g.fill(new Rectangle2D.Double(x, y - h * 0.3, 2.1, h * 0.3));
                g.setPaint(new GradientPaint(0, (float) y, new Color(k.getRed(), k.getGreen(), k.getBlue(), 120), 0, (float) (y + h), new Color(k.getRed(), k.getGreen(), k.getBlue(), 0), false));
                g.fill(new Rectangle2D.Double(x, y, 2.1, h));
            }
            g.setColor(new Color(0x03070C));
            Path2D p = new Path2D.Double();
            p.moveTo(0, 160);
            for (int i = 0; i <= 20; i++) p.lineTo(i * 5, i % 2 == 0 ? 146 - (i * 7) % 11 : 126 - (i * 13) % 17);
            p.lineTo(100, 160);
            g.fill(p);
        }
    },
    MAGMA("Magma", 60, 7f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0xFFB030, 0xE8300C);
            double w = t * Math.PI * 2;
            Random r = new Random(17);
            for (int i = 0; i < 40; i++) {
                double cx = (i % 5) * 24 + (i / 5 % 2) * 12 - 4 + Math.sin(w + i * 1.3) * 2, cy = i / 5 * 21 + 6 + Math.cos(w + i) * 2;
                Path2D p = new Path2D.Double();
                int n = 7;
                for (int q = 0; q < n; q++) {
                    double a = q * Math.PI * 2 / n + r.nextDouble() * 0.5, d = 10.5 + r.nextDouble() * 3.5 + Math.sin(w + i) * 0.7;
                    if (q == 0) p.moveTo(cx + Math.cos(a) * d, cy + Math.sin(a) * d);
                    else p.lineTo(cx + Math.cos(a) * d, cy + Math.sin(a) * d);
                }
                p.closePath();
                g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), 14, new float[] {0.3f, 1}, new Color[] {new Color(0x150A0A), new Color(0x4A140A)}));
                g.fill(p);
            }
            embers(g, t, 0xFFE08A, 20);
        }
    },
    NEONCITY("Neonstadt", 60, 5f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x120630, 0x4A0F55);
            stars(g, t, 24, 0);
            g.setPaint(new GradientPaint(0, 34, new Color(0xFFE05A), 0, 84, new Color(0xFF2E88)));
            g.fill(new Ellipse2D.Double(22, 32, 56, 56));
            g.setColor(new Color(0x2C0A44));
            for (int i = 0; i < 5; i++) g.fill(new Rectangle2D.Double(20, 60 + i * 6, 60, 1 + i * 0.7));
            g.setColor(new Color(0x0A0420));
            g.fillRect(0, 90, 100, 70);
            g.setStroke(new BasicStroke(0.9f));
            g.setColor(new Color(0x36E0FF));
            for (int i = -8; i <= 8; i++) g.draw(new Line2D.Double(50 + i * 5, 90, 50 + i * 26, 160));
            for (int i = 0; i < 9; i++) {
                double k = (i + t) / 9.0, y = 90 + 70 * k * k;
                g.draw(new Line2D.Double(0, y, 100, y));
            }
            int[] h = {24, 40, 18, 32, 50, 22, 36, 28, 44, 20};
            for (int i = 0; i < 10; i++) {
                g.setColor(new Color(0x0C0524));
                g.fill(new Rectangle2D.Double(i * 10, 90 - h[i] * 0.6, 10.2, h[i] * 0.6));
                for (int q = 0; q < h[i] / 7; q++) {
                    g.setColor(new Color((i * 7 + q * 3) % 3 == 0 ? 0xFF4FA8 : 0xFFE27A));
                    if (Math.sin(t * Math.PI * 2 + i * 3 + q * 5) > -0.6) g.fill(new Rectangle2D.Double(i * 10 + 2 + q % 2 * 4, 86 - q * 4, 2, 2));
                }
            }
        }
    },
    BLACKHOLE("Schwarzes Loch", 60, 6f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x05040C, 0x0C0718);
            stars(g, t, 60, 0);
            AffineTransform old = g.getTransform();
            g.translate(50, 76);
            g.rotate(-0.35);
            for (int ring = 0; ring < 26; ring++) {
                double rx = 23 + ring * 1.15, ry = rx * 0.34;
                for (int q = 0; q < 12; q++) {
                    double a = q * 30 + t * 360 * (ring % 2 + 1) + ring * 17;
                    float h = 0.03f + ring * 0.004f, b = (float) (0.45 + 0.55 * Math.pow(Math.sin(Math.toRadians(a) * 0.5 + ring), 2));
                    Color c = Color.getHSBColor(h, 0.35f + ring * 0.025f, b);
                    g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 230 - ring * 6));
                    g.setStroke(new BasicStroke(1.5f));
                    g.draw(new Arc2D.Double(-rx, -ry, rx * 2, ry * 2, a, 24, Arc2D.OPEN));
                }
            }
            g.setColor(new Color(0xFFE9C0));
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Ellipse2D.Double(-20, -20, 40, 40));
            g.setColor(Color.BLACK);
            g.fill(new Ellipse2D.Double(-19, -19, 38, 38));
            for (int ring = 0; ring < 7; ring++) {
                double rx = 25 + ring * 4, ry = rx * 0.3;
                g.setColor(new Color(255, 190 - ring * 14, 110 - ring * 12, 210 - ring * 22));
                g.setStroke(new BasicStroke(2.2f));
                g.draw(new Arc2D.Double(-rx, -ry, rx * 2, ry * 2, 185, 170, Arc2D.OPEN));
            }
            g.setTransform(old);
        }
    },
    KOI("Koi-Teich", 60, 8f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x0B3B4A, 0x061E2B);
            double w = t * Math.PI * 2;
            for (int i = 0; i < 4; i++) {
                double k = (t + i * 0.25) % 1;
                g.setColor(new Color(1f, 1f, 1f, (float) (0.3 * (1 - k))));
                g.setStroke(new BasicStroke(1.1f));
                double s = 6 + k * 34, x = 20 + i * 23 % 70, y = 24 + i * 41 % 130;
                g.draw(new Ellipse2D.Double(x - s, y - s * 0.8, s * 2, s * 1.6));
            }
            for (int f = 0; f < 3; f++) {
                double a = w + f * Math.PI * 2 / 3, x = 50 + Math.cos(a) * 27, y = 80 + Math.sin(a) * 48, dir = Math.atan2(Math.cos(a) * 48, -Math.sin(a) * 27);
                AffineTransform old = g.getTransform();
                g.translate(x, y);
                g.rotate(dir);
                double tail = Math.sin(w * 6 + f) * 6;
                Path2D p = new Path2D.Double();
                p.moveTo(22, 0);
                p.curveTo(14, -10, -6, -9, -16, tail * 0.4);
                p.lineTo(-30, tail - 8);
                p.lineTo(-25, tail);
                p.lineTo(-30, tail + 8);
                p.lineTo(-16, tail * 0.4);
                p.curveTo(-6, 9, 14, 10, 22, 0);
                g.setColor(new Color(0xF7F3EA));
                g.fill(p);
                for (int s = -1; s <= 1; s += 2) g.fill(new Polygon(new int[] {8, -2, 2}, new int[] {s * 6, s * 15, s * 6}, 3));
                Shape clip = g.getClip();
                g.clip(p);
                g.setColor(new Color(f == 1 ? 0x1B1B22 : 0xE2431E));
                g.fill(new Ellipse2D.Double(8, -8, 12, 11));
                g.fill(new Ellipse2D.Double(-12, -4, 16, 12));
                g.setClip(clip);
                g.setColor(Color.BLACK);
                g.fill(new Ellipse2D.Double(15, -5.6, 2, 2));
                g.fill(new Ellipse2D.Double(15, 3.6, 2, 2));
                g.setTransform(old);
            }
            falling(g, t, 0xFFC4DC, 9);
        }
    },
    CODE("Code-Regen", 60, 5f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x02140A, 0x010805);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 8));
            Random r = new Random(2);
            for (int col = 0; col < 17; col++) {
                double head = r.nextDouble(), speed = 1 + r.nextInt(2);
                int len = 9 + r.nextInt(9);
                for (int q = 0; q < len; q++) {
                    double y = (head + t * speed) % 1 * 240 - q * 8;
                    if (y < -8 || y > 168) continue;
                    float k = 1 - q / (float) len;
                    g.setColor(q == 0 ? new Color(0xE8FFF0) : new Color(40, 255, 120, Math.round(230 * k)));
                    g.drawString(String.valueOf("01ABCDEF<>#$%&KNMES7".charAt((col * 7 + q * 3 + (int) (t * 20)) % 20)), col * 6, (float) y);
                }
            }
        }
    },
    METEORS("Sternschnuppen", 60, 5f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x070A24, 0x2A1450);
            stars(g, t, 70, 1);
            Random r = new Random(6);
            for (int i = 0; i < 7; i++) {
                double k = (r.nextDouble() + t * (1 + i % 2)) % 1, x = 130 - k * 170 + r.nextDouble() * 40, y = -30 + k * 200 - r.nextDouble() * 40, l = 26 + r.nextDouble() * 20;
                g.setPaint(new GradientPaint((float) x, (float) y, new Color(255, 255, 255, 235), (float) (x + l * 0.7), (float) (y - l), new Color(150, 180, 255, 0)));
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(x, y, x + l * 0.7, y - l));
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(x - 1.5, y - 1.5, 3, 3));
            }
        }
    },
    SNOWNIGHT("Schneenacht", 60, 8f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x0A1636, 0x2C4C7A);
            g.setColor(new Color(0xF2F4FF));
            g.fill(new Ellipse2D.Double(60, 14, 24, 24));
            for (int row = 0; row < 3; row++) {
                g.setColor(new Color(new int[] {0x1E3A60, 0x14294A, 0x0C1B34}[row]));
                for (int i = 0; i < 7; i++) {
                    double x = i * 18 - 8 + row * 7, y = 112 + row * 16, h = 34 + (i * 11 + row * 7) % 16;
                    for (int q = 0; q < 3; q++) {
                        Path2D p = new Path2D.Double();
                        p.moveTo(x, y - h + q * h * 0.25);
                        p.lineTo(x + 5 + q * 3, y - h * 0.5 + q * h * 0.25);
                        p.lineTo(x - 5 - q * 3, y - h * 0.5 + q * h * 0.25);
                        g.fill(p);
                    }
                }
            }
            g.setColor(new Color(0xE6EEFA));
            g.fill(new Ellipse2D.Double(-30, 138, 160, 60));
            Random r = new Random(12);
            for (int i = 0; i < 80; i++) {
                double y = ((r.nextDouble() + t * (1 + i % 2)) % 1) * 170 - 5, x = r.nextDouble() * 100 + Math.sin(t * Math.PI * 2 + i) * 4, s = 0.8 + r.nextDouble() * 1.8;
                g.setColor(new Color(255, 255, 255, 220));
                g.fill(new Ellipse2D.Double(x, y, s, s));
            }
        }
    },
    HEX("Hexagon", 60, 4f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x0D1420, 0x05080E);
            for (int row = -1; row < 13; row++) for (int col = -1; col < 8; col++) {
                double x = col * 15.6 + (row & 1) * 7.8, y = row * 13.5, d = Math.hypot(x - 50, y - 80) / 95;
                float k = (float) Math.pow(0.5 + 0.5 * Math.cos((d - t) * Math.PI * 4), 6);
                Path2D p = new Path2D.Double();
                for (int q = 0; q < 6; q++) {
                    double a = Math.toRadians(60 * q + 30);
                    if (q == 0) p.moveTo(x + Math.cos(a) * 8, y + Math.sin(a) * 8);
                    else p.lineTo(x + Math.cos(a) * 8, y + Math.sin(a) * 8);
                }
                p.closePath();
                g.setColor(new Color(0.82f, 0.16f, 0.24f, 0.1f + 0.75f * k));
                g.fill(p);
                g.setColor(new Color(1f, 0.55f, 0.6f, 0.2f + 0.7f * k));
                g.setStroke(new BasicStroke(0.9f));
                g.draw(p);
            }
        }
    },
    VOIDEYE("Auge der Leere", 60, 5f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x14040A, 0x040104);
            pulse(g, 50, 76, 66, 0xE01030, t, 0.45f);
            AffineTransform old = g.getTransform();
            g.translate(50, 76);
            Path2D lid = new Path2D.Double();
            lid.moveTo(-47, 0);
            lid.quadTo(0, -52, 47, 0);
            lid.quadTo(0, 52, -47, 0);
            g.setColor(new Color(0x07020A));
            g.fill(lid);
            Shape clip = g.getClip();
            g.clip(lid);
            g.scale(0.52, 0.52);
            Eyes.ABYSS.iris(g, t);
            g.setTransform(old);
            g.translate(50, 76);
            g.setClip(clip == null ? null : clip);
            g.setColor(new Color(0xFF5A68));
            g.setStroke(new BasicStroke(1.8f));
            g.draw(lid);
            g.setTransform(old);
            embers(g, t, 0xFF3A50, 22);
        }
    },
    RIPPLES("Ringwelt", 60, 6f, 12, true) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x6A55A0, 0x2A1E48);
            for (int i = 11; i >= 0; i--) {
                double r = 8 + ((i + t) % 12) * 9.5;
                g.setColor(new Color(0x1C1232));
                g.setStroke(new BasicStroke(2.6f));
                g.draw(new Ellipse2D.Double(50 - r, 76 - r, r * 2, r * 2));
            }
            for (int ring = 0; ring < 2; ring++) for (int i = 0; i < 6; i++) {
                AffineTransform old = g.getTransform();
                g.translate(50, 76);
                g.setColor(new Color(0x140A26));
                Eyes.comma(g, i * Math.PI / 3 + t * Math.PI * 2 / 6 * (ring == 0 ? 1 : -1), 22 + ring * 19, 3.6);
                g.setTransform(old);
            }
            g.setColor(new Color(0x140A26));
            g.fill(new Ellipse2D.Double(46, 72, 8, 8));
        }
    },
    GREATWAVE("Große Welle", 60, 5f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0xF2DDB0, 0xE8B98A);
            g.setColor(new Color(0xD2402C));
            g.fill(new Ellipse2D.Double(54, 16, 32, 32));
            double w = t * Math.PI * 2;
            int[] c = {0x6FA8C8, 0x2F6E9E, 0x16426E, 0x0B2747};
            for (int l = 0; l < 4; l++) {
                Path2D p = new Path2D.Double();
                p.moveTo(-2, 162);
                for (int x = -2; x <= 102; x++) {
                    double a = x * 0.0628 * (1 + l % 2) + w * (l % 2 == 0 ? 1 : -1) + l * 1.7;
                    p.lineTo(x, 70 + l * 21 - Math.pow(0.5 + 0.5 * Math.sin(a), 2.4) * 30);
                }
                p.lineTo(102, 162);
                p.closePath();
                g.setColor(new Color(c[l]));
                g.fill(p);
                g.setColor(new Color(0xFBF6EA));
                g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(p);
                for (int x = 0; x < 100; x += 4) {
                    double a = x * 0.0628 * (1 + l % 2) + w * (l % 2 == 0 ? 1 : -1) + l * 1.7, q = 0.5 + 0.5 * Math.sin(a);
                    if (q > 0.72) g.fill(new Ellipse2D.Double(x - 2.4, 70 + l * 21 - Math.pow(q, 2.4) * 30 - 3.4 + (x % 3), 5, 5));
                }
            }
        }
    },
    ROYAL("Krone", 60, 4f, 12, false) {
        void paint(Graphics2D g, float t) {
            shade(g, 0x2A0A12, 0x0C0508);
            AffineTransform old = g.getTransform();
            g.translate(50, 72);
            g.setColor(new Color(0xD0283C));
            g.fill(new Ellipse2D.Double(-34, -34, 68, 68));
            g.setPaint(new GradientPaint(0, -18, new Color(0xFFF2B8), 0, 18, new Color(0xE09A1C)));
            g.fill(crown(23));
            g.setTransform(old);
            g.setColor(new Color(0xE0A832));
            g.setStroke(new BasicStroke(2.4f));
            g.draw(new Ellipse2D.Double(13, 35, 74, 74));
            // Lichtstreifen, der über das Zeichen läuft
            float x = t * 220 - 60;
            g.setPaint(new LinearGradientPaint(new Point2D.Double(x - 14, 0), new Point2D.Double(x + 14, 10), new float[] {0, 0.5f, 1}, new Color[] {new Color(255, 255, 255, 0), new Color(255, 255, 255, 110), new Color(255, 255, 255, 0)}));
            g.fillRect(0, 0, 100, 160);
            embers(g, t, 0xFFD870, 12);
        }
    };

    final String id = name().toLowerCase(Locale.ROOT), label;
    /** Besondere Umhänge muss der Owner freigeben. */
    final boolean special;
    private final int frames, size;
    private final float seconds;
    private final ResourceLocation location = new ResourceLocation("kanamestrike", "cape/" + name().toLowerCase(Locale.ROOT));
    private volatile int[][] ready;
    private volatile boolean working;
    private boolean uploaded;
    private long used, drawn;
    private float phase;
    private int turn;
    final String speedKey = "cape." + name().toLowerCase(Locale.ROOT) + ".speed", smoothKey = "cape." + name().toLowerCase(Locale.ROOT) + ".smooth";

    private static IntBuffer buffer;
    private static int[] mixed;
    private static final ExecutorService painter = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Kaname Cape");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    Cape(String label, int frames, float seconds, int size, boolean special) {
        this.label = label;
        this.frames = frames;
        this.seconds = seconds;
        this.size = size;
        this.special = special;
    }

    /** Zeichnet das Motiv auf 100x160 Einheiten. t läuft von 0 bis 1 und schließt nahtlos. */
    abstract void paint(Graphics2D g, float t);

    static Cape byId(String id) {
        for (Cape c : values()) if (c.id.equals(id)) return c;
        return null;
    }

    /** Reihenfolge im Menü: die großen Anime-Motive zuerst. */
    static final Cape[] SORTED = {BLADES, NINJA, REAPER, FOX, ONI, DRAGON, PIRATE, BLACKHOLE, SLASH, VOIDEYE, RIPPLES, MAGMA, NEONCITY, AURORA, GREATWAVE, KOI, METEORS, SNOWNIGHT, CODE, HEX, ROYAL, TOMOE, CLOUDS, PIRATEFLAG, FLAMES, LIGHTNING, GALAXY, KANAME, MOON, SAKURA, STORM, WAVES, PETALS, LEAVES, PULSE, RAINBOW};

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

    boolean animated() {
        return frames > 1;
    }

    /** Textur für dieses Bild oder null, solange noch gezeichnet wird. Nur im Render-Thread aufrufen. */
    ResourceLocation texture() {
        long now = System.currentTimeMillis();
        used = now;
        int[][] f = ready;
        if (f == null) {
            if (!working) {
                working = true;
                painter.execute(this::prepare);
            }
            return uploaded ? location : null;
        }
        if (!uploaded) {
            BufferedImage base = new BufferedImage(64 * size, 32 * size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = base.createGraphics();
            g.setColor(new Color(f[0][size * 10 * size * 8 + 2]));
            g.fillRect(0, 0, 22 * size, 17 * size);
            g.dispose();
            Minecraft.getMinecraft().getTextureManager().loadTexture(location, new Uploaded(base));
            uploaded = true;
            upload(f[0], true);
        } else if (frames > 1 && now - drawn >= 33) {
            phase = (phase + Math.min(200, now - drawn) / 1000f / seconds * Settings.range(speedKey, 1f, 0.2f, 3f)) % 1f;
            float p = phase * frames;
            int a = (int) p % frames, t = Math.round((p - (int) p) * 256);
            // Weich: zwischen zwei Bildern überblenden. Sonst hart umschalten wie bei Pixel-Animationen.
            // Die Innenseite sieht man kaum, sie wird nur bei jedem vierten Mal erneuert.
            upload(Settings.on(smoothKey, true) ? mix(f[a], f[(a + 1) % frames], t) : f[a / 4 * 4], ++turn % 4 == 0);
            drawn = now;
        }
        return location;
    }

    private static int[] mix(int[] a, int[] b, int t) {
        if (mixed == null || mixed.length < a.length) mixed = new int[a.length];
        int[] m = mixed;
        int s = 256 - t;
        for (int i = 0; i < a.length; i++) {
            int p = a[i], q = b[i];
            m[i] = 0xFF000000 | ((p & 0xFF00FF) * s + (q & 0xFF00FF) * t) >>> 8 & 0xFF00FF | ((p & 0xFF00) * s + (q & 0xFF00) * t) >>> 8 & 0xFF00;
        }
        return m;
    }

    /** Schreibt das Motiv auf Außen- und Innenseite. */
    private void upload(int[] pixels, boolean inside) {
        int w = 10 * size, h = 16 * size;
        if (buffer == null) buffer = ByteBuffer.allocateDirect(160 * 256 * 4).order(ByteOrder.nativeOrder()).asIntBuffer();
        buffer.clear();
        buffer.put(pixels, 0, w * h).flip();
        GlStateManager.bindTexture(Minecraft.getMinecraft().getTextureManager().getTexture(location).getGlTextureId());
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, size, size, w, h, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, buffer);
        if (inside) GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 12 * size, size, w, h, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, buffer);
    }

    private void prepare() {
        try {
            int[][] out = new int[frames][];
            for (int i = 0; i < frames; i++) {
                BufferedImage face = new BufferedImage(10 * size, 16 * size, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = face.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.scale(size / 10.0, size / 10.0);
                paint(g, i / (float) frames);
                g.dispose();
                out[i] = face.getRGB(0, 0, 10 * size, 16 * size, null, 0, 10 * size);
            }
            ready = out;
        } catch (Throwable e) {
            KanameClient.LOG.error("Umhang " + id, e);
        } finally {
            working = false;
        }
    }

    /** Gibt Bilder frei, die seit 20 Sekunden niemand braucht. */
    static void cleanup() {
        long now = System.currentTimeMillis();
        for (Cape c : values()) if (c.ready != null && c.uploaded && c.frames > 1 && now - c.used > 8000) c.ready = null;
    }

    /** Textur ohne Kopie im Arbeitsspeicher. */
    static final class Uploaded extends AbstractTexture {
        Uploaded(BufferedImage img) {
            this(img, true);
        }

        Uploaded(BufferedImage img, boolean soft) {
            TextureUtil.uploadTextureImageAllocate(getGlTextureId(), img, soft, true);
        }

        @Override
        public void loadTexture(IResourceManager m) {}
    }

    /* ---------- Pinsel ---------- */
    static void shade(Graphics2D g, int top, int bottom) {
        g.setPaint(new GradientPaint(0, 0, new Color(top), 0, 160, new Color(bottom)));
        g.fillRect(0, 0, 100, 160);
    }

    static void slash(Graphics2D g, float y, float height, float w, int color) {
        Path2D p = new Path2D.Double();
        p.moveTo(-5, y + 62);
        p.lineTo(105, y);
        p.lineTo(105, y + w);
        p.lineTo(-5, y + 62 + w);
        p.closePath();
        g.setColor(new Color(color));
        g.fill(p);
    }

    static void falling(Graphics2D g, float t, int color, int count) {
        Random r = new Random(9);
        AffineTransform old = g.getTransform();
        for (int i = 0; i < count; i++) {
            double k = (r.nextDouble() + t) % 1, s = 3 + r.nextDouble() * 4, x = r.nextDouble() * 110;
            g.translate(((x - k * 40 + 220) % 110) - 5, k * 180 - 10);
            g.rotate(t * Math.PI * 2 + i);
            g.scale(1, 0.45 + 0.4 * Math.abs(Math.sin(t * Math.PI * 2 + i)));
            Path2D p = new Path2D.Double();
            p.moveTo(-s, 0);
            p.quadTo(0, -s, s, 0);
            p.quadTo(0, s, -s, 0);
            g.setColor(new Color(color));
            g.fill(p);
            g.setTransform(old);
        }
    }

    static void art(Graphics2D g, String name, int left) {
        try (InputStream in = Cape.class.getResourceAsStream("/assets/kanamestrike/art/" + name + ".jpg")) {
            g.drawImage(ImageIO.read(in), 0, 0, 100, 160, left, 0, left + 527, 844, null);
        } catch (Exception e) {
            KanameClient.LOG.error("Bild fehlt: " + name, e);
        }
    }

    private static final Map<String, BufferedImage> art = new ConcurrentHashMap<String, BufferedImage>();

    /** Großes Motiv, das langsam atmet. wave lässt es zeilenweise flimmern wie Hitze oder Wasser. */
    static void scene(Graphics2D g, String name, float t, float wave) {
        BufferedImage img = art.get(name);
        if (img == null) {
            try (InputStream in = Cape.class.getResourceAsStream("/assets/kanamestrike/art/cape_" + name + ".jpg")) {
                art.put(name, img = ImageIO.read(in));
            } catch (Exception e) {
                throw new IllegalStateException("Bild fehlt: " + name, e);
            }
        }
        double w = t * Math.PI * 2, zoom = 1.07 + 0.025 * Math.sin(w), iw = 100 * zoom, ih = 160 * zoom, x = (100 - iw) / 2 + Math.sin(w) * 0.9, y = (160 - ih) / 2 + Math.cos(w) * 1.1;
        if (wave == 0) {
            g.drawImage(img, new AffineTransform(iw / img.getWidth(), 0, 0, ih / img.getHeight(), x, y), null);
            return;
        }
        Shape clip = g.getClip();
        for (int row = 0; row < 160; row += 2) {
            g.setClip(new Rectangle2D.Double(0, row, 100, 2.2));
            double dx = Math.sin(row * 0.157 - w * 2) * wave;
            g.drawImage(img, new AffineTransform(iw / img.getWidth(), 0, 0, ih / img.getHeight(), x + dx, y), null);
        }
        g.setClip(clip);
    }

    /** Leuchtpunkt, der an- und abschwillt. */
    static void pulse(Graphics2D g, double x, double y, float radius, int color, float t, float strength) {
        float a = strength * (0.55f + 0.45f * (float) Math.sin(t * Math.PI * 4));
        Color c = new Color(color);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x, y), radius, new float[] {0, 0.25f, 1}, new Color[] {new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(a * 255)), new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(a * 130)), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    static void embers(Graphics2D g, float t, int color, int count) {
        Random r = new Random(21);
        Color c = new Color(color);
        for (int i = 0; i < count; i++) {
            double k = (r.nextDouble() + t * (1 + i % 2)) % 1, s = 0.7 + r.nextDouble() * 1.5, x = r.nextDouble() * 100 + Math.sin(t * Math.PI * 2 + i) * 5;
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (230 * Math.sin(k * Math.PI))));
            g.fill(new Ellipse2D.Double(x, 165 - k * 170, s, s));
        }
    }

    static void feathers(Graphics2D g, float t, int color, int count) {
        Random r = new Random(13);
        AffineTransform old = g.getTransform();
        for (int i = 0; i < count; i++) {
            double k = (r.nextDouble() + t) % 1, s = 4 + r.nextDouble() * 5;
            g.translate(r.nextDouble() * 100 + Math.sin(t * Math.PI * 2 + i) * 9, k * 180 - 10);
            g.rotate(Math.sin(t * Math.PI * 2 + i * 1.7) * 0.9 + i);
            Path2D p = new Path2D.Double();
            p.moveTo(-s, 0);
            p.quadTo(0, -s * 0.5, s, 0);
            p.quadTo(0, s * 0.35, -s, 0);
            g.setColor(new Color(color));
            g.fill(p);
            g.setColor(new Color(0x4A4A58));
            g.setStroke(new BasicStroke(0.5f));
            g.draw(new Line2D.Double(-s * 1.2, 0, s * 0.8, 0));
            g.setTransform(old);
        }
    }

    /** Krone mit fünf Zacken um den Nullpunkt, r ist die halbe Breite. Das ist auch das Zeichen vom Client. */
    static Path2D crown(double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(-r * 0.86, r * 0.62);
        p.lineTo(-r, -r * 0.42);
        p.lineTo(-r * 0.46, r * 0.06);
        p.lineTo(0, -r * 0.8);
        p.lineTo(r * 0.46, r * 0.06);
        p.lineTo(r, -r * 0.42);
        p.lineTo(r * 0.86, r * 0.62);
        p.closePath();
        return p;
    }

    /** Schwertbögen, die über den Stoff ziehen. */
    static void arcs(Graphics2D g, float t, int color, int count, float strength) {
        Color c = new Color(color);
        Random r = new Random(19);
        for (int i = 0; i < count; i++) {
            double k = (t + i / (double) count) % 1, tilt = (r.nextDouble() - 0.5) * 2.4 + (i % 2) * Math.PI, y = 30 + r.nextDouble() * 100, rad = 46 + r.nextDouble() * 26;
            float a = (float) Math.sin(Math.min(1, k * 1.6) * Math.PI) * strength;
            if (a <= 0.01) continue;
            AffineTransform old = g.getTransform();
            g.translate(50, y);
            g.rotate(tilt);
            double sweep = 150 * Math.min(1, k * 2.4), from = -75 + k * 60;
            for (int w = 0; w < 3; w++) {
                g.setColor(w == 2 ? new Color(1f, 1f, 1f, a) : new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(255 * a * (w == 0 ? 0.25f : 0.7f))));
                g.setStroke(new BasicStroke(new float[] {9, 4, 1.4f}[w], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(-rad, -rad * 0.55, rad * 2, rad * 1.1, from, sweep, Arc2D.OPEN));
            }
            g.setTransform(old);
        }
    }

    static void stars(Graphics2D g, float t, int count, int drift) {
        Random r = new Random(31);
        for (int i = 0; i < count; i++) {
            double x = r.nextDouble() * 100, y = (r.nextDouble() * 160 + t * 160 * drift) % 160, s = 0.5 + r.nextDouble() * 1.2;
            g.setColor(new Color(255, 255, 255, 90 + (int) (150 * Math.abs(Math.sin(t * Math.PI * 2 + i)))));
            g.fill(new Ellipse2D.Double(x, y, s, s));
        }
    }
}
