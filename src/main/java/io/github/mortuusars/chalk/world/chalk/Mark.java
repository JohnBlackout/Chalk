package io.github.mortuusars.chalk.world.chalk;

import io.github.mortuusars.chalk.util.ColorUtils;
import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import io.github.mortuusars.chalk.world.chalk.symbol.SymbolOrientation;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * 1.20.1 note: block entities are loaded without registry access, so marks are (de)serialized to NBT manually
 * and the symbol is resolved from the datapack registry when the block entity gets its level.
 * The NBT layout is the same as Chalk 2.0's codec ({symbol: "ns:id", color: int, orientation: "name", glowing: bool}).
 */
public record Mark(Holder<MarkSymbol> symbol, int color, SymbolOrientation orientation, boolean glowing) {
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        @Nullable ResourceLocation id = MarkSymbol.getId(symbol);
        tag.putString("symbol", id != null ? id.toString() : MarkSymbol.DEFAULT.location().toString());
        if (color != 0xFFFFFFFF) {
            tag.putInt("color", color);
        }
        if (orientation != SymbolOrientation.CENTER) {
            tag.putString("orientation", orientation.getSerializedName());
        }
        if (glowing) {
            tag.putBoolean("glowing", true);
        }
        return tag;
    }

    public static @Nullable Mark load(CompoundTag tag, RegistryAccess registryAccess) {
        if (!tag.contains("symbol", Tag.TAG_STRING)) {
            return null;
        }

        @Nullable ResourceLocation symbolId = ResourceLocation.tryParse(tag.getString("symbol"));
        if (symbolId == null) {
            return null;
        }

        Holder<MarkSymbol> symbol = MarkSymbol.getOrDefault(registryAccess, MarkSymbol.key(symbolId));
        int color = tag.contains("color", Tag.TAG_INT) ? tag.getInt("color") : 0xFFFFFFFF;
        SymbolOrientation orientation = tag.contains("orientation", Tag.TAG_STRING)
              ? SymbolOrientation.byName(tag.getString("orientation"), SymbolOrientation.CENTER)
              : SymbolOrientation.CENTER;
        boolean glowing = tag.getBoolean("glowing");
        return new Mark(symbol, color, orientation, glowing);
    }

    public Mark withSymbol(Holder<MarkSymbol> symbol) {
        return new Mark(symbol, color, orientation, glowing);
    }

    public Mark withColor(int color) {
        return new Mark(symbol, color, orientation, glowing);
    }

    public Mark lerpColor(int targetColor, float delta) {
        return withColor(ColorUtils.lerp(delta, color, targetColor));
    }

    public Mark withOrientation(SymbolOrientation orientation) {
        return new Mark(symbol, color, orientation, glowing);
    }

    public Mark withGlowing(boolean glowing) {
        return new Mark(symbol, color, orientation, glowing);
    }

    public boolean isSameMarkDifferentColors(Mark other) {
        return other.symbol().equals(symbol())
              && other.orientation() == orientation()
              && other.color() != color();
    }

    @Override
    public boolean equals(Object object) {
        if (object == null || getClass() != object.getClass()) return false;
        Mark mark = (Mark) object;
        return color == mark.color && orientation == mark.orientation && glowing == mark.glowing && Objects.equals(symbol, mark.symbol);
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, color, orientation, glowing);
    }
}
