package space.anatomyuniverse.musavacca.block.entity.renderer;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.ImbuedBlock;
import space.anatomyuniverse.musavacca.block.custom.ImbuedShape;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalDoorBlock;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalTrapdoorBlock;
import space.anatomyuniverse.musavacca.block.custom.VocoPostBlock;
import space.anatomyuniverse.musavacca.block.custom.VocoTableBlock;
import space.anatomyuniverse.musavacca.block.custom.logic.PearlFlameConversion;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic.ReceptorPosition;
import space.anatomyuniverse.musavacca.tint.BlockTintData;
import space.anatomyuniverse.musavacca.tint.DynamicPearlTintSource;
import net.minecraft.world.phys.Vec3;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;
import space.anatomyuniverse.musavacca.tint.PearlTintProfiles;
import space.anatomyuniverse.musavacca.tint.PearlTintProfiles.Settings;
import space.anatomyuniverse.musavacca.tint.SpriteTintLayers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;

//? if >=26.1 {
/*import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.level.BlockAndTintGetter;
//?}
//? if >=1.21.11 {
/*import net.minecraft.client.model.geom.builders.UVPair;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import org.joml.Vector3f;
*///?}

public final class LayeredBlockTint {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int ALL_FACES = (1 << DIRECTIONS.length) - 1;
    private static final Map<BakedQuad, BakedQuad[][]> QUADS = new WeakHashMap<>();
    private static final Cache<List<BakedQuad>, Map<DynamicPearlTintSource.Texture, Double>> MATERIALS =
            CacheBuilder.newBuilder().maximumSize(256).build();

    public static void clearCaches() {
        synchronized (QUADS) { QUADS.clear(); }
        MATERIALS.invalidateAll();
        SpriteTintLayers.clearPalettes();
    }

    private static final Predicate<TextureAtlasSprite> PORTAL = sprite -> isPortal(sprite.contents());
    private static final Predicate<TextureAtlasSprite> FIRE = sprite -> isPearlFire(sprite.contents());
    private static final Predicate<TextureAtlasSprite> FLAME = sprite -> isFlame(sprite.contents());
    private static final Predicate<TextureAtlasSprite> ALL = sprite -> true;

    private enum Geometry { MODEL, COPIED_MATERIAL }

    private final int color;
    private final Settings settings;
    private final Predicate<TextureAtlasSprite> filter;
    private final Geometry geometry;
    @Nullable private final int[] cornerColors;
    @Nullable private DynamicPearlTintSource.Palette materialPalette;
    private int hiddenFaces;
    private int opaqueFaces;

    private LayeredBlockTint(int color, Settings settings, Predicate<TextureAtlasSprite> filter,
                             Geometry geometry, @Nullable int[] cornerColors) {
        this.color = color;
        this.settings = Objects.requireNonNull(settings);
        this.filter = Objects.requireNonNull(filter);
        this.geometry = geometry;
        this.cornerColors = cornerColors;
    }

    @Nullable
    private static LayeredBlockTint of(int hex, Settings settings, Predicate<TextureAtlasSprite> filter) {
        return MusavaccaTints.hasTint(hex) ? new LayeredBlockTint(hex, settings, filter, Geometry.MODEL, null) : null;
    }

    public static boolean isPortal(SpriteContents sprite) {
        return sprite.name().getNamespace().equals(MusaCore.MOD_ID) && switch (sprite.name().getPath()) {
            case "block/pearl_portal", "block/pearl_portal/pearl_portal" -> true;
            default -> false;
        };
    }

    public static boolean isPearlFire(SpriteContents sprite) {
        return sprite.name().getNamespace().equals(MusaCore.MOD_ID) && switch (sprite.name().getPath()) {
            case "block/pearl_fire_0", "block/pearl_fire_1" -> true;
            default -> false;
        };
    }

    public static boolean isFlame(SpriteContents sprite) {
        return sprite.name().getPath().contains("_fire");
    }

    public static boolean isPortalCarrier(BlockState state) {
        return state.is(ModBlocks.VOCO_POST.get()) || state.is(ModBlocks.VOCO_TABLE.get())
                || state.is(ModBlocks.MUSAVACCA_DOOR.get()) || state.is(ModBlocks.MUSAVACCA_TRAPDOOR.get());
    }

    public static boolean hasPortalOverlay(BlockState state) {
        if (state.is(ModBlocks.MUSAVACCA_DOOR.get()))
            return state.getValue(MusavaccaPortalDoorBlock.LIT_PORTAL) || state.getValue(MusavaccaPortalDoorBlock.PORTAL);
        if (state.is(ModBlocks.MUSAVACCA_TRAPDOOR.get()))
            return state.getValue(MusavaccaPortalTrapdoorBlock.LIT_PORTAL) || state.getValue(MusavaccaPortalTrapdoorBlock.PORTAL);
        if (state.is(ModBlocks.VOCO_POST.get())) return state.getValue(VocoPostBlock.PORTAL);
        if (!state.is(ModBlocks.VOCO_TABLE.get())) return false;
        for (var property : VocoTableBlock.RECEPTOR_PORTALS) {
            if (state.getValue(property)) return true;
        }
        return false;
    }

    @Nullable
    public static LayeredBlockTint forImbued(int hex) {
        return MusavaccaTints.hasTint(hex)
                ? new LayeredBlockTint(hex, PearlTintProfiles.IMBUED_BLOCK, ALL, Geometry.COPIED_MATERIAL, null) : null;
    }

    private static boolean opaque(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        if (!state.canOcclude()) return false;
        //? if >=1.21.2 {
        return state.isSolidRender();
        //?} else {
        /*return state.isSolidRender(level, pos);
        *///?}
    }

    public static LayeredBlockTint forImbuedWorld(BlockAndTintGetter level, BlockPos pos, BlockState material, int hex) {
        var tint = new LayeredBlockTint(hex, PearlTintProfiles.IMBUED_BLOCK, ALL, Geometry.COPIED_MATERIAL, null);
        if (!ImbuedBlock.fullMaterial(material, level, pos) || material.hasOffsetFunction()) return tint;
        boolean opaque = opaque(material, level, pos);
        for (Direction side : DIRECTIONS) {
            BlockPos neighbor = pos.relative(side);
            BlockState state = level.getBlockState(neighbor);
            boolean sameAppearance = false;
            if (state.is(ModBlocks.IMBUED_BLOCK.get()) || state.getBlock() instanceof ImbuedShape) {
                BlockTintData data = level.getModelData(neighbor).get(BlockTintData.PROPERTY);
                if (data == null || data.material() == null) continue;
                state = data.material();
                sameAppearance = state == material && data.hex() == hex;
            }
            if (!ImbuedBlock.fullMaterial(state, level, neighbor) || state.hasOffsetFunction()) continue;
            int bit = 1 << side.ordinal();
            if (opaque && opaque(state, level, neighbor)) {
                tint.hiddenFaces |= bit;
                tint.opaqueFaces |= bit;
            } else if (sameAppearance && material.skipRendering(state, side)) {
                tint.hiddenFaces |= bit;
            }
        }
        return tint;
    }

    public boolean imbued() { return geometry == Geometry.COPIED_MATERIAL; }
    public boolean replacesMaterialColor() { return imbued() && MusavaccaTints.hasTint(color); }
    boolean needsPreparation() {
        return enclosed() || analyzesMaterial();
    }

    private boolean analyzesMaterial() {
        return settings.dynamic() && cornerColors == null && MusavaccaTints.hasTint(color);
    }

    private boolean enclosed() {
        return hiddenFaces == ALL_FACES;
    }

    private boolean hidden(BakedQuad quad) {
        if (hiddenFaces == 0) return false;
        //? if >=1.21.5 {
        Direction side = quad.direction();
        //?} else {
        /*Direction side = quad.getDirection();
        *///?}
        if ((hiddenFaces & (1 << side.ordinal())) == 0) return false;
        int axis = switch (side.getAxis()) { case X -> 0; case Y -> 1; case Z -> 2; };
        float plane = switch (side) { case EAST, UP, SOUTH -> 1.0F; default -> 0.0F; };
        return withinBlock(quad, axis, plane);
    }

    private static boolean withinBlock(BakedQuad quad, int axis, float plane) {
        //? if >=1.21.11 {
        /*for (int i = 0; i < 4; i++) {
            var p = quad.position(i);
            if (!withinBlock(p.x(), p.y(), p.z(), axis, plane)) return false;
        }
        *///?} else {
        //? if >=1.21.5 {
        int[] vertices = quad.vertices();
        //?} else {
        /*int[] vertices = quad.getVertices();
        *///?}
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            int offset = i * stride;
            if (!withinBlock(Float.intBitsToFloat(vertices[offset]), Float.intBitsToFloat(vertices[offset + 1]),
                    Float.intBitsToFloat(vertices[offset + 2]), axis, plane)) return false;
        }
        //?}
        return true;
    }

    private static boolean withinBlock(float x, float y, float z, int axis, float plane) {
        if (!(x >= 0 && x <= 1 && y >= 0 && y <= 1 && z >= 0 && z <= 1)) return false;
        return axis < 0 || Math.abs((axis == 0 ? x : axis == 1 ? y : z) - plane) <= 0.00001F;
    }

    @Nullable
    public static LayeredBlockTint forBlock(BlockState state, int hex, List<Integer> corners) {
        if (state.is(ModBlocks.VOCO_TABLE.get()) && hasPortalOverlay(state)) {
            int[] colors = new int[ReceptorPosition.COUNT];
            for (var receptor : ReceptorPosition.values()) {
                colors[receptor.id()] = state.getValue(VocoTableBlock.portalProperty(receptor))
                        ? MusavaccaTints.multiColor(corners, receptor.id()) : MusavaccaTints.NO_TINT;
            }
            return new LayeredBlockTint(hex, PearlTintProfiles.PORTAL_BLOCK, PORTAL, Geometry.MODEL, colors);
        }
        if (isPortalCarrier(state)) {
            return hasPortalOverlay(state)
                    ? new LayeredBlockTint(hex, PearlTintProfiles.PORTAL_BLOCK, PORTAL, Geometry.MODEL, null) : null;
        }
        if (state.is(ModBlocks.PEARL_PORTAL.get()))
            return new LayeredBlockTint(hex, PearlTintProfiles.PORTAL_BLOCK, PORTAL, Geometry.MODEL, null);
        if (state.is(ModBlocks.PEARL_FIRE.get()))
            return new LayeredBlockTint(hex, PearlTintProfiles.FIRE_BLOCK, FIRE, Geometry.MODEL, null);
        return PearlFlameConversion.value(state, "lit") ? of(hex, PearlTintProfiles.forFlame(state), FLAME) : null;
    }

    private static TextureAtlasSprite sprite(BakedQuad quad) {
        //? if >=26.1 {
        /*return quad.materialInfo().sprite();
        *///?} else if >=1.21.5 {
        return quad.sprite();
        //?} else {
        /*return quad.getSprite();
        *///?}
    }

    private int color(BakedQuad quad) {
        if (cornerColors == null) return color;
        float x = 0.0F, z = 0.0F;
        //? if >=1.21.11 {
        /*for (int i = 0; i < 4; i++) {
            var position = quad.position(i);
            x += position.x();
            z += position.z();
        }
        *///?} else {
        //? if >=1.21.5 {
        int[] vertices = quad.vertices();
        //?} else {
        /*int[] vertices = quad.getVertices();
        *///?}
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            x += Float.intBitsToFloat(vertices[i * stride]);
            z += Float.intBitsToFloat(vertices[i * stride + 2]);
        }
        //?}
        var receptor = z < 2.0F
                ? (x >= 2.0F ? ReceptorPosition.NORTH_EAST : ReceptorPosition.NORTH_WEST)
                : (x >= 2.0F ? ReceptorPosition.SOUTH_EAST : ReceptorPosition.SOUTH_WEST);
        return cornerColors[receptor.id()];
    }

    private static BakedQuad[] layers(BakedQuad quad, TextureAtlasSprite[] sprites, boolean dynamic) {
        synchronized (QUADS) {
            BakedQuad[][] variants = QUADS.computeIfAbsent(quad, key -> new BakedQuad[2][]);
            int index = dynamic ? 1 : 0;
            if (variants[index] != null) return variants[index];
            BakedQuad[] result = new BakedQuad[sprites.length];
            TextureAtlasSprite sprite = sprite(quad);
            for (int i = 0; i < sprites.length; i++) {
                if (sprites[i] != null) result[i] = remap(quad, sprite, sprites[i]);
            }
            return variants[index] = result;
        }
    }

    public <T> boolean prepareMaterial(Iterable<T> parts, BiFunction<T, Direction, List<BakedQuad>> quads) {
        if (!needsPreparation()) return true;
        List<BakedQuad> all = new ArrayList<>();
        for (T part : parts) {
            for (Direction side : DIRECTIONS) all.addAll(quads.apply(part, side));
            all.addAll(quads.apply(part, null));
        }
        if (enclosed() && fullyHidden(all)) return false;
        if (!analyzesMaterial()) return true;
        if (!imbued()) all.removeIf(quad -> !filter.test(sprite(quad)));
        var faces = MATERIALS.asMap().computeIfAbsent(all, LayeredBlockTint::textureWeights);
        materialPalette = SpriteTintLayers.materialPalette(color, faces);
        return true;
    }

    private boolean fullyHidden(List<BakedQuad> quads) {
        for (BakedQuad quad : quads) {
            if (opaqueFaces == ALL_FACES ? !withinBlock(quad, -1, 0) : !hidden(quad)) return false;
        }
        return true;
    }

    private static Map<DynamicPearlTintSource.Texture, Double> textureWeights(List<BakedQuad> quads) {
        Map<DynamicPearlTintSource.Texture, Double> weights = new HashMap<>();
        for (BakedQuad quad : quads) {
            var layers = SpriteTintLayers.layers(sprite(quad), true);
            if (layers == null || layers.tones().texture() == null) continue;
            double area = area(quad);
            if (area > 0.0 && Double.isFinite(area)) weights.merge(layers.tones().texture(), area, Double::sum);
        }
        return Map.copyOf(weights);
    }

    private static double area(BakedQuad quad) {
        double[][] p = new double[4][3];
        //? if >=1.21.11 {
        /*for (int i = 0; i < 4; i++) {
            var position = quad.position(i);
            p[i][0] = position.x(); p[i][1] = position.y(); p[i][2] = position.z();
        }
        *///?} else {
        //? if >=1.21.5 {
        int[] vertices = quad.vertices();
        //?} else {
        /*int[] vertices = quad.getVertices();
        *///?}
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            for (int axis = 0; axis < 3; axis++) p[i][axis] = Float.intBitsToFloat(vertices[i * stride + axis]);
        }
        //?}
        return triangleArea(p[0], p[1], p[2]) + triangleArea(p[0], p[2], p[3]);
    }

    private static double triangleArea(double[] a, double[] b, double[] c) {
        double x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2];
        double u = c[0] - a[0], v = c[1] - a[1], w = c[2] - a[2];
        double cx = y * w - z * v, cy = z * u - x * w, cz = x * v - y * u;
        return 0.5 * Math.sqrt(cx * cx + cy * cy + cz * cz);
    }

    private int[] palette(int color, SpriteTintLayers.Tones tones) {
        return settings.dynamic() && materialPalette != null ? materialPalette.colors(tones.texture())
                : SpriteTintLayers.palette(color, settings, tones);
    }

    public void emit(BakedQuad quad, BiConsumer<BakedQuad, Integer> output) {
        if (hidden(quad)) return;
        emitVisible(quad, output);
    }

    private void emitVisible(BakedQuad quad, BiConsumer<BakedQuad, Integer> output) {
        TextureAtlasSprite sprite = sprite(quad);
        if (!filter.test(sprite)) {
            output.accept(quad, MusavaccaTints.NO_TINT);
            return;
        }
        int color = color(quad);
        boolean dynamic = settings.dynamic();
        var data = MusavaccaTints.hasTint(color) ? SpriteTintLayers.layers(sprite, dynamic) : null;
        if (data == null || data.sprites() == null) {
            output.accept(quad, MusavaccaTints.NO_TINT);
            return;
        }
        int[] colors = palette(color, data.tones());
        if (colors == null || colors.length == 0) {
            output.accept(quad, MusavaccaTints.NO_TINT);
            return;
        }
        BakedQuad[] layers = layers(quad, data.sprites(), dynamic);
        boolean emitted = false;
        for (int i = 0; i < layers.length; i++) {
            if (layers[i] == null) continue;
            output.accept(layers[i], colors[i]);
            emitted = true;
        }
        if (!emitted) output.accept(quad, MusavaccaTints.NO_TINT);
    }

    public static BakedQuad itemTintIndex(BakedQuad quad, int index) {
        //? if >=1.21.11 {
        /*return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                //? if >=26.1 {
                /^quad.direction(), itemMaterial(quad.materialInfo(), index), quad.bakedNormals(), quad.bakedColors());
                ^///?} else {
                index, quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission(),
                quad.bakedNormals(), quad.bakedColors(), quad.hasAmbientOcclusion());
                //?}
        *///?} else if >=1.21.5 {
        return new BakedQuad(quad.vertices(), index, quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission(), quad.hasAmbientOcclusion());
        //?} else if >=1.21.3 {
        /*return new BakedQuad(quad.getVertices(), index, quad.getDirection(), quad.getSprite(), quad.isShade(), quad.getLightEmission(), quad.hasAmbientOcclusion());
        *///?} else {
        /*return new BakedQuad(quad.getVertices(), index, quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
        *///?}
    }

    //? if >=26.1 {
    /*private static BakedQuad.MaterialInfo itemMaterial(BakedQuad.MaterialInfo info, int index) {
        return new BakedQuad.MaterialInfo(info.sprite(), info.layer(), info.itemRenderType(),
                //? if >=26.3 {
                /^info.itemGlintRenderType(), info.itemGlintSpecialRenderType(), index, info.shadeDirectionOverride(),
                ^///?} else {
                index, info.shade(),
                //?}
                info.lightEmission(), info.ambientOcclusion());
    }
    *///?}

    private static float remap(float value, float from0, float from1, float to0, float to1) {
        return to0 + (value - from0) / (from1 - from0) * (to1 - to0);
    }

    private static float u(float value, TextureAtlasSprite from, TextureAtlasSprite to) {
        return remap(value, from.getU0(), from.getU1(), to.getU0(), to.getU1());
    }

    private static float v(float value, TextureAtlasSprite from, TextureAtlasSprite to) {
        return remap(value, from.getV0(), from.getV1(), to.getV0(), to.getV1());
    }

    //? if >=1.21.11 {
    /*private static long uv(long value, TextureAtlasSprite from, TextureAtlasSprite to) {
        return UVPair.pack(u(UVPair.unpackU(value), from, to), v(UVPair.unpackV(value), from, to));
    }
    *///?}

    private static BakedQuad remap(BakedQuad quad, TextureAtlasSprite from, TextureAtlasSprite to) {
        //? if >=1.21.11 {
        /*return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                uv(quad.packedUV0(), from, to), uv(quad.packedUV1(), from, to),
                uv(quad.packedUV2(), from, to), uv(quad.packedUV3(), from, to),
                //? if >=26.1 {
                /^quad.direction(), material(quad.materialInfo(), to), quad.bakedNormals(), quad.bakedColors());
                ^///?} else {
                quad.tintIndex(), quad.direction(), to, quad.shade(), quad.lightEmission(),
                quad.bakedNormals(), quad.bakedColors(), quad.hasAmbientOcclusion());
                //?}
        *///?} else {
        //? if >=1.21.5 {
        int[] vertices = quad.vertices().clone();
        //?} else {
        /*int[] vertices = quad.getVertices().clone();
        *///?}
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            int offset = i * stride + 4;
            vertices[offset] = Float.floatToRawIntBits(u(Float.intBitsToFloat(vertices[offset]), from, to));
            vertices[offset + 1] = Float.floatToRawIntBits(v(Float.intBitsToFloat(vertices[offset + 1]), from, to));
        }
        //? if >=1.21.5 {
        return new BakedQuad(vertices, quad.tintIndex(), quad.direction(), to, quad.shade(), quad.lightEmission(), quad.hasAmbientOcclusion());
        //?} else if >=1.21.3 {
        /*return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), to, quad.isShade(), quad.getLightEmission(), quad.hasAmbientOcclusion());
        *///?} else {
        /*return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), to, quad.isShade(), quad.hasAmbientOcclusion());
        *///?}
        //?}
    }

    //? if >=26.1 {
    /*private static BakedQuad.MaterialInfo material(BakedQuad.MaterialInfo info, TextureAtlasSprite sprite) {
        return new BakedQuad.MaterialInfo(sprite,
                info.layer() == ChunkSectionLayer.SOLID ? ChunkSectionLayer.CUTOUT : info.layer(),
                info.itemRenderType(),
                //? if >=26.3 {
                /^info.itemGlintRenderType(), info.itemGlintSpecialRenderType(),
                info.tintIndex(), info.shadeDirectionOverride(),
                ^///?} else {
                info.tintIndex(), info.shade(),
                //?}
                info.lightEmission(), info.ambientOcclusion());
    }

    *///?}

    public static int tintIndex(BakedQuad quad) {
        //? if >=26.1 {
        /*return quad.materialInfo().tintIndex();
        *///?} else if >=1.21.5 {
        return quad.tintIndex();
        //?} else {
        /*return quad.getTintIndex();
        *///?}
    }

    public static int multiply(int original, int tint) {
        if (tint == MusavaccaTints.NO_TINT) return original;
        return (original & 0xFF000000)
                | ((((original >>> 16) & 255) * ((tint >>> 16) & 255) / 255) << 16)
                | ((((original >>> 8) & 255) * ((tint >>> 8) & 255) / 255) << 8)
                | ((original & 255) * (tint & 255) / 255);
    }

    public static BakedQuad bake(BakedQuad quad, int color, boolean replace, boolean clearTint, Vec3 translation) {
        int index = clearTint ? -1 : tintIndex(quad);
        if (color == MusavaccaTints.NO_TINT && index == tintIndex(quad) && translation.equals(Vec3.ZERO)) return quad;
        //? if >=1.21.11 {
        /*BakedColors colors = color == MusavaccaTints.NO_TINT ? quad.bakedColors()
                : replace ? BakedColors.of(0xFF000000 | color)
                : BakedColors.of(multiply(quad.bakedColors().color(0), color), multiply(quad.bakedColors().color(1), color),
                        multiply(quad.bakedColors().color(2), color), multiply(quad.bakedColors().color(3), color));
        return new BakedQuad(
                new Vector3f(quad.position0()).add((float) translation.x, (float) translation.y, (float) translation.z),
                new Vector3f(quad.position1()).add((float) translation.x, (float) translation.y, (float) translation.z),
                new Vector3f(quad.position2()).add((float) translation.x, (float) translation.y, (float) translation.z),
                new Vector3f(quad.position3()).add((float) translation.x, (float) translation.y, (float) translation.z),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                //? if >=26.1 {
                /^quad.direction(), itemMaterial(quad.materialInfo(), index), quad.bakedNormals(), colors);
                ^///?} else {
                index, quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission(),
                quad.bakedNormals(), colors, quad.hasAmbientOcclusion());
                //?}
        *///?} else {
        //? if >=1.21.5 {
        int[] vertices = quad.vertices().clone();
        //?} else {
        /*int[] vertices = quad.getVertices().clone();
        *///?}
        int stride = vertices.length / 4;
        for (int i = 0; i < 4; i++) {
            int offset = i * stride;
            vertices[offset] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset]) + (float) translation.x);
            vertices[offset + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset + 1]) + (float) translation.y);
            vertices[offset + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset + 2]) + (float) translation.z);
            if (color != MusavaccaTints.NO_TINT) {
                int argb = replace ? 0xFF000000 | color : multiply(swapRedBlue(vertices[offset + 3]), color);
                vertices[offset + 3] = swapRedBlue(argb);
            }
        }
        //? if >=1.21.5 {
        return new BakedQuad(vertices, index, quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission(), quad.hasAmbientOcclusion());
        //?} else if >=1.21.3 {
        /*return new BakedQuad(vertices, index, quad.getDirection(), quad.getSprite(), quad.isShade(), quad.getLightEmission(), quad.hasAmbientOcclusion());
        *///?} else {
        /*return new BakedQuad(vertices, index, quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
        *///?}
        //?}
    }

    //? if <1.21.11 {
    private static int swapRedBlue(int color) {
        return (color & 0xFF00FF00) | ((color >>> 16) & 255) | ((color & 255) << 16);
    }
    //?}
}
