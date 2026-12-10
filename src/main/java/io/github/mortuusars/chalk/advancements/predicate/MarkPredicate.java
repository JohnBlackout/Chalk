package io.github.mortuusars.chalk.advancements.predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mortuusars.chalk.world.chalk.Mark;
import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.20.1: advancements are parsed without registry access, so symbols are matched by id
 * ("symbols": "ns:id" or ["ns:a", "ns:b"]) instead of a HolderSet.
 */
public record MarkPredicate(@Nullable List<ResourceLocation> symbols, ColorPredicate color, @Nullable Boolean glowing) {
    public static final MarkPredicate ANY = new MarkPredicate(null, ColorPredicate.ANY, null);

    public static MarkPredicate fromJson(@Nullable JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return ANY;
        }

        JsonObject json = GsonHelper.convertToJsonObject(element, "mark");

        @Nullable List<ResourceLocation> symbols = null;
        if (json.has("symbols")) {
            symbols = new ArrayList<>();
            JsonElement symbolsElement = json.get("symbols");
            if (symbolsElement.isJsonArray()) {
                for (JsonElement symbol : symbolsElement.getAsJsonArray()) {
                    symbols.add(new ResourceLocation(symbol.getAsString()));
                }
            } else {
                symbols.add(new ResourceLocation(symbolsElement.getAsString()));
            }
        }

        return new MarkPredicate(
              symbols,
              ColorPredicate.fromJson(json.get("color")),
              json.has("glowing") ? GsonHelper.getAsBoolean(json, "glowing") : null);
    }

    public boolean matches(Mark mark) {
        if (symbols != null) {
            @Nullable ResourceLocation id = MarkSymbol.getId(mark.symbol());
            if (id == null || !symbols.contains(id)) {
                return false;
            }
        }

        return color.matches(mark.color())
              && (glowing == null || glowing == mark.glowing());
    }
}
