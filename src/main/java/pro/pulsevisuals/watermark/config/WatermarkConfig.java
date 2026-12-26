package pro.pulsevisuals.watermark.config;

public final class WatermarkConfig {
    public static final String DEFAULT_SUBTITLE = "pulsevisuals.pro";

    public double x = 6;
    public double y = 6;
    public float scale = 1.0f;
    public boolean enabled = true;
    public String subtitle = DEFAULT_SUBTITLE;
    public boolean showFps = true;
    public boolean showPing = true;
    public float opacity = 0.9f;
    public int accentColor = 0x2B8AE2;
    public int backgroundColor = 0x1E1E1E;

    /** Защита от некорректных значений после ручного редактирования JSON. */
    public void sanitize() {
        if (!Double.isFinite(x)) x = 6;
        if (!Double.isFinite(y)) y = 6;
        if (!Float.isFinite(scale)) scale = 1.0f;
        if (!Float.isFinite(opacity)) opacity = 0.9f;
        scale = Math.max(0.5f, Math.min(2.5f, scale));
        opacity = Math.max(0f, Math.min(1f, opacity));
        if (subtitle == null) subtitle = DEFAULT_SUBTITLE;
        if (subtitle.length() > 48) subtitle = subtitle.substring(0, 48);
        accentColor &= 0xFFFFFF;
        backgroundColor &= 0xFFFFFF;
    }
}
