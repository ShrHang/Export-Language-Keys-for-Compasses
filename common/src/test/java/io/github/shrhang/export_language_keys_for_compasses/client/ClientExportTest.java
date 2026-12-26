package io.github.shrhang.export_language_keys_for_compasses.client;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import io.github.shrhang.export_language_keys_for_compasses.export.EntryKind;
import io.github.shrhang.export_language_keys_for_compasses.export.LangKeyEntry;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClientExportTest {

    @Test
    void missingUsesEnglishThenFallbackAndWritesSortedJson(@TempDir Path game) throws IOException {
        var requested = language("zh_cn", Map.of("biome.test.a", "已翻译"));
        var english = language("en_us", Map.of("biome.test.b", "English"));
        var entries = List.of(entry("c", "森林"), entry("a", "A"), entry("b", "B"), entry("c", "Duplicate"));

        var missing = ClientExportHandler.resolveTranslations(entries, "missing", requested, english);
        assertEquals(Map.of("biome.test.b", "English", "biome.test.c", "森林"), missing);
        var all = ClientExportHandler.resolveTranslations(entries, "all", requested, english);
        assertEquals("已翻译", all.get("biome.test.a"));
        var output = ExportFileWriter.write(game, "zh_cn", "all", "missing", missing);
        assertEquals(game.resolve("export_language_keys_for_compasses"), output.getParent());
        assertTrue(output.getFileName().toString().matches("zh_cn-all-missing-[0-9]{8}-[0-9]{6}\\.json"));
        String json = Files.readString(output);
        assertTrue(json.indexOf("biome.test.b") < json.indexOf("biome.test.c"));
        assertEquals("森林", JsonParser.parseString(json).getAsJsonObject().get("biome.test.c").getAsString());
    }

    private static ClientLanguage language(String locale, Map<String, String> values) throws IOException {
        ResourceManager manager = mock(ResourceManager.class);
        Resource resource = mock(Resource.class);
        byte[] json = new Gson().toJson(values).getBytes(StandardCharsets.UTF_8);
        when(resource.open()).thenAnswer(call -> new ByteArrayInputStream(json));
        when(manager.getNamespaces()).thenReturn(Set.of("test"));
        var path = ResourceLocation.fromNamespaceAndPath("test", "lang/" + locale + ".json");
        when(manager.getResourceStack(path)).thenReturn(List.of(resource));
        return ClientLanguage.loadFrom(manager, List.of(locale), false);
    }

    private static LangKeyEntry entry(String path, String fallback) {
        return new LangKeyEntry("biome.test." + path, fallback, EntryKind.BIOME,
                ResourceLocation.fromNamespaceAndPath("test", path), "test");
    }
}
