package io.github.mortuusars.chalk.client;

import io.github.mortuusars.chalk.client.gui.screens.SymbolSelectScreen;
import io.github.mortuusars.chalk.network.packet.SelectSymbolAndDrawMarkClientboundPacket;
import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import io.github.mortuusars.chalk.world.item.MarkDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public class ClientPacketHandler {
    public static void handleSelectSymbolAndDrawMark(SelectSymbolAndDrawMarkClientboundPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null
              || minecraft.level == null
              || !(minecraft.player.getItemInHand(packet.context().hand()).getItem() instanceof MarkDrawable)) {
            return;
        }

        List<Holder<MarkSymbol>> symbols = new ArrayList<>();
        for (ResourceLocation id : packet.availableSymbols()) {
            MarkSymbol.get(minecraft.level.registryAccess(), id).ifPresent(symbols::add);
        }

        minecraft.setScreen(new SymbolSelectScreen(symbols, packet.context()));
    }
}
