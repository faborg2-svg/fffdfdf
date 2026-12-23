package dev.kaname.strike;

import net.minecraft.client.gui.*;
import net.minecraftforge.fml.client.GuiModList;

final class MainMenu extends GuiScreen {
    private int left, top;
    private static long opened;

    @Override
    public void initGui() {
        left = Math.max(16, width / 15);
        int bw = Math.min(150, width / 2), bh = 21, gap = 4, title = 78;
        top = Math.max(8, (height - title - 5 * (bh + gap)) / 2);
        int y = top + title, step = bh + gap, half = (bw - gap) / 2;
        buttonList.clear();
        buttonList.add(new KanameButton(1, left, y, bw, bh, "Mehrspieler", true));
        buttonList.add(new KanameButton(2, left, y + step, bw, bh, "Einzelspieler", false));
        buttonList.add(new KanameButton(3, left, y + step * 2, bw, bh, "Mods und Cosmetics", false));
        buttonList.add(new KanameButton(4, left, y + step * 3, bw, bh, "Einstellungen", false));
        buttonList.add(new KanameButton(5, left, y + step * 4, half, bh, "Mods", false));
        buttonList.add(new KanameButton(6, left + half + gap, y + step * 4, half, bh, "Beenden", false));
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        switch (b.id) {
            case 1: mc.displayGuiScreen(new GuiMultiplayer(this)); break;
            case 2: mc.displayGuiScreen(new GuiSelectWorld(this)); break;
            case 3: mc.displayGuiScreen(new KanameMenu(this)); break;
            case 4: mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)); break;
            case 5: mc.displayGuiScreen(new GuiModList(this)); break;
            case 6: mc.shutdown(); break;
        }
    }

    /** Escape soll das Hauptmenü nicht schließen. */
    @Override
    protected void keyTyped(char c, int key) {}

    @Override
    public void drawScreen(int mouseX, int mouseY, float ticks) {
        Theme t = Settings.theme();
        if (opened == 0) opened = System.currentTimeMillis();
        Draw.background(t, width, height, mouseX, mouseY);
        Draw.sideways(0, 0, width * 0.66f, height, Draw.alpha(t.ink, 0.86f), Draw.alpha(t.ink, 0f));
        Draw.particles(t, width, height);
        Face.TITLE.draw("KANAME", left, top - 6, 40, 0xFFFFFFFF);
        Face.TITLE.draw("STRIKE", left + 9, top + 27, 40, t.accent);
        super.drawScreen(mouseX, mouseY, ticks);
        String name = mc.getSession().getUsername();
        Face.TEXT.draw(name, width - Face.TEXT.width(name, 9) - 10, 8, 9, 0xFFFFFFFF);
        Face.TEXT.draw("Minecraft 1.8.9", left, height - 15, 7.5f, 0xFFC9D0DD);
        String c = "Copyright Mojang AB. Do not distribute!";
        Face.TEXT.draw(c, width - Face.TEXT.width(c, 7.5f) - 10, height - 15, 7.5f, 0xFFC9D0DD);
        // Nach dem Laden einmal weich aus dem Dunkeln einblenden
        float dark = 1 - (System.currentTimeMillis() - opened) / 900f;
        if (dark > 0) Draw.rect(0, 0, width, height, Draw.alpha(0xFF05070C, dark * dark));
    }
}
