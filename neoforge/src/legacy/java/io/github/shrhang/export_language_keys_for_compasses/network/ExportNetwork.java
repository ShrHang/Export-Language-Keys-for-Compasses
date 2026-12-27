package io.github.shrhang.export_language_keys_for_compasses.network;

import io.github.shrhang.export_language_keys_for_compasses.ELKFCompasses;
import io.github.shrhang.export_language_keys_for_compasses.client.ClientExportHandler;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PlayNetworkDirection;
import net.neoforged.neoforge.network.NetworkRegistry;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.simple.SimpleChannel;

public final class ExportNetwork {

    private static final String PROTOCOL_VERSION = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ELKFCompasses.MODID, "main"),
            () -> PROTOCOL_VERSION,
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION),
            NetworkRegistry.acceptMissingOr(PROTOCOL_VERSION)
    );

    private static boolean registered;

    public static void register() {
        if (registered) {
            return;
        }

        CHANNEL.messageBuilder(ClientsideExportPacket.class, 0, PlayNetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientsideExportPacket::encode)
                .decoder(ClientsideExportPacket::decode)
                .consumerMainThread((packet, context) -> ClientExportHandler.handle(packet))
                .add();
        registered = true;
    }

    public static boolean isClientInstalled(ServerPlayer player) {
        Connection connection = player.connection.getConnection();
        if (connection.isMemoryConnection()) {
            return true;
        }

        return CHANNEL.isRemotePresent(connection);
    }

    public static void sendExport(ServerPlayer player, ClientsideExportPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
