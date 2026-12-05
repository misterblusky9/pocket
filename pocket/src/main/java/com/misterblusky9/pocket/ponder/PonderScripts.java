package com.misterblusky9.pocket.ponder;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.misterblusky9.pocket.PocketSized;
import com.mojang.logging.LogUtils;
import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class PonderScripts {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ROOT = "assets/" + PocketSized.MOD_ID + "/ponder";

    public record Entry(String path, String schematic, List<ResourceLocation> components, List<ResourceLocation> tags,
                        int order) {}

    private static @Nullable Path sourceFolder;

    private PonderScripts() {}

    public static void useSourceFolder(@Nullable Path ponderFolder) {
        sourceFolder = ponderFolder;
    }

    public static @Nullable Path sourceFolder() {
        return sourceFolder;
    }

    public static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        for (Entry entry : entries()) {
            if (entry.components().isEmpty()) {
                LOGGER.warn("Ponder scene {} lists no components, so nothing shows it", entry.path());
                continue;
            }
            MultiSceneBuilder scenes = helper.forComponents(entry.components());
            scenes.addStoryBoard(entry.schematic(), (builder, util) -> SceneScript.build(entry.path(), builder, util),
                    entry.tags().toArray(ResourceLocation[]::new));
        }
    }

    public static List<Entry> entries() {
        Path folder = folder();
        if (folder == null || !Files.isDirectory(folder)) return List.of();
        List<Entry> entries = new ArrayList<>();
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String path = folder.relativize(file).toString().replace('\\', '/');
                path = path.substring(0, path.length() - ".json".length());
                try {
                    JsonObject json = parse(Files.readString(file));
                    entries.add(new Entry(path, GsonHelper.getAsString(json, "schematic", path),
                            ids(json, "components"), ids(json, "tags"),
                            GsonHelper.getAsInt(json, "order", 100)));
                } catch (RuntimeException e) {
                    LOGGER.error("Ponder scene {} could not be read: {}", path, e.getMessage());
                }
            }
        } catch (IOException e) {
            LOGGER.error("Could not list Ponder scene files in {}", folder, e);
        }
        entries.sort(Comparator.comparingInt(Entry::order).thenComparing(Entry::path));
        return entries;
    }

    static JsonObject read(String path) throws IOException {
        Path folder = folder();
        if (folder == null) throw new IOException("Pocket's ponder folder is missing");
        return parse(Files.readString(folder.resolve(path + ".json")));
    }

    static JsonObject parse(String text) {
        try (Reader reader = new StringReader(text)) {
            JsonReader json = new JsonReader(reader);
            json.setLenient(true);
            JsonElement element = JsonParser.parseReader(json);
            if (!element.isJsonObject()) throw new IllegalArgumentException("a scene file must be one { ... } object");
            return element.getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    private static @Nullable Path folder() {
        if (sourceFolder != null) return sourceFolder;
        return ModList.get().getModFileById(PocketSized.MOD_ID).getFile().findResource(ROOT.split("/"));
    }

    private static List<ResourceLocation> ids(JsonObject json, String key) {
        List<ResourceLocation> ids = new ArrayList<>();
        if (!json.has(key)) return ids;
        for (JsonElement element : json.getAsJsonArray(key)) {
            String id = element.getAsString();
            ids.add(id.contains(":") ? ResourceLocation.parse(id) : ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, id));
        }
        return ids;
    }
}
