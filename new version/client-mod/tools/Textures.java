import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Zeichnet die eigenen Spiel-Texturen: Buttons, Hotbar, Menü-Kachel, Symbol und Ladebild. */
public class Textures {
    static Graphics2D g;
    static BufferedImage img;

    static void start(int w, int h) {
        img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    static void save(String path) throws Exception {
        g.dispose();
        File f = new File(path);
        f.getParentFile().mkdirs();
        ImageIO.write(img, "png", f);
    }

    static void fill(double x, double y, double w, double h, int argb) {
        g.setColor(new Color(argb, true));
        g.fill(new Rectangle2D.Double(x, y, w, h));
    }

    static void button(double y, int body, int edge) {
        fill(0, y, 200, 20, edge);
        fill(0.5, y + 0.5, 199, 19, body);
    }

    static void icon(double x, double y, int body, int line, boolean globe, boolean open) {
        fill(x, y, 20, 20, line);
        fill(x + .5, y + .5, 19, 19, body);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1f));
        if (globe) {
            g.draw(new Ellipse2D.Double(x + 4, y + 4, 12, 12));
            g.draw(new Ellipse2D.Double(x + 7.5, y + 4, 5, 12));
            g.draw(new Line2D.Double(x + 4, y + 10, x + 16, y + 10));
        } else {
            g.fill(new Rectangle2D.Double(x + 5.5, y + 9.5, 9, 6.5));
            g.draw(new Arc2D.Double(x + (open ? 10 : 7), y + 4.5, 6, 9, 0, 180, Arc2D.OPEN));
        }
    }

    public static void main(String[] a) throws Exception {
        String out = a[0], fonts = a[1], launcher = a[2];
        Font title = Font.createFont(Font.TRUETYPE_FONT, new File(fonts, "BarlowCondensed-BoldItalic.ttf"));

        start(1024, 1024);
        g.scale(4, 4);
        fill(0, 0, 182, 22, 0xC00B101C);
        for (int i = 1; i < 9; i++) fill(i * 20 + 0.75, 4, 0.5, 14, 0x38FFFFFF);
        fill(0, 22, 24, 24, 0xFFFFFFFF);
        g.setComposite(AlphaComposite.Clear);
        fill(1.25, 23.25, 21.5, 21.5, 0);
        g.setComposite(AlphaComposite.SrcOver);
        fill(1.25, 23.25, 21.5, 21.5, 0x30FFFFFF);
        button(46, 0xC0141A28, 0x40FFFFFF);
        button(66, 0xE61A2336, 0x55FFFFFF);
        button(86, 0xF23A4866, 0xFFFFFFFF);
        icon(0, 106, 0xE61A2336, 0x55FFFFFF, true, false);
        icon(0, 126, 0xF23A4866, 0xFFFFFFFF, true, false);
        for (int s = 0; s < 3; s++) for (int o = 0; o < 2; o++)
            icon(o * 20, 146 + s * 20, s == 1 ? 0xF23A4866 : s == 2 ? 0xC0141A28 : 0xE61A2336, s == 1 ? 0xFFFFFFFF : 0x55FFFFFF, false, o == 1);
        save(out + "/minecraft/textures/gui/widgets.png");

        // Minecraft dunkelt diese Kachel auf ein Viertel ab, daher ist sie hier heller.
        start(16, 16);
        fill(0, 0, 16, 16, 0xFF2C3E62);
        save(out + "/minecraft/textures/gui/options_background.png");

        // Zeichen vom Client: ein Kreis, aus dem eine Krone ausgeschnitten ist. Weiß, damit man es einfärben kann.
        start(128, 128);
        sign(64, 64, 62);
        save(out + "/kanamestrike/badge.png");
        ImageIO.write(img, "png", new File(launcher, "renderer/badge.png"));
        // Dasselbe als Schriftzeichen U+E8C0: Seite e8, Zeile 12, Spalte 0
        // Genau 16 Pixel, weil Patcher alle Schriftseiten in dieser Größe in eine eigene Textur packt.
        start(128, 128);
        sign(62, 64, 62);
        BufferedImage big = img;
        start(256, 256);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(big.getScaledInstance(16, 16, Image.SCALE_AREA_AVERAGING), 0, 12 * 16, null);
        save(out + "/minecraft/textures/font/unicode_page_e8.png");
        for (String f : new String[] {"/kanamestrike/badge.png", "/minecraft/textures/font/unicode_page_e8.png"})
            java.nio.file.Files.write(new File(out + f + ".mcmeta").toPath(), "{\"texture\":{\"blur\":true}}".getBytes("UTF-8"));

        // Programmsymbol
        start(256, 256);
        g.setPaint(new GradientPaint(0, 0, new Color(0xE23A4E), 0, 256, new Color(0xB01C30)));
        g.fill(new Ellipse2D.Double(4, 4, 248, 248));
        g.setColor(Color.WHITE);
        g.fill(crown(128, 134, 80));
        save(out + "/kanamestrike/icon.png");
        ImageIO.write(img, "png", new File(launcher, "renderer/icon.png"));
    }

    static Path2D crown(double x, double y, double r) {
        Path2D p = new Path2D.Double();
        double[][] pts = {{-0.86, 0.62}, {-1, -0.42}, {-0.46, 0.06}, {0, -0.8}, {0.46, 0.06}, {1, -0.42}, {0.86, 0.62}};
        for (int i = 0; i < pts.length; i++) {
            if (i == 0) p.moveTo(x + pts[i][0] * r, y + pts[i][1] * r);
            else p.lineTo(x + pts[i][0] * r, y + pts[i][1] * r);
        }
        p.closePath();
        return p;
    }

    static void sign(double x, double y, double r) {
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        g.setComposite(AlphaComposite.Clear);
        g.fill(crown(x, y + r * 0.05, r * 0.7));
        g.setComposite(AlphaComposite.SrcOver);
    }
}
