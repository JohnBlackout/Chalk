package io.github.mortuusars.chalk.world.chalk.symbol;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.mortuusars.chalk.Chalk;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * Data-driven mark symbol. Loaded from datapacks: data/[namespace]/chalk/mark_symbol/[name].json
 * (registered as a synced datapack registry in {@link io.github.mortuusars.chalk.event.ModEvents}).
 */
public record MarkSymbol(ResourceLocation texture, int rotationOffset, OrientationBehavior orientationBehavior,
                         String group, int groupPriority, Optional<ResourceLocation> requiredAdvancement, boolean supporterOnly) {

    public static final String GROUP_PRIMARY = "primary";
    public static final ResourceKey<MarkSymbol> ARROW = key("arrow");
    public static final ResourceKey<MarkSymbol> DOT = key("dot");
    public static final ResourceKey<MarkSymbol> BACK = key("back");

    public static final String GROUP_SYMBOLS = "symbols";
    public static final ResourceKey<MarkSymbol> CHECK = key("check");
    public static final ResourceKey<MarkSymbol> CROSS = key("cross");
    public static final ResourceKey<MarkSymbol> HOUSE = key("house");
    public static final ResourceKey<MarkSymbol> HOOK = key("hook");
    public static final ResourceKey<MarkSymbol> BOTTLE = key("bottle");
    public static final ResourceKey<MarkSymbol> HEART = key("heart");
    public static final ResourceKey<MarkSymbol> SKULL = key("skull");
    public static final ResourceKey<MarkSymbol> FACE = key("face");
    public static final ResourceKey<MarkSymbol> NOTE = key("note");
    public static final ResourceKey<MarkSymbol> SUN = key("sun");
    public static final ResourceKey<MarkSymbol> MOON = key("moon");
    public static final ResourceKey<MarkSymbol> STAR = key("star");
    public static final ResourceKey<MarkSymbol> GRASS = key("grass");

    public static final String GROUP_TOOLS = "tools";
    public static final ResourceKey<MarkSymbol> PICKAXE = key("pickaxe");
    public static final ResourceKey<MarkSymbol> AXE = key("axe");
    public static final ResourceKey<MarkSymbol> SHOVEL = key("shovel");
    public static final ResourceKey<MarkSymbol> SWORD = key("sword");
    public static final ResourceKey<MarkSymbol> HOE = key("hoe");

    public static final ResourceKey<MarkSymbol> DEFAULT = DOT;

    // --

    public static final Codec<MarkSymbol> DIRECT_CODEC = RecordCodecBuilder.create(i -> i.group(
          ResourceLocation.CODEC.fieldOf("texture").forGetter(MarkSymbol::texture),
          Codec.intRange(-180, 180).optionalFieldOf("rotation_offset", 0).forGetter(MarkSymbol::rotationOffset),
          OrientationBehavior.CODEC.optionalFieldOf("orientation_behavior", OrientationBehavior.FULL).forGetter(MarkSymbol::orientationBehavior),
          Codec.STRING.optionalFieldOf("group", "symbols").forGetter(MarkSymbol::group),
          Codec.INT.optionalFieldOf("group_priority", 9999).forGetter(MarkSymbol::groupPriority),
          ResourceLocation.CODEC.optionalFieldOf("required_advancement").forGetter(MarkSymbol::requiredAdvancement),
          Codec.BOOL.optionalFieldOf("supporter_only", false).forGetter(MarkSymbol::supporterOnly)
    ).apply(i, MarkSymbol::new));

    // --

    public static ResourceKey<MarkSymbol> key(String path) {
        return ResourceKey.create(Chalk.Registries.MARK_SYMBOL, Chalk.resource(path));
    }

    public static ResourceKey<MarkSymbol> key(ResourceLocation location) {
        return ResourceKey.create(Chalk.Registries.MARK_SYMBOL, location);
    }

    public static Registry<MarkSymbol> registry(RegistryAccess registryAccess) {
        return registryAccess.registryOrThrow(Chalk.Registries.MARK_SYMBOL);
    }

    public static Optional<Holder.Reference<MarkSymbol>> get(RegistryAccess registryAccess, ResourceKey<MarkSymbol> key) {
        return registry(registryAccess).getHolder(key);
    }

    public static Optional<Holder.Reference<MarkSymbol>> get(RegistryAccess registryAccess, ResourceLocation location) {
        return get(registryAccess, key(location));
    }

    public static Holder<MarkSymbol> getOrThrow(RegistryAccess registryAccess, ResourceKey<MarkSymbol> key) {
        return registry(registryAccess).getHolderOrThrow(key);
    }

    /**
     * Gets the symbol, or the default one if it's missing (e.g. datapack removed) so marks never crash the game.
     */
    public static Holder<MarkSymbol> getOrDefault(RegistryAccess registryAccess, ResourceKey<MarkSymbol> key) {
        Registry<MarkSymbol> registry = registry(registryAccess);
        Optional<Holder.Reference<MarkSymbol>> holder = registry.getHolder(key);
        if (holder.isPresent()) {
            return holder.get();
        }
        return registry.getHolder(DEFAULT)
              .<Holder<MarkSymbol>>map(h -> h)
              .or(() -> registry.holders().findFirst())
              .orElseThrow(() -> new IllegalStateException("No mark symbols are registered."));
    }

    public static Stream<Holder<MarkSymbol>> getAllHolders(RegistryAccess registryAccess, boolean includeSupporterOnly) {
        Stream<Holder<MarkSymbol>> stream = registry(registryAccess).holders().map(ref -> ref);
        return includeSupporterOnly
              ? stream
              : stream.filter(symbol -> !symbol.value().supporterOnly());
    }

    public static @Nullable ResourceLocation getId(Holder<MarkSymbol> holder) {
        return holder.unwrapKey().map(ResourceKey::location).orElse(null);
    }

    // --

    public enum OrientationBehavior implements StringRepresentable {
        FIXED("fixed"),
        FULL("full"),
        CARDINAL("cardinal"),
        UP_DOWN_CARDINAL("up_down_cardinal");

        public static final Codec<OrientationBehavior> CODEC = StringRepresentable.fromEnum(OrientationBehavior::values);

        private final String name;

        OrientationBehavior(String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getSerializedName() {
            return name;
        }
    }
}
