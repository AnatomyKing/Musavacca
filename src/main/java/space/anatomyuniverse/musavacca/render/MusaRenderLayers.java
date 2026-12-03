package space.anatomyuniverse.musavacca.render;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.tint.SpriteTint;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

//? if <26.1 {
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
//?}
//? if <1.21.6 {
/*import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=1.21.6 {
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//?}
//? if <1.21.5 {
/*import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.util.TriState;

*///?}
//? if <1.21.4 {
/*import net.neoforged.neoforge.client.model.BakedModelWrapper;
*///?} else if <1.21.5 {
/*import net.minecraft.client.resources.model.DelegateBakedModel;
*///?}
//? if >=1.21.5 {
import net.minecraft.core.BlockPos;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
//?}
//? if >=1.21.5 <26.1 {
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.BlockAndTintGetter;
//?} else if >=26.1 {
/*import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
*///?}

public final class MusaRenderLayers {

    //? if <26.1 {
    private static final Set<Block> CUTOUT_BLOCKS =
            Set.of(
                    ModBlocks.MUSAVACCA_EGG.get(),
                    ModBlocks.HEX_BLOCK.get(),
                    ModBlocks.PEARL_FIRE.get(),
                    ModBlocks.BANANA_PEARL_DUST.get(),
                    ModBlocks.VOCO_TABLE.get(),
                    ModBlocks.MUSAVACCA_SPROUT.get(),
                    ModBlocks.MUSAVACCA_SUCKER.get(),
                    ModBlocks.MUSAVACCA_PLANT.get(),
                    ModBlocks.MUSAVACCA_PSEUDOSTEM.get(),
                    ModBlocks.MUSAVACCA_TRAPDOOR.get(),
                    ModBlocks.CAROTENE_GRASS.get(),
                    ModBlocks.CAROTENE_SHORT_GRASS.get(),
                    ModBlocks.CAROTENE_TALL_GRASS.get(),
                    ModBlocks.BANANA_PEARL_MASCARON.get(),
                    ModBlocks.VOCO_POST.get());

    private static final Set<Block> TRANSLUCENT_BLOCKS = Set.of(ModBlocks.PEARL_PORTAL.get(), ModBlocks.MUSAVACCA_DOOR.get());
    //?}

    private static final Set<Block> NO_AO_BLOCKS =
            Set.of(ModBlocks.HEX_BLOCK.get(), ModBlocks.MUSAVACCA_LEAVES.get(), ModBlocks.PEARL_PORTAL.get());

    private static final Set<Block> NO_DIRECTIONAL_SHADE_BLOCKS = Set.of(ModBlocks.PEARL_PORTAL.get());

    private MusaRenderLayers() {}

    private record Properties(boolean noAo, boolean noShade) {
        boolean any() {
            return noAo || noShade;
        }
    }

    private static Properties properties(Block block) {
        return new Properties(NO_AO_BLOCKS.contains(block), NO_DIRECTIONAL_SHADE_BLOCKS.contains(block));
    }

    private static List<BakedQuad> applyProperties(List<BakedQuad> quads, Properties properties) {
        //? if >=26.1 {
        /*if (!properties.noShade() && !properties.noAo()) return quads;
        *///?} else {
        if (!properties.noShade()) return quads;
        //?}
        List<BakedQuad> result = null;
        for (int i = 0; i < quads.size(); i++) {
            BakedQuad quad = quads.get(i);
            //? if >=26.1 {
            /*var info = material(quad.materialInfo(), properties);
            if (info == quad.materialInfo()) continue;
            BakedQuad changed = new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                    quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), info,
                    quad.bakedNormals(), quad.bakedColors());
            *///?} else {
            if (!BlockTint.shaded(quad)) continue;
            BakedQuad changed = copyWithoutShade(quad);
            //?}
            if (result == null) result = new ArrayList<>(quads);
            result.set(i, changed);
        }
        return result == null ? quads : List.copyOf(result);
    }

    //? if <26.1 {
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Block block : CUTOUT_BLOCKS) setLayer(block, true);
            for (Block block : TRANSLUCENT_BLOCKS) setLayer(block, false);
        });
    }

    private static void setLayer(Block block, boolean cutout) {
        //? if >=1.21.6 {
        ItemBlockRenderTypes.setRenderLayer(block, cutout ? ChunkSectionLayer.CUTOUT : ChunkSectionLayer.TRANSLUCENT);
        //?} else {
        /*ItemBlockRenderTypes.setRenderLayer(block, cutout ? RenderType.cutout() : RenderType.translucent());
        *///?}
    }
    //?}

    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        SpriteTint.reset();
        ImbuedBlockItemModel.register(event);
        //? if >=1.21.4 {
        var models = event.getBakingResult().blockStateModels();
        //?} else {
        /*var models = event.getModels();
        *///?}
        //? if >=1.21.5 {
        Function<BlockState, BlockStateModel> lookup = models::get;
        //?} else {
        /*Function<BlockState, BakedModel> lookup = state -> models.get(BlockModelShaper.stateToModelLocation(state));
        *///?}
        for (var holder : ModBlocks.BLOCKS.getEntries()) {
            Block block = holder.get();
            Properties properties = properties(block);
            boolean copy = PearlBlockModel.applies(block.defaultBlockState());
            if (!copy && !properties.any()) continue;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                //? if >=1.21.5 {
                var key = state;
                //?} else {
                /*var key = BlockModelShaper.stateToModelLocation(state);
                *///?}
                var model = models.get(key);
                if (model == null) continue;
                if (properties.any()) {
                    //? if >=1.21.5 {
                    model = new ForcedStateModel(model, properties);
                    //?} else {
                    /*model = new ForcedBakedModel(model, properties);
                    *///?}
                }
                models.put(key, copy ? new PearlBlockModel(state, model, lookup) : model);
            }
        }
    }

    //? if >=1.21.5 {
    private static final class ForcedStateModel extends DelegateBlockStateModel {
        private final Properties properties;

        ForcedStateModel(BlockStateModel original, Properties properties) {
            super(original);
            this.properties = properties;
        }

        @Override
        public void collectParts(RandomSource random,
                //? if >=26.1 {
                /*List<BlockStateModelPart> output) {
                *///?} else {
                List<BlockModelPart> output) {
                //?}
            int start = output.size();
            delegate.collectParts(random, output);
            wrapParts(output, start);
        }

        @Override
        public void collectParts(
                BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                //? if >=26.1 {
                /*List<BlockStateModelPart> output) {
                *///?} else {
                List<BlockModelPart> output) {
                //?}
            int start = output.size();
            delegate.collectParts(level, pos, state, random, output);
            wrapParts(output, start);
        }

        private void wrapParts(
                //? if >=26.1 {
                /*List<BlockStateModelPart> parts,
                *///?} else {
                List<BlockModelPart> parts,
                //?}
                int start) {
            for (int i = start; i < parts.size(); i++) {
                parts.set(i, new ForcedPart(parts.get(i), properties));
            }
        }

        //? if >=26.1 {
        /*@Override
        public int materialFlags() {
            return delegate.materialFlags();
        }

        @Override
        public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
            return delegate.materialFlags(level, pos, state);
        }
        *///?}
    }
    //?}

    //? if >=26.1 {
    /*private record ForcedPart(BlockStateModelPart original, Properties properties) implements BlockStateModelPart {
    *///?} else if >=1.21.5 {
    private record ForcedPart(BlockModelPart original, Properties properties) implements BlockModelPart {
    //?}
        //? if >=1.21.5 {
        @Override
        public List<BakedQuad> getQuads(Direction face) {
            return applyProperties(original.getQuads(face), properties);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return !properties.noAo() && original.useAmbientOcclusion();
        }

        @Override
        public TriState ambientOcclusion() {
            return properties.noAo() ? TriState.FALSE : original.ambientOcclusion();
        }

        //? if >=26.1 {
        /*@Override
        public Material.Baked particleMaterial() {
            return original.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return original.materialFlags();
        }
        *///?} else {
        @Override
        public TextureAtlasSprite particleIcon() {
            return original.particleIcon();
        }

        //? if >=1.21.6 {
        @Override
        public ChunkSectionLayer getRenderType(BlockState state) {
            return original.getRenderType(state);
        }
        //?} else {
        /*@Override
        public RenderType getRenderType(BlockState state) {
            return original.getRenderType(state);
        }
        *///?}
        //?}
    }
        //?}

    //? if >=1.21.4 <1.21.5 {
    /*private static final class ForcedBakedModel extends DelegateBakedModel {
    *///?} else if <1.21.4 {
    /*private static final class ForcedBakedModel extends BakedModelWrapper<BakedModel> {
    *///?}
        //? if <1.21.5 {
        /*private final Properties properties;

        ForcedBakedModel(BakedModel original, Properties properties) {
            super(original);
            this.properties = properties;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction face, RandomSource random) {
            return applyProperties(super.getQuads(state, face, random), properties);
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction face, RandomSource random, ModelData data, RenderType type) {
            return applyProperties(super.getQuads(state, face, random, data, type), properties);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return !properties.noAo() && super.useAmbientOcclusion();
        }

        @Override
        public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType type) {
            return properties.noAo() ? TriState.FALSE : super.useAmbientOcclusion(state, data, type);
        }
    }
        *///?}

    //? if >=26.1 {
    /*private static BakedQuad.MaterialInfo material(BakedQuad.MaterialInfo info, Properties p) {
        boolean ao = !p.noAo() && info.ambientOcclusion();
        //? if >=26.3 {
        /^var shade = p.noShade() ? Direction.UP : info.shadeDirectionOverride();
        if (ao == info.ambientOcclusion() && shade == info.shadeDirectionOverride()) return info;
        ^///?} else {
        var shade = !p.noShade() && info.shade();
        if (ao == info.ambientOcclusion() && shade == info.shade()) return info;
        //?}
        return new BakedQuad.MaterialInfo(
                info.sprite(),
                info.layer(),
                info.itemRenderType(),
                //? if >=26.3 {
                /^info.itemGlintRenderType(),
                info.itemGlintSpecialRenderType(),
                ^///?}
                info.tintIndex(),
                shade,
                info.lightEmission(),
                ao);
    }
    *///?}

    //? if <26.1 {
    private static BakedQuad copyWithoutShade(BakedQuad quad) {
        //? if >=1.21.11 {
        /*return new BakedQuad(
                quad.position0(),
                quad.position1(),
                quad.position2(),
                quad.position3(),
                quad.packedUV0(),
                quad.packedUV1(),
                quad.packedUV2(),
                quad.packedUV3(),
                quad.tintIndex(),
                quad.direction(),
                quad.sprite(),
                false,
                quad.lightEmission(),
                quad.bakedNormals(),
                quad.bakedColors(),
                quad.hasAmbientOcclusion());
        *///?} else {
        return BlockTint.copy(quad, BlockTint.vertices(quad), BlockTint.tintIndex(quad), BlockTint.sprite(quad), false);
        //?}
    }
    //?}

}


