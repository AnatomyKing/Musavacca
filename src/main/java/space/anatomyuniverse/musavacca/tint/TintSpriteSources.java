package space.anatomyuniverse.musavacca.tint;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.render.BlockTint;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

public final class TintSpriteSources {
    private final ResourceManager resources;
    private final Set<String> visited = new HashSet<>();
    private final Set<String> textures = new HashSet<>();

    private TintSpriteSources(ResourceManager resources) {
        this.resources = resources;
    }

    private static Set<String> flames(ResourceManager resources) {
        TintSpriteSources sources = new TintSpriteSources(resources);
        for (var block : BuiltInRegistries.BLOCK) {
            if (!(block.getStateDefinition().getProperty("lit") instanceof BooleanProperty)) continue;
            var id = BuiltInRegistries.BLOCK.getKey(block);
            sources.block(id.toString());
        }
        sources.textures.addAll(additions(resources, "flame_textures"));
        return sources.textures;
    }

    private static Set<String> particles(ResourceManager resources, @Nullable List<List<String>> groups) {
        Set<String> types = additions(resources, "particle_types");
        Set<String> textures = new HashSet<>();
        for (var entry : resources.listResources("particles", id -> id.getPath().endsWith(".json")).entrySet()) {
            var id = entry.getKey();
            String path = id.getPath().substring("particles/".length(), id.getPath().length() - ".json".length());
            boolean glyph = id.getNamespace().equals(MusaCore.MOD_ID) && (path.equals("pearl_g")
                    || path.equals("pearl_2") || path.equals("pearl_h") || path.equals("pearl_c"));
            boolean selected = glyph || flameParticle(path) || types.contains(id.getNamespace() + ":" + path);
            if (!selected && groups == null) continue;
            try (var reader = entry.getValue().openAsReader()) {
                var frames = GsonHelper.parse(reader).getAsJsonArray("textures");
                if (frames == null) continue;
                if (groups != null && frames.size() > 1) {
                    List<String> names = new ArrayList<>(frames.size());
                    for (JsonElement frame : frames) addTexture(frame, names);
                    groups.add(names);
                    if (selected) textures.addAll(names);
                } else if (selected) {
                    for (JsonElement frame : frames) addTexture(frame, textures);
                }
            } catch (IOException | RuntimeException exception) {
                MusaCore.LOGGER.warn("Cannot read pearl particle textures from {}", id, exception);
            }
        }
        return textures;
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
                MusaCore.LOGGER.warn("Cannot discover pearl tint textures in {}", file, exception);
            }
        }
    }

    private JsonObject model(String name) {
        var id = parse(name);
        if (id == null) return new JsonObject();
        var file = id.withPath("models/" + id.getPath() + ".json");
        var resource = resources.getResource(file);
        if (resource.isEmpty()) return new JsonObject();
        try (var reader = resource.get().openAsReader()) {
            return GsonHelper.parse(reader);
        } catch (IOException | RuntimeException exception) {
            MusaCore.LOGGER.warn("Cannot discover pearl tint textures in {}", file, exception);
            return new JsonObject();
        }
    }

    private static Set<String> additions(ResourceManager resources, String key) {
        Set<String> result = new HashSet<>();
        for (var entry : resources.listResources("musavacca/tint_sources", id -> id.getPath().endsWith(".json")).entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                var values = GsonHelper.parse(reader).getAsJsonArray(key);
                if (values == null) continue;
                for (JsonElement value : values) addTexture(value, result);
            } catch (IOException | RuntimeException exception) {
                MusaCore.LOGGER.warn("Cannot read pearl tint sources from {}", entry.getKey(), exception);
            }
        }
        return result;
    }

    private static void addTexture(JsonElement value, Collection<String> textures) {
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

    private static boolean uses(boolean dynamic, boolean terrain) {
        return PearlTintProfiles.PEARL_CANDLE.dynamic() == dynamic
                || PearlTintProfiles.PEARL_CANDLE_CAKE.dynamic() == dynamic
                || PearlTintProfiles.PEARL_CAMPFIRE.dynamic() == dynamic
                || (!terrain && PearlTintProfiles.PORTAL_GLYPH.dynamic() == dynamic);
    }

    @Nullable
    public static SpriteTint.Data maskData(TextureAtlasSprite sprite, boolean dynamic) {
        if (!((Object) sprite.contents() instanceof SpriteTint.Source source)) return null;
        SpriteTint.Variants variants = source.musavacca$tints();
        if (variants == null) return null;
        SpriteTint.Data data = dynamic ? variants.dynamic() : variants.procedural();
        return data != null && data.masks != null ? data : null;
    }

    public static SpriteLoader.Preparations stitch(List<SpriteContents> sprites, ResourceManager resources, boolean terrain,
                                                  Function<List<SpriteContents>, SpriteLoader.Preparations> stitch) {
        boolean procedural = uses(false, terrain);
        boolean dynamic = uses(true, terrain);
        List<List<String>> groups = !terrain && procedural ? new ArrayList<>() : null;
        var names = terrain ? flames(resources) : particles(resources, groups);
        var selected = sprites.stream().filter(sprite -> (!terrain || BlockTint.isFlame(sprite))
                && names.contains(sprite.name().toString())).toList();
        if (selected.isEmpty()) return stitch.apply(sprites);
        Map<String, SpriteTint.Family> families = groups == null ? Map.of() : SpriteTint.groupFrames(selected, groups);

        List<SpriteContents> result = new ArrayList<>(sprites);
        for (SpriteContents sprite : selected) {
            if (procedural) generate(SpriteTint.data(sprite, false, families.get(sprite.name().toString())), false, result);
            if (dynamic) generate(SpriteTint.data(sprite, true, null), true, result);
        }

        var prepared = stitch.apply(result);
        for (SpriteContents sprite : selected) {
            var variants = ((SpriteTint.Source) sprite).musavacca$tints();
            if (variants == null) continue;
            link(variants.procedural(), false, prepared.regions());
            link(variants.dynamic(), true, prepared.regions());
        }
        return prepared;
    }

    private static void generate(@Nullable SpriteTint.Data data, boolean dynamic, List<SpriteContents> result) {
        if (data == null) return;
        NativeImage[] masks = new NativeImage[data.tones().size()];
        try {
            for (int i = 0; i < data.alpha.length; i++) {
                int alpha = data.alpha[i] & 255;
                if (alpha == 0) continue;
                int band = data.bands[i] & 255;
                if (masks[band] == null) masks[band] = new NativeImage(data.width, data.height, true);
                int color = (alpha << 24) | 0xFFFFFF;
                //? if >=1.21.2 {
                masks[band].setPixel(i % data.width, i / data.width, color);
                //?} else {
                /*masks[band].setPixelRGBA(i % data.width, i / data.width, color);
                *///?}
            }
            for (int i = 0; i < masks.length; i++) {
                if (masks[i] == null) continue;
                result.add(((SpriteTint.Source) data.source).musavacca$mask(id(data.source, i, dynamic), masks[i]));
                masks[i] = null;
            }
        } finally {
            for (NativeImage mask : masks) if (mask != null) mask.close();
        }
    }

    private static void link(@Nullable SpriteTint.Data data, boolean dynamic, Map<
            //? if >=1.21.11 {
            /*Identifier,
            *///?} else {
            ResourceLocation,
            //?}
            TextureAtlasSprite> sprites) {
        if (data == null) return;
        TextureAtlasSprite[] masks = new TextureAtlasSprite[data.tones().size()];
        boolean found = false;
        for (int i = 0; i < masks.length; i++) {
            masks[i] = sprites.get(id(data.source, i, dynamic));
            found |= masks[i] != null;
        }
        data.masks = found ? masks : null;
    }

    //? if >=1.21.11 {
    /*private static Identifier id(SpriteContents source, int band, boolean dynamic) {
        return Identifier.fromNamespaceAndPath("musavacca", path(source, band, dynamic));
    *///?} else {
    private static ResourceLocation id(SpriteContents source, int band, boolean dynamic) {
        return ResourceLocation.fromNamespaceAndPath("musavacca", path(source, band, dynamic));
    //?}
    }

    private static String path(SpriteContents source, int band, boolean dynamic) {
        return "generated/tint/" + (dynamic ? "material/" : "procedural/")
                + source.name().getNamespace() + "/" + source.name().getPath() + "/" + band;
    }
}
