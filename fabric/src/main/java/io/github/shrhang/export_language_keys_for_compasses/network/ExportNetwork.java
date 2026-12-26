package io.github.shrhang.export_language_keys_for_compasses.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class ExportNetwork {

    public static void registerPayloadHandlers() {
        PayloadTypeRegistry.playS2C().register(ClientsideExportPacket.TYPE, ClientsideExportPacket.STREAM_CODEC);
    }

    public static boolean isClientInstalled(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, ClientsideExportPacket.TYPE);
    }

    public static void sendExport(ServerPlayer player, ClientsideExportPacket packet) {
        ServerPlayNetworking.send(player, packet);
    }
}
