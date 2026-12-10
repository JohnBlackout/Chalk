package io.github.mortuusars.chalk.advancements.predicate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public record MapColorPredicate(@NotNull List<MapColor> colors) {
    public static final MapColorPredicate ANY = new MapColorPredicate(List.of());

    public static MapColorPredicate fromJson(@Nullable JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return ANY;
        }

        JsonObject json = GsonHelper.convertToJsonObject(element, "surface_color");
        JsonArray array = GsonHelper.getAsJsonArray(json, "colors");
        List<MapColor> colors = new ArrayList<>();
        for (JsonElement colorElement : array) {
            colors.add(MapColor.byId(colorElement.getAsInt()));
        }
        return new MapColorPredicate(colors);
    }

    public boolean matches(@NotNull MapColor color) {
        if (colors.isEmpty()) {
            return true;
        }

        return colors.stream().anyMatch(c -> c.equals(color));
    }
}
