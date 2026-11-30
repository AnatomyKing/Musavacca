package space.anatomyuniverse.musavacca.tint;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import space.anatomyuniverse.musavacca.block.custom.ImbuedBlock;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

final class TintSpriteSources {
    private final ResourceManager resources;
    private final Map<String, JsonObject> models = new HashMap<>();
    private final Set<String> visited = new HashSet<>();
    private final Set<String> textures = new HashSet<>();

    private TintSpriteSources(ResourceManager resources) {
        this.resources = resources;
    }

    static Set<String> materials(ResourceManager resources) {
        TintSpriteSources sources = new TintSpriteSources(resources);
        for (var block : BuiltInRegistries.BLOCK) {
            if (block.getStateDefinition().getPossibleStates().stream().noneMatch(ImbuedBlock::supportedMaterial)) continue;
            var id = BuiltInRegistries.BLOCK.getKey(block);
            sources.block(id.toString());
        }
        sources.textures.addAll(additions(resources, "block_textures"));
        return Set.copyOf(sources.textures);
    }

    static Set<String> flames(ResourceManager resources) {
        TintSpriteSources sources = new TintSpriteSources(resources);
        for (var block : BuiltInRegistries.BLOCK) {
            if (!(block.getStateDefinition().getProperty("lit") instanceof BooleanProperty)) continue;
            var id = BuiltInRegistries.BLOCK.getKey(block);
            sources.block(id.toString());
        }
        sources.textures.addAll(additions(resources, "flame_textures"));
        return Set.copyOf(sources.textures);
    }

    static Set<String> particles(ResourceManager resources) {
        Set<String> types = additions(resources, "particle_types");
        Set<String> textures = new HashSet<>();
        for (var entry : resources.listResources("particles", id -> id.getPath().endsWith(".json")).entrySet()) {
            var id = entry.getKey();
            String path = id.getPath().substring("particles/".length(), id.getPath().length() - ".json".length());
            if (!flameParticle(path) && !types.contains(id.getNamespace() + ":" + path)) continue;
            try (var reader = entry.getValue().openAsReader()) {
                var frames = GsonHelper.parse(reader).getAsJsonArray("textures");
                if (frames == null) continue;
                for (JsonElement frame : frames) addTexture(frame, textures);
            } catch (IOException | RuntimeException exception) {
                LogUtils.getLogger().warn("Cannot read pearl flame textures from {}", id, exception);
            }
        }
        return Set.copyOf(textures);
    }

    private static boolean flameParticle(String path) {
        return path.contains("flame") || path.contains("spark") || path.equals("lava") || path.endsWith("candle_burst");
    }

    private void dependencies(JsonElement value) {
        if (value.isJsonArray()) {
            for (JsonElement child : value.getAsJsonArray()) dependencies(child);
            return;
        }
        if (!value.isJsonObject()) return;
        for (var entry : value.getAsJsonObject().entrySet()) {
            String key = entry.getKey();
            JsonElement child = entry.getValue();
            if ((key.equals("model") || key.equals("parent")) && GsonHelper.isStringValue(child)) {
                String id = GsonHelper.convertToString(child, key);
                if (visited.add(id)) dependencies(model(id));
            } else if (key.equals("textures") && child.isJsonObject()) {
                for (JsonElement texture : child.getAsJsonObject().asMap().values()) addTexture(texture, textures);
            } else if (key.equals("texture")) {
                addTexture(child, textures);
            } else {
                dependencies(child);
            }
        }
    }

    private void block(String name) {
        var id = parse(name);
        if (id == null) return;
        var file = id.withPath("blockstates/" + id.getPath() + ".json");
        for (var resource : resources.getResourceStack(file)) {
            try (var reader = resource.openAsReader()) {
                dependencies(GsonHelper.parse(reader));
            } catch (IOException | RuntimeException exception) {
                LogUtils.getLogger().warn("Cannot discover pearl tint textures in {}", file, exception);
            }
        }
    }

    private JsonObject model(String name) {
        return models.computeIfAbsent(name, ignored -> {
            var id = parse(name);
            if (id == null) return new JsonObject();
            var file = id.withPath("models/" + id.getPath() + ".json");
            var resource = resources.getResource(file);
            if (resource.isEmpty()) return new JsonObject();
            try (var reader = resource.get().openAsReader()) {
                return GsonHelper.parse(reader);
            } catch (IOException | RuntimeException exception) {
                LogUtils.getLogger().warn("Cannot discover pearl tint textures in {}", file, exception);
                return new JsonObject();
            }
        });
    }

    private static Set<String> additions(ResourceManager resources, String key) {
        Set<String> result = new HashSet<>();
        for (var entry : resources.listResources("musavacca/tint_sources", id -> id.getPath().endsWith(".json")).entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                var values = GsonHelper.parse(reader).getAsJsonArray(key);
                if (values == null) continue;
                for (JsonElement value : values) addTexture(value, result);
            } catch (IOException | RuntimeException exception) {
                LogUtils.getLogger().warn("Cannot read pearl tint sources from {}", entry.getKey(), exception);
            }
        }
        return result;
    }

    private static void addTexture(JsonElement value, Set<String> textures) {
        if (value.isJsonObject()) {
            JsonElement sprite = value.getAsJsonObject().get("sprite");
            if (sprite != null) addTexture(sprite, textures);
            return;
        }
        if (!GsonHelper.isStringValue(value)) return;
        String name = GsonHelper.convertToString(value, "texture");
        if (name.startsWith("#")) return;
        var id = parse(name);
        if (id != null) textures.add(id.toString());
    }

    //? if >=1.21.11 {
    /*private static Identifier parse(String value) {
        return Identifier.tryParse(value);
    *///?} else {
    private static ResourceLocation parse(String value) {
        return ResourceLocation.tryParse(value);
    //?}
    }
}
