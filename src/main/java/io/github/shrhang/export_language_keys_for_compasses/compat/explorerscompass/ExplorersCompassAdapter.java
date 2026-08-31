package io.github.shrhang.export_language_keys_for_compasses.compat.explorerscompass;

import com.chaosthedude.explorerscompass.util.StructureUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import java.util.Map;
import java.util.Set;

public final class ExplorersCompassAdapter {

    public static Set<Identifier> getAllowedStructureIds(ServerLevel level) {
        return Set.copyOf(StructureUtils.getAllowedStructureIds(level));
    }

    public static Map<Identifier, Identifier> getStructureGroups(ServerLevel level) {
        return Map.copyOf(StructureUtils.structureIdsToGroupIds(level));
    }
}
