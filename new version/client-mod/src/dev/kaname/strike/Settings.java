package dev.kaname.strike;

import java.io.*;
import java.util.*;

/** config/kaname-strike.properties: wird vom Launcher und vom Spiel gemeinsam benutzt. */
final class Settings {
    private static File file;
    private static Theme theme;
    private static final Properties values = new Properties();
    /** Fertig gelesene Werte. Das HUD fragt sie bei jedem Bild ab, Text umwandeln wäre dafür zu langsam. */
    private static final Map<String, Boolean> flags = new HashMap<String, Boolean>();
    private static final Map<String, Float> numbers = new HashMap<String, Float>();

    private static void put(String key, String value) {
        values.setProperty(key, value);
        flags.remove(key);
        numbers.remove(key);
    }

    private static float parsed(String key) {
        Float f = numbers.get(key);
        if (f == null) {
            try {
                f = Float.parseFloat(values.getProperty(key, ""));
            } catch (NumberFormatException e) {
                f = Float.NaN;
            }
            numbers.put(key, f);
        }
        return f;
    }

    static void load(File configDir) {
        file = new File(configDir, "kaname-strike.properties");
        if (!file.isFile()) return;
        try (InputStream in = new FileInputStream(file)) {
            values.load(in);
        } catch (IOException e) {
            KanameClient.LOG.warn("Einstellungen konnten nicht gelesen werden", e);
        }
    }

    static void save() {
        try (OutputStream out = new FileOutputStream(file)) {
            values.store(out, null);
        } catch (IOException e) {
            KanameClient.LOG.warn("Einstellungen konnten nicht gespeichert werden", e);
        }
    }

    static Theme theme() {
        if (theme == null) theme = Theme.byId(values.getProperty("theme", "moon"));
        return theme;
    }

    static void theme(Theme t) {
        put("theme", t.id);
        theme = t;
    }

    static boolean on(String key, boolean fallback) {
        Boolean b = flags.get(key);
        if (b == null) flags.put(key, b = Boolean.parseBoolean(values.getProperty(key, String.valueOf(fallback))));
        return b;
    }

    static void set(String key, boolean value) {
        put(key, String.valueOf(value));
    }

    static String text(String key, String fallback) {
        return values.getProperty(key, fallback);
    }

    static void text(String key, String value, boolean save) {
        put(key, value);
        if (save) save();
    }

    static float range(String key, float fallback, float min, float max) {
        float f = parsed(key);
        return Float.isNaN(f) ? fallback : Math.max(min, Math.min(max, f));
    }

    /** Löscht alle Einstellungen, die mit prefix beginnen. */
    static void clear(String prefix) {
        for (String k : values.stringPropertyNames()) if (k.startsWith(prefix)) {
            values.remove(k);
            flags.remove(k);
            numbers.remove(k);
        }
    }

    static float number(String key, float fallback) {
        float f = parsed(key);
        return f >= 0 && f <= 1 ? f : fallback;
    }

    static void setNumber(String key, float value) {
        put(key, String.valueOf(value));
    }
}
