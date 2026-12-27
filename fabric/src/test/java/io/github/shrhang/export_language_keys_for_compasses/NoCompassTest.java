package io.github.shrhang.export_language_keys_for_compasses;

import com.mojang.brigadier.CommandDispatcher;
import io.github.shrhang.export_language_keys_for_compasses.client.ELKFCompassesClient;
import io.github.shrhang.export_language_keys_for_compasses.compat.OptionalCompassCompat;
import io.github.shrhang.export_language_keys_for_compasses.network.ClientsideExportPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import org.mockito.Mockito;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoCompassTest {

    @Test
    void usesRegistryFallbackWithoutCompassClasses() {
        assertAbsent("com.chaosthedude.naturescompass.utils.BiomeUtils");
        assertAbsent("com.chaosthedude.naturescompass.util.BiomeUtils");
        assertAbsent("com.chaosthedude.explorerscompass.util.StructureUtils");

        assertFalse(ELKFCompasses.isLoaded(OptionalCompassCompat.NATURES_COMPASS_MOD_ID));
        assertFalse(ELKFCompasses.isLoaded(OptionalCompassCompat.EXPLORERS_COMPASS_MOD_ID));
        assertTrue(OptionalCompassCompat.getAllowedBiomeIds(null).isEmpty());
        assertTrue(OptionalCompassCompat.getAllowedStructureIds(null).isEmpty());
        assertTrue(OptionalCompassCompat.getStructureGroups(null).isEmpty());
    }

    @Test
    void registersCommandAndClientReceiverWithoutCompasses() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        new ELKFCompasses().onInitialize();
        // Fabric API 3.1.x queries the development launcher during channel registration.
        // Plain JUnit has no launcher. Keep the actual receiver registry under test.
        try (var loader = Mockito.mockStatic(FabricLoader.class)) {
            var environment = Mockito.mock(FabricLoader.class);
            loader.when(FabricLoader::getInstance).thenReturn(environment);
            new ELKFCompassesClient().onInitializeClient();
        }
        assertTrue(ClientPlayNetworking.getGlobalReceivers().contains(ClientsideExportPacket.ID));

        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        CommandRegistrationCallback.EVENT.invoker().register(dispatcher, null, Commands.CommandSelection.DEDICATED);
        assertNotNull(dispatcher.getRoot().getChild("elkfc").getChild("export")
                .getChild("all").getChild("missing").getCommand());
    }

    private static void assertAbsent(String name) {
        assertThrows(ClassNotFoundException.class, () -> Class.forName(name, false, NoCompassTest.class.getClassLoader()));
    }
}
