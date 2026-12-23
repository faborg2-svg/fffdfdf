package dev.kaname.strike.core;

import java.nio.ByteBuffer;
import java.util.Random;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

/**
 * Ladebildschirm: dunkler Himmel, ziehende Wolken, Regen und Blitze.
 * Läuft im eigenen Thread von Forge, deshalb nur direkte OpenGL-Aufrufe und keine Minecraft-Klassen.
 */
public final class Storm {
    private static final int SIZE = 256, DROPS = 260;
    private static final float[][] drops = new float[DROPS][4];
    private static final Random random = new Random();
    private static int clouds;
    private static long start, lastFrame, nextBolt, boltTime = -10000;
    private static float[][] bolt = new float[0][];
    /** Zeitpunkt des letzten Bildes. Das Hauptmenü blendet von hier aus weich über. */
    public static volatile long lastSeen;

    public static void draw() {
        long now = System.currentTimeMillis();
        if (clouds == 0) prepare(now);
        lastSeen = now;
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f), t = (now - start) / 1000f, fade = Math.min(1f, t / 1.4f);
        lastFrame = now;
        int w = Display.getWidth(), h = Display.getHeight();
        if (now > nextBolt) strike(now, w, h);
        float age = (now - boltTime) / 1000f;
        // Zwei kurze Lichtstöße hintereinander, wie bei einem echten Blitz
        float flash = age < 0.09f ? 1 - age / 0.12f : age > 0.14f && age < 0.6f ? 0.75f * (1 - (age - 0.14f) / 0.46f) : 0;

        GL11.glViewport(0, 0, w, h);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0, w, h, 0, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glShadeModel(GL11.GL_SMOOTH);

        // Himmel
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glColor4f(0.012f * fade, 0.016f * fade, 0.03f * fade, 1);
        GL11.glVertex2f(0, 0);
        GL11.glVertex2f(w, 0);
        GL11.glColor4f(0.075f * fade, 0.1f * fade, 0.15f * fade, 1);
        GL11.glVertex2f(w, h);
        GL11.glVertex2f(0, h);
        GL11.glEnd();

        // Wolken in drei Ebenen, die unterschiedlich schnell ziehen
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, clouds);
        cloud(w, h, 0.75f, t * 0.006f, 0.10f, 0.27f + flash * 0.42f, 0.33f + flash * 0.5f, 0.46f + flash * 0.5f, 0.85f * fade);
        cloud(w, h, 1.25f, t * 0.011f + 0.4f, 0.55f, 0.17f + flash * 0.3f, 0.21f + flash * 0.36f, 0.31f + flash * 0.44f, 0.75f * fade);
        cloud(w, h, 2.1f, t * 0.02f + 0.7f, 0.3f, 0.03f + flash * 0.1f, 0.04f + flash * 0.12f, 0.065f + flash * 0.16f, 0.62f * fade);
        GL11.glDisable(GL11.GL_TEXTURE_2D);

        if (flash > 0) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            line(9f * h / 720, 0.35f, 0.6f, 1f, 0.10f * flash);
            line(4f * h / 720, 0.55f, 0.78f, 1f, 0.28f * flash);
            line(1.5f * h / 720, 0.95f, 0.98f, 1f, flash);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glColor4f(0.65f, 0.78f, 1f, 0.13f * flash);
            GL11.glVertex2f(0, 0);
            GL11.glVertex2f(w, 0);
            GL11.glColor4f(0.65f, 0.78f, 1f, 0.02f * flash);
            GL11.glVertex2f(w, h);
            GL11.glVertex2f(0, h);
            GL11.glEnd();
        }

        // Regen: vordere Tropfen sind länger, schneller und heller
        GL11.glBegin(GL11.GL_QUADS);
        for (float[] d : drops) {
            float near = d[2];
            d[1] += dt * (0.9f + near * 1.5f);
            d[0] -= dt * (0.9f + near * 1.5f) * 0.16f;
            if (d[1] > 1.1f) {
                d[1] = -0.15f - random.nextFloat() * 0.2f;
                d[0] = random.nextFloat() * 1.25f;
            }
            float x = d[0] * w, y = d[1] * h, len = h * (0.03f + near * 0.07f), wide = Math.max(1f, h / 720f * (0.7f + near)), a = (0.12f + near * 0.34f + flash * 0.25f) * fade;
            GL11.glColor4f(0.68f, 0.8f, 0.95f, 0);
            GL11.glVertex2f(x + len * 0.16f, y - len);
            GL11.glVertex2f(x + len * 0.16f + wide, y - len);
            GL11.glColor4f(0.68f, 0.8f, 0.95f, a);
            GL11.glVertex2f(x + wide, y);
            GL11.glVertex2f(x, y);
        }
        GL11.glEnd();
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static void cloud(int w, int h, float scale, float u, float v, float r, float g, float b, float a) {
        float us = scale * w / h * 0.55f, vs = scale * 0.8f;
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glColor4f(r, g, b, a);
        GL11.glTexCoord2f(u, v);
        GL11.glVertex2f(0, 0);
        GL11.glTexCoord2f(u + us, v);
        GL11.glVertex2f(w, 0);
        GL11.glColor4f(r, g, b, 0);
        GL11.glTexCoord2f(u + us, v + vs);
        GL11.glVertex2f(w, h * 0.86f);
        GL11.glTexCoord2f(u, v + vs);
        GL11.glVertex2f(0, h * 0.86f);
        GL11.glEnd();
    }

    private static void line(float width, float r, float g, float b, float a) {
        GL11.glColor4f(r, g, b, Math.min(1, a));
        GL11.glBegin(GL11.GL_QUADS);
        for (float[] s : bolt) {
            float dx = s[2] - s[0], dy = s[3] - s[1], l = (float) Math.sqrt(dx * dx + dy * dy) + 0.001f, k = width * s[4] / 2, nx = -dy / l * k, ny = dx / l * k;
            GL11.glVertex2f(s[0] - nx, s[1] - ny);
            GL11.glVertex2f(s[0] + nx, s[1] + ny);
            GL11.glVertex2f(s[2] + nx, s[3] + ny);
            GL11.glVertex2f(s[2] - nx, s[3] - ny);
        }
        GL11.glEnd();
    }

    /** Neuer Blitz mit Verästelungen. */
    private static void strike(long now, int w, int h) {
        java.util.List<float[]> out = new java.util.ArrayList<float[]>();
        branch(out, w * (0.12f + random.nextFloat() * 0.76f), -5, 1.57f, h * (0.6f + random.nextFloat() * 0.3f), 1f, h, 0);
        bolt = out.toArray(new float[0][]);
        boltTime = now;
        nextBolt = now + 1000 + random.nextInt(2000);
    }

    private static void branch(java.util.List<float[]> out, float x, float y, float angle, float length, float width, int h, int depth) {
        float step = h * 0.032f;
        while (length > 0 && out.size() < 400) {
            float a = angle + (random.nextFloat() - 0.5f) * 1.5f, nx = x + (float) Math.cos(a) * step, ny = y + (float) Math.sin(a) * step;
            out.add(new float[] {x, y, nx, ny, width});
            if (depth < 3 && random.nextFloat() < 0.24f) branch(out, nx, ny, angle + (random.nextBoolean() ? 0.75f : -0.75f), length * 0.42f, width * 0.5f, h, depth + 1);
            x = nx;
            y = ny;
            length -= step;
            width *= 0.985f;
        }
    }

    private static void prepare(long now) {
        start = lastFrame = now;
        nextBolt = now + 1300;
        for (float[] d : drops) {
            d[0] = random.nextFloat() * 1.25f;
            d[1] = random.nextFloat();
            d[2] = (float) Math.pow(random.nextFloat(), 2.2);
        }
        // Nahtloses Wolkenrauschen aus fünf Ebenen
        Random seed = new Random(11);
        float[] sum = new float[SIZE * SIZE];
        for (int octave = 0, cells = 4; octave < 5; octave++, cells *= 2) {
            float[] grid = new float[cells * cells];
            for (int i = 0; i < grid.length; i++) grid[i] = seed.nextFloat();
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
                float fx = x * cells / (float) SIZE, fy = y * cells / (float) SIZE;
                int ix = (int) fx, iy = (int) fy, jx = (ix + 1) % cells, jy = (iy + 1) % cells;
                float a = fx - ix, b = fy - iy;
                a = a * a * (3 - 2 * a);
                b = b * b * (3 - 2 * b);
                sum[y * SIZE + x] += ((grid[iy * cells + ix] * (1 - a) + grid[iy * cells + jx] * a) * (1 - b) + (grid[jy * cells + ix] * (1 - a) + grid[jy * cells + jx] * a) * b) / (1 << octave + 1);
            }
        }
        ByteBuffer data = ByteBuffer.allocateDirect(SIZE * SIZE * 4);
        for (float f : sum) data.put((byte) -1).put((byte) -1).put((byte) -1).put((byte) (255 * Math.max(0, Math.min(1, (f - 0.36f) * 2.6f))));
        data.flip();
        clouds = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, clouds);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SIZE, SIZE, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
    }
}
