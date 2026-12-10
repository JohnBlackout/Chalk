package io.github.mortuusars.chalk.network;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.network.packet.DestroyMarkServerboundPacket;
import io.github.mortuusars.chalk.network.packet.DrawMarkServerboundPacket;
import io.github.mortuusars.chalk.network.packet.SelectSymbolAndDrawMarkClientboundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ChalkPackets {
    private static final String PROTOCOL_VERSION = "2";
    private static int id = 0;
    private static boolean registered = false;

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
          Chalk.resource("packets"),
          () -> PROTOCOL_VERSION,
          PROTOCOL_VERSION::equals,
          PROTOCOL_VERSION::equals);

    public static void register() {
        if (registered) return;
        registered = true;

        CHANNEL.messageBuilder(DrawMarkServerboundPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
              .encoder(DrawMarkServerboundPacket::toBuffer)
              .decoder(DrawMarkServerboundPacket::fromBuffer)
              .consumerMainThread(DrawMarkServerboundPacket::handle)
              .add();

        CHANNEL.messageBuilder(DestroyMarkServerboundPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
              .encoder(DestroyMarkServerboundPacket::toBuffer)
              .decoder(DestroyMarkServerboundPacket::fromBuffer)
              .consumerMainThread(DestroyMarkServerboundPacket::handle)
              .add();

        CHANNEL.messageBuilder(SelectSymbolAndDrawMarkClientboundPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
              .encoder(SelectSymbolAndDrawMarkClientboundPacket::toBuffer)
              .decoder(SelectSymbolAndDrawMarkClientboundPacket::fromBuffer)
              .consumerMainThread(SelectSymbolAndDrawMarkClientboundPacket::handle)
              .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToClient(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
