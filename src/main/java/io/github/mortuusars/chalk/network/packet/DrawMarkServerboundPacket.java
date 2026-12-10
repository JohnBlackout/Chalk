package io.github.mortuusars.chalk.network.packet;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.world.chalk.MarkDrawingContext;
import io.github.mortuusars.chalk.world.chalk.symbol.MarkSymbol;
import io.github.mortuusars.chalk.world.item.MarkDrawable;
import net.minecraft.core.Holder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.function.Supplier;

public record DrawMarkServerboundPacket(ResourceLocation symbol, MarkDrawingContext drawingContext) {
    public void toBuffer(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(symbol);
        drawingContext.toBuffer(buffer);
    }

    public static DrawMarkServerboundPacket fromBuffer(FriendlyByteBuf buffer) {
        return new DrawMarkServerboundPacket(buffer.readResourceLocation(), MarkDrawingContext.fromBuffer(buffer));
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.setPacketHandled(true);

        ServerPlayer player = context.getSender();
        if (player == null) {
            Chalk.LOGGER.error("Cannot handle DrawMark packet: sender is null.");
            return;
        }

        ItemStack itemInHand = player.getItemInHand(drawingContext.hand());
        if (!(itemInHand.getItem() instanceof MarkDrawable drawable)) {
            Chalk.LOGGER.error("{} is not a drawing tool.", itemInHand);
            return;
        }

        Optional<Holder.Reference<MarkSymbol>> holder = MarkSymbol.get(player.level().registryAccess(), symbol);
        if (holder.isEmpty()) {
            Chalk.LOGGER.error("{} tried to draw unknown symbol '{}'.", player.getScoreboardName(), symbol);
            return;
        }

        if (!drawable.isSymbolAvailable(player, drawingContext, holder.get())) {
            Chalk.LOGGER.error("{} tried to draw symbol '{}', but doesn't have it unlocked.", player.getScoreboardName(), symbol);
            return;
        }

        drawable.drawMark(player, drawingContext, drawable.createMark(player, drawingContext, itemInHand, holder.get()));
    }
}
