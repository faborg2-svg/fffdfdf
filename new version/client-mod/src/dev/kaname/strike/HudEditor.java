package dev.kaname.strike;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

import static dev.kaname.strike.Lang.t;

/** Anzeigen mit der Maus verschieben. Mausrad ändert die Größe, Rechtsklick öffnet die Einstellungen. */
final class HudEditor extends GuiScreen {
    private final GuiScreen parent;
    private Hud held;
    private float dx, dy, guideX, guideY, mx, my;
    private KanameButton done, reset;

    HudEditor(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        buttonList.add(done = new KanameButton(1, width / 2 + 4, height / 2 + 22, 96, 20, "Fertig", true));
        buttonList.add(reset = new KanameButton(2, width / 2 - 100, height / 2 + 22, 96, 20, "Zurücksetzen", false));
    }

    private Hud at() {
        Hud best = null;
        for (Hud e : Hud.ALL) if (e.on() && mx >= e.area[0] && my >= e.area[1] && mx <= e.area[0] + e.area[2] && my <= e.area[1] + e.area[3]) best = e;
        return best;
    }

    private boolean onCross(Hud e) {
        float x = crossX(e), y = crossY(e);
        return mx >= x && mx <= x + 11 && my >= y && my <= y + 11;
    }

    private float crossX(Hud e) {
        return Math.min(width - 11, e.area[0] + e.area[2] - 5);
    }

    private float crossY(Hud e) {
        return Math.max(0, e.area[1] - 6);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        mx = Mouse.getEventX() * (float) width / mc.displayWidth;
        my = height - Mouse.getEventY() * (float) height / mc.displayHeight;
        hover = at() != null ? at() : hover;
        for (Hud e : Hud.ALL) if (button == 0 && e.on() && e == hover && onCross(e)) {
            Settings.set(e.key, false);
            hover = null;
            return;
        }
        Hud e = at();
        if (e == null) {
            try {
                super.mouseClicked(x, y, button);
            } catch (Exception ex) {
                KanameClient.LOG.warn("Klick", ex);
            }
        } else if (button == 1) mc.displayGuiScreen(new KanameMenu(parent, e));
        else if (button == 0) {
            held = e;
            dx = mx - e.area[0];
            dy = my - e.area[1];
        }
    }

    @Override
    protected void actionPerformed(net.minecraft.client.gui.GuiButton b) {
        if (b == reset) for (Hud e : Hud.ALL) {
            Settings.clear(e.key + ".x");
            Settings.clear(e.key + ".y");
        }
        else mc.displayGuiScreen(parent);
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        held = null;
    }

    @Override
    public void handleMouseInput() {
        try {
            super.handleMouseInput();
        } catch (Exception e) {
            KanameClient.LOG.warn("Maus", e);
        }
        int d = Mouse.getEventDWheel();
        Hud e = held != null ? held : at();
        if (d != 0 && e != null) e.size(e.size() + (d > 0 ? 0.1f : -0.1f));
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (key == 1) mc.displayGuiScreen(parent);
    }

    @Override
    public void onGuiClosed() {
        Settings.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    /** Rastet an Rand, Mitte und anderen Anzeigen ein. Mit Shift bewegt man frei. */
    private float snap(float pos, float size, float full, boolean horizontal) {
        if (isShiftKeyDown()) return pos;
        float[] edges = {0, 0.5f, 1};
        java.util.List<float[]> lines = new java.util.ArrayList<float[]>();
        lines.add(new float[] {4, 0});
        lines.add(new float[] {full / 2, 0.5f});
        lines.add(new float[] {full - 4, 1});
        for (Hud o : Hud.ALL) if (o != held && o.on()) for (float e : edges) lines.add(new float[] {o.area[horizontal ? 0 : 1] + o.area[horizontal ? 2 : 3] * e, e});
        for (float[] l : lines) if (Math.abs(pos + size * l[1] - l[0]) < 3) {
            if (horizontal) guideX = l[0];
            else guideY = l[0];
            return l[0] - size * l[1];
        }
        return pos;
    }

    private Hud hover;

    @Override
    public void drawScreen(int mouseX, int mouseY, float ticks) {
        Theme t = Settings.theme();
        mx = Mouse.getX() * (float) width / mc.displayWidth;
        my = height - Mouse.getY() * (float) height / mc.displayHeight;
        guideX = guideY = -1;
        if (held != null) held.moveTo(snap(mx - dx, held.area[2], width, true), snap(my - dy, held.area[3], height, false), width, height);
        if (mc.theWorld == null) Draw.background(t, width, height, width / 2, height / 2);
        Draw.rect(0, 0, width, height, Draw.alpha(t.ink, 0.5f));
        if (held == null) {
            Face.TITLE.center(t("HUD VERSCHIEBEN"), width / 2f, height / 2f - 38, 21, 0xFFFFFFFF);
            Face.TEXT.center(t("Ziehen verschiebt. Das Mausrad ändert die Größe."), width / 2f, height / 2f - 12, 8, 0xFFE3E7EE);
            Face.TEXT.center(t("Rechtsklick öffnet Farbe und Hintergrund."), width / 2f, height / 2f, 8, 0xFFE3E7EE);
        }
        done.visible = reset.visible = held == null;
        super.drawScreen(mouseX, mouseY, ticks);
        if (guideX >= 0) Draw.rect(guideX - 0.25f, 0, 0.5f, height, t.accent);
        if (guideY >= 0) Draw.rect(0, guideY - 0.25f, width, 0.5f, t.accent);
        Hud over = held != null ? held : at();
        if (over != null) hover = over;
        else if (hover != null && !onCross(hover)) hover = null;
        for (Hud e : Hud.ALL) if (e.on()) {
            float[] a = e.area;
            int c = e == hover ? 0xFFFFFFFF : 0x50FFFFFF;
            Draw.rect(a[0] - 2, a[1] - 2, a[2] + 4, 0.5f, c);
            Draw.rect(a[0] - 2, a[1] + a[3] + 1.5f, a[2] + 4, 0.5f, c);
            Draw.rect(a[0] - 2, a[1] - 2, 0.5f, a[3] + 4, c);
            Draw.rect(a[0] + a[2] + 1.5f, a[1] - 2, 0.5f, a[3] + 4, c);
        }
        Hud.drawAll(width, height, true);
        if (hover != null && held == null) {
            float x = crossX(hover), y = crossY(hover);
            Draw.rect(x, y, 11, 11, t.accent);
            Face.TEXT.center("x", x + 5.5f, y - 0.5f, 9, t.onAccent);
        }
        if (hover != null) {
            String s = t(hover.name) + "  " + Math.round(hover.size() * 100) + " %";
            float y = hover.area[1] + hover.area[3] + 4;
            float w = Face.TEXT.width(s, 7), x = Math.max(2, Math.min(width - w - 2, hover.area[0]));
            Face.TEXT.draw(s, x, y > height - 12 ? hover.area[1] - 13 : y, 7, 0xFFFFFFFF);
        }
    }
}
