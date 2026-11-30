package space.anatomyuniverse.musavacca.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.CampfireRenderer;
import net.minecraft.world.phys.AABB;
//? if >=1.21.5 {
import net.minecraft.world.phys.Vec3;
//?}
import space.anatomyuniverse.musavacca.block.entity.custom.PearlCampfireBlockEntity;
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.CampfireRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
//? if >=26.1 {
/*import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?} else if >=1.21.9 {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?}

//? if >=1.21.9 {
/*public final class PearlCampfireRenderer implements BlockEntityRenderer<PearlCampfireBlockEntity, PearlCampfireRenderer.State> {
*///?} else {
public final class PearlCampfireRenderer implements BlockEntityRenderer<PearlCampfireBlockEntity> {
//?}
    private final FakeBlockRenderer<PearlCampfireBlockEntity> blocks;
    private final CampfireRenderer renderer;

    public PearlCampfireRenderer(BlockEntityRendererProvider.Context context) {
        blocks = new FakeBlockRenderer<>(context);
        renderer = new CampfireRenderer(context);
    }

    @Override
    public AABB getRenderBoundingBox(PearlCampfireBlockEntity entity) {
        return new AABB(entity.getBlockPos());
    }

    @Override
    public int getViewDistance() { return blocks.getViewDistance(); }

    //? if >=1.21.9 {
    /*public static final class State extends FakeBlockRenderer.State {
        private CampfireRenderState campfire;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PearlCampfireBlockEntity entity, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        blocks.extractRenderState(entity, state, partialTick, camera, overlay);
        if (!(entity.getLevel() instanceof ClientLevel)) {
            state.campfire = null;
            return;
        }
        if (state.campfire == null) state.campfire = renderer.createRenderState();
        renderer.extractRenderState(entity.originalBlockEntity(), state.campfire, partialTick, camera, overlay);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        blocks.submit(state, pose, collector, camera);
        if (state.campfire != null) renderer.submit(state.campfire, pose, collector, camera);
    }
    *///?} else {
    @Override
    public void render(PearlCampfireBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light,
                       //? if >=1.21.5 {
                       int overlay, Vec3 camera) {
                       //?} else {
                       /*int overlay) {
                       *///?}
        blocks.render(entity, partialTick, pose, buffers, light, overlay
                //? if >=1.21.5 {
                , camera
                //?}
        );
        if (!(entity.getLevel() instanceof ClientLevel)) return;
        //? if >=1.21.5 {
        renderer.render(entity.originalBlockEntity(), partialTick, pose, buffers, light, overlay, camera);
        //?} else {
        /*renderer.render(entity.originalBlockEntity(), partialTick, pose, buffers, light, overlay);
        *///?}
    }
    //?}
}
