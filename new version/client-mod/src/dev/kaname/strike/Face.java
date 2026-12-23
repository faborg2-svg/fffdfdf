package dev.kaname.strike;

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.lwjgl.opengl.GL11;

/** Glatte Schrift. Wird in echter Bildschirmgröße gezeichnet, damit sie bei jeder GUI-Größe scharf ist. */
final class Face {
    static final Face TITLE = new Face("BarlowCondensed-BoldItalic");
    static final Face TEXT = new Face("Barlow-SemiBold");
    private static final int FIRST = 32, LAST = 255;

    private final String name;
    private Font base;
    private final Map<Integer, Atlas> sizes = new HashMap<Integer, Atlas>();

    private Face(String name) {
        this.name = name;
    }

    private static final class Atlas {
        int texture, size, line, ascent, pad;
        final int[] x = new int[LAST + 1], y = new int[LAST + 1];
        final float[] advance = new float[LAST + 1];
        final int[] cell = new int[LAST + 1];
    }

    /** Schrift für Java2D, wird für die Umhänge gebraucht. */
    static Font awt(String name, float size) {
        try (InputStream in = Face.class.getResourceAsStream("/assets/kanamestrike/fonts/" + name + ".ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(size);
        } catch (Exception e) {
            return new Font(Font.SANS_SERIF, Font.BOLD, Math.round(size));
        }
    }

    private Atlas atlas(int px) {
        Atlas a = sizes.get(px);
        if (a == null) sizes.put(px, a = build(px));
        return a;
    }

    private Atlas build(int px) {
        if (base == null) {
            try (InputStream in = Face.class.getResourceAsStream("/assets/kanamestrike/fonts/" + name + ".ttf")) {
                base = Font.createFont(Font.TRUETYPE_FONT, in);
            } catch (Exception e) {
                KanameClient.LOG.error("Schrift fehlt: " + name, e);
                base = new Font(Font.SANS_SERIF, Font.BOLD, 12);
            }
        }
        Font font = base.deriveFont((float) px);
        FontRenderContext frc = new FontRenderContext(null, true, true);
        Atlas a = new Atlas();
        a.pad = Math.max(2, px / 5);
        a.ascent = (int) Math.ceil(font.getLineMetrics("Äg", frc).getAscent());
        a.line = a.ascent + (int) Math.ceil(font.getLineMetrics("Äg", frc).getDescent()) + 2;
        a.size = 128;
        while (!layout(a, font, frc)) a.size *= 2;
        BufferedImage img = new BufferedImage(a.size, a.size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setFont(font);
        g.setColor(Color.WHITE);
        for (int c = FIRST; c <= LAST; c++) g.drawString(String.valueOf((char) c), a.x[c] + a.pad, a.y[c] + a.ascent);
        g.dispose();
        // Durchsichtige Pixel weiß färben, sonst bekommen Buchstaben dunkle Ränder.
        int[] data = img.getRGB(0, 0, a.size, a.size, null, 0, a.size);
        for (int i = 0; i < data.length; i++) data[i] |= 0xFFFFFF;
        for (int y = 1; y <= 5; y++) for (int x = 1; x <= 5; x++) data[(a.size - y) * a.size + a.size - x] = -1;
        img.setRGB(0, 0, a.size, a.size, data, 0, a.size);
        a.texture = Draw.upload(new DynamicTexture(img));
        Draw.whites.put(a.texture, 1 - 3f / a.size);
        return a;
    }

    private static boolean layout(Atlas a, Font font, FontRenderContext frc) {
        int x = 0, y = 0;
        for (int c = FIRST; c <= LAST; c++) {
            a.advance[c] = (float) font.getStringBounds(String.valueOf((char) c), frc).getWidth();
            a.cell[c] = (int) Math.ceil(a.advance[c]) + a.pad * 2;
            if (x + a.cell[c] > a.size) {
                x = 0;
                y += a.line;
            }
            if (y + a.line > a.size - 6) return false;
            a.x[c] = x;
            a.y[c] = y;
            x += a.cell[c];
        }
        return true;
    }

    private static int guiScale = 1, guiKey;

    /** Bildschirm-Pixel pro Zeichen-Einheit, inklusive Vergrößerung durch Draw.push. */
    static float scale() {
        Minecraft mc = Minecraft.getMinecraft();
        int key = (mc.displayWidth * 31 + mc.displayHeight) * 31 + mc.gameSettings.guiScale + 1;
        if (key != guiKey) {
            guiKey = key;
            guiScale = new ScaledResolution(mc).getScaleFactor();
        }
        return guiScale * Draw.zoom;
    }

    float width(String s, float size) {
        float scale = scale();
        Atlas a = atlas(Math.max(6, Math.round(size * scale)));
        float w = 0;
        for (char c : s.toCharArray()) w += a.advance[c > LAST || c < FIRST ? '?' : c];
        return w / scale;
    }

    /** y ist die Oberkante der Zeile. */
    void draw(String s, float x, float y, float size, int argb) {
        float scale = scale();
        Atlas a = atlas(Math.max(6, Math.round(size * scale)));
        float k = 1f / scale;
        Draw.beginTexture(a.texture);
        float px = Math.round(x * scale), py = Math.round(y * scale), u = 1f / a.size;
        for (char raw : s.toCharArray()) {
            char c = raw > LAST || raw < FIRST ? '?' : raw;
            float gx = Math.round(px) - a.pad;
            Draw.vertex(gx * k, (py + a.line) * k, a.x[c] * u, (a.y[c] + a.line) * u, argb);
            Draw.vertex((gx + a.cell[c]) * k, (py + a.line) * k, (a.x[c] + a.cell[c]) * u, (a.y[c] + a.line) * u, argb);
            Draw.vertex((gx + a.cell[c]) * k, py * k, (a.x[c] + a.cell[c]) * u, a.y[c] * u, argb);
            Draw.vertex(gx * k, py * k, a.x[c] * u, a.y[c] * u, argb);
            px += a.advance[c];
        }
        Draw.end();
    }

    /** Textur der üblichen HUD-Schriftgröße. */
    int sheet() {
        return atlas(Math.max(6, Math.round(9 * scale()))).texture;
    }

    /** Kürzt mit Punkten, wenn der Text nicht in die Breite passt. */
    void fit(String s, float x, float y, float size, float max, int argb) {
        if (width(s, size) > max) {
            while (s.length() > 1 && width(s + "...", size) > max) s = s.substring(0, s.length() - 1);
            s += "...";
        }
        draw(s, x, y, size, argb);
    }

    void center(String s, float cx, float y, float size, int argb) {
        draw(s, cx - width(s, size) / 2, y, size, argb);
    }
}
