package io.github.shrhang.export_language_keys_for_compasses;

import io.github.shrhang.export_language_keys_for_compasses.command.ExportLanguageKeysCommand;
import io.github.shrhang.export_language_keys_for_compasses.network.ExportNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ELKFCompasses.MODID)
public class ELKFCompasses {

    public static final String MODID = "export_language_keys_for_compasses";

    public ELKFCompasses(IEventBus modEventBus) {
        //? if =1.20.2 {
        /*ExportNetwork.register();
        *///?} else {
        modEventBus.addListener(ExportNetwork::registerPayloadHandlers);
        //?}
        //? if <1.20.5 {
        /*if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            net.neoforged.fml.ModLoadingContext.get().registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT,
                    io.github.shrhang.export_language_keys_for_compasses.config.ConfigHandler.CLIENT_SPEC);
        }
        *///?}
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                ExportLanguageKeysCommand.registerCommands(event.getDispatcher()));
    }

    public static boolean isLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
