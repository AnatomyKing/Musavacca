package space.anatomyuniverse.musavacca.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import space.anatomyuniverse.musavacca.block.custom.logic.PearlFlameConversion;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.ImbuedBlock;
import space.anatomyuniverse.musavacca.block.custom.ImbuedShape;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalDoorBlock;
import space.anatomyuniverse.musavacca.block.custom.PearlCopycatBlock;
import space.anatomyuniverse.musavacca.block.entity.renderer.LayeredBlockTint;
import space.anatomyuniverse.musavacca.tint.BlockTintData;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

//? if >=1.21.5 {
import net.minecraft.util.TriState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
//?} else {
/*import net.minecraft.client.resources.model.BakedModel;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.util.TriState;
*///?}
//? if <1.21.4 {
/*import net.neoforged.neoforge.client.model.BakedModelWrapper;
*///?} else if <1.21.5 {
/*import net.minecraft.client.resources.model.DelegateBakedModel;
*///?}
//? if >=26.1 {
/*import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.level.BlockAndTintGetter;
//?}
//? if >=1.21.5 <26.1 {
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
//?}
//? if >=1.21.6 <26.1 {
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//?} else if <1.21.6 {
/*import net.minecraft.client.renderer.RenderType;
*///?}

//? if >=1.21.5 {
public final class LayeredBlockModel extends DelegateBlockStateModel {
//?} else if >=1.21.4 {
/*public final class LayeredBlockModel extends DelegateBakedModel {
*///?} else {
/*public final class LayeredBlockModel extends BakedModelWrapper<BakedModel> {
*///?}
    private static final Direction[] DIRECTIONS = Direction.values();
    private final BlockState state;
    //? if >=1.21.5 {
    private final Function<BlockState, BlockStateModel> models;

    public LayeredBlockModel(BlockState state, BlockStateModel original, Function<BlockState, BlockStateModel> models) {
    //?} else {
    /*private static final ModelProperty<List<Part>> PARTS = new ModelProperty<>();
    private final Function<BlockState, BakedModel> models;

    public LayeredBlockModel(BlockState state, BakedModel original, Function<BlockState, BakedModel> models) {
    *///?}
        super(original);
        this.state = state;
        this.models = models;
    }

    public static boolean applies(BlockState state) {
        return state.getBlock() instanceof PearlCopycatBlock || LayeredBlockTint.isPortalCarrier(state)
                || state.is(ModBlocks.PEARL_PORTAL.get()) || state.is(ModBlocks.PEARL_FIRE.get());
    }

    private static boolean imbued(BlockState state) {
        return state.getBlock() instanceof ImbuedBlock || state.getBlock() instanceof ImbuedShape;
    }

    private static BlockState material(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state, BlockTintData data) {
        if (!(state.getBlock() instanceof PearlCopycatBlock copycat)) return state;
        BlockState source = copycat.resolveOriginalState(data.material() == null ? copycat.fallbackState(state) : data.material(), state);
        if (level != null && state.is(ModBlocks.PEARL_CAMPFIRE.get()) && (source.is(Blocks.CAMPFIRE) || source.is(Blocks.SOUL_CAMPFIRE))) {
            source = PearlFlameConversion.withFlag(source, "signal_fire", level.getBlockState(pos.below()).is(Blocks.HAY_BLOCK));
        }
        return source;
    }

    private static BlockTintData data(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (state.is(ModBlocks.MUSAVACCA_DOOR.get()) && state.getValue(MusavaccaPortalDoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            if (!level.getBlockState(pos).is(state.getBlock())) return BlockTintData.EMPTY;
        }
        BlockTintData data = level.getModelData(pos).get(BlockTintData.PROPERTY);
        return data == null ? BlockTintData.EMPTY : data;
    }

    @Nullable
    private static LayeredBlockTint tint(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state,
                                         BlockState material, BlockTintData data) {
        if (imbued(state)) return level == null ? LayeredBlockTint.forImbued(data.hex())
                : LayeredBlockTint.forImbuedWorld(level, pos, material, data.hex());
        return LayeredBlockTint.forBlock(material, data.hex(), data.corners());
    }

    private static Vec3 offset(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state, boolean copied, Vec3 translation) {
        if (!copied || !state.hasOffsetFunction()) return translation;
        //? if >=1.21.2 {
        return translation.add(state.getOffset(pos));
        //?} else {
        /*return level == null ? translation : translation.add(state.getOffset(level, pos));
        *///?}
    }

    private static List<List<BakedQuad>> faces() {
        List<List<BakedQuad>> result = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) result.add(new ArrayList<>());
        return result;
    }

    private static List<List<BakedQuad>> freeze(List<List<BakedQuad>> faces) {
        return faces.stream().map(List::copyOf).toList();
    }

    private static boolean empty(List<List<BakedQuad>> faces) {
        return faces.stream().allMatch(List::isEmpty);
    }

    private static void transform(List<BakedQuad> source, @Nullable LayeredBlockTint tint,
                                  @Nullable BlockAndTintGetter level, BlockPos pos, BlockState material,
                                  boolean copied, Vec3 translation, BiConsumer<BakedQuad, Boolean> output) {
        for (BakedQuad quad : source) {
            BiConsumer<BakedQuad, Integer> emit = (face, color) -> {
                boolean layered = color != MusavaccaTints.NO_TINT;
                boolean replace = layered && tint != null && tint.replacesMaterialColor();
                int index = LayeredBlockTint.tintIndex(face);
                boolean sourceTint = copied && index >= 0;
                int baked = color;
                if (sourceTint && !replace) {
                    //? if >=26.1 {
                    /*var provider = Minecraft.getInstance().getBlockColors().getTintSource(material, index);
                    int original = provider == null ? -1 : level == null ? provider.color(material)
                            : provider.colorInWorld(material, level, pos);
                    *///?} else {
                    int original = Minecraft.getInstance().getBlockColors().getColor(material, level, pos, index);
                    //?}
                    baked = LayeredBlockTint.multiply(0xFF000000 | original, color) & 0xFFFFFF;
                }
                output.accept(LayeredBlockTint.bake(face, baked, replace, sourceTint || replace, translation), layered);
            };
            if (tint == null) emit.accept(quad, MusavaccaTints.NO_TINT);
            else tint.emit(quad, emit);
        }
    }

    //? if >=1.21.5 {
    @Override
    public void collectParts(RandomSource random,
            //? if >=26.1 {
            /*List<BlockStateModelPart> output) {
            *///?} else {
            List<BlockModelPart> output) {
            //?}
        collect(null, BlockPos.ZERO, state, BlockTintData.EMPTY, random, output);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            //? if >=26.1 {
            /*List<BlockStateModelPart> output) {
            *///?} else {
            List<BlockModelPart> output) {
            //?}
        collect(level, pos, state, data(level, pos, state), random, output);
    }

    private void collect(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state, BlockTintData data,
                         RandomSource random,
            //? if >=26.1 {
            /*List<BlockStateModelPart> output) {
            *///?} else {
            List<BlockModelPart> output) {
            //?}
        BlockState source = material(level, pos, state, data);
        append(level, pos, source, source != state, tint(level, pos, state, source, data), Vec3.ZERO, random, output);
        for (BlockTintData.Candle candle : data.candles()) {
            append(level, pos.above(), candle.state(), true,
                    LayeredBlockTint.forBlock(candle.state(), candle.hex(), List.of()), candle.offset(),
                    RandomSource.create(candle.state().getSeed(pos.above())), output);
        }
    }

    private void append(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState source, boolean copied,
                        @Nullable LayeredBlockTint tint, Vec3 translation, RandomSource random,
            //? if >=26.1 {
            /*List<BlockStateModelPart> output) {
        List<BlockStateModelPart> parts = new ArrayList<>();
            *///?} else {
            List<BlockModelPart> output) {
        List<BlockModelPart> parts = new ArrayList<>();
            //?}
        BlockStateModel model = models.apply(source);
        if (model == null) model = delegate;
        RandomSource sourceRandom = copied ? RandomSource.create(source.getSeed(pos)) : random;
        if (level == null || copied && source.hasBlockEntity()) model.collectParts(sourceRandom, parts);
        else model.collectParts(level, pos, source, sourceRandom, parts);
        if (tint != null && !tint.prepareMaterial(parts, (part, face) -> part.getQuads(face))) return;
        Vec3 offset = offset(level, pos, source, copied, translation);
        for (var original : parts) {
            List<List<BakedQuad>> normal = faces();
            //? if <26.1 {
            List<List<BakedQuad>> masked = faces();
            var layer = original.getRenderType(source);
            //?}
            for (int face = 0; face < 7; face++) {
                int target = offset.equals(Vec3.ZERO) && (tint == null || !tint.imbued()) ? face : 6;
                transform(original.getQuads(face == 6 ? null : DIRECTIONS[face]), tint, level, pos, source, copied, offset,
                        (quad, layered) -> {
                            //? if >=26.1 {
                            /*normal.get(target).add(quad);
                            *///?} else if >=1.21.6 {
                            (layered && layer == ChunkSectionLayer.SOLID ? masked : normal).get(target).add(quad);
                            //?} else {
                            /*(layered && layer == RenderType.solid() ? masked : normal).get(target).add(quad);
                            *///?}
                        });
            }
            //? if >=26.1 {
            /*if (!empty(normal)) output.add(new Part(original, freeze(normal)));
            *///?} else {
            if (!empty(normal)) output.add(new Part(original, freeze(normal), layer));
            //? if >=1.21.6 {
            if (!empty(masked)) output.add(new Part(original, freeze(masked), ChunkSectionLayer.CUTOUT));
            //?} else {
            /*if (!empty(masked)) output.add(new Part(original, freeze(masked), RenderType.cutout()));
            *///?}
            //?}
        }
    }

    //? if <26.1 {
    @Override
    public TextureAtlasSprite particleIcon(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        BlockState source = material(level, pos, state, data(level, pos, state));
        BlockStateModel model = models.apply(source);
        if (model == null) return delegate.particleIcon();
        return source != state && source.hasBlockEntity() ? model.particleIcon() : model.particleIcon(level, pos, source);
    }
    //?}

    //? if >=26.1 {
    /*@Override
    public int materialFlags() {
        BlockStateModel model = models.apply(material(null, BlockPos.ZERO, state, BlockTintData.EMPTY));
        return model == null ? delegate.materialFlags() : model.materialFlags();
    }

    @Override
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        BlockTintData data = data(level, pos, state);
        BlockState source = material(level, pos, state, data);
        int flags = flags(level, pos, source, source != state);
        for (BlockTintData.Candle candle : data.candles()) flags |= flags(level, pos.above(), candle.state(), true);
        return flags;
    }

    private int flags(BlockAndTintGetter level, BlockPos pos, BlockState source, boolean copied) {
        BlockStateModel model = models.apply(source);
        if (model == null) return delegate.materialFlags();
        return copied && source.hasBlockEntity() ? model.materialFlags() : model.materialFlags(level, pos, source);
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        BlockState source = material(level, pos, state, data(level, pos, state));
        BlockStateModel model = models.apply(source);
        if (model == null) return delegate.particleMaterial();
        return source != state && source.hasBlockEntity() ? model.particleMaterial() : model.particleMaterial(level, pos, source);
    }

    private record Part(BlockStateModelPart original, List<List<BakedQuad>> faces) implements BlockStateModelPart {
    *///?} else {
    private record Part(BlockModelPart original, List<List<BakedQuad>> faces,
            //? if >=1.21.6 {
            ChunkSectionLayer layer
            //?} else {
            /*RenderType layer
            *///?}
    ) implements BlockModelPart {
    //?}
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction face) {
            return faces.get(face == null ? 6 : face.ordinal());
        }

        @Override
        public boolean useAmbientOcclusion() {
            return original.useAmbientOcclusion();
        }

        @Override
        public TriState ambientOcclusion() {
            return original.ambientOcclusion();
        }

        //? if >=26.1 {
        /*@Override
        public Material.Baked particleMaterial() {
            return original.particleMaterial();
        }

        @Override
        public int materialFlags() {
            int flags = 0;
            for (var face : faces) for (var quad : face) flags |= quad.materialInfo().flags();
            return flags;
        }
        *///?} else {
        @Override
        public TextureAtlasSprite particleIcon() {
            return original.particleIcon();
        }

        @Override
        //? if >=1.21.6 {
        public ChunkSectionLayer getRenderType(BlockState state) {
        //?} else {
        /*public RenderType getRenderType(BlockState state) {
        *///?}
            return layer;
        }
        //?}
    }
    //?} else {
    /*private record Part(List<List<BakedQuad>> faces, RenderType layer, TriState ao) {}

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
        return modelData.derive().with(PARTS, prepare(level, pos, state, data(level, pos, state), state.getSeed(pos))).build();
    }

    private List<Part> prepare(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state, BlockTintData data, long seed) {
        List<Part> parts = new ArrayList<>();
        BlockState source = material(level, pos, state, data);
        append(level, pos, source, source != state, tint(level, pos, state, source, data), Vec3.ZERO, seed, parts);
        for (BlockTintData.Candle candle : data.candles()) {
            append(level, pos.above(), candle.state(), true,
                    LayeredBlockTint.forBlock(candle.state(), candle.hex(), List.of()), candle.offset(),
                    candle.state().getSeed(pos.above()), parts);
        }
        return List.copyOf(parts);
    }

    private void append(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState source, boolean copied,
                        @Nullable LayeredBlockTint tint, Vec3 translation, long seed, List<Part> output) {
        BakedModel model = models.apply(source);
        if (model == null) return;
        long sourceSeed = copied ? source.getSeed(pos) : seed;
        ModelData data = level == null || copied && source.hasBlockEntity() ? ModelData.EMPTY
                : model.getModelData(level, pos, source, ModelData.EMPTY);
        List<Part> originals = new ArrayList<>();
        for (RenderType layer : model.getRenderTypes(source, RandomSource.create(sourceSeed), data)) {
            List<List<BakedQuad>> faces = faces();
            for (int face = 0; face < 7; face++) {
                faces.set(face, model.getQuads(source, face == 6 ? null : DIRECTIONS[face], RandomSource.create(sourceSeed), data, layer));
            }
            originals.add(new Part(freeze(faces), layer, model.useAmbientOcclusion(source, data, layer)));
        }
        if (tint != null && !tint.prepareMaterial(originals, (part, face) -> part.faces().get(face == null ? 6 : face.ordinal()))) return;
        Vec3 offset = offset(level, pos, source, copied, translation);
        for (Part original : originals) {
            List<List<BakedQuad>> normal = faces();
            List<List<BakedQuad>> masked = faces();
            for (int face = 0; face < 7; face++) {
                int target = offset.equals(Vec3.ZERO) && (tint == null || !tint.imbued()) ? face : 6;
                transform(original.faces().get(face), tint, level, pos, source, copied, offset,
                        (quad, layered) -> (layered && original.layer() == RenderType.solid() ? masked : normal).get(target).add(quad));
            }
            if (!empty(normal)) output.add(new Part(freeze(normal), original.layer(), original.ao()));
            if (!empty(masked)) output.add(new Part(freeze(masked), RenderType.cutout(), original.ao()));
        }
    }

    private List<Part> parts(BlockState state, RandomSource random, ModelData data) {
        List<Part> parts = data.get(PARTS);
        if (parts != null) return parts;
        BlockTintData tint = data.get(BlockTintData.PROPERTY);
        return prepare(null, BlockPos.ZERO, state, tint == null ? BlockTintData.EMPTY : tint, random.nextLong());
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction face, RandomSource random) {
        return getQuads(state, face, random, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction face, RandomSource random, ModelData data, @Nullable RenderType type) {
        List<BakedQuad> quads = new ArrayList<>();
        for (Part part : parts(state == null ? this.state : state, random, data)) {
            if (type == null || part.layer() == type) quads.addAll(part.faces().get(face == null ? 6 : face.ordinal()));
        }
        return List.copyOf(quads);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        BlockTintData tint = data.get(BlockTintData.PROPERTY);
        BakedModel model = models.apply(material(null, BlockPos.ZERO, state, tint == null ? BlockTintData.EMPTY : tint));
        return model == null ? super.getParticleIcon(data) : model.getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return ChunkRenderTypeSet.of(parts(state, random, data).stream().map(Part::layer).toList());
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType type) {
        List<Part> parts = data.get(PARTS);
        if (parts == null) return super.useAmbientOcclusion(state, data, type);
        TriState result = TriState.FALSE;
        for (Part part : parts) {
            if (part.layer() != type) continue;
            if (part.ao() == TriState.TRUE) return TriState.TRUE;
            if (part.ao() == TriState.DEFAULT) result = TriState.DEFAULT;
        }
        return result;
    }
    *///?}
}
