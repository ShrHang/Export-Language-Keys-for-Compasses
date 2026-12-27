package io.github.shrhang.export_language_keys_for_compasses;

import io.github.shrhang.export_language_keys_for_compasses.command.ExportLanguageKeysCommand;
import io.github.shrhang.export_language_keys_for_compasses.config.ConfigHandler;
import io.github.shrhang.export_language_keys_for_compasses.network.ExportNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(ELKFCompasses.MODID)
public class ELKFCompasses {

    public static final String MODID = "export_language_keys_for_compasses";

    //? if >=1.20.5 {
    /*public ELKFCompasses(IEventBus modEventBus, Dist dist, net.neoforged.fml.ModContainer container) {
        if (dist == Dist.CLIENT) {
            container.registerConfig(ModConfig.Type.CLIENT, ConfigHandler.CLIENT_SPEC);
        }
    *///?} else {
    public ELKFCompasses(IEventBus modEventBus, Dist dist) {
        if (dist == Dist.CLIENT) {
            net.neoforged.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ConfigHandler.CLIENT_SPEC);
        }
    //?}
        //? if =1.20.2 {
        /*ExportNetwork.register();
        *///?} else {
        modEventBus.addListener(ExportNetwork::registerPayloadHandlers);
        //?}
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                ExportLanguageKeysCommand.registerCommands(event.getDispatcher()));
    }

    public static boolean isLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
