package io.github.mortuusars.chalk.world.chalk;

import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Symbols of Chalk 1.x (blockstate property of the old per-color mark blocks).
 */
public enum OldMarkSymbol implements StringRepresentable {
    CENTER("center"),
    ARROW("arrow"),
    CROSS("cross"),
    CHECKMARK("check"),
    SKULL("skull"),
    HOUSE("house"),
    HEART("heart"),
    PICKAXE("pickaxe");

    private final String name;

    OldMarkSymbol(String name) {
        this.name = name;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name;
    }

    public Holder<MarkSymbol> convert(RegistryAccess registryAccess) {
        ResourceKey<MarkSymbol> key = switch (this) {
            case CENTER -> MarkSymbol.DOT;
            case ARROW -> MarkSymbol.ARROW;
            case CROSS -> MarkSymbol.CROSS;
            case CHECKMARK -> MarkSymbol.CHECK;
            case SKULL -> MarkSymbol.SKULL;
            case HOUSE -> MarkSymbol.HOUSE;
            case HEART -> MarkSymbol.HEART;
            case PICKAXE -> MarkSymbol.PICKAXE;
        };

        return MarkSymbol.getOrDefault(registryAccess, key);
    }
}
