package space.anatomyuniverse.musavacca.tint;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.render.BlockTint;
import space.anatomyuniverse.musavacca.render.DirectRenderTypes;
import space.anatomyuniverse.musavacca.tint.PearlTintProfiles.Settings;
import space.anatomyuniverse.musavacca.tint.ProceduralPearlTintSource.Lab;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntUnaryOperator;

//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

//? if <1.21.5 {
/*import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
*///?}

public final class SpriteTint {
    private static final int MAX_TONES = 32;
    private static final int CACHE_LIMIT = 1024;
    private static volatile PaletteCache palettes = new PaletteCache();
    private static final Map<TextureKey, Generated> TEXTURES = new HashMap<>();
    private static final Map<Data, Generated> PREVIEWS = new HashMap<>();
    private static final long START = System.nanoTime();
    private static long nextId;
    private static volatile long revision;

    private SpriteTint() {}

    private static final class PaletteCache {
        final Cache<MaterialKey, DynamicPearlTintSource.Palette> material = CacheBuilder.newBuilder().maximumSize(CACHE_LIMIT).build();
        final Cache<PaletteKey, int[]> procedural = CacheBuilder.newBuilder().maximumSize(CACHE_LIMIT).build();
        final Cache<Map<DynamicPearlTintSource.Texture, Double>, DynamicPearlTintSource.HueAnchor> anchors =
                CacheBuilder.newBuilder().maximumSize(CACHE_LIMIT).build();
    }

    public record Tones(List<Integer> grays, @Nullable DynamicPearlTintSource.Texture texture) {
        public Tones { grays = List.copyOf(grays); }
        int size() { return texture == null ? grays.size() : texture.layerCount(); }
    }

    public static final class Data {
        final SpriteContents source;
        final int width, height;
        final byte[] alpha, bands;
        final Animation animation;
        private final Tones tones;
        @Nullable TextureAtlasSprite[] masks;

        private Data(SpriteContents source, Tones tones, byte[] alpha, IntUnaryOperator bandOf) {
            this.source = source;
            this.tones = tones;
            NativeImage image = source.getOriginalImage();
            width = image.getWidth();
            height = image.getHeight();
            this.alpha = alpha;
            bands = new byte[alpha.length];
            for (int i = 0; i < bands.length; i++) {
                if (alpha[i] != 0) bands[i] = (byte) bandOf.applyAsInt(pixel(image, i % width, i / width));
            }
            animation = Animation.of(source);
        }

        public Tones tones() { return tones; }
        @Nullable public TextureAtlasSprite[] masks() { return masks; }

        void draw(NativeImage target, int[] colors, long age) {
            int current = 0, next = 0;
            float blend = 0;
            if (animation != null) {
                long position = animation.position(age);
                int frame = (int) (position >>> 32), time = (int) position;
                current = animation.frames()[frame];
                next = animation.frames()[(frame + 1) % animation.frames().length];
                if (animation.interpolate()) blend = time / (float) animation.times()[frame];
            }
            int w = source.width(), h = source.height(), columns = width / w;
            int first = (current / columns) * h * width + (current % columns) * w;
            int second = (next / columns) * h * width + (next % columns) * w;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int index = first + y * width + x;
                    int color = ((alpha[index] & 255) << 24) | (colors[bands[index] & 255] & 0xFFFFFF);
                    if (blend > 0) {
                        index = second + y * width + x;
                        int other = ((alpha[index] & 255) << 24) | (colors[bands[index] & 255] & 0xFFFFFF);
                        color = interpolate(color, other, blend);
                    }
                    //? if >=1.21.2 {
                    target.setPixel(x, y, color);
                    //?} else {
                    /*target.setPixelRGBA(x, y, (color & 0xFF00FF00) | ((color & 255) << 16) | ((color >>> 16) & 255));
                    *///?}
                }
            }
        }

        private static int interpolate(int first, int second, float blend) {
            int result = 0;
            for (int shift = 0; shift < 32; shift += 8) {
                int a = (first >>> shift) & 255, b = (second >>> shift) & 255;
                result |= (int) (a + (b - a) * blend) << shift;
            }
            return result;
        }
    }

    record Animation(int[] frames, int[] times, long duration, boolean interpolate) {
        long position(long age) {
            long time = Math.floorMod(age, duration);
            int frame = 0;
            while (time >= times[frame]) time -= times[frame++];
            return ((long) frame << 32) | time;
        }

        long token(long age) {
            long position = position(age);
            int frame = (int) (position >>> 32);
            return interpolate && (int) position != 0 && frames[frame] != frames[(frame + 1) % frames.length]
                    ? ~position : frames[frame];
        }

        @Nullable
        static Animation of(SpriteContents source) {
            AnimationMetadataSection metadata = ((Source) source).musavacca$animation().orElse(null);
            if (metadata == null) return null;
            int count = (source.getOriginalImage().getWidth() / source.width())
                    * (source.getOriginalImage().getHeight() / source.height());
            List<Integer> frames = new ArrayList<>(), times = new ArrayList<>();
            //? if >=1.21.4 {
            int defaultTime = metadata.defaultFrameTime();
            boolean interpolate = metadata.interpolatedFrames();
            metadata.frames().ifPresent(values -> values.forEach(frame -> {
                frames.add(frame.index());
                times.add(frame.timeOr(defaultTime));
            }));
            boolean implicit = metadata.frames().isEmpty();
            //?} else {
            /*int defaultTime = metadata.getDefaultFrameTime();
            boolean interpolate = metadata.isInterpolatedFrames();
            metadata.forEachFrame((index, time) -> { frames.add(index); times.add(time); });
            boolean implicit = frames.isEmpty();
            *///?}
            if (implicit) {
                for (int i = 0; i < count; i++) { frames.add(i); times.add(defaultTime); }
            }
            for (int i = frames.size() - 1; i >= 0; i--) {
                if (frames.get(i) < 0 || frames.get(i) >= count || times.get(i) <= 0) {
                    frames.remove(i);
                    times.remove(i);
                }
            }
            if (frames.isEmpty() || (frames.size() == 1 && frames.getFirst() == 0)) return null;
            return new Animation(frames.stream().mapToInt(Integer::intValue).toArray(),
                    times.stream().mapToInt(Integer::intValue).toArray(),
                    times.stream().mapToLong(Integer::longValue).sum(), interpolate);
        }
    }

    public record Variants(@Nullable Data procedural, @Nullable Data dynamic) {}

    @Nullable
    public static Data data(TextureAtlasSprite sprite, boolean dynamic) {
        return data(sprite.contents(), dynamic);
    }

    @Nullable
    static Data data(SpriteContents contents, boolean dynamic) {
        if (!((Object) contents instanceof Source source)) return null;
        synchronized (source) {
            Variants variants = source.musavacca$tints();
            Data result = variants == null ? null : dynamic ? variants.dynamic() : variants.procedural();
            if (result != null) return result.tones.size() == 0 ? null : result;
            NativeImage image = contents.getOriginalImage();
            Data other = variants == null ? null : dynamic ? variants.procedural() : variants.dynamic();
            byte[] alpha = other == null ? new byte[Math.multiplyExact(image.getWidth(), image.getHeight())] : other.alpha;
            if (other == null) {
                for (int i = 0; i < alpha.length; i++) alpha[i] = (byte) (pixel(image, i % image.getWidth(), i / image.getWidth()) >>> 24);
            }
            if (dynamic) {
                MaterialPalette material = materialPalette(image);
                result = new Data(contents, material.tones(), alpha, color -> material.indices().get(color & 0xFFFFFF));
            } else {
                Family family = source.musavacca$family();
                Histogram range = family == null ? histogram(image) : family.histogram();
                int[] lookup = range.lookup();
                result = new Data(contents, range.tones(), alpha, color -> lookup[gray(color)]);
            }
            source.musavacca$tints(dynamic ? new Variants(other, result) : new Variants(result, other));
            return result.tones.size() == 0 ? null : result;
        }
    }

    @Nullable
    public static TextureAtlasSprite sprite(TextureAtlasSprite source, Data data, int[] colors) {
        if (!RenderSystem.isOnRenderThread() || colors.length != data.tones.size()) return null;
        TextureKey key = new TextureKey(data, colors);
        Generated sprite = TEXTURES.get(key);
        if (sprite == null) {
            sprite = new Generated(source, data, colors);
            TEXTURES.put(new TextureKey(data, sprite.colors), sprite);
        }
        sprite.update();
        return sprite;
    }

    @Nullable
    public static TextureAtlasSprite preview(TextureAtlasSprite source, int color, Settings settings) {
        if (!RenderSystem.isOnRenderThread() || !MusavaccaTints.hasTint(color)) return null;
        Data data = data(source, settings.dynamic());
        if (data == null) return null;
        int[] colors = palette(color, settings, data.tones());
        if (colors.length != data.tones.size()) return null;
        Generated sprite = PREVIEWS.computeIfAbsent(data, key -> new Generated(source, key, colors));
        if (!Arrays.equals(sprite.colors, colors)) {
            sprite.colors = colors.clone();
            sprite.draw(animationTime());
        } else sprite.update();
        return sprite;
    }

    public static void touch(TextureAtlasSprite sprite) {
        if (sprite instanceof Generated generated) generated.update();
    }

    public static long revision() { return revision; }

    public static void reset() {
        Minecraft.getInstance().execute(() -> {
            PREVIEWS.values().forEach(Generated::close);
            PREVIEWS.clear();
            TEXTURES.values().forEach(Generated::close);
            TEXTURES.clear();
            palettes = new PaletteCache();
            DirectRenderTypes.clear();
            BlockTint.clearCaches();
            revision++;
        });
    }

    private static long animationTime() {
        var level = Minecraft.getInstance().level;
        return level == null ? (System.nanoTime() - START) / 50_000_000L : level.getGameTime();
    }

    private record TextureKey(Data data, int[] colors) {
        @Override public int hashCode() { return 31 * System.identityHashCode(data) + Arrays.hashCode(colors); }
        @Override public boolean equals(Object other) {
            return other instanceof TextureKey key && data == key.data && Arrays.equals(colors, key.colors);
        }
    }

    private static final class Generated extends TextureAtlasSprite {
        private final Data data;
        private final DynamicTexture texture;
        private int[] colors;
        private long checked, displayed;

        private Generated(TextureAtlasSprite source, Data data, int[] colors) {
            super(
                    //? if >=1.21.11 {
                    /*Identifier.fromNamespaceAndPath("musavacca", "generated/tint/texture/" + nextId++),
                    *///?} else {
                    ResourceLocation.fromNamespaceAndPath("musavacca", "generated/tint/texture/" + nextId++),
                    //?}
                    source.contents(), source.contents().width(), source.contents().height(), 0, 0
                    //? if >=1.21.11 {
                    /*, 0
                    *///?}
            );
            this.data = data;
            this.colors = colors.clone();
            checked = animationTime();
            displayed = data.animation == null ? 0 : data.animation.token(checked);
            NativeImage image = new NativeImage(data.source.width(), data.source.height(), true);
            //? if <1.21.5 {
            /*int previous = GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
            *///?}
            DynamicTexture created = null;
            try {
                data.draw(image, this.colors, checked);
                //? if >=1.21.5 {
                created = new DynamicTexture(atlasLocation()::toString, image);
                //?} else {
                /*created = new DynamicTexture(image);
                *///?}
                Minecraft.getInstance().getTextureManager().register(atlasLocation(), created);
                texture = created;
            } catch (RuntimeException | Error failure) {
                if (created == null) image.close();
                else created.close();
                throw failure;
            } finally {
                //? if <1.21.5 {
                /*RenderSystem.bindTexture(previous);
                *///?}
            }
        }

        private void update() {
            if (data.animation == null) return;
            long age = animationTime();
            if (checked == age) return;
            checked = age;
            if (displayed != data.animation.token(age)) draw(age);
        }

        private void draw(long age) {
            data.draw(texture.getPixels(), colors, age);
            //? if <1.21.5 {
            /*int previous = GlStateManager._getInteger(GL11.GL_TEXTURE_BINDING_2D);
            try {
            *///?}
                texture.upload();
            //? if <1.21.5 {
            /*} finally {
                RenderSystem.bindTexture(previous);
            }
            *///?}
            checked = age;
            displayed = data.animation == null ? 0 : data.animation.token(age);
        }

        public void close() {
            Minecraft.getInstance().getTextureManager().release(atlasLocation());
        }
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

    public static final class Family {
        private Family parent = this;
        private final List<SpriteContents> sources = new ArrayList<>();
        private Histogram range;

        private Family(SpriteContents source) { sources.add(source); }

        private Family root() {
            Family family = this;
            while (family.parent != family) family = family.parent;
            return family;
        }

        private void merge(Family other) {
            Family first = root(), second = other.root();
            if (first == second) return;
            second.parent = first;
            first.sources.addAll(second.sources);
            second.sources.clear();
        }

        private Histogram histogram() {
            Family root = root();
            synchronized (root) {
                if (root.range == null) {
                    root.range = new Histogram();
                    for (SpriteContents source : root.sources) root.range.merge(SpriteTint.histogram(source.getOriginalImage()));
                }
                return root.range;
            }
        }
    }

    static void groupFrames(List<SpriteContents> sprites, ResourceManager resources) {
        Map<
                //? if >=1.21.11 {
                /*Identifier,
                *///?} else {
                ResourceLocation,
                //?}
                Family> families = new HashMap<>();
        for (SpriteContents sprite : sprites) {
            Family family = new Family(sprite);
            families.put(sprite.name(), family);
            ((Source) sprite).musavacca$family(family);
        }
        for (var entry : resources.listResources("particles", id -> id.getPath().endsWith(".json")).entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                var textures = GsonHelper.parse(reader).getAsJsonArray("textures");
                if (textures == null) continue;
                Family first = null;
                for (JsonElement texture : textures) {
                    var id =
                            //? if >=1.21.11 {
                            /*Identifier.parse(GsonHelper.convertToString(texture, "texture"));
                            *///?} else {
                            ResourceLocation.parse(GsonHelper.convertToString(texture, "texture"));
                            //?}
                    Family family = families.get(id);
                    if (family == null) continue;
                    if (first == null) first = family;
                    else first.merge(family);
                }
            } catch (IOException | RuntimeException exception) {
                LogUtils.getLogger().warn("Skipping particle frame grouping for {}", entry.getKey(), exception);
            }
        }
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
        int layerCount = Math.min(histogram.size(), MAX_TONES);
        if (histogram.size() <= MAX_TONES) {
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
        while (clusters.size() < MAX_TONES) {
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

    private static int gray(int argb) {
        return (54 * ((argb >>> 16) & 255) + 183 * ((argb >>> 8) & 255) + 19 * (argb & 255) + 128) >> 8;
    }

    private static final class Histogram {
        private final long[] counts = new long[256];
        private Tones tones;
        private int[] lookup;

        private void merge(Histogram other) {
            for (int i = 0; i < counts.length; i++) counts[i] += other.counts[i];
        }

        private Tones tones() {
            if (tones != null) return tones;
            List<Integer> values = new ArrayList<>();
            for (int gray = 255; gray >= 0; gray--) if (counts[gray] != 0) values.add(gray);
            if (values.size() > MAX_TONES) {
                int max = values.getFirst(), min = values.getLast();
                long[] weights = new long[MAX_TONES], sums = new long[MAX_TONES];
                for (int gray : values) {
                    int bucket = Math.round((max - gray) * (MAX_TONES - 1.0F) / (max - min));
                    weights[bucket] += counts[gray];
                    sums[bucket] += counts[gray] * gray;
                }
                values.clear();
                for (int i = 0; i < MAX_TONES; i++) {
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

    public interface Source {
        SpriteContents musavacca$mask(
                //? if >=1.21.11 {
                /*Identifier id,
                *///?} else {
                ResourceLocation id,
                //?}
                NativeImage image);
        @Nullable Variants musavacca$tints();
        void musavacca$tints(Variants variants);
        @Nullable Family musavacca$family();
        void musavacca$family(Family family);
        Optional<AnimationMetadataSection> musavacca$animation();
    }
}
