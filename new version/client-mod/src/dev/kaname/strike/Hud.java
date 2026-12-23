package dev.kaname.strike;

import java.text.SimpleDateFormat;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import org.lwjgl.input.Keyboard;

import static dev.kaname.strike.Lang.t;

/** Eine Anzeige im Spiel. Jede hat eigene Position, Größe, Farbe und Hintergrund. */
abstract class Hud {
    static final class Option {
        final String key, label;
        final boolean fallback;

        Option(String key, String label, boolean fallback) {
            this.key = key;
            this.label = label;
            this.fallback = fallback;
        }
    }

    static final int[] COLORS = {0xFFFFFFFF, 0, 0xFFFF6B6B, 0xFFFFB454, 0xFFFFE66B, 0xFF7DE88A, 0xFF6BD5FF, 0xFFC9A2FF, 1};
    static final Deque<Long> LEFT = new ArrayDeque<Long>(), RIGHT = new ArrayDeque<Long>();
    static int combo;
    static long lastHit;
    static double reach;

    final String key, name, info;
    final boolean fallback;
    final Option[] options;
    private final float defX, defY;
    private final String kSize, kColor, kX, kY, kBg, kAlpha, kStripe;
    private final String[] optionKeys;
    /** Zuletzt gezeichnete Fläche auf dem Bildschirm: x, y, Breite, Höhe. */
    final float[] area = {0, 0, 50, 16};

    Hud(String id, String name, String info, boolean fallback, float defX, float defY, Option... options) {
        this.key = "hud." + id;
        this.name = name;
        this.info = info;
        this.fallback = fallback;
        this.defX = defX;
        this.defY = defY;
        this.options = options;
        // Einmal zusammensetzen statt bei jedem Bild.
        kSize = key + ".size";
        kColor = key + ".color";
        kX = key + ".x";
        kY = key + ".y";
        kBg = key + ".bg";
        kAlpha = key + ".alpha";
        kStripe = key + ".stripe";
        optionKeys = new String[options.length];
        for (int i = 0; i < options.length; i++) optionKeys[i] = key + "." + options[i].key;
    }

    /** Zeichnet bei 0,0 und liefert Breite und Höhe. demo zeigt Beispielwerte im Menü. */
    abstract float[] draw(boolean demo);

    static final List<Hud> ALL = Arrays.asList(
        new Hud("fps", "FPS", "Bilder pro Sekunde", true, 0.01f, 0.015f) {
            float[] draw(boolean demo) {
                return label(Minecraft.getDebugFPS() + " FPS");
            }
        },
        new Hud("cps", "CPS", "Klicks pro Sekunde", true, 0.01f, 0.085f, new Option("right", "Rechtsklicks zeigen", true)) {
            float[] draw(boolean demo) {
                return label(clicks(LEFT) + (option(0) ? " : " + clicks(RIGHT) : "") + " CPS");
            }
        },
        new Hud("keys", "Keystrokes", "Gedrückte Tasten", true, 0.01f, 0.6f, new Option("mouse", "Maustasten", true), new Option("space", "Leertaste", true), new Option("cps", "CPS auf den Maustasten", false)) {
            float[] draw(boolean demo) {
                net.minecraft.client.settings.GameSettings s = mc().gameSettings;
                key(20, 0, s.keyBindForward);
                key(0, 20, s.keyBindLeft);
                key(20, 20, s.keyBindBack);
                key(40, 20, s.keyBindRight);
                float y = 40;
                if (option(0)) {
                    box(0, y, 28, 18, option(2) ? clicks(LEFT) + "" : "LMB", s.keyBindAttack.isKeyDown());
                    box(30, y, 28, 18, option(2) ? clicks(RIGHT) + "" : "RMB", s.keyBindUseItem.isKeyDown());
                    y += 20;
                }
                if (option(1)) {
                    boolean down = s.keyBindJump.isKeyDown();
                    box(0, y, 58, 10, "", down);
                    Draw.rect(19, y + 4.5f, 20, 1.2f, down ? Settings.theme().onAccent : color(0));
                    y += 12;
                }
                return new float[] {58, y - 2};
            }
        },
        new Hud("armor", "Rüstung", "Zustand deiner Rüstung", true, 0.99f, 0.6f, new Option("row", "Nebeneinander", false), new Option("percent", "Zustand in Prozent", true), new Option("hand", "Item in der Hand", false)) {
            float[] draw(boolean demo) {
                List<ItemStack> items = new ArrayList<ItemStack>();
                if (mc().thePlayer != null) {
                    for (int slot = 3; slot >= 0; slot--) if (mc().thePlayer.inventory.armorItemInSlot(slot) != null) items.add(mc().thePlayer.inventory.armorItemInSlot(slot));
                    if (option(2) && mc().thePlayer.getHeldItem() != null) items.add(mc().thePlayer.getHeldItem());
                }
                if (items.isEmpty() && demo) for (net.minecraft.item.Item i : new net.minecraft.item.Item[] {net.minecraft.init.Items.diamond_helmet, net.minecraft.init.Items.diamond_chestplate, net.minecraft.init.Items.diamond_leggings, net.minecraft.init.Items.diamond_boots}) items.add(new ItemStack(i));
                if (items.isEmpty()) return new float[] {50, 18};
                float cw = option(1) ? 50 : 20;
                boolean row = option(0);
                float w = row ? cw * items.size() : cw, h = row ? 18 : 18 * items.size();
                back(w, h);
                for (int i = 0; i < items.size(); i++) {
                    float x = row ? i * cw : 0, y = row ? 0 : i * 18;
                    ItemStack item = items.get(i);
                    item(item, x + 2, y + 1);
                    if (option(1) && item.isItemStackDamageable()) {
                        int left = 100 - 100 * item.getItemDamage() / item.getMaxDamage();
                        Face.TEXT.draw(left + " %", x + 21, y + 3.5f, 9, left <= 20 ? 0xFFFF7A7A : color(i));
                    }
                }
                return new float[] {w, h};
            }
        },
        new Hud("potions", "Trankeffekte", "Laufende Effekte mit Zeit", false, 0.99f, 0.3f) {
            float[] draw(boolean demo) {
                List<String> lines = new ArrayList<String>();
                if (mc().thePlayer != null) for (PotionEffect e : mc().thePlayer.getActivePotionEffects())
                    lines.add(I18n.format(e.getEffectName()) + " " + (e.getAmplifier() + 1) + "   " + Potion.getDurationString(e));
                if (lines.isEmpty() && demo) lines = Arrays.asList(t("Schnelligkeit") + " 2   1:24", t("Stärke") + " 1   0:38");
                return lines(lines);
            }
        },
        new Hud("ping", "Ping", "Verbindung zum Server", false, 0.01f, 0.155f) {
            float[] draw(boolean demo) {
                NetworkPlayerInfo info = mc().thePlayer == null || mc().getNetHandler() == null ? null : mc().getNetHandler().getPlayerInfo(mc().thePlayer.getUniqueID());
                return label((info == null ? 0 : info.getResponseTime()) + " ms");
            }
        },
        new Hud("coords", "Koordinaten", "Deine Position", false, 0.01f, 0.225f, new Option("stack", "Untereinander", false), new Option("dir", "Blickrichtung", true)) {
            float[] draw(boolean demo) {
                net.minecraft.client.entity.EntityPlayerSP p = mc().thePlayer;
                int x = p == null ? 128 : (int) Math.floor(p.posX), y = p == null ? 64 : (int) Math.floor(p.posY), z = p == null ? -40 : (int) Math.floor(p.posZ);
                String dir = option(1) ? new String[] {"Süden", "Westen", "Norden", "Osten"}[p == null ? 2 : (int) Math.floor(p.rotationYaw * 4 / 360 + 0.5) & 3] : null;
                if (!option(0)) return label("X " + x + "  Y " + y + "  Z " + z + (dir == null ? "" : "  " + t(dir)));
                List<String> l = new ArrayList<String>(Arrays.asList("X " + x, "Y " + y, "Z " + z));
                if (dir != null) l.add(t(dir));
                return lines(l);
            }
        },
        new Hud("combo", "Combo", "Treffer hintereinander", false, 0.5f, 0.62f) {
            float[] draw(boolean demo) {
                if (System.currentTimeMillis() - lastHit > 3000) combo = 0;
                return label((demo && combo == 0 ? 4 : combo) + " Combo");
            }
        },
        new Hud("reach", "Reichweite", "Abstand vom letzten Treffer", false, 0.5f, 0.7f) {
            float[] draw(boolean demo) {
                return label(String.format(Lang.locale(), "%.2f " + t("Blöcke"), demo && reach == 0 ? 2.87 : reach));
            }
        },
        new Hud("clock", "Uhrzeit", "Echte Uhrzeit", false, 0.99f, 0.015f) {
            float[] draw(boolean demo) {
                return label(new SimpleDateFormat("HH:mm").format(new Date()));
            }
        });

    /* ---------- Einstellungen ---------- */
    boolean on() {
        return Settings.on(key, fallback);
    }

    boolean option(int i) {
        return Settings.on(optionKeys[i], options[i].fallback);
    }

    float size() {
        return Settings.range(kSize, 1f, 0.5f, 2.5f);
    }

    void size(float s) {
        Settings.text(kSize, String.valueOf(Math.max(0.5f, Math.min(2.5f, s))), false);
    }

    int colorIndex() {
        return Math.round(Settings.range(kColor, 0, 0, COLORS.length - 1));
    }

    /** Textfarbe. index verschiebt den Regenbogen pro Zeile. */
    int color(int index) {
        return resolve(colorIndex(), index);
    }

    static int resolve(int choice, int index) {
        int c = COLORS[choice];
        return c == 0 ? Settings.theme().accent : c == 1 ? Draw.hue((System.currentTimeMillis() % 4000) / 4000f - index * 0.08f) : c;
    }

    void reset() {
        boolean on = on();
        Settings.clear(key + ".");
        Settings.set(key, on);
    }

    /* ---------- Position ---------- */
    static void drawAll(int w, int h, boolean demo) {
        Draw.startBatch();
        try {
            for (int i = 0; i < ALL.size(); i++) if (ALL.get(i).on()) ALL.get(i).place(w, h, demo);
        } finally {
            Draw.endBatch();
        }
        GlStateManager.enableDepth();
    }

    void place(int w, int h, boolean demo) {
        area[0] = Settings.number(kX, defX) * (w - area[2]);
        area[1] = Settings.number(kY, defY) * (h - area[3]);
        Draw.push(area[0], area[1], size());
        float[] s = draw(demo);
        Draw.pop();
        area[2] = s[0] * size();
        area[3] = s[1] * size();
    }

    void moveTo(float x, float y, int w, int h) {
        Settings.setNumber(kX, Math.max(0, Math.min(1, x / Math.max(1, w - area[2]))));
        Settings.setNumber(kY, Math.max(0, Math.min(1, y / Math.max(1, h - area[3]))));
    }

    /* ---------- Zeichnen ---------- */
    static Minecraft mc() {
        return Minecraft.getMinecraft();
    }

    static int clicks(Deque<Long> times) {
        long now = System.currentTimeMillis();
        while (!times.isEmpty() && now - times.peekFirst() > 1000) times.removeFirst();
        return times.size();
    }

    float opacity() {
        return Settings.on(kBg, true) ? Settings.number(kAlpha, 0.62f) : 0;
    }

    void back(float w, float h) {
        if (opacity() > 0) Draw.rect(0, 0, w, h, Draw.alpha(Settings.theme().ink, opacity()));
    }

    float[] label(String text) {
        float w = Face.TEXT.width(text, 9) + 16;
        if (opacity() > 0) Draw.slanted(0, 0, w, 15, Draw.alpha(Settings.theme().ink, opacity()));
        if (Settings.on(kStripe, true)) Draw.slanted(0, 0, 15 * Draw.SLANT + 2, 15, Settings.theme().accent);
        shadowed(text, 9, 2, color(0));
        return new float[] {w, 15};
    }

    float[] lines(List<String> lines) {
        float w = 40, h = lines.size() * 12 + 5;
        for (String s : lines) w = Math.max(w, Face.TEXT.width(s, 9) + 14);
        if (lines.isEmpty()) return new float[] {w, 17};
        back(w, h);
        if (Settings.on(kStripe, true)) Draw.rect(0, 0, 2, h, Settings.theme().accent);
        for (int i = 0; i < lines.size(); i++) shadowed(lines.get(i), 7, 2.5f + i * 12, color(i));
        return new float[] {w, h};
    }

    /** Ohne Hintergrund braucht der Text einen Schatten, damit man ihn überall lesen kann. */
    private void shadowed(String s, float x, float y, int c) {
        if (opacity() < 0.25f) Face.TEXT.draw(s, x + 0.7f, y + 0.7f, 9, 0xB0000000);
        Face.TEXT.draw(s, x, y, 9, c);
    }

    void key(float x, float y, KeyBinding bind) {
        int code = bind.getKeyCode();
        String n = code > 0 && code < 256 ? Keyboard.getKeyName(code) : "?";
        box(x, y, 18, 18, n == null ? "?" : n.length() > 3 ? n.substring(0, 3) : n, bind.isKeyDown());
    }

    void box(float x, float y, float w, float h, String text, boolean down) {
        Theme t = Settings.theme();
        if (down || opacity() > 0) Draw.rect(x, y, w, h, down ? t.accent : Draw.alpha(t.ink, opacity()));
        if (text.isEmpty()) return;
        if (!down && opacity() < 0.25f) Face.TEXT.center(text, x + w / 2 + 0.7f, y + h / 2 - 4.7f, 9, 0xB0000000);
        Face.TEXT.center(text, x + w / 2, y + h / 2 - 5.4f, 9, down ? t.onAccent : color(Math.round(x / 20)));
    }

    static void item(ItemStack item, float x, float y) {
        Draw.direct(() -> drawItem(item, x, y));
    }

    private static void drawItem(ItemStack item, float x, float y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableDepth();
        mc().getRenderItem().renderItemAndEffectIntoGUI(item, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableDepth();
        GlStateManager.popMatrix();
    }
}
