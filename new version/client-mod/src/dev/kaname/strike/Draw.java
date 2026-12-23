package dev.kaname.strike;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Zeichen-Helfer. Jeder Aufruf hinterlässt den Zustand, den Minecraft in Menüs erwartet. */
final class Draw {
    /** Neigung aller schrägen Kanten: der "Schnitt" im Kaname-Design. */
    static final float SLANT = 0.28f;
    private static final Map<String, Integer> images = new HashMap<String, Integer>();

    static float zoom = 1;
    private static final java.util.ArrayDeque<Float> zooms = new java.util.ArrayDeque<Float>();

    /* ---------- Sammeln ---------- */
    /** Im Sammel-Modus landen Flächen und Schrift in einem einzigen Zeichenaufruf. Das HUD wird dadurch viel billiger. */
    private static boolean batching, open;
    private static int current;
    private static float tx, ty, tz = 1, white;
    private static final java.util.ArrayDeque<float[]> moves = new java.util.ArrayDeque<float[]>();
    /** Stelle mit weißen Pixeln in jeder Schrift-Textur, damit auch Flächen aus ihr gezeichnet werden können. */
    static final Map<Integer, Float> whites = new HashMap<Integer, Float>();

    static void startBatch() {
        batching = true;
        open = false;
        tx = ty = 0;
        tz = 1;
    }

    static void endBatch() {
        flush();
        batching = false;
    }

    static boolean batching() {
        return batching;
    }

    private static void flush() {
        if (!open) return;
        open = false;
        batching = false;
        end();
        batching = true;
    }

    private static void collect(int id) {
        if (open && current == id) return;
        flush();
        current = id;
        Float w = whites.get(id);
        white = w == null ? 0 : w;
        begin();
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(id);
        Tessellator.getInstance().getWorldRenderer().begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        open = true;
    }

    /** Für alles, was Minecraft selbst zeichnet, zum Beispiel Items: Gesammeltes ausgeben und normale Koordinaten herstellen. */
    static void direct(Runnable draw) {
        if (!batching) {
            draw.run();
            return;
        }
        flush();
        batching = false;
        GlStateManager.pushMatrix();
        GlStateManager.translate(tx, ty, 0f);
        GlStateManager.scale(tz, tz, 1f);
        draw.run();
        GlStateManager.popMatrix();
        batching = true;
    }

    /** Verschiebt und vergrößert alles bis zum nächsten pop. Schrift bleibt dabei scharf. */
    static void push(float x, float y, float z) {
        float s = Face.scale();
        if (batching) {
            moves.push(new float[] {tx, ty, tz});
            tx += Math.round(x * s) / s * tz;
            ty += Math.round(y * s) / s * tz;
            tz *= z;
            zooms.push(zoom);
            zoom *= z;
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(Math.round(x * s) / s, Math.round(y * s) / s, 0f);
        GlStateManager.scale(z, z, 1f);
        zooms.push(zoom);
        zoom *= z;
    }

    static void pop() {
        zoom = zooms.pop();
        if (batching) {
            float[] m = moves.pop();
            tx = m[0];
            ty = m[1];
            tz = m[2];
            return;
        }
        GlStateManager.popMatrix();
    }

    /** Zeichnet nur innerhalb der Fläche. Gilt für Koordinaten direkt unter dem äußersten push(0, 0, z). */
    static void clip(float x, float y, float w, float h) {
        float s = Face.scale();
        int dh = net.minecraft.client.Minecraft.getMinecraft().displayHeight;
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(Math.round(x * s), Math.round(dh - (y + h) * s), Math.max(0, Math.round(w * s)), Math.max(0, Math.round(h * s)));
    }

    static void unclip() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    static int upload(DynamicTexture t) {
        int id = t.getGlTextureId();
        GlStateManager.bindTexture(id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        return id;
    }

    private static int image(String name) {
        Integer id = images.get(name);
        if (id != null) return id;
        BufferedImage img;
        try (InputStream in = Draw.class.getResourceAsStream("/assets/kanamestrike/art/" + name + ".jpg")) {
            img = ImageIO.read(in);
        } catch (Exception e) {
            KanameClient.LOG.error("Bild fehlt: " + name, e);
            img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        }
        id = upload(new DynamicTexture(img));
        images.put(name, id);
        return id;
    }

    private static void begin() {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 771);
        GlStateManager.disableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static void beginTexture(int id) {
        if (batching) {
            collect(id);
            return;
        }
        begin();
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(id);
        Tessellator.getInstance().getWorldRenderer().begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
    }

    private static void beginColor() {
        if (batching) {
            collect(open ? current : Face.TEXT.sheet());
            return;
        }
        begin();
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(7425);
        Tessellator.getInstance().getWorldRenderer().begin(7, DefaultVertexFormats.POSITION_COLOR);
    }

    static void vertex(float x, float y, float u, float v, int c) {
        if (batching) {
            x = tx + x * tz;
            y = ty + y * tz;
        }
        Tessellator.getInstance().getWorldRenderer().pos(x, y, 0).tex(u, v).color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex();
    }

    private static void vertex(float x, float y, int c) {
        if (batching) {
            vertex(x, y, white, white, c);
            return;
        }
        Tessellator.getInstance().getWorldRenderer().pos(x, y, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex();
    }

    static void end() {
        if (batching) return;
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(7424);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static int alpha(int rgb, float a) {
        return (rgb & 0xFFFFFF) | Math.max(0, Math.min(255, Math.round(a * 255))) << 24;
    }

    static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 24; s += 8) r |= Math.round((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * t) << s;
        return r;
    }

    static int hue(float h) {
        return java.awt.Color.HSBtoRGB(h - (float) Math.floor(h), 0.55f, 1f);
    }

    /** Ganze Textur oder Ausschnitt in ein Rechteck. */
    static void texture(int id, float x, float y, float w, float h, float u0, float v0, float u1, float v1) {
        beginTexture(id);
        vertex(x, y + h, u0, v1, -1);
        vertex(x + w, y + h, u1, v1, -1);
        vertex(x + w, y, u1, v0, -1);
        vertex(x, y, u0, v0, -1);
        end();
    }

    static void rect(float x, float y, float w, float h, int c) {
        sideways(x, y, w, h, c, c);
    }

    /** Verlauf von links nach rechts. */
    static void sideways(float x, float y, float w, float h, int left, int right) {
        beginColor();
        vertex(x, y + h, left);
        vertex(x + w, y + h, right);
        vertex(x + w, y, right);
        vertex(x, y, left);
        end();
    }

    /** Fläche mit schrägen Seiten. */
    static void slanted(float x, float y, float w, float h, int c) {
        float s = h * SLANT;
        beginColor();
        vertex(x, y + h, c);
        vertex(x + w - s, y + h, c);
        vertex(x + w, y, c);
        vertex(x + s, y, c);
        end();
    }

    /** Bildausschnitt mit schrägen Seiten, für die Design-Karten. */
    static void slantedImage(String name, float x, float y, float w, float h, int tint) {
        float s = h * SLANT, aspect = 1500f / 844f;
        float uw = Math.min(1, w / h / aspect), u0 = Math.min(1 - uw, 0.32f), us = uw * s / w;
        beginTexture(image(name));
        vertex(x, y + h, u0, 0.96f, tint);
        vertex(x + w - s, y + h, u0 + uw - us, 0.96f, tint);
        vertex(x + w, y, u0 + uw, 0.04f, tint);
        vertex(x + s, y, u0 + us, 0.04f, tint);
        end();
    }

    /** Hintergrund füllt den Bildschirm und folgt leicht der Maus. */
    static void background(Theme t, int w, int h, int mouseX, int mouseY) {
        float aspect = 1500f / 844f, scale = 1.05f;
        float iw = Math.max(w, h * aspect) * scale, ih = iw / aspect;
        float mx = (mouseX / (float) Math.max(1, w) - 0.5f) * 0.03f * w, my = (mouseY / (float) Math.max(1, h) - 0.5f) * 0.03f * h;
        float x = (w - iw) * 0.72f - mx * 0.5f, y = (h - ih) / 2 - my * 0.5f;
        beginTexture(image(t.id));
        vertex(x, y + ih, 0, 1, -1);
        vertex(x + iw, y + ih, 1, 1, -1);
        vertex(x + iw, y, 1, 0, -1);
        vertex(x, y, 0, 0, -1);
        end();
    }

    /** Fallende Blätter, Blüten oder Regen. Kommt ohne gespeicherten Zustand aus. */
    static void particles(Theme t, int w, int h) {
        Random r = new Random(7);
        float time = (System.currentTimeMillis() % 3600000L) / 1000f;
        boolean rain = t == Theme.STORM;
        beginColor();
        for (int i = 0; i < (rain ? 90 : 34); i++) {
            float sx = r.nextFloat(), sy = r.nextFloat(), speed = 0.6f + r.nextFloat() * 0.8f, size = 0.6f + r.nextFloat();
            if (rain) {
                float p = (sy + time * speed * 1.3f) % 1f, y = p * (h + 40) - 30, x = sx * (w + 60) - p * 50, len = 9 + size * 9;
                int c = 0x40BFEDE6;
                vertex(x - len * 0.2f, y + len, c);
                vertex(x - len * 0.2f + 0.5f, y + len, c);
                vertex(x + 0.5f, y, c);
                vertex(x, y, c);
            } else {
                float p = (sy + time * speed * 0.05f) % 1f;
                float x = ((sx - p * 0.35f + 1f) % 1f) * (w + 20) - 10 + (float) Math.sin(time * speed + i) * 8, y = p * (h + 20) - 10;
                float a = time * speed * 0.8f + i, l = 2.6f * size, b = 1.4f * size * (0.45f + 0.55f * Math.abs((float) Math.cos(time * speed + i * 2)));
                float cx = (float) Math.cos(a), cy = (float) Math.sin(a);
                int c = t == Theme.SAKURA ? 0xD0FFB9D6 : 0xD0C4243A;
                vertex(x - cy * b, y + cx * b, c);
                vertex(x + cx * l, y + cy * l, c);
                vertex(x + cy * b, y - cx * b, c);
                vertex(x - cx * l, y - cy * l, c);
            }
        }
        end();
    }
}
