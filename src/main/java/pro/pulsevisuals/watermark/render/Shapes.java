package pro.pulsevisuals.watermark.render;

/**
 * Растеризация фигур со сглаживанием. Все координаты — в физических пикселях.
 * Не зависит от Minecraft: каждый горизонтальный отрезок отдаётся в {@link Filler}.
 */
public final class Shapes {
    @FunctionalInterface
    public interface Filler {
        void fill(int x1, int y1, int x2, int y2, int argb);
    }

    private Shapes() {}

    public static void roundedRect(Filler out, int w, int h, int radius, int argb) {
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        int alpha = argb >>> 24;
        int rgb = argb & 0xFFFFFF;
        if (alpha == 0 || w <= 0 || h <= 0) return;

        // Средняя часть без скруглений — одним прямоугольником.
        if (h > 2 * r) out.fill(0, r, w, h - r, argb);

        for (int row = 0; row < r; row++) {
            double dy = r - (row + 0.5);
            double inset = r - Math.sqrt(Math.max(0, (double) r * r - dy * dy));
            int full = (int) Math.ceil(inset);
            int edge = (int) Math.round(alpha * (full - inset));
            for (int y : new int[] {row, h - 1 - row}) {
                out.fill(full, y, w - full, y + 1, argb);
                if (edge > 0 && full > 0) {
                    out.fill(full - 1, y, full, y + 1, edge << 24 | rgb);
                    out.fill(w - full, y, w - full + 1, y + 1, edge << 24 | rgb);
                }
            }
        }
    }

    /**
     * Иконка-пин: контур перевёрнутой капли с горизонтальной чертой.
     * Базовый размер 19 x 18 логических единиц, k — физических пикселей в единице.
     */
    public static void pin(Filler out, double k, int rgb) {
        int w = (int) Math.ceil(19 * k);
        int h = (int) Math.ceil(18 * k);
        for (int y = 0; y < h; y++) {
            int runStart = 0;
            int runAlpha = 0;
            for (int x = 0; x <= w; x++) {
                int a = 0;
                if (x < w) {
                    double c = pinCoverage((x + 0.5) / k, (y + 0.5) / k, k);
                    a = (int) Math.round(c * 16) * 255 / 16; // квантование склеивает отрезки
                }
                if (a != runAlpha) {
                    if (runAlpha > 0) out.fill(runStart, y, x, y + 1, runAlpha << 24 | (rgb & 0xFFFFFF));
                    runStart = x;
                    runAlpha = a;
                }
            }
        }
    }

    private static double pinCoverage(double ux, double uy, double k) {
        final double cx = 9.5, cy = 8.1; // центр окружности
        final double r = 8.15;           // радиус
        final double d = 9.9;            // расстояние от центра до острия
        final double stretch = 1.12;     // капля чуть шире, чем выше
        final double stroke = 1.75;

        double px = Math.abs(ux - cx) / stretch;
        double py = uy - cy;

        // Знаковое расстояние до выпуклой оболочки «окружность + острие».
        double cos = r / d;
        double sin = Math.sqrt(1 - cos * cos);
        double along = -cos * px + sin * py;       // проекция на касательную
        double sdf;
        if (along < 0) {
            sdf = Math.hypot(px, py) - r;
        } else if (along > d * sin) {
            sdf = Math.hypot(px, py - d);
        } else {
            sdf = sin * px + cos * py - r;
        }

        double ring = Math.abs(sdf + stroke / 2) - stroke / 2;
        double line = Math.max(Math.abs(py - 2.4) - stroke * 0.42, sdf);
        double dist = Math.min(ring, line);
        return Math.max(0, Math.min(1, 0.5 - dist * k));
    }
}
