package io.github.mortuusars.chalk.util;

import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/**
 * Replacements for 1.21 color helpers (FastColor.ARGB32.opaque/lerp, DyeColor#getTextureDiffuseColor as int, HSB).
 */
public class ColorUtils {
    public static int alpha(int argb) {
        return argb >>> 24;
    }

    public static int red(int argb) {
        return (argb >> 16) & 0xFF;
    }

    public static int green(int argb) {
        return (argb >> 8) & 0xFF;
    }

    public static int blue(int argb) {
        return argb & 0xFF;
    }

    public static float redF(int argb) {
        return red(argb) / 255f;
    }

    public static float greenF(int argb) {
        return green(argb) / 255f;
    }

    public static float blueF(int argb) {
        return blue(argb) / 255f;
    }

    public static int argb(int a, int r, int g, int b) {
        return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
    }

    public static int opaque(int color) {
        return color | 0xFF000000;
    }

    public static int rgb(int color) {
        return color & 0xFFFFFF;
    }

    public static int lerp(float delta, int from, int to) {
        return argb(
              lerpInt(delta, alpha(from), alpha(to)),
              lerpInt(delta, red(from), red(to)),
              lerpInt(delta, green(from), green(to)),
              lerpInt(delta, blue(from), blue(to)));
    }

    private static int lerpInt(float delta, int start, int end) {
        return start + Mth.floor(delta * (float) (end - start));
    }

    /**
     * Vanilla dye color as 0xRRGGBB (1.21 DyeColor#getTextureDiffuseColor equivalent).
     */
    public static int dyeTextureColor(DyeColor dye) {
        float[] c = dye.getTextureDiffuseColors();
        return ((int) (c[0] * 255) & 0xFF) << 16 | ((int) (c[1] * 255) & 0xFF) << 8 | ((int) (c[2] * 255) & 0xFF);
    }

    public static float[] rgbToHsb(int argb) {
        return java.awt.Color.RGBtoHSB(red(argb), green(argb), blue(argb), null);
    }
}
