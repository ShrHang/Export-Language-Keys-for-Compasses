package io.github.shrhang.export_language_keys_for_compasses;

import io.github.shrhang.export_language_keys_for_compasses.compat.OptionalCompassCompat;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoForgeRuntimeTest {

    @Test
    void loadsExpectedMods() {
        String minecraft = System.getProperty("elkfc.minecraft");
        assertEquals(minecraft, version("minecraft"));
        assertEquals(System.getProperty("elkfc.neoforge"), version("neoforge"));
        assertTrue(ELKFCompasses.isLoaded(ELKFCompasses.MODID));

        boolean withCompasses = !"1.21.9".equals(minecraft);
        assertEquals(withCompasses, ELKFCompasses.isLoaded(OptionalCompassCompat.NATURES_COMPASS_MOD_ID));
        assertEquals(withCompasses, ELKFCompasses.isLoaded(OptionalCompassCompat.EXPLORERS_COMPASS_MOD_ID));
        if (!withCompasses) {
            assertAbsent("com.chaosthedude.naturescompass.util.BiomeUtils");
            assertAbsent("com.chaosthedude.explorerscompass.util.StructureUtils");
            assertTrue(OptionalCompassCompat.getAllowedBiomeIds(null).isEmpty());
            assertTrue(OptionalCompassCompat.getAllowedStructureIds(null).isEmpty());
            assertTrue(OptionalCompassCompat.getStructureGroups(null).isEmpty());
        }
    }

    private static String version(String id) {
        return ModList.get().getModContainerById(id).orElseThrow().getModInfo().getVersion().toString();
    }

    private static void assertAbsent(String name) {
        assertThrows(ClassNotFoundException.class, () -> Class.forName(name, false, NeoForgeRuntimeTest.class.getClassLoader()));
    }
}
