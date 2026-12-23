package dev.kaname.strike;

/** Gemeinsames von Capes, Wings, Augen, Hüten und Auren. */
interface Wearable {
    String id();

    String label();

    /** Besondere Teile brauchen Premium oder eine Freischaltung vom Owner. */
    boolean special();
}
