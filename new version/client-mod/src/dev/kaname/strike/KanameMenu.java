package dev.kaname.strike;

import java.util.*;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import static dev.kaname.strike.Lang.t;

/** Das Kaname-Menü: Mods, Cosmetics, Online und Design. */
final class KanameMenu extends Ui {
    private static final String[] TABS = {"Mods", "Cosmetics", "Chat", "Online", "Design", "Owner"};
    static final int CHAT = 2;
    /** Extras ohne eigene Anzeige: Schlüssel, Name, Beschreibung, an als Vorgabe. */
    static final String[][] EXTRAS = {
        {"blur", "Motion Blur", "Weiche Bewegungen mit Profilen", "false"}, {"ownname", "Eigener Nametag", "Dein Name, wenn du F5 drückst", "true"},
        {"badge", "Client-Zeichen", "Krone neben Namen und in der Tab-Liste", "true"}, {"ranktext", "Rang als Wort", "OWNER oder PREMIUM vor dem Namen", "false"},
        {"nohurt", "No Hurt Cam", "Kamera bleibt bei Schaden ruhig", "true"}, {"nofov", "Dynamic FOV aus", "Sichtfeld bleibt beim Sprinten gleich", "true"},
        {"nobob", "Kein Laufwackeln", "Kamera bleibt beim Laufen ruhig", "false"}, {"fullbright", "Fullbright", "Volle Helligkeit überall", "true"},
        {"zoom", "Zoom", "Taste C gedrückt halten", "true"}, {"norain", "Kein Regen", "Bessere Sicht und mehr FPS", "false"},
        {"time", "Tageszeit", "Feste Uhrzeit, nur für dich", "false"}, {"others", "Cosmetics anderer", "Alles, was andere Spieler tragen", "true"}
    };
    private static int tab;
    private static int kind;
    private static final float[] scroll = new float[6];
    private final Field say = new Field(200, null), player = new Field(16, "\\w");
    private String notice = "";
    private long noticeTime;
    private final GuiScreen parent;
    private Hud detail;
    private boolean blurPage;
    private String picked;
    private float max, spin = 200, grab = Float.NaN;

    KanameMenu(GuiScreen parent) {
        this(parent, null);
    }

    KanameMenu(GuiScreen parent, int page) {
        this(parent, null);
        tab = page;
        if (page == CHAT) focus = say;
    }

    KanameMenu(GuiScreen parent, Hud detail) {
        this.parent = parent;
        this.detail = detail;
        if (detail != null) tab = 0;
    }

    @Override
    protected void keyTyped(char c, int key) {
        if (typed(c, key) || key != 1) return;
        if (blurPage) blurPage = false;
        else if (detail != null) detail = null;
        else mc.displayGuiScreen(parent);
    }

    @Override
    void wheel(int direction) {
        scroll[tab] = Math.max(0, Math.min(max, scroll[tab] - (tab == CHAT ? -direction : direction) * 26));
    }

    @Override
    void changed(String key) {
        if (key.equals("fullbright") || key.equals("nobob")) KanameClient.camera();
    }

    @Override
    void paint() {
        float x = 30;
        int count = Online.owner() ? 6 : 5;
        if (tab >= count) tab = 0;
        for (int i = 0; i < count; i++) {
            int n = i;
            String label = i == CHAT && tab != CHAT && Online.unread() > 0 ? TABS[i] + " " + Math.min(99, Online.unread()) : TABS[i];
            float w = Face.TITLE.width(label, 19);
            float g = ease("tab" + i, tab == i || hit(x - 6, 12, w + 12, 26, () -> {
                tab = n;
                detail = null;
                blurPage = false;
                focus = n == CHAT ? say : null;
            }));
            Face.TITLE.draw(label, x, 13, 19, Draw.mix(label == TABS[i] ? 0xFF98A2B5 : theme.accent, WHITE, g));
            if (tab == i) Draw.slanted(x - 2, 38, w + 4, 3, theme.accent);
            x += w + 20;
        }
        button(vw - 56, 16, 28, 20, "x", false, () -> mc.displayGuiScreen(parent));
        if (tab == 0) button(vw - 176, 16, 112, 20, "HUD verschieben", true, () -> mc.displayGuiScreen(new HudEditor(this)));
        max = 0;
        if (tab == 0 && blurPage) blur();
        else if (tab == 0 && detail != null) detail();
        else if (tab == 0) mods();
        else if (tab == 1) cosmetics();
        else if (tab == CHAT) chat();
        else if (tab == 3) online();
        else if (tab == 4) design();
        else owner();
        if (System.currentTimeMillis() - noticeTime < 3500) {
            float w = Face.TEXT.width(notice, 9) + 28;
            Draw.slanted((vw - w) / 2, vh - 34, w, 21, theme.accent);
            Face.TEXT.center(notice, vw / 2, vh - 29, 9, theme.onAccent);
        }
        scroll[tab] = Math.max(0, Math.min(max, scroll[tab]));
    }

    private void notice(String text) {
        notice = t(text);
        noticeTime = System.currentTimeMillis();
    }

    private void reach(float y, String label, String key, float fallback, float min) {
        float v = Settings.range(key, fallback, min, 64f);
        slider(30, y, Math.min(320, vw - 60), label, Math.round(v) + " m", (v - min) / (64 - min), f -> Settings.text(key, String.valueOf(min + f * (64 - min)), false));
    }

    /* ---------- Motion Blur ---------- */
    private void blur() {
        float x = 30, w = Math.min(470, vw - 60), y = 56;
        Face.TITLE.draw("MOTION BLUR", x, y - 4, 22, WHITE);
        toggle(x, y + 26, w, "Einschalten", "blur", false);
        float ms = Blur.strength(), bw = (w - 18) / 4;
        for (int i = 0; i < 4; i++) {
            String[] p = Blur.PROFILES[i];
            boolean on = Math.abs(ms - Float.parseFloat(p[2])) < 0.5f;
            button(x + i * (bw + 6), y + 58, bw, 24, p[1], on, () -> {
                Settings.text("blur.ms", p[2], false);
                Settings.set("blur", true);
            });
        }
        slider(x, y + 94, w, "Stärke", Math.round(ms) + " ms", (ms - 2) / 78, v -> Settings.text("blur.ms", String.valueOf(2 + v * 78), false));
        // Vorschau: ein Schnitt, der hin und her fährt und so nachzieht wie später im Spiel
        float py = y + 130, ph = 74;
        Draw.rect(x, py, w, ph, 0x18FFFFFF);
        double now = System.currentTimeMillis() % 100000 / 1000.0;
        for (int i = 40; i >= 0; i--) {
            float a = i == 0 ? 1 : Settings.on("blur", false) ? 0.55f * (float) Math.exp(-i * 4 / ms) : 0;
            if (a < 0.01f) continue;
            float px = x + w / 2 + (float) Math.sin((now - i * 0.004) * 3.6) * (w / 2 - 34) - 14;
            Draw.slanted(px, py + 17, 28, 40, Draw.alpha(theme.accent, a));
        }
        Face.TEXT.draw(t("Sieht bei 60 und bei 400 FPS gleich aus. HUD und Menüs bleiben scharf."), x, py + ph + 10, 8, SOFT);
        Face.TEXT.draw(t("Für maximale FPS ausschalten."), x, py + ph + 22, 8, SOFT);
        button(x, vh - 40, 80, 22, "Zurück", false, () -> blurPage = false);
    }

    private void scrollbar(float x, float y, float h, float content) {
        max = Math.max(0, content - h);
        if (max <= 0) return;
        Draw.rect(x, y, 2, h, 0x20FFFFFF);
        Draw.rect(x, y + scroll[tab] / content * h, 2, h * h / content, 0x90FFFFFF);
    }

    /* ---------- Mods ---------- */
    private void mods() {
        float top = 54, h = vh - top - 14, gap = 8, w = (vw - 60 - gap * 2) / 3, ch = 46;
        clip(24, top, vw - 40, h);
        float y = top - scroll[0];
        Face.TEXT.draw(t("Anzeigen im Bild"), 30, y, 10, WHITE);
        y += 17;
        int i = 0;
        for (Hud e : Hud.ALL) {
            card(30 + i % 3 * (w + gap), y + i / 3 * (ch + gap), w, ch, e.key, e.name, e.info, e.fallback, () -> detail = e);
            i++;
        }
        y += (i + 2) / 3 * (ch + gap) + 8;
        Face.TEXT.draw(t("Extras"), 30, y, 10, WHITE);
        y += 17;
        i = 0;
        for (String[] e : EXTRAS) {
            card(30 + i % 3 * (w + gap), y + i / 3 * (ch + gap), w, ch, e[0], e[1], e[2], Boolean.parseBoolean(e[3]), e[0].equals("blur") ? () -> blurPage = true : null);
            i++;
        }
        float cx = 30 + i % 3 * (w + gap), cy = y + i / 3 * (ch + gap);
        if (KanameClient.hasOneConfig()) {
            boolean over = hit(cx, cy, w, ch, KanameClient::openOneConfig);
            Draw.rect(cx, cy, w, ch, over ? 0x24FFFFFF : 0x14FFFFFF);
            Face.TEXT.draw(t("Weitere Mods"), cx + 10, cy + 8, 9.5f, WHITE);
            Face.TEXT.fit(t("Patcher, Animationen, Toggle Sprint"), cx + 10, cy + 25, 7.5f, w - 18, over ? WHITE : SOFT);
        }
        y += (i + 3) / 3 * (ch + gap);
        float fov = mc.gameSettings.fovSetting;
        slider(30, y, Math.min(320, vw - 60), "Sichtfeld (FOV)", String.valueOf(Math.round(fov)), (fov - 30) / 90, v -> {
            mc.gameSettings.fovSetting = Math.round(30 + v * 90);
            mc.gameSettings.saveOptions();
        });
        y += 26;
        reach(y, "Namensschilder bis", "boost.tags", 64f, 12f);
        y += 21;
        reach(y, "Cosmetics sichtbar bis", "boost.cosmetics", 40f, 8f);
        y += 26;
        if (Settings.on("time", false)) {
            float t = Settings.number("time.value", 0.25f);
            slider(30, y, Math.min(320, vw - 60), "Uhrzeit", String.format("%02d:00", (int) (t * 24 + 6) % 24), t, v -> Settings.setNumber("time.value", v));
            y += 26;
        }
        unclip();
        scrollbar(vw - 20, top, h, y + scroll[0] - top);
    }

    private void card(float x, float y, float w, float h, String key, String name, String info, boolean fallback, Runnable open) {
        boolean on = Settings.on(key, fallback);
        Runnable flip = () -> {
            Settings.set(key, !on);
            changed(key);
        };
        boolean over = hit(x, y, w, h, open == null ? flip : open);
        Draw.rect(x, y, w, h, over ? 0x24FFFFFF : 0x14FFFFFF);
        float k = ease("c" + key, on);
        if (k > 0.02f) Draw.rect(x, y + h * (1 - k) / 2, 2.5f, h * k, theme.accent);
        Face.TEXT.draw(t(name), x + 10, y + 8, 9.5f, WHITE);
        Face.TEXT.fit(t(open != null && over ? "Klicken zum Anpassen" : info), x + 10, y + 25, 7.5f, w - 18, over ? WHITE : SOFT);
        hit(x + w - 42, y, 42, 24, flip);
        knob(x + w - 34, y + 8, key, on);
    }

    private void detail() {
        Hud e = detail;
        float top = 58, lw = vw * 0.4f, x = 30 + lw + 26, w = vw - x - 30;
        Draw.rect(30, top, lw, vh - top - 56, 0xFF8FB3DE);
        Draw.rect(30, top + (vh - top - 56) * 0.62f, lw, (vh - top - 56) * 0.38f, 0xFF6E9C4F);
        clip(30, top, lw, vh - top - 56);
        // Vorschau in der gleichen Größe wie im Spiel, aber nie größer als das Feld.
        float real = (height / vh) == 0 ? 1 : vh / height * e.size(), bw = Math.max(1, e.area[2] / e.size()), bh = Math.max(1, e.area[3] / e.size());
        float z = Math.min(real, Math.min((lw - 16) / bw, (vh - top - 72) / bh));
        Draw.push(30 + (lw - bw * z) / 2, top + (vh - top - 56 - bh * z) / 2, z);
        float[] s = e.draw(true);
        Draw.pop();
        e.area[2] = s[0] * e.size();
        e.area[3] = s[1] * e.size();
        unclip();
        button(30, vh - 44, 80, 22, "Zurück", false, () -> detail = null);
        button(30 + lw - 104, vh - 44, 104, 22, "Zurücksetzen", false, e::reset);

        Face.TITLE.draw(t(e.name).toUpperCase(), x, top - 6, 22, WHITE);
        float y = top + 24;
        toggle(x, y, w, "Anzeigen", e.key, e.fallback);
        y += 21;
        slider(x, y, w, "Größe", Math.round(e.size() * 100) + " %", (e.size() - 0.5f) / 2f, v -> e.size(0.5f + Math.round(v * 40) / 20f));
        y += 21;
        toggle(x, y, w, "Hintergrund", e.key + ".bg", true);
        y += 21;
        if (Settings.on(e.key + ".bg", true)) {
            float a = Settings.number(e.key + ".alpha", 0.62f);
            slider(x, y, w, "Deckkraft", Math.round(a * 100) + " %", a, v -> Settings.setNumber(e.key + ".alpha", v));
            y += 21;
        }
        if (!e.key.equals("hud.keys") && !e.key.equals("hud.armor")) {
            toggle(x, y, w, "Farbstreifen", e.key + ".stripe", true);
            y += 21;
        }
        for (Hud.Option o : e.options) {
            toggle(x, y, w, o.label, e.key + "." + o.key, o.fallback);
            y += 21;
        }
        Face.TEXT.draw(t("Textfarbe"), x, y + 5, 8.5f, 0xFFE3E7EE);
        float sw = 15, sx = x + w - Hud.COLORS.length * (sw + 3);
        for (int i = 0; i < Hud.COLORS.length; i++) {
            int n = i;
            float px = sx + i * (sw + 3);
            boolean over = hit(px, y + 3, sw + 3, 14, () -> Settings.text(e.key + ".color", String.valueOf(n), false));
            if (e.colorIndex() == i) Draw.slanted(px - 1.5f, y + 2, sw + 3, 14, WHITE);
            if (e.colorIndex() == i) Draw.slanted(px - 0.7f, y + 3, sw + 1.4f, 12, theme.ink);
            if (Hud.COLORS[i] == 1) for (int c = 0; c < 4; c++) Draw.slanted(px + c * 2.7f, y + 4, sw - 8, 10, Draw.hue(c / 4f));
            else Draw.slanted(px, y + 4, sw, 10, over ? Draw.mix(Hud.resolve(i, 0), WHITE, 0.3f) : Hud.resolve(i, 0));
        }
    }

    /* ---------- Cosmetics ---------- */
    private boolean open(String type, String id, boolean special) {
        return Cosmetics.allowed(mc.getSession().getUsername(), type, id, special);
    }

    /** Wählt ein Teil aus oder legt es ab. Gesperrte Teile gibt nur der Owner frei. */
    private Runnable pick(String type, String id, boolean on, boolean open) {
        return () -> {
            if (!open) {
                String o = Online.ownerName();
                notice(t("Das ist Premium.") + " " + o + " " + t("schaltet es frei."));
                return;
            }
            Settings.text(type, on ? "" : id, true);
            Cosmetics.refresh(mc);
        };
    }

    private static final String[] KINDS = {"Capes", "Wings", "Augen", "Hüte", "Auren"}, KEYS = {"cape", "wings", "eyes", "hat", "aura"};
    private static final Wearable[][] SETS = {Cape.SORTED, Wings.values(), Eyes.values(), Hat.values(), Aura.values()};

    private void cosmetics() {
        float top = 54, side = 196, lw = vw - 60 - side - 20, bw = (lw - 16) / 5;
        for (int i = 0; i < 5; i++) {
            int n = i;
            button(30 + i * (bw + 4), top, bw, 19, KINDS[i], kind == i, () -> {
                kind = n;
                scroll[1] = 0;
            });
        }
        float y0 = top + 27, h = vh - y0 - 14, y = y0 - scroll[1], gap = 7;
        clip(24, y0, lw + 14, h);
        int cols = Math.max(3, (int) (lw / 66)), i = 0;
        float cw = (lw - gap * (cols - 1)) / cols, ch = kind == 0 ? cw * 1.6f + 13 : kind == 2 ? cw * 0.62f + 15 : cw + 13;
        String key = KEYS[kind], now = Settings.text(key, "");
        for (Wearable e : SETS[kind]) {
            float x = 30 + i % cols * (cw + gap), cy = y + i / cols * (ch + gap);
            i++;
            if (cy > y0 + h || cy + ch < y0) continue;
            boolean on = e.id().equals(now), free = open(key, e.id(), e.special());
            choice(x, cy, cw, ch, e.label(), on, pick(key, e.id(), on, free));
            if (kind == 0) capeImage((Cape) e, x + 2, cy + 2, cw - 4);
            else if (kind == 1) ((Wings) e).thumb(x + 4, cy + 3, cw - 8);
            else if (kind == 2) {
                Draw.rect(x + 2, cy + 2, cw - 4, ch - 17, 0xFF1A141C);
                eyes((Eyes) e, x + cw / 2, cy + (ch - 15) / 2, cw / 9.5f, new Eyes.Look());
            } else if (kind == 3) hat((Hat) e, x + cw / 2, cy + cw * 0.72f, cw / 21f, 205, 1, 0);
            else aura((Aura) e, x + cw / 2, cy + cw * 0.52f, cw / 2.9f);
            if (!free) {
                Draw.rect(x + 2, cy + 2, cw - 4, ch - 15, 0x90080A10);
                Draw.slanted(x + cw / 2 - 23, cy + ch - 28, 46, 13, 0xF0FFB52E);
                Face.TEXT.center(t("Premium"), x + cw / 2, cy + ch - 27, 7.5f, 0xFF14181F);
            }
        }
        y += (i + cols - 1) / cols * (ch + gap);
        unclip();
        scrollbar(30 + lw + 8, y0, h, y + scroll[1] - y0);
        preview(vw - 30 - side, top, side, vh - top - 14);
    }

    private int gl(ResourceLocation l) {
        return mc.getTextureManager().getTexture(l).getGlTextureId();
    }

    private void capeImage(Cape c, float x, float y, float w) {
        ResourceLocation t = c.texture();
        if (t != null) Draw.texture(gl(t), x, y, w, w * 1.6f, 1 / 64f, 1 / 32f, 11 / 64f, 17 / 32f);
    }

    /** Augen flach im Menü. px ist die Größe eines Skin-Pixels. */
    private void eyes(Eyes e, float x, float y, float px, Eyes.Look l) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y - l.y * px, 0);
        solid(false);
        e.draw(l, px, 0, 0);
        flat();
    }

    /** Kopf mit Hut in 3D. y ist die Mitte vom Kopf. */
    private void hat(Hat hat, float x, float y, float px, float yaw, float size, float height) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 120);
        GlStateManager.scale(px, px, px);
        GlStateManager.rotate(-14f, 1f, 0f, 0f);
        GlStateManager.rotate(yaw, 0f, 1f, 0f);
        GlStateManager.translate(0f, 4f, 0f);
        solid(true);
        Hat.head();
        if (hat != null) {
            GlStateManager.translate(0f, -8f - height, 0f);
            GlStateManager.scale(size, size, size);
            GlStateManager.translate(0f, 8f, 0f);
            hat.draw();
        }
        flat();
    }

    private void aura(Aura a, float x, float y, float size) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 60);
        GlStateManager.scale(size, size, size);
        GlStateManager.rotate(-18f, 1f, 0f, 0f);
        GlStateManager.translate(0f, -0.5f, 0f);
        solid(false);
        a.draw();
        flat();
    }

    private static void solid(boolean depth) {
        if (depth) GlStateManager.enableDepth();
        else GlStateManager.disableDepth();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.alphaFunc(516, 0.02f);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void flat() {
        GlStateManager.alphaFunc(516, 0.1f);
        GlStateManager.disableDepth();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private void preview(float px, float top, float side, float h) {
        Cape cape = Cape.byId(Settings.text("cape", ""));
        Wings wings = Wings.byId(Settings.text("wings", ""));
        Eyes eyes = Eyes.byId(Settings.text("eyes", ""));
        Hat hat = Hat.byId(Settings.text("hat", ""));
        Aura aura = Aura.byId(Settings.text("aura", ""));
        int rows = kind == 0 ? cape != null && cape.animated() ? 2 : 0 : kind == 1 ? wings == null ? 0 : 3 : kind == 2 ? eyes == null ? 0 : 8 : kind == 3 && hat != null ? 2 : 0;
        float ph = h - 26 - rows * 20, cx = px + side / 2;
        Draw.rect(px, top, side, ph, 0x14FFFFFF);
        clip(px, top, side, ph);
        if (!dragging()) grab = Float.NaN;
        dragArea(px, top, side, ph);
        if (mc.thePlayer != null) {
            // Augen und Hüte nah am Kopf, Flügel so klein, dass keine Spitze am Rand verschwindet.
            if (kind == 2) player(mc.thePlayer, cx, top + ph / 2 + 1.66f * ph * 1.25f, ph * 1.25f, spin - 180);
            else if (kind == 3) player(mc.thePlayer, cx, top + ph * 0.72f + 1.66f * ph * 0.62f, ph * 0.62f, spin - 180);
            else if (kind == 4) player(mc.thePlayer, cx, top + ph * 0.84f, ph * 0.36f, spin - 180);
            else player(mc.thePlayer, cx, top + ph * 0.84f, Math.min(ph * 0.36f, side / (kind == 1 ? 3.5f : 2.6f)), spin);
        } else if (kind == 2) {
            float s = Math.min(ph, side) / 9.5f;
            Draw.rect(cx - 4 * s, top + ph / 2 - 4 * s, 8 * s, 8 * s, 0xFFC99A7C);
            Draw.rect(cx - 4 * s, top + ph / 2 - 4 * s, 8 * s, 2 * s, 0xFF3A2A20);
            if (eyes != null) eyes(eyes, cx, top + ph / 2 + 4 * s + Eyes.Look.own().y * s, s, Eyes.Look.own());
        } else if (kind == 3) hat(hat, cx, top + ph * 0.68f, Math.min(ph, side) / 22f, spin, Settings.range("hat.size", 1f, 0.7f, 1.5f), Settings.range("hat.height", 0f, -2f, 3f));
        else if (kind == 4) {
            if (aura != null) aura(aura, cx, top + ph * 0.5f, ph / 2.8f);
        } else {
            float cy = top + ph / 2, k = Math.min(ph * 0.5f, 88), flap = 1 - 0.05f * (float) (1 + Math.sin(System.currentTimeMillis() / 300.0));
            if (wings != null) {
                Wings.Frame f = wings.frame();
                float u = k / 290f, y0 = cy + (f.y0 - 100) * u, fh = (f.y1 - f.y0) * u, x0 = 3 + f.x0 * u * flap, fw = (f.x1 - f.x0) * u * flap;
                Draw.texture(f.texture, cx + x0, y0, fw, fh, 0, 0, 1, 1);
                GlStateManager.disableCull();
                Draw.texture(f.texture, cx - x0, y0, -fw, fh, 0, 0, 1, 1);
                GlStateManager.enableCull();
            }
            if (cape != null) capeImage(cape, cx - k * 0.3f, cy - k * 0.42f, k * 0.6f);
            if (cape == null && wings == null) Face.TEXT.center(t("Noch nichts ausgewählt"), cx, cy - 5, 8.5f, SOFT);
        }
        unclip();
        float y = top + ph + 3;
        if (kind == 0 && rows > 0) {
            range(px, y, side, "Tempo", cape.speedKey, 1f, 0.2f, 3f, "x");
            toggle(px, y + 20, side, "Weiche Übergänge", cape.smoothKey, true);
        } else if (kind == 1 && rows > 0) {
            range(px, y, side, "Größe", "wing.size", 1f, 0.5f, 1.6f, "x");
            range(px, y + 20, side, "Höhe", "wing.height", 0f, -0.3f, 0.3f, "");
            range(px, y + 40, side, "Tempo", "wing.speed", 1f, 0.2f, 3f, "x");
        } else if (kind == 3 && rows > 0) {
            range(px, y, side, "Größe", "hat.size", 1f, 0.7f, 1.5f, "x");
            range(px, y + 20, side, "Höhe", "hat.height", 0f, -2f, 3f, "");
        } else if (kind == 2 && rows > 0) {
            range(px, y, side, "Höhe", "eyes.y", 3.5f, 0.5f, 7.5f, "");
            range(px, y + 20, side, "Abstand", "eyes.gap", 2f, 1f, 3.5f, "");
            range(px, y + 40, side, "Breite", "eyes.w", 2.7f, 1f, 5f, "");
            range(px, y + 60, side, "Öffnung", "eyes.h", 1.9f, 0.6f, 4f, "");
            range(px, y + 80, side, "3D-Tiefe", "eyes.depth", 0.15f, 0f, 1.5f, "");
            range(px, y + 100, side, "Drehung", "eyes.spin", 1f, 0f, 4f, "x");
            toggle(px, y + 120, side, "Leuchten", "eyes.glow", true);
            toggle(px, y + 140, side, "Blinzeln", "eyes.blink", true);
        }
        button(px, top + h - 20, side / 2 - 3, 19, "Zurücksetzen", false, () -> {
            if (kind == 0 && cape != null) Settings.clear("cape." + cape.id + ".");
            else if (kind > 0) Settings.clear(kind == 1 ? "wing." : KEYS[kind] + ".");
            Cosmetics.refresh(mc);
        });
        button(px + side / 2 + 3, top + h - 20, side / 2 - 3, 19, "Ablegen", false, () -> {
            Settings.text(KEYS[kind], "", true);
            Cosmetics.refresh(mc);
        });
    }

    private void range(float x, float y, float w, String label, String key, float fallback, float min, float max, String unit) {
        float v = Settings.range(key, fallback, min, max);
        slider(x, y, w, label, String.format(Lang.locale(), "%.1f%s", v, unit), (v - min) / (max - min), f -> {
            Settings.text(key, String.valueOf(min + f * (max - min)), false);
            Cosmetics.refresh(mc);
        });
    }

    /* ---------- Chat ---------- */
    private void chat() {
        Online.read();
        float top = 54, side = 130, lw = vw - 60 - side - 20, bottom = vh - 42;
        Draw.rect(30, top, lw, bottom - top - 6, 0x12FFFFFF);
        clip(30, top, lw, bottom - top - 6);
        List<Online.Message> list = Online.messages();
        float y = bottom - 12 + scroll[CHAT], total = 0;
        for (int i = list.size() - 1; i >= 0; i--) {
            Online.Message m = list.get(i);
            float hx = 40, tag = 15;
            List<String> lines = wrap(m.t, lw - 22);
            float mh = 14 + lines.size() * 11.5f + 5;
            y -= mh;
            total += mh;
            if (y > bottom || y + mh < top) continue;
            Badge.draw(hx, y + 0.5f, 11, m.rank.color);
            Face.TEXT.draw(m.n, hx + tag, y + 0.5f, 9, m.rank == Online.Rank.PLAYER ? 0xFFDDE3EE : m.rank.color);
            Face.TEXT.draw(new java.text.SimpleDateFormat("HH:mm").format(new Date(m.d)), hx + tag + Face.TEXT.width(m.n, 9) + 7, y + 2, 7, 0xFF8A94A8);
            for (int l = 0; l < lines.size(); l++) Face.TEXT.draw(lines.get(l), hx, y + 13.5f + l * 11.5f, 8.8f, WHITE);
        }
        unclip();
        max = Math.max(0, total - (bottom - top - 18));
        if (list.isEmpty()) Face.TEXT.center(t("Noch keine Nachrichten. Schreib die erste!"), 30 + lw / 2, (top + bottom) / 2 - 8, 9, SOFT);
        field(say, 30, vh - 40, lw - 76, "Nachricht an alle");
        button(30 + lw - 70, vh - 40, 70, 20, "Senden", true, () -> {
            enter(say);
            focus = say;
        });
        float x = vw - 30 - side;
        List<Online.Member> on = Online.online();
        Face.TEXT.draw(on.size() + " online", x, top, 9.5f, WHITE);
        for (int i = 0; i < on.size() && i < 16; i++) {
            Online.Rank r = Online.rank(on.get(i).n);
            Badge.draw(x, top + 16.5f + i * 14, 9.5f, r.color);
            Face.TEXT.fit(on.get(i).n, x + 14, top + 16 + i * 14, 8.5f, side - 15, r == Online.Rank.PLAYER ? 0xFFDDE3EE : r.color);
        }
    }

    private static List<String> wrap(String text, float w) {
        List<String> out = new ArrayList<String>();
        String line = "";
        for (String word : text.split(" ")) {
            while (Face.TEXT.width(word, 8.8f) > w) {
                int n = word.length();
                while (n > 1 && Face.TEXT.width(word.substring(0, n), 8.8f) > w) n--;
                if (!line.isEmpty()) out.add(line);
                line = "";
                out.add(word.substring(0, n));
                word = word.substring(n);
            }
            String next = line.isEmpty() ? word : line + " " + word;
            if (Face.TEXT.width(next, 8.8f) > w) {
                out.add(line);
                line = word;
            } else line = next;
        }
        out.add(line);
        return out;
    }

    @Override
    void enter(Field f) {
        if (f == say) {
            String error = Online.say(say.text.toString());
            if (error == null) say.text.setLength(0);
            else notice(error);
            scroll[CHAT] = 0;
        } else if (f == player) {
            String n = player.text.toString();
            if (n.length() < 3) {
                notice("Der Name braucht mindestens 3 Zeichen.");
                return;
            }
            if (Online.entry(n) == null) Online.edit(n, e -> { });
            picked = Online.key(n);
            player.text.setLength(0);
        }
    }

    /* ---------- Owner ---------- */
    private void owner() {
        float top = 54, side = 268, lw = vw - 60 - side - 22, h = vh - top - 14;
        if (!Online.settled()) {
            Face.TEXT.draw(t("Verbindung wird aufgebaut ..."), 30, top, 10, WHITE);
            return;
        }
        field(player, 30, top, lw - 88, "Spielername");
        button(30 + lw - 82, top, 82, 20, "Hinzufügen", true, () -> enter(player));
        Map<String, String> names = new LinkedHashMap<String, String>();
        for (Online.Member m : Online.online()) names.put(Online.key(m.n), m.n);
        int live = names.size(), i = 0;
        for (Online.Entry e : Online.entries()) if (!names.containsKey(Online.key(e.n))) names.put(Online.key(e.n), e.n);
        clip(24, top + 28, lw + 14, h - 28);
        float y = top + 28 - scroll[5];
        for (Map.Entry<String, String> e : names.entrySet()) {
            Online.Entry r = Online.entry(e.getValue());
            row(30, y, lw, e.getKey(), e.getValue(), r != null && r.m ? "Stumm" : r != null && "premium".equals(r.r) ? "Alle Cosmetics" : r != null && !r.c.isEmpty() ? r.c.size() + " Cosmetics" : "", i++ < live, () -> picked = e.getKey());
            y += 27;
        }
        unclip();
        scrollbar(30 + lw + 8, top + 28, h - 28, y + scroll[5] - top - 28);

        float x = vw - 30 - side;
        String name = picked == null ? null : names.get(picked);
        if (name == null) {
            Face.TEXT.draw(t("Wähle links einen Spieler oder füge einen"), x, top + 4, 8.5f, SOFT);
            Face.TEXT.draw(t("Namen hinzu. Nur du als Owner siehst das hier."), x, top + 16, 8.5f, SOFT);
            return;
        }
        Online.Rank rank = Online.rank(name);
        Face.TITLE.draw(name, x, top - 5, 20, WHITE);
        if (rank == Online.Rank.OWNER) {
            Face.TEXT.draw(t("Das bist du. Der Owner hat immer alles frei,"), x, top + 24, 8.5f, SOFT);
            Face.TEXT.draw(t("und niemand kann dir den Rang wegnehmen."), x, top + 36, 8.5f, SOFT);
            return;
        }
        Online.Entry entry = Online.entry(name);
        float bw = (side - 6) / 2;
        for (int n = 0; n < 2; n++) {
            Online.Rank r = n == 0 ? Online.Rank.PLAYER : Online.Rank.PREMIUM;
            float bx = x + n * (bw + 6), by = top + 26;
            boolean over = hit(bx, by, bw, 22, () -> Online.edit(name, e -> e.r = r == Online.Rank.PLAYER ? null : r.id));
            Draw.rect(bx, by, bw, 22, r == rank ? 0x50FFFFFF : over ? 0x2CFFFFFF : 0x14FFFFFF);
            Draw.rect(bx, by, 3, 22, r.color);
            Face.TEXT.draw(r.label, bx + 10, by + 5.5f, 9, r == rank ? WHITE : 0xFFE3E7EE);
        }
        float ty = top + 56;
        boolean all = rank == Online.Rank.PREMIUM, mute = entry != null && entry.m;
        flip(x, ty, side, "Im Chat stumm schalten", "mute", mute, () -> Online.edit(name, e -> e.m = !mute));
        ty += 28;
        Face.TEXT.draw(t(all ? "Premium hat alle Cosmetics frei." : "Oder einzelne Cosmetics freischalten:"), x, ty, 8.5f, SOFT);
        ty += 14;
        if (!all) {
            float cx = x;
            for (int k = 0; k < 5; k++) for (Wearable c : SETS[k]) {
                if (!c.special()) continue;
                String label = t(c.label()), id = KEYS[k] + ":" + c.id();
                float w = Face.TEXT.width(label, 7.5f) + 14;
                if (cx + w > x + side) {
                    cx = x;
                    ty += 17;
                }
                boolean has = entry != null && entry.c.contains(id), over = hit(cx, ty, w, 15, () -> Online.edit(name, e -> {
                    if (!e.c.remove(id)) e.c.add(id);
                }));
                Draw.slanted(cx, ty, w, 15, has ? theme.accent : over ? 0x40FFFFFF : 0x1CFFFFFF);
                Face.TEXT.draw(label, cx + 7, ty + 2.8f, 7.5f, has ? theme.onAccent : WHITE);
                cx += w + 3;
            }
        }
        if (entry != null) button(x + side - 104, vh - 34, 104, 19, "Aus Liste löschen", false, () -> {
            Online.remove(name);
            picked = null;
        });
    }

    private void flip(float x, float y, float w, String label, String id, boolean on, Runnable click) {
        boolean over = hit(x, y, w, 20, click);
        Face.TEXT.draw(t(label), x, y + 4.5f, 8.5f, over ? WHITE : 0xFFE3E7EE);
        knob(x + w - 26, y + 5, id + picked, on);
        Draw.rect(x, y + 19.5f, w, 0.5f, LINE);
    }

    private void dragArea(float x, float y, float w, float h) {
        slide(x, y, w, h, (px, py) -> {
            if (!Float.isNaN(grab)) spin += (px - grab) * 1.6f;
            grab = px;
        });
    }

    private void choice(float x, float y, float w, float h, String label, boolean on, Runnable click) {
        boolean over = hit(x, y, w, h, click);
        Draw.rect(x, y, w, h, on ? theme.accent : over ? 0x38FFFFFF : 0x16FFFFFF);
        Face.TEXT.fit(t(label), x + 4, y + h - 12.5f, 7.5f, w - 6, on ? theme.onAccent : WHITE);
    }

    static void player(EntityLivingBase e, float x, float y, float size, float yaw) {
        GlStateManager.enableDepth();
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 90f);
        GlStateManager.scale(-size, size, size);
        GlStateManager.rotate(180f, 0f, 0f, 1f);
        float body = e.renderYawOffset, look = e.rotationYaw, pitch = e.rotationPitch, head = e.rotationYawHead, prevHead = e.prevRotationYawHead;
        GlStateManager.rotate(135f, 0f, 1f, 0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135f, 0f, 1f, 0f);
        GlStateManager.rotate(-8f, 1f, 0f, 0f);
        e.renderYawOffset = e.rotationYaw = e.rotationYawHead = e.prevRotationYawHead = yaw;
        e.rotationPitch = 0;
        RenderManager rm = net.minecraft.client.Minecraft.getMinecraft().getRenderManager();
        float view = rm.playerViewY;
        rm.setPlayerViewY(180f);
        rm.setRenderShadow(false);
        try {
            rm.renderEntityWithPosYaw(e, 0, 0, 0, 0f, 1f);
        } finally {
            rm.setRenderShadow(true);
            rm.setPlayerViewY(view);
            e.renderYawOffset = body;
            e.rotationYaw = look;
            e.rotationPitch = pitch;
            e.rotationYawHead = head;
            e.prevRotationYawHead = prevHead;
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GlStateManager.disableTexture2D();
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GlStateManager.disableDepth();
        }
    }

    /* ---------- Online ---------- */
    private void online() {
        float top = 54, side = 176, lw = vw - 60 - side - 20, h = vh - top - 14, y = top + 18 - scroll[3];
        List<Online.Member> list = Online.online();
        Face.TEXT.draw(!Online.visible() ? t("Du bist unsichtbar") : Online.connected() == 0 ? t("Verbindung wird aufgebaut ...") : list.size() + " online", 30, top, 10, WHITE);
        clip(24, top + 18, lw + 14, h - 18);
        for (Online.Member m : list) {
            row(30, y, lw, Online.key(m.n), m.n, m.s.equals("server") ? "Auf einem Server" : m.s.equals("solo") ? "Einzelspieler" : m.s.equals("launcher") ? "Im Launcher" : "Im Menü", true, null);
            y += 27;
        }
        unclip();
        scrollbar(30 + lw + 8, top + 18, h - 18, y + scroll[3] - top - 18);
        float x = vw - 30 - side;
        boolean seen = Online.visible();
        hit(x, top - 4, side, 20, () -> Online.visible(!seen));
        Face.TEXT.draw(t("Für andere sichtbar"), x, top, 8.5f, WHITE);
        knob(x + side - 26, top + 1, "visible", seen);
        String o = Online.ownerName();
        Face.TEXT.draw(t("Owner"), x, top + 34, 8, SOFT);
        Face.TITLE.draw(o, x, top + 42, 22, Online.Rank.OWNER.color);
        Face.TEXT.draw(t("Premium schaltet alle Cosmetics frei."), x, top + 74, 8, SOFT);
        Face.TEXT.draw(t("Das vergibt nur der Owner."), x, top + 85, 8, SOFT);
    }

    private void row(float x, float y, float w, String key, String name, String status, boolean live, Runnable click) {
        boolean over = click != null && hit(x, y, w, 25, click);
        Draw.rect(x, y, w, 25, click != null && key.equals(picked) ? 0x36FFFFFF : over ? 0x24FFFFFF : 0x12FFFFFF);
        Draw.slanted(x + 9, y + 9, 8, 7, live ? 0xFF6BE58A : 0xFF6B7488);
        Online.Rank r = Online.rank(name);
        String info = t(status);
        float tx = x + 24, sw = Face.TEXT.width(info, 8) + 10;
        Badge.draw(tx, y + 6.5f, 12, r.color);
        tx += 17;
        Face.TEXT.fit(name, tx, y + 6.5f, 9.5f, x + w - sw - tx - 6, live ? WHITE : SOFT);
        Face.TEXT.draw(info, x + w - sw, y + 7.5f, 8, SOFT);
    }

    /* ---------- Design ---------- */
    private void design() {
        float top = 58, w = (vw - 60 - 12) / 3, h = 170;
        for (int i = 0; i < 3; i++) {
            Theme t = Theme.values()[i];
            float x = 30 + i * (w + 6);
            boolean on = t == theme, over = hit(x, top, w, h, () -> {
                Settings.theme(t);
                Settings.save();
            });
            if (on) Draw.slanted(x - 3.5f, top - 3, w + 7, h + 6, t.accent);
            int v = on ? 255 : over ? 215 : 140;
            Draw.slantedImage(t.id, x, top, w, h, 0xFF000000 | v << 16 | v << 8 | v);
            float s = 26 * Draw.SLANT;
            Draw.slanted(x, top + h - 26, w - (h - 26) * Draw.SLANT, 26, Draw.alpha(t.ink, 0.86f));
            Face.TITLE.draw(t(t.label), x + s + 8, top + h - 25, 17, WHITE);
        }
        toggle(30, top + h + 20, Math.min(280, vw - 60), "Kaname-Hauptmenü", "menu", true);
        Face.TEXT.draw(t("Deutsch / English"), vw - 246, top + h + 24, 8.5f, WHITE);
        button(vw - 164, top + h + 20, 64, 20, "Deutsch", !Lang.english(), () -> Lang.set(false));
        button(vw - 94, top + h + 20, 64, 20, "English", Lang.english(), () -> Lang.set(true));
    }
}
