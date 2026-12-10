package io.github.mortuusars.chalk.advancements;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public class AdvancementUtils {
    public static boolean hasAdvancement(ServerPlayer player, ResourceLocation advancementId) {
        @Nullable Advancement advancement = player.server.getAdvancements().getAdvancement(advancementId);
        if (advancement == null) {
            return false;
        }

        return player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
}
