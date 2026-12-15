import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** 640x360 home only: fit the complete 4:3 island, not a cropped 640x480 frame.
 * Coordinates remain in the existing 320-unit logical space; physical scale is 2.
 * Keep the toolbar and account HUD at native size, independent of the island. */
final class Home360Art {
    static final int LEFT = 40, WIDTH = 240, HEIGHT = 180;
    static final int TOOL_BOTTOM = 177, TOOL_TOP = 144;
    private final Image[] originals = new Image[20], resized = new Image[20];
    private int count;
    private Image fullBackground;
    private final PhoneCanvas c;

    Home360Art(PhoneCanvas c) { this.c = c; }
    static int scaled(int v) { return v * 3 / 4; }
    static int x(int v) { return LEFT + scaled(v); }
    static int y(int v) { return scaled(v); }
    static int sourceX(int v) { return (v - LEFT) * 4 / 3; }
    static int sourceY(int v) { return v * 4 / 3; }
    static int building(int x, int y) {
        if (x < LEFT || x >= LEFT + WIDTH || y < 0 || y >= HEIGHT) return -1;
        int sx = sourceX(x), sy = sourceY(y);
        if (sx >= 48 && sx < 118 && sy >= 48 && sy < 113) return 7;
        if (sx >= 67 && sx < 122 && sy >= 110 && sy < 180) return 6;
        if (sx >= 180 && sx < 291 && sy >= 114 && sy < 230) return 5;
        if (sx >= 119 && sx < 208 && sy >= 50 && sy < 162) return 2;
        return -1;
    }
    void release() {
        for (int i = 0; i < count; i++) originals[i] = resized[i] = null;
        count = 0; fullBackground = null;
    }
    // Resize once per image (not on the render loop), using a single source row.
    static Image resize(Image source, int w, int h) {
        int sw = source.getWidth(), sh = source.getHeight();
        if (sw == w && sh == h) return source;
        int[] row = new int[sw], dst = new int[w * h];
        int previous = -1;
        for (int yy = 0; yy < h; yy++) {
            int sy = yy * sh / h;
            if (sy != previous) { source.getRGB(row, 0, sw, 0, sy, sw, 1); previous = sy; }
            for (int xx = 0; xx < w; xx++) dst[yy*w+xx] = row[xx*sw/w];
        }
        return Image.createRGBImage(dst, w, h, true);
    }
    private Image art(Image source) {
        for (int i = 0; i < count; i++) if (originals[i] == source) return resized[i];
        Image image = resize(source, Math.max(1, scaled(source.getWidth())), Math.max(1, scaled(source.getHeight())));
        if (count < originals.length) { originals[count] = source; resized[count++] = image; }
        return image;
    }
    private static int blend(int a, int b, int n, int d) {
        int m = d - n;
        int r = (((a >> 16) & 255) * m + ((b >> 16) & 255) * n) / d;
        int g = (((a >> 8) & 255) * m + ((b >> 8) & 255) * n) / d;
        int bl = ((a & 255) * m + (b & 255) * n) / d;
        return 0xff000000 | (r << 16) | (g << 8) | bl;
    }
    // Extend the sky to fill the wider viewport. The central island remains 4:3.
    static Image background(Image source, int scale) {
        int w = 320 * scale, h = HEIGHT * scale, left = LEFT * scale, inside = WIDTH * scale;
        int sw = source.getWidth(), sh = source.getHeight();
        int[] row = new int[sw], dst = new int[w * h];
        int fade = 12 * scale;
        for (int yy = 0; yy < h; yy++) {
            source.getRGB(row, 0, sw, 0, yy * sh / h, sw, 1);
            int sky = blend(0x4f80df, 0xa5ddff, yy, h);
            for (int xx = 0; xx < left; xx++) {
                int dist = left - xx;
                dst[yy*w+xx] = blend(row[0], sky, Math.min(fade, dist), fade);
            }
            for (int xx = 0; xx < inside; xx++) dst[yy*w+left+xx] = row[xx*sw/inside];
            for (int xx = left+inside; xx < w; xx++) {
                int dist = xx-left-inside+1;
                dst[yy*w+xx] = blend(row[sw-1], sky, Math.min(fade, dist), fade);
            }
        }
        return Image.createRGBImage(dst, w, h, false);
    }
    void drawBackground(Image source) {
        if (source == null) return;
        if (fullBackground == null) fullBackground = background(source, c.s);
        c.g.drawImage(fullBackground, c.ox, c.oy, Graphics.TOP | Graphics.LEFT);
    }
    void draw(Image source, int xx, int yy) {
        if (source == null) return;
        c.g.drawImage(art(source), c.ox + x(xx)*c.s, c.oy + y(yy)*c.s, Graphics.TOP | Graphics.LEFT);
    }
    void tool(Image source, int center) {
        if (source == null) return;
        int w = source.getWidth()/c.s, h = source.getHeight()/c.s;
        int xx = center-w/2, yy = TOOL_BOTTOM-h;
        c.g.drawImage(source, c.ox+xx*c.s, c.oy+yy*c.s, Graphics.TOP | Graphics.LEFT);
        c.wideLayout.control(xx,237-h,w,h,xx,yy,w,h);
    }
}
