package io.github.mortuusars.chalk.advancements.trigger;

import com.google.gson.JsonObject;
import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.advancements.predicate.MapColorPredicate;
import io.github.mortuusars.chalk.advancements.predicate.MarkPredicate;
import io.github.mortuusars.chalk.world.chalk.Mark;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MarkDrawnTrigger extends SimpleCriterionTrigger<MarkDrawnTrigger.TriggerInstance> {
    public static final ResourceLocation ID = Chalk.resource("mark_drawn");

    @Override
    public @NotNull ResourceLocation getId() {
        return ID;
    }

    @Override
    protected @NotNull TriggerInstance createInstance(@NotNull JsonObject json, @NotNull ContextAwarePredicate player,
                                                      @NotNull DeserializationContext context) {
        @Nullable TagKey<Structure> structureTag = null;
        if (json.has("structure_tag")) {
            String tag = GsonHelper.getAsString(json, "structure_tag");
            structureTag = TagKey.create(Registries.STRUCTURE, new ResourceLocation(tag.startsWith("#") ? tag.substring(1) : tag));
        }

        return new TriggerInstance(player,
              ItemPredicate.fromJson(json.get("item")),
              LocationPredicate.fromJson(json.get("location")),
              structureTag,
              MarkPredicate.fromJson(json.get("mark")),
              BlockPredicate.fromJson(json.get("surface")),
              MapColorPredicate.fromJson(json.get("surface_color")));
    }

    public void trigger(ServerPlayer player, ItemStack drawingStack, BlockPos markPos, Mark mark, BlockPos surfacePos) {
        this.trigger(player, triggerInstance -> triggerInstance.matches(player, drawingStack, markPos, mark, surfacePos));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final ItemPredicate item;
        private final LocationPredicate location;
        /**
         * 1.20.1 LocationPredicate can't check a structure tag (1.21 can), so it's a separate field here.
         */
        private final @Nullable TagKey<Structure> structureTag;
        private final MarkPredicate mark;
        private final BlockPredicate surfaceBlock;
        private final MapColorPredicate surfaceColor;

        public TriggerInstance(ContextAwarePredicate player, ItemPredicate item, LocationPredicate location,
                               @Nullable TagKey<Structure> structureTag, MarkPredicate mark,
                               BlockPredicate surfaceBlock, MapColorPredicate surfaceColor) {
            super(ID, player);
            this.item = item;
            this.location = location;
            this.structureTag = structureTag;
            this.mark = mark;
            this.surfaceBlock = surfaceBlock;
            this.surfaceColor = surfaceColor;
        }

        public boolean matches(ServerPlayer player, ItemStack stack, BlockPos markPos, Mark mark, BlockPos surfacePos) {
            ServerLevel level = player.serverLevel();
            return this.item.matches(stack)
                  && this.location.matches(level, markPos.getX(), markPos.getY(), markPos.getZ())
                  && (this.structureTag == null || level.structureManager().getStructureWithPieceAt(markPos, this.structureTag).isValid())
                  && this.mark.matches(mark)
                  && this.surfaceBlock.matches(level, surfacePos)
                  && this.surfaceColor.matches(level.getBlockState(surfacePos).getMapColor(level, surfacePos));
        }
    }
}
