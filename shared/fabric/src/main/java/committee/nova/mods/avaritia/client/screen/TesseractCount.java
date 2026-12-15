package committee.nova.mods.avaritia.client.screen;

/** Storage labels have a 16px icon, with the remaining pixel of the pitch reserved for the divider. */
record TesseractCount(float scale, int columns) {
    static TesseractCount fit(float panelScale, int pixelsWide, int pixelsHigh, int guiWidth, int guiHeight, int textWidth) {
        // The GUI dimensions round up on odd-sized framebuffers. Use the smaller actual density.
        float density = panelScale * Math.min((float) pixelsWide / guiWidth, (float) pixelsHigh / guiHeight);
        float scale = Math.max(0.5F, 1F / density);
        // Keep the normal font and its shadow whenever a complete label fits at full pixel resolution.
        if (textWidth * scale <= 16) return new TesseractCount(scale, 0);
        return new TesseractCount(1F / density, (int) (16 * density) / 4);
    }

    @FunctionalInterface
    interface Rect {
        void fill(int left, int top, int right, int bottom, int color);
    }

    // Only needed at GUI 1 or for wide suffixes such as 999mB. Each row is a three-bit mask.
    private static final String SYMBOLS = "0123456789.-mBKMGTPEAX";
    private static final String[] ROWS = {
            "75557", "26227", "71747", "71717", "55711", "74717", "74757", "71111", "75757", "75717",
            "00002", "00700", "00775", "65656", "55655", "57755", "74357", "72222", "75644", "74647", "25755", "55255"
    };

    /** Coordinates are physical pixels relative to the lower right of the icon. */
    void compact(String value, Rect target) {
        if (columns <= 0 || value.length() > columns * 2) return;
        int split = 0;
        if (value.length() > columns) {
            // Keep mB together and prefer a break directly after the decimal point on narrow icons.
            split = value.endsWith("mB") ? value.length() - 2 : value.indexOf('.') + 1;
            if (split == 0 || split > columns || value.length() - split > columns) split = columns;
        }
        if (split > 0) line(value, 0, split, -12, target);
        line(value, split, value.length(), -6, target);
    }

    private static void line(String value, int start, int end, int y, Rect target) {
        int x = -4 * (end - start);
        target.fill(x, y, 0, y + 6, 0xA0000000);
        for (int i = start; i < end; i++, x += 4) {
            int symbol = SYMBOLS.indexOf(value.charAt(i));
            if (symbol < 0) continue;
            String rows = ROWS[symbol];
            for (int row = 0; row < 5; row++) {
                int mask = rows.charAt(row) - '0';
                for (int left = 0; left < 3; left++) {
                    if ((mask & (4 >> left)) == 0) continue;
                    int right = left + 1;
                    while (right < 3 && (mask & (4 >> right)) != 0) right++;
                    target.fill(x + left, y + row, x + right, y + row + 1, -1);
                    left = right - 1;
                }
            }
        }
    }
}
