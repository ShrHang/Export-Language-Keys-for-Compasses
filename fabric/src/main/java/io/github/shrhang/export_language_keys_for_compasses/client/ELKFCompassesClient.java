package io.github.shrhang.export_language_keys_for_compasses.client;

import io.github.shrhang.export_language_keys_for_compasses.network.ClientsideExportPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ELKFCompassesClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ClientsideExportPacket.TYPE,
                (packet, context) -> ClientExportHandler.handle(packet));
    }
}
