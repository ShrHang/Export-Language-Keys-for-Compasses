package io.github.shrhang.export_language_keys_for_compasses;

import io.github.shrhang.export_language_keys_for_compasses.command.ExportLanguageKeysCommand;
import io.github.shrhang.export_language_keys_for_compasses.network.ExportNetwork;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;

public final class ELKFCompasses implements ModInitializer {

    public static final String MODID = "export_language_keys_for_compasses";

    @Override
    public void onInitialize() {
        ExportNetwork.registerPayloadHandlers();
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
                ExportLanguageKeysCommand.registerCommands(dispatcher));
    }

    public static boolean isLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }
}
