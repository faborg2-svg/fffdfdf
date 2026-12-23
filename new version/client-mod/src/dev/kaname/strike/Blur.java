package dev.kaname.strike;

import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.*;

/**
 * Motion Blur: mischt jedes Bild mit den vorherigen. Die Stärke hängt von der Zeit ab, nicht von der Bildzahl,
 * dadurch sieht es bei 60 und bei 400 FPS gleich aus. HUD und Menüs bleiben scharf.
 */
final class Blur {
    /** Kennung, Name, Nachleuchten in Millisekunden. */
    static final String[][] PROFILES = {{"light", "Leicht", "7"}, {"smooth", "Smooth", "14"}, {"strong", "Stark", "28"}, {"cinema", "Kino", "48"}};
    private static int fbo = -1, trail, copy, w, h;
    private static boolean broken, fresh = true, done;
    private static long last;

    static float strength() {
        return Settings.range("blur.ms", 14f, 2f, 80f);
    }

    /** Am Anfang von jedem Bild. */
    static void next() {
        done = false;
    }

    /** Nach der Welt und der Hand, vor dem HUD. */
    static void apply() {
        Minecraft mc = Minecraft.getMinecraft();
        if (done) return;
        done = true;
        if (broken || !Settings.on("blur", false) || mc.theWorld == null || mc.currentScreen != null || !OpenGlHelper.framebufferSupported) {
            fresh = true;
            return;
        }
        long now = System.nanoTime();
        float dt = (now - last) / 1e6f;
        last = now;
        if (w != mc.displayWidth || h != mc.displayHeight) {
            if (!create(mc)) {
                broken = true;
                back(mc);
                KanameClient.LOG.warn("Motion Blur wird von dieser Grafikkarte nicht unterstützt.");
                return;
            }
            fresh = true;
        }
        if (dt > 250) fresh = true;
        float keep = fresh ? 0 : (float) Math.exp(-dt / strength());
        fresh = false;

        GlStateManager.matrixMode(5889);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0, 1, 0, 1, -1, 1);
        GlStateManager.matrixMode(5888);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.enableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableAlpha();
        GlStateManager.disableFog();
        GlStateManager.shadeModel(7424);
        GlStateManager.colorMask(true, true, true, false);
        int source;
        if (OpenGlHelper.isFramebufferEnabled()) source = mc.getFramebuffer().framebufferTexture;
        else {
            // Mit OptiFine Fast Render gibt es keinen Zwischenspeicher, dann das Bild direkt kopieren.
            source = copy;
            GlStateManager.bindTexture(copy);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        }
        // Neues Bild in die Spur mischen, dann die Spur anzeigen
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, fbo);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        // Feste Mischung statt der Deckkraft vom Bild: der Himmel hat dort keine und bliebe sonst schwarz.
        GL14.glBlendColor(0f, 0f, 0f, 1 - keep);
        GL11.glBlendFunc(GL11.GL_CONSTANT_ALPHA, GL11.GL_ONE_MINUS_CONSTANT_ALPHA);
        quad(source);
        // Wieder das, was Minecraft als eingestellt annimmt
        GL14.glBlendFuncSeparate(770, 771, 1, 0);
        back(mc);
        GlStateManager.disableBlend();
        quad(trail);

        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.matrixMode(5889);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
        GlStateManager.enableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void quad(int texture) {
        GlStateManager.bindTexture(texture);
        GlStateManager.color(1f, 1f, 1f, 1f);
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        r.begin(7, DefaultVertexFormats.POSITION_TEX);
        r.pos(0, 0, 0).tex(0, 0).endVertex();
        r.pos(1, 0, 0).tex(1, 0).endVertex();
        r.pos(1, 1, 0).tex(1, 1).endVertex();
        r.pos(0, 1, 0).tex(0, 1).endVertex();
        Tessellator.getInstance().draw();
    }

    private static void back(Minecraft mc) {
        if (OpenGlHelper.isFramebufferEnabled()) mc.getFramebuffer().bindFramebuffer(false);
        else OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, 0);
    }

    private static boolean create(Minecraft mc) {
        w = mc.displayWidth;
        h = mc.displayHeight;
        if (fbo < 0) {
            fbo = OpenGlHelper.glGenFramebuffers();
            trail = GL11.glGenTextures();
            copy = GL11.glGenTextures();
        }
        // 16 Bit pro Farbe, sonst bleiben bei hohen FPS Geisterbilder stehen.
        ContextCapabilities c = GLContext.getCapabilities();
        texture(trail, c.OpenGL30 || c.GL_ARB_texture_float ? GL30.GL_RGBA16F : GL11.GL_RGBA8);
        texture(copy, GL11.GL_RGB8);
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, fbo);
        OpenGlHelper.glFramebufferTexture2D(OpenGlHelper.GL_FRAMEBUFFER, OpenGlHelper.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, trail, 0);
        boolean ok = OpenGlHelper.glCheckFramebufferStatus(OpenGlHelper.GL_FRAMEBUFFER) == OpenGlHelper.GL_FRAMEBUFFER_COMPLETE;
        back(mc);
        return ok;
    }

    private static void texture(int id, int format) {
        GlStateManager.bindTexture(id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, format, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
    }
}
