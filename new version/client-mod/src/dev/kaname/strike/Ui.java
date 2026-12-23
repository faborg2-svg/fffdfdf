package dev.kaname.strike;

import java.util.*;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;

/**
 * Basis für die Kaname-Menüs. Rechnet immer mit 340 Einheiten Höhe, egal welche GUI-Größe eingestellt ist.
 * Jedes Bild meldet beim Zeichnen seine klickbaren Flächen neu an.
 */
abstract class Ui extends GuiScreen {
    static final int SOFT = 0xFFB4BDCD, WHITE = 0xFFFFFFFF, LINE = 0x26FFFFFF;

    interface Drag {
        void at(float x, float y);
    }

    private static final class Hit {
        float x, y, w, h;
        Runnable click;
        Drag drag;
    }

    private final List<Hit> hits = new ArrayList<Hit>();
    private final Map<String, Float> anim = new HashMap<String, Float>();
    private float[] clip;
    private Drag held;
    private long last = System.currentTimeMillis();
    float mx, my, vw, vh = 340, step;
    Theme theme;

    abstract void paint();

    /* ---------- Textfelder ---------- */
    static final class Field {
        final StringBuilder text = new StringBuilder();
        final int max;
        final String allowed;

        Field(int max, String allowed) {
            this.max = max;
            this.allowed = allowed;
        }
    }

    Field focus;
    private float fade;

    void enter(Field f) {}

    void field(Field f, float x, float y, float w, String hint) {
        hit(x, y, w, 20, () -> focus = f);
        boolean on = focus == f;
        Draw.rect(x, y, w, 20, Draw.alpha(theme.ink, 0.75f));
        Draw.rect(x, y + 19, w, 1, on ? theme.accent : 0x60FFFFFF);
        String s = f.text.toString();
        while (Face.TEXT.width(s, 9) > w - 16) s = s.substring(1);
        if (s.isEmpty() && !on) Face.TEXT.draw(Lang.t(hint), x + 6, y + 4.3f, 9, 0xFF8A94A8);
        Face.TEXT.draw(s, x + 6, y + 4.3f, 9, WHITE);
        if (on && System.currentTimeMillis() / 500 % 2 == 0) Draw.rect(x + 7 + Face.TEXT.width(s, 9), y + 5, 0.8f, 10, WHITE);
    }

    /** Liefert true, wenn ein Textfeld die Taste verbraucht hat. */
    boolean typed(char c, int key) {
        Field f = focus;
        if (f == null) return false;
        if (key == 1) focus = null;
        else if (key == 28 || key == 156) enter(f);
        else if (key == 14) {
            if (f.text.length() > 0) f.text.setLength(isCtrlKeyDown() ? 0 : f.text.length() - 1);
        } else for (char v : (isKeyComboCtrlV(key) ? getClipboardString() : String.valueOf(c)).toCharArray())
            if (f.text.length() < f.max && v >= 32 && v != 127 && v != 167 && v <= 255 && (f.allowed == null || String.valueOf(v).matches(f.allowed))) f.text.append(v);
        return true;
    }

    void wheel(int direction) {}

    @Override
    public void drawScreen(int mouseX, int mouseY, float ticks) {
        long now = System.currentTimeMillis();
        step = Math.min(1f, (now - last) / 120f);
        last = now;
        theme = Settings.theme();
        float z = height / vh;
        vw = width / z;
        mx = Mouse.getX() * vw / mc.displayWidth;
        my = vh - Mouse.getY() * vh / mc.displayHeight;
        if (held != null) held.at(mx, my);
        hits.clear();
        if (mc.theWorld == null) Draw.background(theme, width, height, mouseX, mouseY);
        // Beim Öffnen weich einblenden
        fade += (1 - fade) * Math.min(1, step * 1.1f);
        Draw.rect(0, 0, width, height, Draw.alpha(theme.ink, (mc.theWorld == null ? 0.86f : 0.8f) * fade));
        Draw.push(0, (1 - fade) * 9, z);
        try {
            paint();
        } finally {
            clip = null;
            Draw.unclip();
            Draw.pop();
            net.minecraft.client.renderer.GlStateManager.enableDepth();
        }
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        if (button != 0) return;
        // Genau dort zählen, wo geklickt wurde, nicht wo die Maus beim letzten Bild war.
        mx = Mouse.getEventX() * vw / mc.displayWidth;
        my = vh - Mouse.getEventY() * vh / mc.displayHeight;
        focus = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!inside(h.x, h.y, h.w, h.h)) continue;
            if (h.drag != null) {
                held = h.drag;
                held.at(mx, my);
            } else {
                mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1f));
                h.click.run();
            }
            return;
        }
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
        if (d != 0) wheel(d > 0 ? 1 : -1);
    }

    @Override
    public void onGuiClosed() {
        Settings.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    /* ---------- Bausteine ---------- */
    boolean inside(float x, float y, float w, float h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    void clip(float x, float y, float w, float h) {
        clip = new float[] {x, y, w, h};
        Draw.clip(x, y, w, h);
    }

    void unclip() {
        clip = null;
        Draw.unclip();
    }

    /** Meldet eine Fläche an. Außerhalb vom sichtbaren Ausschnitt reagiert sie nicht. */
    private boolean area(float x, float y, float w, float h, Runnable click, Drag drag) {
        if (clip != null) {
            float y2 = Math.min(y + h, clip[1] + clip[3]);
            y = Math.max(y, clip[1]);
            h = y2 - y;
            if (h <= 0) return false;
        }
        Hit hit = new Hit();
        hit.x = x;
        hit.y = y;
        hit.w = w;
        hit.h = h;
        hit.click = click;
        hit.drag = drag;
        hits.add(hit);
        return inside(x, y, w, h);
    }

    boolean hit(float x, float y, float w, float h, Runnable click) {
        return area(x, y, w, h, click, null);
    }

    void slide(float x, float y, float w, float h, Drag drag) {
        area(x, y, w, h, null, drag);
    }

    boolean dragging() {
        return held != null;
    }

    /** Weicher Übergang zwischen 0 und 1. */
    float ease(String id, boolean on) {
        Float v = anim.get(id);
        float target = on ? 1 : 0, n = v == null ? target : v + (target - v) * step;
        anim.put(id, n);
        return n;
    }

    void button(float x, float y, float w, float h, String text, boolean primary, Runnable click) {
        float g = ease("b" + text + x + "/" + (int) y, hit(x, y, w, h, click));
        Draw.slanted(x, y, w, h, primary ? Draw.mix(theme.accent, WHITE, g * 0.18f) : Draw.mix(0x22FFFFFF, 0x4CFFFFFF, g));
        float size = Math.min(9, h * 0.52f);
        Face.TEXT.center(Lang.t(text), x + w / 2, y + h / 2 - size * 0.6f, size, primary ? theme.onAccent : WHITE);
    }

    void knob(float x, float y, String id, boolean on) {
        float k = ease("t" + id, on);
        Draw.slanted(x, y, 26, 10, Draw.mix(0xFF5A667F, theme.accent, k));
        Draw.slanted(x + 1.5f + k * 12, y + 1.2f, 11, 7.6f, on ? theme.onAccent : WHITE);
    }

    void toggle(float x, float y, float w, String label, String key, boolean fallback) {
        boolean on = Settings.on(key, fallback);
        boolean over = hit(x, y, w, 20, () -> {
            Settings.set(key, !on);
            changed(key);
        });
        Face.TEXT.draw(Lang.t(label), x, y + 4.5f, 8.5f, over ? WHITE : 0xFFE3E7EE);
        knob(x + w - 26, y + 5, key, on);
        Draw.rect(x, y + 19.5f, w, 0.5f, LINE);
    }

    void slider(float x, float y, float w, String label, String value, float pos, java.util.function.Consumer<Float> set) {
        float bw = w * 0.5f, bx = x + w - bw - 34;
        area(bx - 6, y, bw + 12, 20, null, (px, py) -> set.accept(Math.max(0, Math.min(1, (px - bx) / bw))));
        Face.TEXT.draw(Lang.t(label), x, y + 4.5f, 8.5f, 0xFFE3E7EE);
        Draw.rect(bx, y + 9, bw, 2, 0x40FFFFFF);
        Draw.rect(bx, y + 9, bw * pos, 2, theme.accent);
        Draw.slanted(bx + bw * pos - 4, y + 5, 8, 10, WHITE);
        Face.TEXT.draw(value, x + w - Face.TEXT.width(value, 8), y + 4.8f, 8, WHITE);
        Draw.rect(x, y + 19.5f, w, 0.5f, LINE);
    }

    void changed(String key) {}
}
