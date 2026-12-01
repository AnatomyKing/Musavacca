package space.anatomyuniverse.musavacca.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.ImbuedBlock;
import space.anatomyuniverse.musavacca.block.custom.ImbuedShape;
import space.anatomyuniverse.musavacca.block.custom.MusavaccaPortalDoorBlock;
import space.anatomyuniverse.musavacca.block.custom.PearlCopycatBlock;
import space.anatomyuniverse.musavacca.block.custom.PearlFlameBlock;
import space.anatomyuniverse.musavacca.block.custom.logic.PearlFlameConversion;
import space.anatomyuniverse.musavacca.tint.BlockTintData;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

import java.util.ArrayList;
import java.util.List;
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
public final class FakeBlockModel extends DelegateBlockStateModel {
//?} else if >=1.21.4 {
/*public final class FakeBlockModel extends DelegateBakedModel {
*///?} else {
/*public final class FakeBlockModel extends BakedModelWrapper<BakedModel> {
*///?}
    private static final Direction[] DIRECTIONS = Direction.values();
    private final BlockState state;
    private final boolean portalCarrier;
    private final boolean portalOverlay;
    private final boolean nativeCarrier;
    private FakeBlockModel directModel;
    //? if >=1.21.5 {
    private final BlockStateModel original;
    private final Function<BlockState, BlockStateModel> models;

    public FakeBlockModel(BlockState state, BlockStateModel original, Function<BlockState, BlockStateModel> models) {
    //?} else {
    /*private static final ModelProperty<List<Part>> PARTS = new ModelProperty<>();
    private final BakedModel original;
    private final Function<BlockState, BakedModel> models;

    public FakeBlockModel(BlockState state, BakedModel original, Function<BlockState, BakedModel> models) {
    *///?}
        this(state, original, models, BlockTint.isPortalCarrier(state));
    }

    private FakeBlockModel(BlockState state,
            //? if >=1.21.5 {
            BlockStateModel original, Function<BlockState, BlockStateModel> models,
            //?} else {
            /*BakedModel original, Function<BlockState, BakedModel> models,
            *///?}
            boolean nativeCarrier) {
        super(original);
        this.state = state;
        this.original = original;
        this.models = models;
        this.nativeCarrier = nativeCarrier;
        portalCarrier = BlockTint.isPortalCarrier(state);
        portalOverlay = portalCarrier && BlockTint.hasPortalOverlay(state);
    }

    public FakeBlockModel directModel() {
        if (!nativeCarrier) return this;
        if (directModel == null) directModel = new FakeBlockModel(state, original, models, false);
        return directModel;
    }

    //? if >=1.21.5 {
    private BlockStateModel model(BlockState source) {
    //?} else {
    /*private BakedModel model(BlockState source) {
    *///?}
        if (source == state) return original;
        var model = models.apply(source);
        return model instanceof FakeBlockModel fake ? fake.original : model;
    }

    public static boolean applies(BlockState state) {
        return state.getBlock() instanceof PearlCopycatBlock || BlockTint.isPortalCarrier(state)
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
    private static BlockTint tint(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state,
                                  BlockState material, BlockTintData data) {
        if (imbued(state)) return level == null ? BlockTint.forImbued(data.hex())
                : BlockTint.forImbuedWorld(level, pos, material, data.hex());
        if (state.getBlock() instanceof PearlFlameBlock) return BlockTint.forFlame(material, data.hex());
        return BlockTint.forBlock(material, data.hex(), data.corners());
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

    private void transform(List<BakedQuad> source, @Nullable BlockTint tint,
                           @Nullable BlockAndTintGetter level, BlockPos pos, BlockState material,
                           boolean copied, Vec3 translation, List<BakedQuad> output) {
        for (BakedQuad quad : source) {
            if (!copied && portalOverlay && BlockTint.isPortal(BlockTint.sprite(quad).contents()) == nativeCarrier) continue;
            if (nativeCarrier) {
                output.add(quad);
                continue;
            }
            BakedQuad face = tint == null ? quad : tint.apply(quad);
            if (face == null) continue;
            boolean recolored = face != quad;
            boolean replace = recolored && tint.replacesMaterialColor();
            int index = BlockTint.tintIndex(face);
            boolean sourceTint = copied && index >= 0;
            int color = recolored ? 0xFFFFFF : MusavaccaTints.NO_TINT;
            if (sourceTint && !replace) {
                //? if >=26.1 {
                /*var provider = Minecraft.getInstance().getBlockColors().getTintSource(material, index);
                int original = provider == null ? -1 : level == null ? provider.color(material)
                        : provider.colorInWorld(material, level, pos);
                *///?} else {
                int original = Minecraft.getInstance().getBlockColors().getColor(material, level, pos, index);
                //?}
                color = original & 0xFFFFFF;
            }
            output.add(BlockTint.bake(face, color, replace, sourceTint || replace, translation));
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
        collect(level, pos, state, nativeCarrier ? BlockTintData.EMPTY : data(level, pos, state), random, output);
    }

    private void collect(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state, BlockTintData data,
                         RandomSource random,
            //? if >=26.1 {
            /*List<BlockStateModelPart> output) {
            *///?} else {
            List<BlockModelPart> output) {
            //?}
        if (nativeCarrier && !portalOverlay) {
            if (level == null) delegate.collectParts(random, output);
            else delegate.collectParts(level, pos, state, random, output);
            return;
        }
        BlockState source = material(level, pos, state, data);
        if (nativeCarrier || !portalCarrier || portalOverlay)
            append(level, pos, source, source != state, nativeCarrier ? null : tint(level, pos, state, source, data), Vec3.ZERO, random, output);
        if (nativeCarrier) return;
        for (BlockTintData.Candle candle : data.candles()) {
            append(level, pos.above(), candle.state(), true,
                    BlockTint.forBlock(candle.state(), candle.hex(), List.of()), candle.offset(),
                    RandomSource.create(candle.state().getSeed(pos.above())), output);
        }
    }

    private void append(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState source, boolean copied,
                        @Nullable BlockTint tint, Vec3 translation, RandomSource random,
            //? if >=26.1 {
            /*List<BlockStateModelPart> output) {
        List<BlockStateModelPart> parts = new ArrayList<>();
            *///?} else {
            List<BlockModelPart> output) {
        List<BlockModelPart> parts = new ArrayList<>();
            //?}
        BlockStateModel model = model(source);
        if (model == null) model = delegate;
        RandomSource sourceRandom = copied ? RandomSource.create(source.getSeed(pos)) : random;
        if (level == null || copied && source.hasBlockEntity()) model.collectParts(sourceRandom, parts);
        else model.collectParts(level, pos, source, sourceRandom, parts);
        if (tint != null && !tint.prepareMaterial(parts, (part, face) -> part.getQuads(face))) return;
        Vec3 offset = offset(level, pos, source, copied, translation);
        for (var original : parts) {
            List<List<BakedQuad>> normal = faces();
            //? if <26.1 {
            var layer = original.getRenderType(source);
            //?}
            for (int face = 0; face < 7; face++) {
                int target = offset.equals(Vec3.ZERO) && (tint == null || !tint.imbued()) ? face : 6;
                transform(original.getQuads(face == 6 ? null : DIRECTIONS[face]), tint,
                        level, pos, source, copied, offset, normal.get(target));
            }
            //? if >=26.1 {
            /*if (!empty(normal)) output.add(new Part(original, freeze(normal)));
            *///?} else {
            if (!empty(normal)) output.add(new Part(original, freeze(normal), layer));
            //?}
        }
    }

    //? if <26.1 {
    @Override
    public TextureAtlasSprite particleIcon(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (portalCarrier) return delegate.particleIcon(level, pos, state);
        BlockState source = material(level, pos, state, data(level, pos, state));
        BlockStateModel model = model(source);
        if (model == null) return delegate.particleIcon();
        return source != state && source.hasBlockEntity() ? model.particleIcon() : model.particleIcon(level, pos, source);
    }
    //?}

    //? if >=26.1 {
    /*@Override
    public int materialFlags() {
        BlockStateModel model = model(material(null, BlockPos.ZERO, state, BlockTintData.EMPTY));
        return model == null ? delegate.materialFlags() : model.materialFlags();
    }

    @Override
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (nativeCarrier) return delegate.materialFlags(level, pos, state);
        BlockTintData data = data(level, pos, state);
        BlockState source = material(level, pos, state, data);
        int flags = flags(level, pos, source, source != state);
        for (BlockTintData.Candle candle : data.candles()) flags |= flags(level, pos.above(), candle.state(), true);
        return flags;
    }

    private int flags(BlockAndTintGetter level, BlockPos pos, BlockState source, boolean copied) {
        BlockStateModel model = model(source);
        if (model == null) return delegate.materialFlags();
        return copied && source.hasBlockEntity() ? model.materialFlags() : model.materialFlags(level, pos, source);
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (portalCarrier) return delegate.particleMaterial(level, pos, state);
        BlockState source = material(level, pos, state, data(level, pos, state));
        BlockStateModel model = model(source);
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
        if (nativeCarrier && !portalOverlay) return original.getModelData(level, pos, state, modelData);
        BlockTintData tint = nativeCarrier ? BlockTintData.EMPTY : data(level, pos, state);
        return modelData.derive().with(PARTS, prepare(level, pos, state, tint, state.getSeed(pos))).build();
    }

    private List<Part> prepare(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState state, BlockTintData data, long seed) {
        List<Part> parts = new ArrayList<>();
        BlockState source = material(level, pos, state, data);
        if (nativeCarrier || !portalCarrier || portalOverlay)
            append(level, pos, source, source != state, nativeCarrier ? null : tint(level, pos, state, source, data), Vec3.ZERO, seed, parts);
        if (nativeCarrier) return List.copyOf(parts);
        for (BlockTintData.Candle candle : data.candles()) {
            append(level, pos.above(), candle.state(), true,
                    BlockTint.forBlock(candle.state(), candle.hex(), List.of()), candle.offset(),
                    candle.state().getSeed(pos.above()), parts);
        }
        return List.copyOf(parts);
    }

    private void append(@Nullable BlockAndTintGetter level, BlockPos pos, BlockState source, boolean copied,
                        @Nullable BlockTint tint, Vec3 translation, long seed, List<Part> output) {
        BakedModel model = model(source);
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
            for (int face = 0; face < 7; face++) {
                int target = offset.equals(Vec3.ZERO) && (tint == null || !tint.imbued()) ? face : 6;
                transform(original.faces().get(face), tint, level, pos, source, copied, offset, normal.get(target));
            }
            if (!empty(normal)) output.add(new Part(freeze(normal), original.layer(), original.ao()));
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
        if (nativeCarrier && !portalOverlay) return original.getQuads(state, face, random);
        return getQuads(state, face, random, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction face, RandomSource random, ModelData data, @Nullable RenderType type) {
        if (nativeCarrier && !portalOverlay) return original.getQuads(state, face, random, data, type);
        List<BakedQuad> quads = new ArrayList<>();
        for (Part part : parts(state == null ? this.state : state, random, data)) {
            if (type == null || part.layer() == type) quads.addAll(part.faces().get(face == null ? 6 : face.ordinal()));
        }
        return List.copyOf(quads);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        if (portalCarrier) return super.getParticleIcon(data);
        BlockTintData tint = data.get(BlockTintData.PROPERTY);
        BakedModel model = model(material(null, BlockPos.ZERO, state, tint == null ? BlockTintData.EMPTY : tint));
        return model == null ? super.getParticleIcon(data) : model.getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        if (nativeCarrier && !portalOverlay) return original.getRenderTypes(state, random, data);
        return ChunkRenderTypeSet.of(parts(state, random, data).stream().map(Part::layer).toList());
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType type) {
        List<Part> parts = data.get(PARTS);
        if (parts == null) return original.useAmbientOcclusion(state, data, type);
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
