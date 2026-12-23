package dev.kaname.strike;

/** Die Designs. Namen und Farben müssen zu launcher/renderer/themes.js passen. */
enum Theme {
    MOON("moon", "Herbstmond", 0xFFD0283C, 0xFFFFFFFF, 0xFF0B101C),
    SAKURA("sakura", "Sakura", 0xFFC93F7F, 0xFFFFFFFF, 0xFF170D22),
    STORM("storm", "Gewitter", 0xFF25C7AE, 0xFF04211D, 0xFF061519);

    final String id, label;
    final int accent, onAccent, ink;

    Theme(String id, String label, int accent, int onAccent, int ink) {
        this.id = id;
        this.label = label;
        this.accent = accent;
        this.onAccent = onAccent;
        this.ink = ink;
    }

    static Theme byId(String id) {
        for (Theme t : values()) if (t.id.equals(id)) return t;
        return MOON;
    }
}
