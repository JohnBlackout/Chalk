package io.github.mortuusars.chalk.network.packet;

import io.github.mortuusars.chalk.client.ClientPacketHandler;
import io.github.mortuusars.chalk.world.chalk.MarkDrawingContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public record SelectSymbolAndDrawMarkClientboundPacket(List<ResourceLocation> availableSymbols, MarkDrawingContext context) {
    public void toBuffer(FriendlyByteBuf buffer) {
        buffer.writeCollection(availableSymbols, FriendlyByteBuf::writeResourceLocation);
        context.toBuffer(buffer);
    }

    public static SelectSymbolAndDrawMarkClientboundPacket fromBuffer(FriendlyByteBuf buffer) {
        return new SelectSymbolAndDrawMarkClientboundPacket(
              buffer.readList(FriendlyByteBuf::readResourceLocation),
              MarkDrawingContext.fromBuffer(buffer));
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context networkContext = contextSupplier.get();
        networkContext.setPacketHandled(true);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSelectSymbolAndDrawMark(this));
    }
}
