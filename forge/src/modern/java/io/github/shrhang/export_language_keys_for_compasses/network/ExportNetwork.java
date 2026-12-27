package io.github.shrhang.export_language_keys_for_compasses.network;

import io.github.shrhang.export_language_keys_for_compasses.ELKFCompasses;
import io.github.shrhang.export_language_keys_for_compasses.client.ClientExportHandler;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public final class ExportNetwork {

    private static final int PROTOCOL_VERSION = 2;
    private static SimpleChannel channel;

    public static void register() {
        if (channel != null) {
            return;
        }

        channel = ChannelBuilder
                .named(new ResourceLocation(ELKFCompasses.MODID, "main"))
                .networkProtocolVersion(PROTOCOL_VERSION)
                .optional()
                .simpleChannel();
        channel.messageBuilder(ClientsideExportPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientsideExportPacket::encode)
                .decoder(ClientsideExportPacket::decode)
                .consumerMainThread((packet, context) -> ClientExportHandler.handle(packet))
                .add();
    }

    public static boolean isClientInstalled(ServerPlayer player) {
        Connection connection = player.connection.getConnection();
        if (connection.isMemoryConnection()) {
            return true;
        }

        return channel.isRemotePresent(connection);
    }

    public static void sendExport(ServerPlayer player, ClientsideExportPacket packet) {
        channel.send(packet, PacketDistributor.PLAYER.with(player));
    }
}
