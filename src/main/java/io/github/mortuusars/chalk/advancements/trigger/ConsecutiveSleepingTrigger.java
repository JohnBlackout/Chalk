package io.github.mortuusars.chalk.advancements.trigger;

import com.google.gson.JsonObject;
import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.advancements.PlayerSleepInfo;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.DistancePredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ConsecutiveSleepingTrigger extends SimpleCriterionTrigger<ConsecutiveSleepingTrigger.TriggerInstance> {
    public static final ResourceLocation ID = Chalk.resource("consecutive_sleeping");

    @Override
    public @NotNull ResourceLocation getId() {
        return ID;
    }

    @Override
    protected @NotNull TriggerInstance createInstance(@NotNull JsonObject json, @NotNull ContextAwarePredicate player,
                                                      @NotNull DeserializationContext context) {
        return new TriggerInstance(player,
              LocationPredicate.fromJson(json.get("location")),
              MinMaxBounds.Ints.fromJson(json.get("count")),
              DistancePredicate.fromJson(json.get("distance")));
    }

    public void trigger(ServerPlayer player, PlayerSleepInfo sleepInfo) {
        this.trigger(player, triggerInstance -> triggerInstance.matches(player, sleepInfo));
    }

    public static class TriggerInstance extends AbstractCriterionTriggerInstance {
        private final LocationPredicate location;
        private final MinMaxBounds.Ints count;
        private final DistancePredicate distance;

        public TriggerInstance(ContextAwarePredicate player, LocationPredicate location, MinMaxBounds.Ints count, DistancePredicate distance) {
            super(ID, player);
            this.location = location;
            this.count = count;
            this.distance = distance;
        }

        public boolean matches(ServerPlayer player, PlayerSleepInfo sleepInfo) {
            if (!location.matches(player.serverLevel(), player.getX(), player.getY(), player.getZ())) {
                return false;
            }

            List<BlockPos> sleepPositions = sleepInfo.sleepPositions();

            if (sleepPositions.isEmpty())
                return false;
            else if (sleepPositions.size() == 1)
                return count.matches(1);

            BlockPos lastSleepPos = sleepPositions.get(sleepPositions.size() - 1);

            int matchedDistanceCount = 1;

            for (int i = sleepPositions.size() - 2; i >= 0; i--) {
                BlockPos pos = sleepPositions.get(i);

                if (distance.matches(lastSleepPos.getX(), lastSleepPos.getY(), lastSleepPos.getZ(),
                      pos.getX(), pos.getY(), pos.getZ()))
                    matchedDistanceCount++;
                else
                    break;
            }

            return count.matches(matchedDistanceCount);
        }
    }
}
