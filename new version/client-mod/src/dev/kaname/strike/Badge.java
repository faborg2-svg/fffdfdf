package dev.kaname.strike;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/**
 * Das Zeichen vom Client: ein Kreis mit Krone. Es ist ein eigenes Schriftzeichen in Minecrafts Schrift,
 * deshalb funktioniert es überall, wo Text steht: über dem Kopf, in der Tab-Liste und im Chat.
 */
final class Badge {
    static final char SIGN = '\uE8C0';
    private static final ResourceLocation IMAGE = new ResourceLocation("kanamestrike", "badge.png");

    static void install() {
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager()).registerReloadListener(m -> width());
        width();
    }

    /** Minecraft kennt die Breite von diesem Zeichen nicht und würde es sonst weglassen. */
    private static void width() {
        try {
            Field f = ReflectionHelper.findField(FontRenderer.class, "glyphWidth", "field_78287_e");
            ((byte[]) f.get(Minecraft.getMinecraft().fontRendererObj))[SIGN] = 0x0F;
        } catch (Exception e) {
            KanameClient.LOG.warn("Client-Zeichen", e);
        }
    }

    /** Für die eigenen Menüs. */
    static void draw(float x, float y, float size, int argb) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(IMAGE);
        Draw.beginTexture(Minecraft.getMinecraft().getTextureManager().getTexture(IMAGE).getGlTextureId());
        Draw.vertex(x, y + size, 0, 1, argb);
        Draw.vertex(x + size, y + size, 1, 1, argb);
        Draw.vertex(x + size, y, 1, 0, argb);
        Draw.vertex(x, y, 0, 0, argb);
        Draw.end();
    }
}
