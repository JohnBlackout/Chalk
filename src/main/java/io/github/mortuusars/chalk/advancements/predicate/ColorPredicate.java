package io.github.mortuusars.chalk.advancements.predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mortuusars.chalk.util.ColorUtils;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Port of Mortaar's ColorPredicate (1.21 codec) to 1.20.1 JSON parsing.
 */
public record ColorPredicate(@Nullable Integer exact,
                             MinMaxBounds.Ints red,
                             MinMaxBounds.Ints green,
                             MinMaxBounds.Ints blue,
                             MinMaxBounds.Ints alpha,
                             MinMaxBounds.Doubles hue,
                             MinMaxBounds.Doubles saturation,
                             MinMaxBounds.Doubles brightness) {
    public static final ColorPredicate ANY = new ColorPredicate(null, MinMaxBounds.Ints.ANY, MinMaxBounds.Ints.ANY, MinMaxBounds.Ints.ANY,
          MinMaxBounds.Ints.ANY, MinMaxBounds.Doubles.ANY, MinMaxBounds.Doubles.ANY, MinMaxBounds.Doubles.ANY);

    public static ColorPredicate fromJson(@Nullable JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return ANY;
        }

        JsonObject json = GsonHelper.convertToJsonObject(element, "color");
        return new ColorPredicate(
              json.has("exact") ? GsonHelper.getAsInt(json, "exact") : null,
              MinMaxBounds.Ints.fromJson(json.get("red")),
              MinMaxBounds.Ints.fromJson(json.get("green")),
              MinMaxBounds.Ints.fromJson(json.get("blue")),
              MinMaxBounds.Ints.fromJson(json.get("alpha")),
              MinMaxBounds.Doubles.fromJson(json.get("hue")),
              MinMaxBounds.Doubles.fromJson(json.get("saturation")),
              MinMaxBounds.Doubles.fromJson(json.get("brightness")));
    }

    public boolean matches(int colorARGB) {
        return (exact == null || exact == colorARGB)
              && red.matches(ColorUtils.red(colorARGB))
              && green.matches(ColorUtils.green(colorARGB))
              && blue.matches(ColorUtils.blue(colorARGB))
              && alpha.matches(ColorUtils.alpha(colorARGB))
              && hsbMatches(colorARGB);
    }

    private boolean hsbMatches(int colorARGB) {
        if (hue.isAny() && saturation.isAny() && brightness.isAny()) {
            return true;
        }

        float[] hsb = ColorUtils.rgbToHsb(colorARGB);

        return hue.matches(hsb[0])
              && saturation.matches(hsb[1])
              && brightness.matches(hsb[2]);
    }
}
