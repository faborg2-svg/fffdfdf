package dev.kaname.strike;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.Language;

/** Deutsch steht im Code, die englischen Texte stehen in assets/kanamestrike/en.txt. */
final class Lang {
    private static final Map<String, String> english = new HashMap<String, String>();
    private static boolean en;

    static void load() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Lang.class.getResourceAsStream("/assets/kanamestrike/en.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                int i = line.indexOf(" = ");
                if (i > 0) english.put(line.substring(0, i), line.substring(i + 3));
            }
        } catch (Exception e) {
            KanameClient.LOG.warn("Englische Texte fehlen", e);
        }
        en = Settings.text("lang", Locale.getDefault().getLanguage().equals("de") ? "de" : "en").equals("en");
    }

    static boolean english() {
        return en;
    }

    static Locale locale() {
        return en ? Locale.US : Locale.GERMANY;
    }

    static String t(String german) {
        if (!en) return german;
        String s = english.get(german);
        return s == null ? german : s;
    }

    /** Stellt Client und Minecraft zusammen um. */
    static void set(boolean toEnglish) {
        if (en == toEnglish) return;
        en = toEnglish;
        Settings.text("lang", en ? "en" : "de", true);
        Minecraft mc = Minecraft.getMinecraft();
        for (Language l : mc.getLanguageManager().getLanguages()) if (l.getLanguageCode().equals(en ? "en_US" : "de_DE")) {
            mc.getLanguageManager().setCurrentLanguage(l);
            mc.gameSettings.language = l.getLanguageCode();
            mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
            mc.gameSettings.saveOptions();
        }
    }
}
