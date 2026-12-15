import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class IconGen {

    static final Color BG_TOP = new Color(0x5B, 0x8D, 0xEF);
    static final Color BG_BOT = new Color(0x3B, 0x5B, 0xDB);
    static final Color COVER = new Color(0xFF, 0xB8, 0x4D);
    static final Color PAGE = Color.WHITE;
    static final Color RU = new Color(0x3B, 0x5B, 0xDB);
    static final Color EN = new Color(0xE8, 0x59, 0x0C);
    static final Color LINE = new Color(0xC9, 0xD4, 0xF2);

    public static void main(String[] args) throws Exception {
        String base = "C:/LLM Projects/BilingualReader/app/src/main/res/";
        // legacy launcher icons (full-bleed rounded square)
        legacy(base + "mipmap-mdpi/ic_launcher.png", 48);
        legacy(base + "mipmap-hdpi/ic_launcher.png", 72);
        legacy(base + "mipmap-xhdpi/ic_launcher.png", 96);
        legacy(base + "mipmap-xxhdpi/ic_launcher.png", 144);
        legacy(base + "mipmap-xxxhdpi/ic_launcher.png", 192);
        // adaptive foregrounds (transparent, content in central ~62%)
        foreground(base + "mipmap-mdpi/ic_launcher_foreground.png", 108);
        foreground(base + "mipmap-hdpi/ic_launcher_foreground.png", 162);
        foreground(base + "mipmap-xhdpi/ic_launcher_foreground.png", 216);
        foreground(base + "mipmap-xxhdpi/ic_launcher_foreground.png", 324);
        foreground(base + "mipmap-xxxhdpi/ic_launcher_foreground.png", 432);
        System.out.println("DONE");
    }

    static void legacy(String path, int S) throws Exception {
        BufferedImage img = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        prep(g, S);
        // rounded-square background with gradient
        double r = S * 0.18;
        RoundRectangle2D rr = new RoundRectangle2D.Double(0, 0, S, S, r * 2, r * 2);
        g.setClip(rr);
        g.setPaint(new GradientPaint(0, 0, BG_TOP, 0, S, BG_BOT));
        g.fill(rr);
        drawBook(g, S * 0.70, S / 2.0, S / 2.0);
        g.dispose();
        save(path, img);
    }

    static void foreground(String path, int S) throws Exception {
        BufferedImage img = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        prep(g, S);
        // keep art inside adaptive safe zone (~62% of 108dp)
        drawBook(g, S * 0.58, S / 2.0, S / 2.0);
        g.dispose();
        save(path, img);
    }

    static void prep(Graphics2D g, int S) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    // draws an open book of given width centered at (cx, cy)
    static void drawBook(Graphics2D g, double w, double cx, double cy) {
        double h = w * 0.62;
        double left = cx - w / 2, right = cx + w / 2;
        double top = cy - h / 2, bottom = cy + h / 2;
        double dip = h * 0.10;   // pages dip toward the spine
        double lift = h * 0.12;  // pages lift at outer edges

        // ---- cover (amber, slightly larger, behind pages) ----
        double m = w * 0.055;
        Path2D cover = new Path2D.Double();
        cover.moveTo(left - m, top - m + lift * 0.5);
        cover.quadTo(cx, top - m - dip, right + m, top - m + lift * 0.5);
        cover.lineTo(right + m, bottom + m * 1.6);
        cover.quadTo(cx, bottom + m * 1.6 + dip + h * 0.05, left - m, bottom + m * 1.6);
        cover.closePath();
        g.setColor(COVER);
        g.fill(cover);

        // ---- pages ----
        Path2D pages = new Path2D.Double();
        // left page
        pages.moveTo(left, top + lift);
        pages.quadTo(cx - w * 0.02, top - dip, cx, top - dip * 0.4);
        pages.lineTo(cx, bottom + dip * 0.2);
        pages.quadTo(cx - w * 0.25, bottom + dip * 0.6 + h * 0.05, left, bottom + h * 0.04);
        pages.closePath();
        // right page
        Path2D pagesR = new Path2D.Double();
        pagesR.moveTo(right, top + lift);
        pagesR.quadTo(cx + w * 0.02, top - dip, cx, top - dip * 0.4);
        pagesR.lineTo(cx, bottom + dip * 0.2);
        pagesR.quadTo(cx + w * 0.25, bottom + dip * 0.6 + h * 0.05, right, bottom + h * 0.04);
        pagesR.closePath();
        g.setColor(PAGE);
        g.fill(pages);
        g.fill(pagesR);

        // spine shadow
        g.setStroke(new BasicStroke((float) (w * 0.02), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0x3B, 0x5B, 0xDB, 0x35));
        g.drawLine((int) cx, (int) (top - dip * 0.4), (int) cx, (int) (bottom + dip * 0.2));

        // ---- labels RU / EN ----
        int fontSz = (int) Math.round(w * 0.24);
        Font font = new Font("SansSerif", Font.BOLD, fontSz);
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        String ru = "RU", en = "EN";
        double ruW = fm.stringWidth(ru), enW = fm.stringWidth(en);
        double labelY = cy - h * 0.02;
        g.setColor(RU);
        g.drawString(ru, (float) (cx - w * 0.26 - ruW / 2), (float) labelY);
        g.setColor(EN);
        g.drawString(en, (float) (cx + w * 0.26 - enW / 2), (float) labelY);
        // ---- text lines under labels ----
        double lw = w * 0.30;
        g.setStroke(new BasicStroke((float) Math.max(1, w * 0.022), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(LINE);
        double ly1 = cy + h * 0.18, ly2 = cy + h * 0.30;
        g.drawLine((int) (cx - w * 0.26 - lw / 2), (int) ly1, (int) (cx - w * 0.26 + lw / 2), (int) ly1);
        g.drawLine((int) (cx - w * 0.26 - lw * 0.35), (int) ly2, (int) (cx - w * 0.26 + lw * 0.35), (int) ly2);
        g.drawLine((int) (cx + w * 0.26 - lw / 2), (int) ly1, (int) (cx + w * 0.26 + lw / 2), (int) ly1);
        g.drawLine((int) (cx + w * 0.26 - lw * 0.35), (int) ly2, (int) (cx + w * 0.26 + lw * 0.35), (int) ly2);
    }

    static void save(String path, BufferedImage img) throws Exception {
        File f = new File(path);
        f.getParentFile().mkdirs();
        ImageIO.write(img, "png", f);
        System.out.println("wrote " + path);
    }
}