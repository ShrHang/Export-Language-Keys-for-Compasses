package io.github.shrhang.export_language_keys_for_compasses.network;

//? if >=1.20.5 {
/*import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
*///?} else {
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
//?}
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class ExportNetwork {

    public static void registerPayloadHandlers() {
        //? if >=1.20.5 {
        /*PayloadTypeRegistry.playS2C().register(ClientsideExportPacket.TYPE, ClientsideExportPacket.STREAM_CODEC);
        *///?}
    }

    public static boolean isClientInstalled(ServerPlayer player) {
        //? if >=1.20.5 {
        /*return ServerPlayNetworking.canSend(player, ClientsideExportPacket.TYPE);
        *///?} else {
        return ServerPlayNetworking.canSend(player, ClientsideExportPacket.ID);
        //?}
    }

    public static void sendExport(ServerPlayer player, ClientsideExportPacket packet) {
        //? if >=1.20.5 {
        /*ServerPlayNetworking.send(player, packet);
        *///?} else {
        var buffer = PacketByteBufs.create();
        packet.encode(buffer);
        ServerPlayNetworking.send(player, ClientsideExportPacket.ID, buffer);
        //?}
    }
}
