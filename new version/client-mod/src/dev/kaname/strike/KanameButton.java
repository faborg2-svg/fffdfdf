package dev.kaname.strike;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

class KanameButton extends GuiButton {
    private final boolean primary;
    private float glow;
    private long last;

    KanameButton(int id, int x, int y, int w, int h, String text, boolean primary) {
        super(id, x, y, w, h, text);
        this.primary = primary;
    }

    /** Hover-Übergang, unabhängig von der Bildrate. */
    float hover(int mouseX, int mouseY) {
        hovered = mouseX >= xPosition && mouseY >= yPosition && mouseX < xPosition + width && mouseY < yPosition + height;
        long now = System.currentTimeMillis();
        float step = Math.min(1f, (now - last) / 110f);
        last = now;
        glow = hovered && enabled ? Math.min(1f, glow + step) : Math.max(0f, glow - step);
        return glow;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        Theme t = Settings.theme();
        float g = hover(mouseX, mouseY);
        int fill = primary ? Draw.mix(t.accent, 0xFFFFFFFF, g * 0.18f) : Draw.mix(Draw.alpha(t.ink, 0.82f), t.accent, g);
        int text = primary ? t.onAccent : Draw.mix(0xFFF2F4F8, t.onAccent, g);
        Draw.slanted(xPosition, yPosition, width, height, fill);
        float size = height * 0.52f;
        Face.TEXT.draw(Lang.t(displayString), xPosition + height * 0.62f + g * 3, yPosition + (height - size * 1.2f) / 2, size, text);
    }
}
