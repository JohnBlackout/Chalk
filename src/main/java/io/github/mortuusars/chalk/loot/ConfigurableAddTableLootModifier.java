package io.github.mortuusars.chalk.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.mortuusars.chalk.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Adds items from another loot table. Can be disabled through config.
 */
public class ConfigurableAddTableLootModifier extends LootModifier {
    public static final Supplier<Codec<ConfigurableAddTableLootModifier>> CODEC = Suppliers.memoize(
          () -> RecordCodecBuilder.create(instance -> codecStart(instance)
                .and(ResourceLocation.CODEC.fieldOf("table").forGetter(m -> m.table))
                .apply(instance, ConfigurableAddTableLootModifier::new)));

    private final ResourceLocation table;

    public ConfigurableAddTableLootModifier(LootItemCondition[] conditions, ResourceLocation table) {
        super(conditions);
        this.table = table;
    }

    @SuppressWarnings("deprecation")
    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(@NotNull ObjectArrayList<ItemStack> generatedLoot, @NotNull LootContext context) {
        if (!Config.get(Config.Common.LOOT)) {
            return generatedLoot;
        }

        LootTable lootTable = context.getLevel().getServer().getLootData().getLootTable(table);
        lootTable.getRandomItemsRaw(context, generatedLoot::add);
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
