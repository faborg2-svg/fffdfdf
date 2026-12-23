package dev.kaname.strike;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import javax.net.ssl.SSLSocketFactory;

/**
 * Online-Bereich für alle mit Kaname Strike: wer ist da, Ränge, Freischaltungen und Global Chat.
 * Läuft über öffentliche MQTT-Vermittler. network.json enthält den gemeinsamen Schlüssel und den Prüfschlüssel vom Owner.
 * Freischaltungen unterschreibt der Owner mit seinem geheimen Schlüssel, niemand sonst kann sie ändern.
 * Das Gegenstück im Launcher ist launcher/lib/online.js.
 * Diese Klasse benutzt absichtlich nichts von Minecraft, damit man sie einzeln testen kann.
 */
final class Online {
    static final String[] BROKERS = {"broker.hivemq.com", "broker.emqx.io"};

    /** Kurze Namen, weil das genau so verschickt wird: uuid, name, cape, wings, eyes, hat, aura, extras, status. */
    static final class Member {
        String u, n, c = "", w = "", e = "", h = "", a = "", x = "", s = "menu";
        /** Zeitpunkt und Unterschrift. Nur der Besitzer unterschreibt, damit sich niemand für ihn ausgeben kann. */
        long t;
        String g;
        transient long seen;
    }

    static final class Message {
        String i, u, n, t, g;
        long d;
        transient Rank rank;
    }

    enum Rank {
        OWNER("Owner", 'c', 0xFFFF5555), PREMIUM("Premium", '6', 0xFFFFB52E), PLAYER("Player", 'f', 0xFFFFFFFF);
        final String id = name().toLowerCase(Locale.ROOT), label;
        final char code;
        final int color;

        Rank(String label, char code, int color) {
            this.label = label;
            this.code = code;
            this.color = color;
        }

        static Rank byId(String id) {
            for (Rank r : values()) if (r.id.equals(id)) return r;
            return null;
        }
    }

    /** network.json, für alle gleich. */
    private static final class Network {
        String key, owner, name;
    }

    private static final class Config {
        boolean visible = true;
    }

    /** Rechte eines Spielers. Der Schlüssel in der Liste ist der Name in Kleinbuchstaben. */
    static final class Entry {
        String n, r;
        /** Freigegebene Cosmetics, "*" steht für alle. */
        Set<String> c = new TreeSet<String>();
        boolean m;
    }

    private static final class Rights {
        long v;
        Map<String, Entry> p = new TreeMap<String, Entry>();
    }

    private static final class Signed {
        String d, s;
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    /** Jede Verbindung hat einen eigenen Eintrag. Launcher und Spiel vom selben Spieler zählen als einer. */
    private static final Map<String, Member> entries = new ConcurrentHashMap<String, Member>();
    private static final Map<String, Member> members = new ConcurrentHashMap<String, Member>();
    private static final List<Link> links = new ArrayList<Link>();
    private static final SecureRandom random = new SecureRandom();
    private static File dir;
    private static Config config;
    private static Network network;
    private static PublicKey ownerKey;
    private static final String session = Long.toHexString(new SecureRandom().nextLong());
    private static PrivateKey signKey;
    private static String root;
    private static SecretKeySpec aes;
    private static volatile Rights rights = new Rights();
    private static final List<Message> chat = new ArrayList<Message>();
    private static final Set<String> chatIds = new HashSet<String>();
    private static volatile int unread;
    private static long lastSaid;
    private static volatile Signed signed;
    private static volatile Member me;
    static volatile String[] brokers = BROKERS;

    /** ownerSecret kommt vom Launcher, wenn sich der Owner dort angemeldet hat. Sonst ist es null. */
    static void start(File gameDir, Reader networkJson, String ownerSecret) {
        dir = gameDir;
        try {
            network = GSON.fromJson(networkJson, Network.class);
            KeyFactory ec = KeyFactory.getInstance("EC");
            ownerKey = ec.generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(network.owner)));
            byte[] key = Base64.getUrlDecoder().decode(network.key);
            aes = new SecretKeySpec(key, "AES");
            root = "kaname-strike/" + hex(sha(key), 10) + "/";
            config = read("kaname-online.json", Config.class);
            if (config == null) config = new Config();
            if (ownerSecret != null) {
                signKey = ec.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(ownerSecret)));
                if (!verify("probe", sign("probe"))) signKey = null;
            }
            Signed cached = read("kaname-freigaben.json", Signed.class);
            if (cached != null) accept(cached, false);
        } catch (Exception e) {
            KanameLog.warn("Online-Bereich konnte nicht starten", e);
            config = null;
        }
    }

    static boolean configured() {
        return config != null;
    }

    static boolean owner() {
        return signKey != null;
    }

    static boolean visible() {
        return config != null && config.visible;
    }

    static int connected() {
        int n = 0;
        synchronized (links) {
            for (Link l : links) if (l.ready) n++;
        }
        return n;
    }

    static synchronized void visible(boolean on) {
        if (config == null) return;
        config.visible = on;
        write("kaname-online.json", config);
        if (on) connect();
        else disconnect();
    }

    /** Eigene Angaben ändern. Wird nur verschickt, wenn sich etwas geändert hat. */
    static synchronized void me(String uuid, String name, String cape, String wings, String eyes, String hat, String aura, String extras, String status) {
        if (config == null) return;
        if (signKey != null && settled() && rank(name) != Rank.OWNER) edit(name, e -> e.r = Rank.OWNER.id);
        Member old = me;
        if (old != null && old.u.equals(uuid) && old.n.equals(name) && old.c.equals(cape) && old.w.equals(wings) && old.e.equals(eyes) && old.h.equals(hat) && old.a.equals(aura) && old.x.equals(extras) && old.s.equals(status)) return;
        Member m = new Member();
        m.u = uuid;
        m.n = name;
        m.c = cape;
        m.w = wings;
        m.e = eyes;
        m.h = hat;
        m.a = aura;
        m.x = extras;
        m.s = status;
        me = m;
        if (config.visible) {
            if (links.isEmpty()) connect();
            else publishMe();
        }
    }

    private static volatile long linked;
    private static volatile boolean rightsSeen;

    /**
     * Erst schreiben, wenn die aktuelle Liste aus dem Netz da ist. Sonst könnte eine leere oder alte Liste
     * auf einem neuen PC alle Freischaltungen überschreiben. Kommt nach 8 Sekunden keine, gibt es noch keine.
     */
    static boolean settled() {
        return rightsSeen || linked > 0 && System.currentTimeMillis() - linked > 8000;
    }

    static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    static Member member(String name) {
        if (members.isEmpty()) return null;
        Member m = members.get(key(name));
        return m == null || System.currentTimeMillis() - m.seen > 100000 ? null : m;
    }

    /** Alle, die gerade online sind, man selbst zuerst. */
    static List<Member> online() {
        List<Member> out = new ArrayList<Member>();
        for (Member m : members.values()) if (member(m.n) != null && (me == null || !key(m.n).equals(key(me.n)))) out.add(m);
        Collections.sort(out, (a, b) -> a.n.compareToIgnoreCase(b.n));
        if (me != null && visible()) out.add(0, me);
        return out;
    }

    static Entry entry(String name) {
        return rights.p.get(key(name));
    }

    static Collection<Entry> entries() {
        return rights.p.values();
    }

    /** Rang aus der Liste vom Owner. Wer nicht darin steht, ist Player. */
    static Rank rank(String name) {
        Entry e = entry(name);
        Rank r = e == null || e.r == null ? null : Rank.byId(e.r);
        return r == null ? Rank.PLAYER : r;
    }

    static String ownerName() {
        for (Entry e : rights.p.values()) if ("owner".equals(e.r)) return e.n;
        return network == null ? "Owner" : network.name;
    }

    static boolean allowed(String name, String cosmetic) {
        if (config == null) return true;
        Entry e = entry(name);
        return e != null && ("owner".equals(e.r) || "premium".equals(e.r) || e.c.contains(cosmetic));
    }

    interface Edit {
        void on(Entry e);
    }

    /** Nur der Besitzer kann Rechte ändern. Legt den Spieler an, falls er noch nicht in der Liste steht. */
    static void edit(String name, Edit change) {
        rewrite(next -> {
            Entry old = next.p.get(key(name)), e = new Entry();
            e.n = name;
            if (old != null) {
                e.n = old.n;
                e.r = old.r;
                e.m = old.m;
                e.c.addAll(old.c);
            }
            change.on(e);
            next.p.put(key(name), e);
        });
    }

    static void remove(String name) {
        rewrite(next -> next.p.remove(key(name)));
    }

    private static synchronized void rewrite(java.util.function.Consumer<Rights> change) {
        if (signKey == null || !settled()) return;
        try {
            Rights next = new Rights();
            next.v = Math.max(System.currentTimeMillis(), rights.v + 1);
            next.p.putAll(rights.p);
            change.accept(next);
            Signed s = new Signed();
            s.d = GSON.toJson(next);
            s.s = sign(s.d);
            accept(s, true);
            send("d", GSON.toJson(s), true);
        } catch (Exception e) {
            KanameLog.warn("Rechte konnten nicht gespeichert werden", e);
        }
    }

    /* ---------- Chat ---------- */
    /** Schickt eine Nachricht an alle im Client. Liefert einen Hinweis, wenn es nicht geht. */
    static synchronized String say(String text) {
        text = text.trim();
        if (text.isEmpty()) return null;
        if (me == null || !visible()) return "Schalte dich unter Online zuerst sichtbar.";
        if (connected() == 0) return "Noch keine Verbindung. Versuch es gleich nochmal.";
        Entry e = entry(me.n);
        if (e != null && e.m) return "Der Owner hat dich im Chat stumm geschaltet.";
        long now = System.currentTimeMillis();
        if (now - lastSaid < 1200) return "Nicht so schnell.";
        lastSaid = now;
        Message m = new Message();
        m.i = Long.toHexString(random.nextLong());
        m.u = me.u;
        m.n = me.n;
        m.t = text.length() > 200 ? text.substring(0, 200) : text;
        m.d = now;
        if (signKey != null) m.g = sign(m.i + "|" + m.n + "|" + m.t);
        add(m, true);
        send("m", GSON.toJson(m), false);
        return null;
    }

    private static void add(Message m, boolean own) {
        m.rank = rank(m.n);
        synchronized (chat) {
            if (!chatIds.add(m.i)) return;
            chat.add(m);
            if (chat.size() > 150) chatIds.remove(chat.remove(0).i);
        }
        if (!own) unread++;
    }

    static List<Message> messages() {
        synchronized (chat) {
            return new ArrayList<Message>(chat);
        }
    }

    static int unread() {
        return unread;
    }

    static void read() {
        unread = 0;
    }

    /** Wer den Namen vom Besitzer benutzt, muss auch mit seinem Schlüssel unterschrieben haben. */
    private static boolean genuine(String name, String text, String signature) {
        if (rank(name) != Rank.OWNER) return true;
        return signature != null && verify(text, signature);
    }

    private static String sign(String text) {
        try {
            Signature sig = Signature.getInstance("SHA256withECDSA");
            sig.initSign(signKey);
            sig.update(text.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(sig.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean verify(String text, String signature) {
        try {
            Signature sig = Signature.getInstance("SHA256withECDSA");
            sig.initVerify(ownerKey);
            sig.update(text.getBytes(StandardCharsets.UTF_8));
            return sig.verify(Base64.getDecoder().decode(signature));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Übernimmt eine Liste nur mit gültiger Unterschrift vom Besitzer und nur, wenn sie neuer ist. */
    private static synchronized boolean accept(Signed s, boolean save) {
        if (s.d == null || s.s == null || !verify(s.d, s.s)) return false;
        Rights r = GSON.fromJson(s.d, Rights.class);
        if (r == null || r.p == null || r.v <= rights.v) return false;
        for (Entry e : r.p.values()) if (e.c == null) e.c = new TreeSet<String>();
        rights = r;
        signed = s;
        if (save) write("kaname-freigaben.json", s);
        return true;
    }

    /* ---------- Verbindung ---------- */
    private static void connect() {
        synchronized (links) {
            if (!links.isEmpty()) return;
            for (String b : brokers) {
                Link l = new Link(b);
                links.add(l);
                l.setDaemon(true);
                l.start();
            }
        }
    }

    static void disconnect() {
        synchronized (links) {
            for (Link l : links) l.quit();
            links.clear();
        }
        entries.clear();
        members.clear();
    }

    private static void publishMe() {
        if (me != null) send(myTopic(), myJson(), true);
    }

    private static String myJson() {
        Member m = me;
        if (signKey != null) {
            m.t = System.currentTimeMillis();
            m.g = sign(m.u + "|" + m.n + "|" + m.t);
        }
        return GSON.toJson(m);
    }

    private static String myTopic() {
        return "p/" + session;
    }

    private static void send(String topic, String json, boolean keep) {
        synchronized (links) {
            for (Link l : links) l.publish(topic, json, keep);
        }
    }

    private static void receive(String topic, byte[] data) {
        try {
            if (topic.startsWith("p/")) {
                if (data.length == 0) {
                    Member gone = entries.remove(topic);
                    if (gone != null) pick(key(gone.n));
                    return;
                }
                Member m = GSON.fromJson(decrypt(data), Member.class);
                if (m == null || m.u == null || m.n == null || !m.u.matches("[0-9a-f-]{36}") || !m.n.matches("\\w{1,16}") || entries.size() > 1000 && !entries.containsKey(topic)) return;
                if (m.c == null) m.c = "";
                if (m.w == null) m.w = "";
                if (m.e == null) m.e = "";
                if (m.h == null) m.h = "";
                if (m.a == null) m.a = "";
                if (m.x == null || m.x.length() > 120) m.x = "";
                if (m.s == null) m.s = "";
                Member old = entries.get(topic);
                if (!genuine(m.n, m.u + "|" + m.n + "|" + m.t, m.g) || old != null && m.t < old.t) return;
                m.seen = System.currentTimeMillis();
                entries.put(topic, m);
                if (old != null && !key(old.n).equals(key(m.n))) pick(key(old.n));
                pick(key(m.n));
            } else if (topic.equals("m") && data.length > 0) {
                Message m = GSON.fromJson(decrypt(data), Message.class);
                if (m == null || m.i == null || m.n == null || m.t == null || m.i.length() > 20 || m.t.length() > 200 || !m.n.matches("\\w{1,16}")) return;
                Entry e = entry(m.n);
                if (e != null && e.m || !genuine(m.n, m.i + "|" + m.n + "|" + m.t, m.g)) return;
                if (flood(key(m.n))) return;
                m.d = System.currentTimeMillis();
                add(m, false);
            } else if (topic.equals("d") && data.length > 0) {
                Signed s = GSON.fromJson(decrypt(data), Signed.class);
                if (s.d != null && s.s != null && verify(s.d, s.s)) {
                    accept(s, true);
                    rightsSeen = true;
                }
            }
        } catch (Exception e) {
            // Fremde oder kaputte Nachrichten auf dem öffentlichen Vermittler einfach überspringen.
        }
    }

    /** Bester Eintrag für einen Namen: das Spiel geht vor dem Launcher. */
    private static void pick(String name) {
        Member best = null;
        long now = System.currentTimeMillis();
        for (Member m : entries.values()) if (key(m.n).equals(name) && now - m.seen < 100000 && (best == null || best.s.equals("launcher") && !m.s.equals("launcher"))) best = m;
        if (best == null) members.remove(name);
        else members.put(name, best);
    }

    private static final Map<String, long[]> speed = new HashMap<String, long[]>();

    /** Mehr als acht Nachrichten in zehn Sekunden werden verworfen. */
    private static synchronized boolean flood(String name) {
        long now = System.currentTimeMillis();
        long[] s = speed.get(name);
        if (s == null || now - s[0] > 10000) speed.put(name, s = new long[] {now, 0});
        // Jede Nachricht kommt über beide Vermittler an.
        return ++s[1] > 16;
    }

    /** Eine Verbindung zu einem Vermittler, MQTT 3.1.1 über TLS. Verbindet sich nach Abbrüchen neu. */
    private static final class Link extends Thread {
        private final String host, id = "ks" + Long.toHexString(random.nextLong());
        private volatile boolean stop, ready;
        private Socket socket;
        private OutputStream out;

        Link(String host) {
            super("Kaname Online " + host);
            this.host = host;
        }

        @Override
        public void run() {
            int wait = 5;
            while (!stop) {
                try {
                    session();
                    wait = 5;
                } catch (Exception e) {
                    if (ready) wait = 5;
                } finally {
                    ready = false;
                    close();
                }
                try {
                    if (!stop) Thread.sleep(wait * 1000L);
                } catch (InterruptedException e) {
                    return;
                }
                wait = Math.min(120, wait * 2);
            }
        }

        private void session() throws Exception {
            String[] hp = host.split(":");
            boolean tls = hp.length == 1;
            Socket s = new Socket();
            s.connect(new InetSocketAddress(hp[0], tls ? 8883 : Integer.parseInt(hp[1])), 10000);
            if (tls) {
                javax.net.ssl.SSLSocket t = (javax.net.ssl.SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(s, hp[0], 8883, true);
                javax.net.ssl.SSLParameters p = t.getSSLParameters();
                p.setEndpointIdentificationAlgorithm("HTTPS");
                t.setSSLParameters(p);
                s = t;
            }
            s.setSoTimeout(5000);
            synchronized (this) {
                socket = s;
                out = new BufferedOutputStream(s.getOutputStream());
            }
            DataInputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()));
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream d = new DataOutputStream(b);
            d.writeUTF("MQTT");
            d.write(4);
            d.write(0x02 | 0x04 | 0x20); // saubere Sitzung; beim Abbruch löscht der Vermittler unseren Eintrag
            d.writeShort(40);
            d.writeUTF(id);
            d.writeUTF(root + myTopic());
            d.writeShort(0);
            packet(0x10, b.toByteArray());
            long lastPing = System.currentTimeMillis(), lastMe = 0, gossip = 0;
            boolean ranksSeen = false;
            while (!stop) {
                int type;
                try {
                    type = in.read();
                } catch (java.net.SocketTimeoutException e) {
                    type = -2;
                }
                if (type == -1) return;
                if (type >= 0) {
                    s.setSoTimeout(20000);
                    byte[] body = new byte[length(in)];
                    in.readFully(body);
                    s.setSoTimeout(5000);
                    if (type >> 4 == 2) {
                        if (body[1] != 0) throw new IOException("Abgelehnt: " + body[1]);
                        b.reset();
                        d.writeShort(1);
                        d.writeUTF(root + "p/+");
                        d.write(0);
                        d.writeUTF(root + "d");
                        d.write(0);
                        d.writeUTF(root + "m");
                        d.write(0);
                        packet(0x82, b.toByteArray());
                        ready = true;
                        if (linked == 0) linked = System.currentTimeMillis();
                        gossip = System.currentTimeMillis() + 6000;
                    } else if (type >> 4 == 3) {
                        int tl = (body[0] & 255) << 8 | body[1] & 255, start = 2 + tl + ((type & 6) == 0 ? 0 : 2);
                        String topic = new String(body, 2, tl, StandardCharsets.UTF_8);
                        if (topic.startsWith(root)) {
                            String t = topic.substring(root.length());
                            byte[] data = Arrays.copyOfRange(body, start, body.length);
                            receive(t, data);
                            if (t.equals("d") && signed != null && decrypt(data).equals(GSON.toJson(signed))) ranksSeen = true;
                        }
                    }
                }
                long now = System.currentTimeMillis();
                if (ready && now - lastMe > 30000) {
                    lastMe = now;
                    if (me != null) publish(myTopic(), myJson(), true);
                }
                // Hat der Vermittler die Rang-Liste verloren, gibt sie irgendein Mitglied wieder weiter.
                if (gossip > 0 && now > gossip) {
                    gossip = now + 600000;
                    if (!ranksSeen && signed != null) publish("d", GSON.toJson(signed), true);
                    ranksSeen = false;
                }
                if (now - lastPing > 25000) {
                    lastPing = now;
                    packet(0xC0, new byte[0]);
                }
            }
        }

        private static int length(InputStream in) throws IOException {
            int n = 0;
            for (int shift = 0; shift < 28; shift += 7) {
                int x = in.read();
                if (x < 0) throw new EOFException();
                n |= (x & 127) << shift;
                if (x < 128) break;
            }
            if (n > 200000) throw new IOException("Nachricht zu groß");
            return n;
        }

        private synchronized void packet(int type, byte[] body) throws IOException {
            if (out == null) throw new IOException("Nicht verbunden");
            out.write(type);
            int n = body.length;
            do {
                out.write(n > 127 ? n & 127 | 128 : n);
                n >>= 7;
            } while (n > 0);
            out.write(body);
            out.flush();
        }

        void publish(String topic, String json, boolean keep) {
            if (!ready) return;
            try {
                raw(topic, encrypt(json), keep);
            } catch (Exception e) {
                close();
            }
        }

        private void raw(String topic, byte[] data, boolean keep) throws IOException {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            new DataOutputStream(b).writeUTF(root + topic);
            b.write(data);
            packet(keep ? 0x31 : 0x30, b.toByteArray());
        }

        /** Meldet sich ordentlich ab und löscht den eigenen Eintrag. */
        void quit() {
            stop = true;
            try {
                if (ready && me != null) {
                    raw(myTopic(), new byte[0], true);
                    packet(0xE0, new byte[0]);
                }
            } catch (IOException e) {
                // Verbindung war schon weg.
            }
            close();
            interrupt();
        }

        private synchronized void close() {
            try {
                if (socket != null) socket.close();
            } catch (IOException e) {
                // egal
            }
            socket = null;
            out = null;
        }
    }

    /* ---------- Schlüssel und Dateien ---------- */
    private static byte[] encrypt(String text) throws GeneralSecurityException {
        byte[] iv = new byte[12];
        random.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, aes, new GCMParameterSpec(128, iv));
        byte[] body = c.doFinal(text.getBytes(StandardCharsets.UTF_8)), out = Arrays.copyOf(iv, 12 + body.length);
        System.arraycopy(body, 0, out, 12, body.length);
        return out;
    }

    private static String decrypt(byte[] data) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, aes, new GCMParameterSpec(128, data, 0, 12));
        return new String(c.doFinal(data, 12, data.length - 12), StandardCharsets.UTF_8);
    }

    private static byte[] sha(byte[] b) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(b);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] b, int bytes) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < bytes; i++) s.append(String.format("%02x", b[i]));
        return s.toString();
    }

    private static <T> T read(String name, Class<T> type) throws IOException {
        Path p = new File(dir, name).toPath();
        return Files.isRegularFile(p) ? GSON.fromJson(new String(Files.readAllBytes(p), StandardCharsets.UTF_8), type) : null;
    }

    private static void write(String name, Object data) {
        try {
            Files.write(new File(dir, name).toPath(), GSON.toJson(data).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            KanameLog.warn(name + " konnte nicht gespeichert werden", e);
        }
    }

    /** Eigenes kleines Log, damit diese Klasse ohne Minecraft läuft. */
    static final class KanameLog {
        static void warn(String text, Throwable e) {
            System.err.println("[Kaname Strike] " + text + ": " + e);
        }
    }
}
