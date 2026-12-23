package dev.kaname.strike;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.*;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.*;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.Display;

import static dev.kaname.strike.Lang.t;

@Mod(modid = "kanamestrike", name = "Kaname Strike", version = "5.0.0", clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class KanameClient {
    static final Logger LOG = LogManager.getLogger("Kaname Strike");
    private static final int PAUSE_BUTTON = 74231, CHAT_BUTTON = 74232;
    private final KeyBinding open = new KeyBinding("kaname.key.menu", Keyboard.KEY_K, "Kaname Strike");
    private final KeyBinding zoom = new KeyBinding("kaname.key.zoom", Keyboard.KEY_C, "Kaname Strike");
    private final Map<EntityPlayer, String> tags = new WeakHashMap<EntityPlayer, String>();
    private final Map<String, IChatComponent> tabs = new HashMap<String, IChatComponent>(), originals = new HashMap<String, IChatComponent>();
    private float zoomed;
    private long zoomTime;
    private int ticks;
    private boolean hinted, worldPass;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        Settings.load(e.getModConfigurationDirectory());
        Lang.load();
        // Der Launcher gibt den Owner-Schlüssel nur für diesen Start mit. Auf der Festplatte steht er nie offen.
        Online.start(Minecraft.getMinecraft().mcDataDir, new java.io.InputStreamReader(KanameClient.class.getResourceAsStream("/assets/kanamestrike/network.json")), System.getenv("KANAME_OWNER"));
        Runtime.getRuntime().addShutdownHook(new Thread(Online::disconnect));
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(open);
        ClientRegistry.registerKeyBinding(zoom);
        MinecraftForge.EVENT_BUS.register(this);
        Display.setTitle("Kaname Strike 1.8.9");
        try (InputStream in = KanameClient.class.getResourceAsStream("/assets/kanamestrike/icon.png")) {
            BufferedImage img = ImageIO.read(in);
            Display.setIcon(new ByteBuffer[] {icon(img, 16), icon(img, 32)});
        } catch (Exception ex) {
            LOG.warn("Fenster-Symbol konnte nicht gesetzt werden", ex);
        }
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        Cosmetics.install();
        Badge.install();
        camera();
    }

    private static ByteBuffer icon(BufferedImage src, int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = img.createGraphics();
        g.drawImage(src.getScaledInstance(size, size, java.awt.Image.SCALE_SMOOTH), 0, 0, null);
        g.dispose();
        ByteBuffer b = ByteBuffer.allocateDirect(size * size * 4);
        for (int c : img.getRGB(0, 0, size, size, null, 0, size)) b.putInt(c << 8 | c >>> 24);
        b.flip();
        return b;
    }

    /* ---------- Menüs ---------- */
    private static boolean allowOneConfig;

    private static boolean isOneConfig(GuiScreen gui) {
        return gui != null && gui.getClass().getName().equals("cc.polyfrost.oneconfig.gui.OneConfigGui");
    }

    static boolean hasOneConfig() {
        return Loader.isModLoaded("oneconfig") || Loader.isModLoaded("patcher") || Loader.isModLoaded("polysprint") || Loader.isModLoaded("overflowanimations");
    }

    /** Öffnet das Menü der Polyfrost-Mods. */
    static void openOneConfig() {
        try {
            Class<?> c = Class.forName("cc.polyfrost.oneconfig.gui.OneConfigGui");
            allowOneConfig = true;
            Minecraft.getMinecraft().displayGuiScreen((GuiScreen) c.getMethod("create").invoke(null));
        } catch (Throwable e) {
            LOG.warn("OneConfig konnte nicht geöffnet werden", e);
        } finally {
            allowOneConfig = false;
        }
    }

    static void camera() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.gameSettings.viewBobbing = !Settings.on("nobob", false);
        if (Settings.on("fullbright", true)) mc.gameSettings.gammaSetting = 100f;
        else if (mc.gameSettings.gammaSetting > 1f) mc.gameSettings.gammaSetting = 1f;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onOpen(GuiOpenEvent e) {
        if (e.gui instanceof GuiMainMenu && Settings.on("menu", true)) e.gui = new MainMenu();
        // Rechte Umschalttaste gehört dem Kaname-Menü. OneConfig ist darin unter "Weitere Mods".
        if (isOneConfig(e.gui) && !allowOneConfig) {
            if (Minecraft.getMinecraft().currentScreen instanceof KanameMenu) e.setCanceled(true);
            else e.gui = new KanameMenu(null);
        }
    }

    /** Menüs außerhalb einer Welt bekommen das Bild statt der Erd-Textur. */
    @SubscribeEvent
    public void onBackground(GuiScreenEvent.BackgroundDrawnEvent e) {
        if (Minecraft.getMinecraft().theWorld != null) return;
        Theme t = Settings.theme();
        Draw.background(t, e.gui.width, e.gui.height, e.gui.width / 2, e.gui.height / 2);
        Draw.rect(0, 0, e.gui.width, e.gui.height, Draw.alpha(t.ink, 0.72f));
    }

    @SubscribeEvent
    public void onInit(GuiScreenEvent.InitGuiEvent.Post e) {
        if (e.gui instanceof GuiIngameMenu) {
            e.buttonList.add(new KanameButton(PAUSE_BUTTON, 8, e.gui.height - 29, 132, 21, "Mods und Cosmetics", true));
            int n = Online.unread();
            e.buttonList.add(new KanameButton(CHAT_BUTTON, 8, e.gui.height - 54, 132, 21, n > 0 ? "Chat (" + n + " " + t("neu") + ")" : "Chat", false));
        }
        // Falls das normale Hauptmenü aktiv ist, muss man trotzdem ins Kaname-Menü kommen.
        if (e.gui instanceof GuiMainMenu) e.buttonList.add(new KanameButton(PAUSE_BUTTON, 8, 8, 132, 21, "Mods und Cosmetics", true));
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Post e) {
        if (e.button.id == PAUSE_BUTTON && e.button instanceof KanameButton) Minecraft.getMinecraft().displayGuiScreen(new KanameMenu(e.gui instanceof GuiMainMenu ? null : e.gui));
    }

    @SubscribeEvent
    public void onChatButton(GuiScreenEvent.ActionPerformedEvent.Post e) {
        if (e.button.id == CHAT_BUTTON && e.button instanceof KanameButton) Minecraft.getMinecraft().displayGuiScreen(new KanameMenu(e.gui, KanameMenu.CHAT));
    }

    /** Fragt die Taste direkt ab, weil sich in 1.8.9 zwei Mods sonst nicht dieselbe Taste teilen können. */
    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        int key = Keyboard.getEventKey();
        if (Keyboard.getEventKeyState() && key != 0 && (key == Keyboard.KEY_RSHIFT || key == open.getKeyCode()) && Minecraft.getMinecraft().currentScreen == null)
            Minecraft.getMinecraft().displayGuiScreen(new KanameMenu(null));
    }

    /* ---------- Im Spiel ---------- */
    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate) return;
        if (e.button == 0) Hud.LEFT.addLast(System.currentTimeMillis());
        if (e.button == 1) Hud.RIGHT.addLast(System.currentTimeMillis());
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.entityPlayer != mc.thePlayer || !(e.target instanceof EntityLivingBase)) return;
        if (((EntityLivingBase) e.target).hurtResistantTime <= 10) {
            Hud.combo++;
            Hud.lastHit = System.currentTimeMillis();
        }
        if (mc.objectMouseOver != null && mc.objectMouseOver.hitVec != null) Hud.reach = mc.thePlayer.getPositionEyes(1f).distanceTo(mc.objectMouseOver.hitVec);
    }

    /** Sprinten, Tränke und Fliegen ändern das Sichtfeld nicht mehr. Der Bogen zoomt weiterhin. */
    @SubscribeEvent
    public void onSpeedFov(FOVUpdateEvent e) {
        if (!Settings.on("nofov", true)) return;
        e.newfov = 1f;
        if (e.entity.isUsingItem() && e.entity.getItemInUse().getItem() == net.minecraft.init.Items.bow) {
            float pull = Math.min(1f, e.entity.getItemInUseDuration() / 20f);
            e.newfov -= pull * pull * 0.15f;
        }
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        boolean on = Settings.on("zoom", true) && Minecraft.getMinecraft().currentScreen == null && zoom.getKeyCode() > 0 && Keyboard.isKeyDown(zoom.getKeyCode());
        long now = System.currentTimeMillis();
        zoomed += ((on ? 1 : 0) - zoomed) * Math.min(1f, (now - zoomTime) / 60f);
        zoomTime = now;
        if (zoomed > 0.01f) e.setFOV(e.getFOV() * (1 - 0.75f * zoomed));
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase == TickEvent.Phase.END) {
            // Bei F1 gibt es kein HUD, dann läuft Motion Blur erst hier.
            if (mc.gameSettings.hideGUI) Blur.apply();
            return;
        }
        Blur.next();
        worldPass = true;
        Cosmetics.frame(mc);
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (mc.thePlayer.hurtTime == mc.thePlayer.maxHurtTime && mc.thePlayer.hurtTime > 0) Hud.combo = 0;
        // Minecraft kippt die Kamera nur, solange hurtTime läuft. Schaden bekommt man trotzdem ganz normal.
        if (Settings.on("nohurt", true)) mc.thePlayer.hurtTime = mc.thePlayer.maxHurtTime = 0;
        if (Settings.on("norain", false)) {
            mc.theWorld.setRainStrength(0f);
            mc.theWorld.setThunderStrength(0f);
        }
        if (Settings.on("time", false)) mc.theWorld.setWorldTime((long) (Settings.number("time.value", 0.25f) * 24000));
    }

    /** Hier sind Welt und Hand fertig, das HUD kommt danach und bleibt scharf. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onBeforeHud(RenderGameOverlayEvent.Pre e) {
        if (e.type == RenderGameOverlayEvent.ElementType.ALL) Blur.apply();
    }

    @SubscribeEvent
    public void onWorldDone(RenderWorldLastEvent e) {
        worldPass = false;
    }

    /** Weit entfernte Namensschilder kosten in vollen Lobbys viel Leistung. */
    @SubscribeEvent
    public void onNameTag(RenderLivingEvent.Specials.Pre e) {
        float d = Settings.range("boost.tags", 64f, 12f, 64f);
        if (d < 64 && e.x * e.x + e.y * e.y + e.z * e.z > d * d) e.setCanceled(true);
    }

    /** Eigener Name bei F5. Minecraft lässt ihn normalerweise weg. */
    @SubscribeEvent
    public void onOwnName(RenderLivingEvent.Specials.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.entity != mc.thePlayer || !worldPass || mc.gameSettings.thirdPersonView == 0 || mc.gameSettings.hideGUI || !Settings.on("ownname", true)) return;
        String name = mc.thePlayer.getDisplayName().getFormattedText();
        FontRenderer font = mc.fontRendererObj;
        int half = font.getStringWidth(name) / 2;
        boolean sneak = mc.thePlayer.isSneaking();
        float hat = Cosmetics.look(mc.thePlayer).hat == null ? 0 : 0.45f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) e.x, (float) e.y + mc.thePlayer.height + 0.5f + hat - (sneak ? 0.25f : 0), (float) e.z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(mc.getRenderManager().playerViewX * (mc.gameSettings.thirdPersonView == 2 ? -1 : 1), 1f, 0f, 0f);
        GlStateManager.scale(-0.02666667f, -0.02666667f, 0.02666667f);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        WorldRenderer r = Tessellator.getInstance().getWorldRenderer();
        r.begin(7, DefaultVertexFormats.POSITION_COLOR);
        r.pos(-half - 1, -1, 0).color(0f, 0f, 0f, 0.25f).endVertex();
        r.pos(-half - 1, 8, 0).color(0f, 0f, 0f, 0.25f).endVertex();
        r.pos(half + 1, 8, 0).color(0f, 0f, 0f, 0.25f).endVertex();
        r.pos(half + 1, -1, 0).color(0f, 0f, 0f, 0.25f).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
        GlStateManager.depthMask(true);
        font.drawString(name, -half, 0, sneak ? 0x60FFFFFF : -1);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.showDebugInfo || mc.currentScreen instanceof HudEditor || mc.currentScreen instanceof KanameMenu) return;
        // Die Spielerliste soll nicht verdeckt werden.
        if (mc.gameSettings.keyBindPlayerList.isKeyDown() && !mc.isIntegratedServerRunning()) return;
        Hud.drawAll(e.resolution.getScaledWidth(), e.resolution.getScaledHeight(), false);
    }

    /* ---------- Online ---------- */
    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (++ticks % 10 == 0) Cosmetics.refresh(mc);
        if (ticks % 20 != 0) return;
        java.util.UUID id = mc.thePlayer != null ? mc.thePlayer.getUniqueID() : mc.getSession().getProfile().getId();
        if (id != null) Online.me(id.toString(), mc.getSession().getUsername(), Settings.text("cape", ""), Settings.text("wings", ""), Settings.text("eyes", ""), Settings.text("hat", ""), Settings.text("aura", ""), Cosmetics.extras(), mc.theWorld == null ? "menu" : mc.isSingleplayer() ? "solo" : "server");
        if (mc.thePlayer == null || mc.theWorld == null) {
            hinted = false;
            return;
        }
        if (!hinted && ticks % 60 == 0) {
            hinted = true;
            mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7c[Kaname Strike]\u00a7r " + t("Rechte Umschalttaste öffnet Mods, Cosmetics und HUD.")));
        }
        for (EntityPlayer p : mc.theWorld.playerEntities) {
            String tag = tag(p.getName()), old = tags.get(p);
            if (!tag.equals(old == null ? "" : old)) {
                tags.put(p, tag);
                refresh(p);
            }
        }
        if (mc.getNetHandler() != null) for (NetworkPlayerInfo info : mc.getNetHandler().getPlayerInfoMap()) tabName(info);
    }

    /** refreshDisplayName ergänzt Forge erst beim Start, deshalb geht es nur über den Namen. */
    private static void refresh(EntityPlayer p) {
        try {
            EntityPlayer.class.getMethod("refreshDisplayName").invoke(p);
        } catch (Exception e) {
            LOG.warn("Name konnte nicht aktualisiert werden", e);
        }
    }

    /** Krone im Kreis vor dem Namen: Owner rot, Premium gold, Player weiß. Nur bei Leuten, die gerade im Client sind. */
    private static String tag(String name) {
        Online.Rank r = Online.rank(name);
        boolean here = Online.member(name) != null || Online.visible() && name.equals(Minecraft.getMinecraft().getSession().getUsername());
        String tag = here && Settings.on("badge", true) ? "\u00a7" + r.code + Badge.SIGN + "\u00a7r " : "";
        return Settings.on("ranktext", false) && r != Online.Rank.PLAYER ? tag + "\u00a7" + r.code + "\u00a7l" + r.label.toUpperCase(Locale.ROOT) + "\u00a7r " : tag;
    }

    @SubscribeEvent
    public void onName(PlayerEvent.NameFormat e) {
        if (e.entityPlayer.worldObj == null || !e.entityPlayer.worldObj.isRemote) return;
        String tag = tag(e.entityPlayer.getName());
        if (tag.isEmpty()) return;
        // Danach wieder die Farbe vom Team, sonst würden Spielmodi wie Bedwars falsch aussehen.
        String team = e.entityPlayer.getTeam() instanceof ScorePlayerTeam ? FontRenderer.getFormatFromString(((ScorePlayerTeam) e.entityPlayer.getTeam()).getColorPrefix()) : "";
        e.displayname = tag + "\u00a7r" + team + e.displayname;
    }

    private void tabName(NetworkPlayerInfo info) {
        String id = info.getGameProfile().getName(), tag = tag(id);
        IChatComponent now = info.getDisplayName(), ours = tabs.get(id);
        if (now != null && now == ours) {
            if (ours.getUnformattedText().startsWith(tag) && !tag.isEmpty()) return;
            info.setDisplayName(now = originals.get(id));
        }
        tabs.remove(id);
        if (tag.isEmpty()) return;
        originals.put(id, now);
        String base = now != null ? now.getFormattedText() : ScorePlayerTeam.formatPlayerName(info.getPlayerTeam(), info.getGameProfile().getName());
        IChatComponent c = new ChatComponentText(tag + "\u00a7r" + base);
        tabs.put(id, c);
        info.setDisplayName(c);
    }
}
