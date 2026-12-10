package io.github.mortuusars.chalk.event;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.Config;
import io.github.mortuusars.chalk.world.chalk.ChalkColors;
import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import io.github.mortuusars.chalk.world.item.ChalkItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.registries.DataPackRegistryEvent;

@Mod.EventBusSubscriber(modid = Chalk.ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {
    @SubscribeEvent
    public static void addDatapackRegistries(DataPackRegistryEvent.NewRegistry event) {
        // Synced to clients, so symbols can be shown in the selection screen and rendered.
        event.dataPackRegistry(Chalk.Registries.MARK_SYMBOL, MarkSymbol.DIRECT_CODEC, MarkSymbol.DIRECT_CODEC);
    }

    @SubscribeEvent
    public static void onCreativeTabsBuild(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(new ItemStack(Chalk.Items.CHALK.get()));

            if (Config.get(Config.Server.ADD_DYED_CHALKS_TO_TAB)) {
                for (DyeColor dyeColor : ChalkColors.ORDERED_DYE_COLORS) {
                    if (dyeColor == DyeColor.WHITE) {
                        continue;
                    }

                    event.accept(ChalkItem.create(ChalkItem.getColorFromDye(dyeColor), 0));
                }
            }

            event.accept(new ItemStack(Chalk.Items.CHALK_BOX.get()));
        }
    }

    @SubscribeEvent
    public static void configLoaded(ModConfigEvent.Loading event) {
        if (event.getConfig().getType() == ModConfig.Type.SERVER && event.getConfig().getModId().equals(Chalk.ID)) {
            Config.Server.loading();
        }
    }

    @SubscribeEvent
    public static void configReloaded(ModConfigEvent.Reloading event) {
        if (event.getConfig().getType() == ModConfig.Type.SERVER && event.getConfig().getModId().equals(Chalk.ID)) {
            Config.Server.reloading();
        }
    }
}
