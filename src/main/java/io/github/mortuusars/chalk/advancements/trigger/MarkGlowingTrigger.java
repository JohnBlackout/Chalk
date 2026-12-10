package io.github.mortuusars.chalk.advancements.trigger;

import com.google.gson.JsonObject;
import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.advancements.predicate.MapColorPredicate;
import io.github.mortuusars.chalk.advancements.predicate.MarkPredicate;
import io.github.mortuusars.chalk.world.chalk.Mark;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.NotNull;

public class MarkGlowingTrigger extends SimpleCriterionTrigger<MarkGlowingTrigger.TriggerInstance> {
    public static final ResourceLocation ID = Chalk.resource("mark_glowing");

    @Override
    public @NotNull ResourceLocation getId() {
        return ID;
    }

    @Override
    protected @NotNull TriggerInstance createInstance(@NotNull JsonObject json, @NotNull ContextAwarePredicate player,
                                                      @NotNull DeserializationContext context) {
        return new TriggerInstance(player,
              MarkPredicate.fromJson(json.get("mark")),
              LocationPredicate.fromJson(json.get("location")),
              MapColorPredicate.fromJson(json.get("surface_color")));
    }

    public void trigger(ServerPlayer player, Mark mark, BlockPos markPos, MapColor surfaceColor) {
        this.trigger(player, triggerInstance -> triggerInstance.matches(player, mark, markPos, surfaceColor));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final MarkPredicate mark;
        private final LocationPredicate location;
        private final MapColorPredicate surfaceColor;

        public TriggerInstance(ContextAwarePredicate player, MarkPredicate mark, LocationPredicate location, MapColorPredicate surfaceColor) {
            super(ID, player);
            this.mark = mark;
            this.location = location;
            this.surfaceColor = surfaceColor;
        }

        public boolean matches(ServerPlayer player, Mark mark, BlockPos markPos, MapColor surfaceColor) {
            return this.mark.matches(mark)
                  && this.location.matches(player.serverLevel(), markPos.getX() + 0.5, markPos.getY() + 0.5, markPos.getZ() + 0.5)
                  && this.surfaceColor.matches(surfaceColor);
        }
    }
}
