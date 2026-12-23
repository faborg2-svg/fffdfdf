package dev.kaname.strike;

import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

/** Wer trägt was? Eigene Auswahl aus den Einstellungen, andere Spieler aus dem Online-Netzwerk. */
final class Cosmetics {
    /** Fertige Auswahl für einen Spieler. Wird zweimal pro Sekunde erneuert statt bei jedem Bild neu gesucht. */
    static final class Look {
        Cape cape;
        Wings wings;
        Eyes eyes;
        Hat hat;
        Aura aura;
        Eyes.Look eyeLook = new Eyes.Look();
        float wingSize = 1, wingHeight, wingSpeed = 1, hatSize = 1, hatHeight;
        NetworkPlayerInfo info;
        ResourceLocation original;
    }

    private static final Look NOTHING = new Look();
    private static final Map<EntityPlayer, Look> looks = new WeakHashMap<EntityPlayer, Look>();
    private static Field playerInfo, locationCape;

    /** Hängt Flügel und Augen an beide Spieler-Modelle (Steve und Alex). */
    static void install() {
        // Felder einmal suchen. Die Suche ist teuer, das Lesen danach nicht.
        playerInfo = ReflectionHelper.findField(AbstractClientPlayer.class, "playerInfo", "field_175157_a");
        locationCape = ReflectionHelper.findField(NetworkPlayerInfo.class, "locationCape", "field_178862_f");
        Map<String, RenderPlayer> skins = ReflectionHelper.getPrivateValue(RenderManager.class, Minecraft.getMinecraft().getRenderManager(), "skinMap", "field_178636_l");
        for (RenderPlayer r : skins.values()) {
            List<LayerRenderer<?>> layers = ReflectionHelper.getPrivateValue(RendererLivingEntity.class, r, "layerRenderers", "field_177097_h");
            layers.add(new Wings.Layer(r));
            layers.add(new Eyes.Layer(r));
            layers.add(new Hat.Layer(r));
            layers.add(new Aura.Layer());
        }
    }

    static Look look(EntityPlayer p) {
        Look l = looks.get(p);
        return l == null ? NOTHING : l;
    }

    /** Zu weit weg, um Details zu sehen. Spart viel in vollen Lobbys. */
    static boolean far(EntityPlayer p) {
        EntityPlayer me = Minecraft.getMinecraft().thePlayer;
        if (p == me || me == null) return false;
        float d = Settings.range("boost.cosmetics", 40f, 8f, 64f);
        return p.getDistanceSqToEntity(me) > d * d;
    }

    /** Darf dieser Name das benutzen? Ohne Netzwerk sieht es niemand anderes, dann ist alles frei. */
    static boolean allowed(String name, String kind, String id, boolean special) {
        return !special || Online.allowed(name, kind + ":" + id);
    }

    static void refresh(Minecraft mc) {
        Cape.cleanup();
        if (mc.theWorld == null) return;
        boolean others = Settings.on("others", true);
        for (EntityPlayer p : mc.theWorld.playerEntities) {
            Look l = looks.get(p);
            if (l == null) looks.put(p, l = new Look());
            String name = p.getName();
            if (p == mc.thePlayer) {
                l.cape = Cape.byId(Settings.text("cape", ""));
                l.wings = Wings.byId(Settings.text("wings", ""));
                l.eyes = Eyes.byId(Settings.text("eyes", ""));
                l.hat = Hat.byId(Settings.text("hat", ""));
                l.aura = Aura.byId(Settings.text("aura", ""));
                l.eyeLook = Eyes.Look.own();
                l.hatSize = Settings.range("hat.size", 1f, 0.7f, 1.5f);
                l.hatHeight = Settings.range("hat.height", 0f, -2f, 3f);
                l.wingSize = Settings.range("wing.size", 1f, 0.5f, 1.6f);
                l.wingHeight = Settings.range("wing.height", 0f, -0.3f, 0.3f);
                l.wingSpeed = Settings.range("wing.speed", 1f, 0.2f, 3f);
            } else {
                Online.Member m = others ? Online.member(name) : null;
                l.cape = m == null ? null : Cape.byId(m.c);
                l.wings = m == null ? null : Wings.byId(m.w);
                l.eyes = m == null ? null : Eyes.byId(m.e);
                l.hat = m == null ? null : Hat.byId(m.h);
                l.aura = m == null ? null : Aura.byId(m.a);
                if (m != null) {
                    String[] x = m.x.split(";");
                    l.eyeLook = Eyes.Look.parse(x[0]);
                    l.wingSize = part(x, 1, 1f, 0.5f, 1.6f);
                    l.wingHeight = part(x, 2, 0f, -0.3f, 0.3f);
                    l.wingSpeed = part(x, 3, 1f, 0.2f, 3f);
                    l.hatSize = part(x, 4, 1f, 0.7f, 1.5f);
                    l.hatHeight = part(x, 5, 0f, -2f, 3f);
                }
            }
            if (l.cape != null && !allowed(name, "cape", l.cape.id, l.cape.special)) l.cape = null;
            if (l.wings != null && !allowed(name, "wings", l.wings.id, l.wings.special)) l.wings = null;
            if (l.eyes != null && !allowed(name, "eyes", l.eyes.id, l.eyes.special)) l.eyes = null;
            if (l.hat != null && !allowed(name, "hat", l.hat.id, l.hat.special())) l.hat = null;
            if (l.aura != null && !allowed(name, "aura", l.aura.id, l.aura.special())) l.aura = null;
        }
    }

    private static float part(String[] x, int i, float fallback, float min, float max) {
        try {
            return Math.max(min, Math.min(max, Float.parseFloat(x[i])));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    /** Feineinstellungen, die andere mitbekommen sollen. */
    static String extras() {
return Eyes.Look.own().pack() + String.format(Locale.ROOT, ";%.2f;%.2f;%.2f;%.2f;%.2f", Settings.range("wing.size", 1f, 0.5f, 1.6f), Settings.range("wing.height", 0f, -0.3f, 0.3f), Settings.range("wing.speed", 1f, 0.2f, 3f),
            Settings.range("hat.size", 1f, 0.7f, 1.5f), Settings.range("hat.height", 0f, -2f, 3f));
    }

    /** Setzt vor jedem Bild den Umhang. Läuft über das normale Minecraft-Feld, damit auch OptiFine und Wavey Capes ihn zeigen. */
    static void frame(Minecraft mc) {
        if (mc.theWorld == null) return;
        List<EntityPlayer> players = mc.theWorld.playerEntities;
        for (int i = 0; i < players.size(); i++) {
            EntityPlayer p = players.get(i);
            Look l = looks.get(p);
            if (l == null || l.cape == null && l.info == null || l.cape != null && far(p)) continue;
            try {
                apply(p, l);
            } catch (IllegalAccessException e) {
                KanameClient.LOG.warn("Umhang", e);
            }
        }
    }

    private static void apply(EntityPlayer p, Look l) throws IllegalAccessException {
        if (l.cape == null) {
            locationCape.set(l.info, l.original);
            l.info = null;
            return;
        }
        ResourceLocation wanted = l.cape.texture();
        // hasPlayerInfo sorgt dafür, dass die Figur ihren Eintrag kennt. Nur der zählt beim Zeichnen.
        if (wanted == null || !((AbstractClientPlayer) p).hasPlayerInfo()) return;
        NetworkPlayerInfo info = (NetworkPlayerInfo) playerInfo.get(p);
        Object now = locationCape.get(info);
        if (now != wanted) {
            if (now == null || !((ResourceLocation) now).getResourceDomain().equals("kanamestrike")) l.original = (ResourceLocation) now;
            locationCape.set(info, wanted);
        }
        l.info = info;
        // Bit 1 heißt "Umhang sichtbar". Manche Server schicken das nicht mit.
        if (!p.isWearing(EnumPlayerModelParts.CAPE)) p.getDataWatcher().updateObject(10, (byte) (p.getDataWatcher().getWatchableObjectByte(10) | 1));
    }
}
