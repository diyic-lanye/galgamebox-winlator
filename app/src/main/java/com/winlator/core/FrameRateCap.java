package com.winlator.core;

/**
 * Global frame-rate cap for the GalgameBox Winlator build.
 *
 * <p>DXVK config and the Vortek WSI accept a numeric frame-rate limit. The original UI
 * exposes lower and higher presets, but GalgameBox requires every game to stay at or
 * below 35 FPS. Explicit lower limits (for example 24 or 30) are preserved; missing,
 * zero (unlimited), invalid, or higher values resolve to 35.
 */
public final class FrameRateCap {
    public static final int FPS = 35;

    private FrameRateCap() {}

    public static int effective(int requested) {
        return requested > 0 && requested < FPS ? requested : FPS;
    }

    public static String effective(String requested) {
        int parsed = 0;
        if (requested != null) {
            try {
                parsed = Integer.parseInt(requested.trim());
            }
            catch (NumberFormatException ignored) {
                parsed = 0;
            }
        }
        return String.valueOf(effective(parsed));
    }
}
