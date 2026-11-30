package space.anatomyuniverse.musavacca.tint;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.entity.renderer.LayeredBlockTint;
import space.anatomyuniverse.musavacca.gui.screen.FlintAndPearlScreen;
import space.anatomyuniverse.musavacca.tint.PearlTintProfiles.Settings;
import space.anatomyuniverse.musavacca.tint.ProceduralPearlTintSource.Lab;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

public final class SpriteTintLayers {
    private static final int MAX_LAYERS = 32;
    private static final int CACHE_LIMIT = 1024;
    private static final String GENERATED_PREFIX = "generated/tint/";
    private static volatile PaletteCache palettes = new PaletteCache();

    private static final class PaletteCache {
        final Cache<MaterialKey, DynamicPearlTintSource.Palette> material = CacheBuilder.newBuilder().maximumSize(CACHE_LIMIT).build();
        final Cache<PaletteKey, int[]> procedural = CacheBuilder.newBuilder().maximumSize(CACHE_LIMIT).build();
        final Cache<Map<DynamicPearlTintSource.Texture, Double>, DynamicPearlTintSource.HueAnchor> anchors =
                CacheBuilder.newBuilder().maximumSize(CACHE_LIMIT).build();
    }

    private static final Predicate<SpriteContents> NONE = sprite -> false;

    private SpriteTintLayers() {}

    public enum Atlas { BLOCKS, PARTICLES, GUI }

    private static Predicate<SpriteContents> blockSprites(boolean dynamic, Set<String> materials, Set<String> flames) {
        boolean imbued = PearlTintProfiles.IMBUED_BLOCK.dynamic() == dynamic;
        boolean flame = flamesUse(dynamic);
        boolean fire = PearlTintProfiles.FIRE_BLOCK.dynamic() == dynamic;
        boolean portal = PearlTintProfiles.PORTAL_BLOCK.dynamic() == dynamic;
        return sprite -> (imbued && materials.contains(sprite.name().toString()))
                || (flame && flames.contains(sprite.name().toString()) && LayeredBlockTint.isFlame(sprite))
                || (fire && LayeredBlockTint.isPearlFire(sprite))
                || (portal && LayeredBlockTint.isPortal(sprite));
    }

    private static Predicate<SpriteContents> sprites(Atlas atlas, boolean dynamic, Set<String> sources, Set<String> flames) {
        return switch (atlas) {
            case BLOCKS -> blockSprites(dynamic, sources, flames);
            case PARTICLES -> flamesUse(dynamic) ? sprite -> sources.contains(sprite.name().toString()) : NONE;
            case GUI -> PearlTintProfiles.FIRE_BLOCK.dynamic() == dynamic ? FlintAndPearlScreen::isPearlIcon : NONE;
        };
    }

    private static boolean flamesUse(boolean dynamic) {
        return PearlTintProfiles.PEARL_CANDLE.dynamic() == dynamic || PearlTintProfiles.PEARL_CANDLE_CAKE.dynamic() == dynamic
                || PearlTintProfiles.PEARL_CAMPFIRE.dynamic() == dynamic;
    }

    @Nullable
    //? if >=1.21.11 {
    /*public static Atlas atlas(Identifier id) {
    *///?} else {
    public static Atlas atlas(ResourceLocation id) {
    //?}
        if (id.equals(TextureAtlas.LOCATION_BLOCKS)) return Atlas.BLOCKS;
        if (id.equals(TextureAtlas.LOCATION_PARTICLES)) return Atlas.PARTICLES;
        return id.getNamespace().equals("minecraft") && id.getPath().equals("textures/atlas/gui.png") ? Atlas.GUI : null;
    }

    public record Tones(List<Integer> grays, @Nullable DynamicPearlTintSource.Texture texture) {
        public Tones {
            grays = List.copyOf(grays);
        }

        private int size() { return texture == null ? grays.size() : texture.layerCount(); }
    }

    public record Layers(Tones tones, @Nullable TextureAtlasSprite[] sprites) {}

    public record Variants(@Nullable Layers procedural, @Nullable Layers dynamic) {}

    @Nullable
    public static Layers layers(TextureAtlasSprite sprite, boolean dynamic) {
        if (!((Object) sprite.contents() instanceof Source source)) return null;
        Variants variants = source.musavacca$layers();
        return variants == null ? null : dynamic ? variants.dynamic() : variants.procedural();
    }

    private record PaletteKey(int color, Settings settings, Tones tones) {}
    private record MaterialKey(int color, Map<DynamicPearlTintSource.Texture, Double> faces) {}

    public static DynamicPearlTintSource.Palette materialPalette(int color, Map<DynamicPearlTintSource.Texture, Double> faces) {
        MaterialKey key = new MaterialKey(color, Map.copyOf(faces));
        PaletteCache cache = palettes;
        return cache.material.asMap().computeIfAbsent(key, ignored -> {
            var anchor = cache.anchors.asMap().computeIfAbsent(key.faces(), facesKey -> new DynamicPearlTintSource.HueAnchor());
            return DynamicPearlTintSource.palette(color, key.faces(), anchor);
        });
    }

    public static int[] palette(int color, Settings settings, Tones tones) {
        if (settings.dynamic()) {
            if (tones.texture() == null) return new int[0];
            return materialPalette(color, Map.of(tones.texture(), 1.0)).colors(tones.texture());
        }
        PaletteKey key = new PaletteKey(color, settings, tones);
        return palettes.procedural.asMap().computeIfAbsent(key,
                ignored -> ProceduralPearlTintSource.palette(color, settings, tones.grays()));
    }

    public static void clearPalettes() {
        palettes = new PaletteCache();
    }

    public static List<SpriteContents> prepare(List<SpriteContents> sprites, ResourceManager resources, Atlas atlas) {
        Set<String> sources = switch (atlas) {
            case BLOCKS -> TintSpriteSources.materials(resources);
            case PARTICLES -> TintSpriteSources.particles(resources);
            case GUI -> Set.of();
        };
        Set<String> flames = atlas == Atlas.BLOCKS ? TintSpriteSources.flames(resources) : Set.of();
        Predicate<SpriteContents> procedural = sprites(atlas, false, sources, flames);
        Predicate<SpriteContents> dynamic = sprites(atlas, true, sources, flames);
        boolean groupParticleFrames = atlas == Atlas.PARTICLES;
        Map<
                //? if >=1.21.11 {
                /*Identifier,
                *///?} else {
                ResourceLocation,
                //?}
                Histogram> ranges = groupParticleFrames ? new HashMap<>() : Map.of();
        if (groupParticleFrames) {
            for (SpriteContents source : sprites) {
                if (!generated(source.name()) && procedural.test(source)) {
                    ranges.put(source.name(), histogram(source.getOriginalImage()));
                }
            }
            if (!ranges.isEmpty()) group(resources, ranges);
        }
        List<SpriteContents> result = new ArrayList<>(sprites);
        int selected = 0;
        long bytes = 0;
        for (SpriteContents source : sprites) {
            if (generated(source.name())) continue;
            int before = result.size();
            Layers gray = null, material = null;
            Histogram range = ranges.get(source.name());
            if (!groupParticleFrames && procedural.test(source)) range = histogram(source.getOriginalImage());
            if (range != null) {
                range = range.root();
                Tones tones = range.tones();
                if (tones.size() > 0) {
                    int[] lookup = range.lookup();
                    gray = generate(source, tones, pixel -> lookup[gray(pixel)], false, result);
                }
            }
            if (dynamic.test(source)) {
                MaterialPalette palette = materialPalette(source.getOriginalImage());
                if (palette.tones().size() > 0) {
                    material = generate(source, palette.tones(), pixel -> palette.indices().get(pixel & 0xFFFFFF), true, result);
                }
            }
            ((Source) source).musavacca$layers(gray == null && material == null ? null : new Variants(gray, material));
            int masks = result.size() - before;
            if (masks == 0) continue;
            selected++;
            NativeImage image = source.getOriginalImage();
            bytes += (long) masks * image.getWidth() * image.getHeight() * 4;
        }
        LogUtils.getLogger().info("Prepared {} pearl tint masks from {} of {} sprites for {} ({} raw image bytes)",
                result.size() - sprites.size(), selected, sprites.size(), atlas, bytes);
        return result;
    }

    private static Layers generate(SpriteContents source, Tones tones, IntUnaryOperator layerOf,
                                   boolean material, List<SpriteContents> result) {
        Source access = (Source) source;
        NativeImage image = source.getOriginalImage();
        int width = image.getWidth(), height = image.getHeight();
        NativeImage[] masks = new NativeImage[tones.size()];
        try {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgba = pixel(image, x, y);
                    if ((rgba >>> 24) == 0) continue;
                    int layer = layerOf.applyAsInt(rgba);
                    if (masks[layer] == null) masks[layer] = new NativeImage(width, height, true);
                    int color = (rgba & 0xFF000000) | 0xFFFFFF;
                    //? if >=1.21.2 {
                    masks[layer].setPixel(x, y, color);
                    //?} else {
                    /*masks[layer].setPixelRGBA(x, y, color);
                    *///?}
                }
            }
            for (int i = 0; i < masks.length; i++) {
                if (masks[i] == null) continue;
                result.add(access.musavacca$layer(id(source.name(), i, material), masks[i]));
                masks[i] = null;
            }
            return new Layers(tones, null);
        } finally {
            for (NativeImage mask : masks) if (mask != null) mask.close();
        }
    }

    public static void link(Map<
            //? if >=1.21.11 {
            /*Identifier,
            *///?} else {
            ResourceLocation,
            //?}
            TextureAtlasSprite> sprites) {
        for (TextureAtlasSprite sprite : sprites.values()) {
            Source source = (Source) sprite.contents();
            Variants variants = source.musavacca$layers();
            if (variants == null) continue;
            Layers gray = link(variants.procedural(), i -> sprites.get(id(sprite.contents().name(), i, false)));
            Layers material = link(variants.dynamic(), i -> sprites.get(id(sprite.contents().name(), i, true)));
            source.musavacca$layers(new Variants(gray, material));
        }
    }

    @Nullable
    private static Layers link(@Nullable Layers data, IntFunction<TextureAtlasSprite> spriteAt) {
        if (data == null) return null;
        TextureAtlasSprite[] layers = new TextureAtlasSprite[data.tones().size()];
        boolean found = false;
        for (int i = 0; i < layers.length; i++) {
            layers[i] = spriteAt.apply(i);
            found |= layers[i] != null;
        }
        return found ? new Layers(data.tones(), layers) : null;
    }

    private record Sample(int rgb, Lab lab, long weight) {}
    private record Cluster(List<Sample> samples, long weight, int axis, double score) {}
    private record MaterialPalette(Tones tones, Map<Integer, Integer> indices) {}

    private static MaterialPalette materialPalette(NativeImage image) {
        Map<Integer, Long> histogram = new HashMap<>();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = pixel(image, x, y), alpha = pixel >>> 24;
                if (alpha != 0) histogram.merge(pixel & 0xFFFFFF, (long) alpha, Long::sum);
            }
        }
        Map<Integer, Integer> indices = new HashMap<>();
        int layerCount = Math.min(histogram.size(), MAX_LAYERS);
        if (histogram.size() <= MAX_LAYERS) {
            List<Integer> colors = new ArrayList<>(histogram.keySet());
            colors.sort(Integer::compareTo);
            for (int i = 0; i < colors.size(); i++) indices.put(colors.get(i), i);
        } else {
            quantize(histogram, indices);
        }
        var texture = layerCount == 0 ? null : DynamicPearlTintSource.texture(histogram, indices, layerCount);
        return new MaterialPalette(new Tones(List.of(), texture), indices);
    }

    private static void quantize(Map<Integer, Long> histogram, Map<Integer, Integer> indices) {
        List<Sample> samples = new ArrayList<>(histogram.size());
        histogram.forEach((rgb, weight) -> samples.add(new Sample(rgb, ProceduralPearlTintSource.rgbToLab(rgb), weight)));
        samples.sort(Comparator.comparingInt(Sample::rgb));
        List<Cluster> clusters = new ArrayList<>();
        clusters.add(cluster(samples));
        while (clusters.size() < MAX_LAYERS) {
            int best = -1;
            for (int i = 0; i < clusters.size(); i++) {
                Cluster candidate = clusters.get(i);
                if (candidate.samples().size() > 1 && (best < 0 || candidate.score() > clusters.get(best).score())) best = i;
            }
            Cluster split = clusters.get(best);
            List<Sample> values = split.samples();
            values.sort(Comparator.comparingDouble((Sample p) -> p.lab().axis(split.axis())).thenComparingInt(Sample::rgb));
            long half = split.weight() / 2, sum = 0;
            int cut = 0;
            do { sum += values.get(cut++).weight(); }
            while (cut < values.size() - 1 && sum < half);
            clusters.set(best, cluster(new ArrayList<>(values.subList(0, cut))));
            clusters.add(cluster(new ArrayList<>(values.subList(cut, values.size()))));
        }
        for (int i = 0; i < clusters.size(); i++) {
            for (Sample sample : clusters.get(i).samples()) indices.put(sample.rgb(), i);
        }
    }

    private static Cluster cluster(List<Sample> samples) {
        long weight = 0;
        double[] sum = new double[3], squares = new double[3];
        for (Sample sample : samples) {
            long w = sample.weight();
            weight += w;
            for (int axis = 0; axis < 3; axis++) {
                double value = sample.lab().axis(axis);
                sum[axis] += value * w;
                squares[axis] += value * value * w;
            }
        }
        int best = 0;
        double score = 0, largest = -1;
        for (int axis = 0; axis < 3; axis++) {
            double error = Math.max(0, squares[axis] - sum[axis] * sum[axis] / weight);
            score += error;
            if (error > largest) { largest = error; best = axis; }
        }
        return new Cluster(samples, weight, best, score);
    }

    private static Histogram histogram(NativeImage image) {
        Histogram histogram = new Histogram();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = pixel(image, x, y);
                if ((argb >>> 24) != 0) histogram.counts[gray(argb)]++;
            }
        }
        return histogram;
    }

    private static void group(ResourceManager resources, Map<
            //? if >=1.21.11 {
            /*Identifier,
            *///?} else {
            ResourceLocation,
            //?}
            Histogram> ranges) {
        for (var entry : resources.listResources("particles", id -> id.getPath().endsWith(".json")).entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                var textures = GsonHelper.parse(reader).getAsJsonArray("textures");
                if (textures == null) continue;
                List<Histogram> frames = new ArrayList<>();
                for (JsonElement texture : textures) {
                    var id =
                            //? if >=1.21.11 {
                            /*Identifier.parse(GsonHelper.convertToString(texture, "texture"));
                            *///?} else {
                            ResourceLocation.parse(GsonHelper.convertToString(texture, "texture"));
                            //?}
                    Histogram range = ranges.get(id);
                    if (range != null) frames.add(range);
                }
                for (int i = 1; i < frames.size(); i++) frames.get(0).merge(frames.get(i));
            } catch (IOException | RuntimeException exception) {
                LogUtils.getLogger().warn("Skipping sprite animation grouping for {}", entry.getKey(), exception);
            }
        }
    }

    private static int gray(int argb) {
        return (54 * ((argb >>> 16) & 255) + 183 * ((argb >>> 8) & 255) + 19 * (argb & 255) + 128) >> 8;
    }

    private static final class Histogram {
        private Histogram parent = this;
        private final long[] counts = new long[256];
        private Tones tones;
        private int[] lookup;

        private Histogram root() {
            Histogram histogram = this;
            while (histogram.parent != histogram) {
                histogram.parent = histogram.parent.parent;
                histogram = histogram.parent;
            }
            return histogram;
        }

        private void merge(Histogram other) {
            Histogram first = root(), second = other.root();
            if (first == second) return;
            second.parent = first;
            for (int i = 0; i < first.counts.length; i++) first.counts[i] += second.counts[i];
        }

        private Tones tones() {
            if (tones != null) return tones;
            List<Integer> values = new ArrayList<>();
            for (int gray = 255; gray >= 0; gray--) if (counts[gray] != 0) values.add(gray);
            if (values.size() > MAX_LAYERS) {
                int max = values.getFirst(), min = values.getLast();
                long[] weights = new long[MAX_LAYERS], sums = new long[MAX_LAYERS];
                for (int gray : values) {
                    int bucket = Math.round((max - gray) * (MAX_LAYERS - 1.0F) / (max - min));
                    weights[bucket] += counts[gray];
                    sums[bucket] += counts[gray] * gray;
                }
                values.clear();
                for (int i = 0; i < MAX_LAYERS; i++) {
                    if (weights[i] != 0) values.add((int) Math.round(sums[i] / (double) weights[i]));
                }
            }
            return tones = new Tones(values, null);
        }

        private int[] lookup() {
            if (lookup != null) return lookup;
            List<Integer> grays = tones().grays();
            lookup = new int[256];
            int band = 0;
            for (int gray = 255; gray >= 0; gray--) {
                while (band + 1 < grays.size() && 2 * gray < grays.get(band) + grays.get(band + 1)) band++;
                lookup[gray] = band;
            }
            return lookup;
        }
    }

    private static int pixel(NativeImage image, int x, int y) {
        //? if >=1.21.2 {
        return image.getPixel(x, y);
        //?} else {
        /*int abgr = image.getPixelRGBA(x, y);
        return (abgr & 0xFF00FF00) | ((abgr & 255) << 16) | ((abgr >>> 16) & 255);
        *///?}
    }

    private static boolean generated(
            //? if >=1.21.11 {
            /*Identifier id
            *///?} else {
            ResourceLocation id
            //?}
    ) {
        return id.getNamespace().equals("musavacca") && id.getPath().startsWith(GENERATED_PREFIX);
    }

    //? if >=1.21.11 {
    /*private static Identifier id(Identifier source, int layer, boolean material) {
    *///?} else {
    private static ResourceLocation id(ResourceLocation source, int layer, boolean material) {
    //?}
        String mode = material ? "material/" : "procedural/";
        String path = GENERATED_PREFIX + mode + source.getNamespace() + "/" + source.getPath() + "/" + layer;
        //? if >=1.21.11 {
        /*return Identifier.fromNamespaceAndPath("musavacca", path);
        *///?} else {
        return ResourceLocation.fromNamespaceAndPath("musavacca", path);
        //?}
    }

    public interface Source {
        SpriteContents musavacca$layer(
                //? if >=1.21.11 {
                /*Identifier id,
                *///?} else {
                ResourceLocation id,
                //?}
                NativeImage image);

        @Nullable Variants musavacca$layers();

        void musavacca$layers(@Nullable Variants variants);
    }
}
