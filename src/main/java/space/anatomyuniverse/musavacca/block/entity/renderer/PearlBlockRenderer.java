package space.anatomyuniverse.musavacca.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.PearlFlameBlock;
import space.anatomyuniverse.musavacca.render.BlockTint;
import space.anatomyuniverse.musavacca.render.DirectRenderTypes;
import space.anatomyuniverse.musavacca.render.PearlBlockModel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//? if >=1.21.9 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
//? if >=26.1 {
/*import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
//?}
//? if >=1.21.9 <26.1 {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?}
//? if >=1.21.5 <26.1 {
import net.minecraft.client.renderer.block.model.BlockModelPart;
//?}
//? if >=1.21.6 {
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//?}
//? if >=1.21.11 {
/*import net.minecraft.client.renderer.rendertype.RenderType;
*///?} else {
import net.minecraft.client.renderer.RenderType;
//?}
//? if <1.21.5 {
/*import net.neoforged.neoforge.client.model.data.ModelData;
*///?}

public final class PearlBlockRenderer<T extends BlockEntity> implements BlockEntityRenderer<T
        //? if >=1.21.9 {
        /*, PearlBlockRenderer.State
        *///?}
> {
    private ModelBlockRenderer tessellator;
    //? if >=26.1 {
    /*private boolean ambientOcclusion;
    *///?}

    public PearlBlockRenderer(BlockEntityRendererProvider.Context context) {}

    private interface Draw { void draw(PoseStack.Pose pose, VertexConsumer output); }
    private record Batch(RenderType type, Matrix4f transform, List<Draw> quads) {
        void draw(PoseStack.Pose pose, VertexConsumer output) {
            for (Draw quad : quads) quad.draw(pose, output);
        }
    }

    //? if >=1.21.9 {
    /*public static class State extends BlockEntityRenderState {
        private List<Batch> batches = List.of();
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(T entity, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(entity, state, overlay);
        state.batches = entity.getLevel() instanceof ClientLevel level ? capture(entity, level) : List.of();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Batch batch : state.batches) {
            pose.pushPose();
            try {
                pose.mulPose(batch.transform());
                collector.submitCustomGeometry(pose, batch.type(), batch::draw);
            } finally {
                pose.popPose();
            }
        }
    }
    *///?} else {
    @Override
    public void render(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light,
                       //? if >=1.21.5 {
                       int overlay, Vec3 camera) {
                       //?} else {
                       /*int overlay) {
                       *///?}
        if (!(entity.getLevel() instanceof ClientLevel level)) return;
        for (Batch batch : capture(entity, level)) {
            pose.pushPose();
            try {
                pose.mulPose(batch.transform());
                batch.draw(pose.last(), buffers.getBuffer(batch.type()));
            } finally {
                pose.popPose();
            }
        }
    }
    //?}

    static boolean isCurrent(BlockEntity entity) {
        return !entity.isRemoved() && entity.getLevel() instanceof ClientLevel level
                && level.getBlockEntity(entity.getBlockPos()) == entity;
    }

    private List<Batch> capture(T entity, ClientLevel level) {
        if (!isCurrent(entity)) return List.of();
        List<Batch> batches = new ArrayList<>();
        BlockPos pos = entity.getBlockPos();
        BlockState state = entity.getBlockState();
        capture(level, pos, state, 0, batches);
        if (lowerDoor(state)) {
            BlockPos upperPos = pos.above();
            BlockState upper = level.getBlockState(upperPos);
            if (upper.is(state.getBlock()) && upper.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER
                    && level.getBlockEntity(upperPos) == null) {
                capture(level, upperPos, upper, 1, batches);
            }
        }
        return batches;
    }

    private void capture(ClientLevel level, BlockPos pos, BlockState state, int dy, List<Batch> output) {
        if (state.getBlock() instanceof PearlFlameBlock && !PearlFlameBlock.isLit(state)) return;
        if (BlockTint.isPortalCarrier(state) && !BlockTint.hasPortalOverlay(state)) {
            if (!state.is(ModBlocks.VOCO_TABLE.get())) return;
            if (BlockTint.readData(level, pos, state).candles().isEmpty()) return;
        }
        Minecraft mc = Minecraft.getInstance();
        Capture capture = new Capture();
        //? if >=26.1 {
        /*boolean ao = mc.options.ambientOcclusion().get();
        if (tessellator == null || ambientOcclusion != ao) {
            ambientOcclusion = ao;
            tessellator = new ModelBlockRenderer(ao, true, mc.getBlockColors());
        }
        var model = mc.getModelManager().getBlockStateModelSet().get(state);
        if (model instanceof PearlBlockModel fake) model = fake.directModel();
        else if (BlockTint.isPortalCarrier(state) || state.getBlock() instanceof PearlFlameBlock) return;
        tessellator.tesselateBlock((x, y, z, quad, lighting) -> {
            capture.transform.translation(x, y, z);
            QuadInstance copy = new QuadInstance();
            for (int i = 0; i < 4; i++) {
                copy.setColor(i, lighting.getColor(i));
                copy.setLightCoords(i, lighting.getLightCoords(i));
            }
            copy.setOverlayCoords(lighting.overlayCoords());
            capture.add(quad, quad.materialInfo().layer(), (pose, vertices) -> vertices.putBakedQuad(pose, quad, copy));
        }, 0, dy, 0, level, pos, state, model, state.getSeed(pos));
        *///?} else {
        if (tessellator == null) tessellator = new ModelBlockRenderer(mc.getBlockColors());
        var model = mc.getBlockRenderer().getBlockModel(state);
        if (model instanceof PearlBlockModel fake) model = fake.directModel();
        else if (BlockTint.isPortalCarrier(state) || state.getBlock() instanceof PearlFlameBlock) return;
        PoseStack pose = new PoseStack();
        pose.translate(0, dy, 0);
        RandomSource random = RandomSource.create(state.getSeed(pos));
        //? if >=1.21.5 {
        List<BlockModelPart> parts = new ArrayList<>();
        model.collectParts(level, pos, state, random, parts);
        tessellator.tesselateBlock(level, parts, state, pos, pose, capture::forLayer, true, OverlayTexture.NO_OVERLAY);
        //?} else {
        /*ModelData data = model.getModelData(level, pos, state, level.getModelData(pos));
        for (RenderType layer : model.getRenderTypes(state, random, data)) {
            random.setSeed(state.getSeed(pos));
            tessellator.tesselateBlock(level, model, state, pos, pose, capture.forLayer(layer), true, random,
                    state.getSeed(pos), OverlayTexture.NO_OVERLAY, data, layer);
        }
        *///?}
        //?}
        capture.groups.forEach((type, quads) -> output.add(new Batch(type, capture.transform, quads)));
    }

    private static boolean lowerDoor(BlockState state) {
        return state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    public AABB getRenderBoundingBox(T entity) {
        AABB box = new AABB(entity.getBlockPos());
        return (lowerDoor(entity.getBlockState()) ? box.expandTowards(0, 1, 0) : box).inflate(0.5D).expandTowards(0, 1, 0);
    }

    @Override public int getViewDistance() { return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16; }

    private static final class Capture
            //? if <26.1 {
            implements VertexConsumer
            //?}
    {
        private final Map<RenderType, List<Draw>> groups = new LinkedHashMap<>();
        private final Matrix4f transform = new Matrix4f();

        private void add(BakedQuad quad,
                         //? if >=1.21.6 {
                         ChunkSectionLayer layer,
                         //?} else {
                         /*RenderType layer,
                         *///?}
                         Draw draw) {
            var sprite = BlockTint.sprite(quad);
            groups.computeIfAbsent(DirectRenderTypes.block(sprite.atlasLocation(), layer), ignored -> new ArrayList<>()).add(draw);
        }

        //? if <26.1 {
        //? if >=1.21.6 {
        private ChunkSectionLayer layer;
        private VertexConsumer forLayer(ChunkSectionLayer layer) {
        //?} else {
        /*private RenderType layer;
        private VertexConsumer forLayer(RenderType layer) {
        *///?}
            this.layer = layer;
            return this;
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightness, float r, float g, float b,
                                float a, int[] light, int overlay
                                //? if <1.21.11 {
                                , boolean readColor
                                //?}
        ) {
            transform.set(pose.pose());
            float[] shades = brightness.clone();
            int[] lights = light.clone();
            add(quad, layer, (p, out) -> out.putBulkData(p, quad, shades, r, g, b, a, lights, overlay
                    //? if <1.21.11 {
                    , readColor
                    //?}
            ));
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, float a, int light, int overlay) {
            putBulkData(pose, quad, new float[] {1, 1, 1, 1}, r, g, b, a, new int[] {light, light, light, light}, overlay
                    //? if <1.21.11 {
                    , true
                    //?}
            );
        }

        private static UnsupportedOperationException looseVertex() { return new UnsupportedOperationException("Expected a baked quad"); }
        @Override public VertexConsumer addVertex(float x, float y, float z) { throw looseVertex(); }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { throw looseVertex(); }
        @Override public VertexConsumer setColor(int color) { throw looseVertex(); }
        @Override public VertexConsumer setUv(float u, float v) { throw looseVertex(); }
        @Override public VertexConsumer setUv1(int u, int v) { throw looseVertex(); }
        @Override public VertexConsumer setUv2(int u, int v) { throw looseVertex(); }
        @Override public VertexConsumer setNormal(float x, float y, float z) { throw looseVertex(); }
        //? if >=1.21.11 {
        /*@Override public VertexConsumer setLineWidth(float width) { throw looseVertex(); }
        *///?}
        //?}
    }
}


