package io.github.shrhang.export_language_keys_for_compasses.export;

import net.minecraft.resources.Identifier;

public record LangKeyEntry(
        String key,
        String fallback,
        EntryKind kind,
        Identifier sourceId,
        String sourceModId
) {
}
