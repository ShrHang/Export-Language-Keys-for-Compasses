package io.github.shrhang.export_language_keys_for_compasses.network;

import io.github.shrhang.export_language_keys_for_compasses.ELKFCompasses;
import io.github.shrhang.export_language_keys_for_compasses.client.ClientExportHandler;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class ExportNetwork {
    public static void registerPayloadHandlers(RegisterPayloadHandlerEvent event) {
        event.registrar(ELKFCompasses.MODID).versioned("2").optional()
                .play(ClientsideExportPacket.ID, ClientsideExportPacket::decode,
                        handler -> handler.client((packet, context) ->
                                context.workHandler().execute(() -> ClientExportHandler.handle(packet))));
    }

    public static boolean isClientInstalled(ServerPlayer player) {
        return NetworkRegistry.getInstance().isConnected(player.connection, ClientsideExportPacket.ID);
    }

    public static void sendExport(ServerPlayer player, ClientsideExportPacket packet) {
        PacketDistributor.PLAYER.with(player).send(packet);
    }
}
