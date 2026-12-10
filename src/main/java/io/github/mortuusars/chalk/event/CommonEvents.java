package io.github.mortuusars.chalk.event;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.Config;
import io.github.mortuusars.chalk.advancements.PlayerSleepInfo;
import io.github.mortuusars.chalk.world.block.MarkBlock;
import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Forge events replacing the 1.21 mixins (PlayerAdvancementsMixin, PlayerMixin) and creative mark breaking on the server.
 */
@Mod.EventBusSubscriber(modid = Chalk.ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CommonEvents {
    @SubscribeEvent
    public static void onAdvancementEarned(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            onAdvancementAward(player, event.getAdvancement().getId());
        }
    }

    @SubscribeEvent
    public static void onPlayerWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            onStoppedSleeping(player);
        }
    }

    /**
     * In creative, vanilla destroys the whole block on left click. Server side: prevent that for mark blocks,
     * the client sends a packet to remove only the targeted mark (see ClientEvents).
     */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide()
              && event.getEntity().isCreative()
              && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof MarkBlock) {
            event.setCanceled(true);
        }
    }

    // --

    public static void onAdvancementAward(ServerPlayer player, ResourceLocation advancementId) {
        if (!Config.get(Config.Server.SYMBOL_UNLOCKING_CHAT_MESSAGE)) {
            return;
        }

        List<Holder<MarkSymbol>> unlockedSymbols = MarkSymbol.getAllHolders(player.level().registryAccess(), false)
              .filter(symbol -> symbol.value().requiredAdvancement()
                    .map(id -> id.equals(advancementId)).orElse(false))
              .toList();

        if (unlockedSymbols.isEmpty()) {
            return;
        }

        if (unlockedSymbols.size() == 1) {
            unlockedSymbols.get(0).unwrapKey().ifPresent(key ->
                  player.displayClientMessage(Component.translatable("chat.chalk.symbol_unlocked", Component.translatable(
                        net.minecraft.Util.makeDescriptionId("mark_symbol", key.location())).withStyle(Style.EMPTY.withColor(0x53a5df))), false));
        } else {
            List<MutableComponent> symbolNames = unlockedSymbols.stream()
                  .filter(s -> s.unwrapKey().isPresent())
                  .map(s -> Component.translatable(net.minecraft.Util.makeDescriptionId("mark_symbol", s.unwrapKey().orElseThrow().location()))
                        .withStyle(Style.EMPTY.withColor(0x53a5df)))
                  .toList();

            MutableComponent symbolsListComponent = Component.empty();

            for (int i = 0; i < symbolNames.size(); i++) {
                if (i != 0) {
                    symbolsListComponent.append(Component.literal(", "));
                }
                symbolsListComponent.append(symbolNames.get(i));
            }

            player.displayClientMessage(Component.translatable("chat.chalk.symbol_unlocked", symbolsListComponent), false);
        }

        player.playNotifySound(Chalk.SoundEvents.MARK_DRAWN.get(), SoundSource.PLAYERS, 1f, 1f);
    }

    public static void onStoppedSleeping(ServerPlayer serverPlayer) {
        boolean sleepingLongEnough = serverPlayer.isSleepingLongEnough();
        if (!sleepingLongEnough) {
            return;
        }

        List<String> tags = serverPlayer.getTags().stream().toList();

        List<BlockPos> sleepPositions = new ArrayList<>();

        for (String tag : tags) {
            if (tag.startsWith("ChalkConsecutiveSleepPositions")) {
                serverPlayer.removeTag(tag);

                String dataStr = tag.replace("ChalkConsecutiveSleepPositions", "");
                PlayerSleepInfo sleepInfo = PlayerSleepInfo.deserialize(dataStr);
                sleepPositions = new ArrayList<>(sleepInfo.sleepPositions());
                break;
            }
        }

        Optional<BlockPos> sleepingPos = serverPlayer.getSleepingPos();
        if (sleepingPos.isPresent()) {
            if (sleepPositions.size() > 20) {
                sleepPositions.remove(0);
            }

            sleepPositions.add(sleepingPos.get());

            PlayerSleepInfo sleepInfo = new PlayerSleepInfo(sleepPositions);

            Chalk.CriteriaTriggers.CONSECUTIVE_SLEEPING.trigger(serverPlayer, sleepInfo);

            String serializedDataStr = sleepInfo.serialize();
            serverPlayer.addTag("ChalkConsecutiveSleepPositions" + serializedDataStr);
        }
    }
}
