package io.github.shrhang.export_language_keys_for_compasses;

import com.mojang.brigadier.CommandDispatcher;
import io.github.shrhang.export_language_keys_for_compasses.command.ExportLanguageKeysCommand;
import io.github.shrhang.export_language_keys_for_compasses.compat.explorerscompass.ExplorersCompassAdapter;
import io.github.shrhang.export_language_keys_for_compasses.compat.naturescompass.NaturesCompassAdapter;
import io.github.shrhang.export_language_keys_for_compasses.network.ClientsideExportPacket;
import io.github.shrhang.export_language_keys_for_compasses.network.ExportNetwork;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExportCommandTest {

    @BeforeAll
    static void bootstrap() throws ClassNotFoundException {
        SharedConstants.tryDetectVersion();
        // Forge 47.4.23 eagerly creates channels during vanilla bootstrap. Plain JUnit
        // has no ModLauncher event-bus transformer. Stub only this network hook.
        if (Boolean.getBoolean("elkfc.legacyForge")) {
            try (var hooks = mockStatic(Class.forName("net.minecraftforge.network.NetworkHooks"))) {
                Bootstrap.bootStrap();
            }
        } else {
            Bootstrap.bootStrap();
        }
    }

    @ParameterizedTest
    @CsvSource({"false,false", "true,false", "false,true", "true,true"})
    @SuppressWarnings("unchecked")
    void exportMissing(boolean nature, boolean explorer) throws Exception {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        ExportLanguageKeysCommand.registerCommands(dispatcher);
        var player = mock(ServerPlayer.class);
        var source = mock(CommandSourceStack.class);
        when(source.getEntity()).thenReturn(player);
        when(source.getPlayerOrException()).thenReturn(player);
        var level = mock(ServerLevel.class);
        when(source.getLevel()).thenReturn(level);
        var registries = mock(RegistryAccess.Frozen.class);
        when(level.registryAccess()).thenReturn(registries);
        Registry<Biome> biomes = mock(Registry.class);
        Registry<Structure> structures = mock(Registry.class);
        Registry<StructureSet> sets = mock(Registry.class);
        when(registries.registryOrThrow(Registries.BIOME)).thenReturn(biomes);
        when(registries.registryOrThrow(Registries.STRUCTURE)).thenReturn(structures);
        when(registries.registryOrThrow(Registries.STRUCTURE_SET)).thenReturn(sets);
        when(sets.iterator()).thenAnswer(call -> Collections.emptyIterator());
        var kept = new ResourceLocation("test", "kept");
        var blocked = new ResourceLocation("test", "blocked");
        var group = new ResourceLocation("test", "group");
        when(biomes.keySet()).thenReturn(Set.of(kept, blocked));
        when(structures.keySet()).thenReturn(Set.of(kept, blocked));

        try (var network = mockStatic(ExportNetwork.class);
             var mods = mockStatic(ELKFCompasses.class);
             var natureApi = mockStatic(NaturesCompassAdapter.class);
             var explorerApi = mockStatic(ExplorersCompassAdapter.class)) {
            String command = "elkfc export all missing";
            assertEquals(0, dispatcher.execute(command, source));
            verify(source, never()).getLevel();
            network.when(() -> ExportNetwork.isClientInstalled(player)).thenReturn(true);
            mods.when(() -> ELKFCompasses.isLoaded("naturescompass")).thenReturn(nature);
            mods.when(() -> ELKFCompasses.isLoaded("explorerscompass")).thenReturn(explorer);
            natureApi.when(() -> NaturesCompassAdapter.getAllowedBiomeIds(level)).thenReturn(Set.of(kept));
            explorerApi.when(() -> ExplorersCompassAdapter.getAllowedStructureIds(level)).thenReturn(Set.of(kept));
            explorerApi.when(() -> ExplorersCompassAdapter.getStructureGroups(level)).thenReturn(Map.of(kept, group));
            assertEquals((nature ? 1 : 2) + (explorer ? 2 : 4), dispatcher.execute(command, source));
            var captured = ArgumentCaptor.forClass(ClientsideExportPacket.class);
            network.verify(() -> ExportNetwork.sendExport(eq(player), captured.capture()));
            var packet = captured.getValue();
            var buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                packet.encode(buffer);
                assertEquals(packet, ClientsideExportPacket.decode(buffer));
                assertEquals(0, buffer.readableBytes());
            } finally {
                buffer.release();
            }
            assertEquals("missing", packet.mode());
            assertEquals("all", packet.target());
            assertEquals("", packet.language());
            var keys = packet.entries().stream().map(entry -> entry.key()).toList();
            assertEquals(!nature, keys.contains("biome.test.blocked"));
            assertEquals(!explorer, keys.contains("structure.test.blocked"));
            assertEquals(explorer, keys.contains("structure.test.group"));
        }
    }
}
