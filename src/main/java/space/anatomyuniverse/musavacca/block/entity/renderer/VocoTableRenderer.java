package space.anatomyuniverse.musavacca.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
//? if >=1.21.5 {
import net.minecraft.world.phys.Vec3;
//?}
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;
//? if <1.21.9 || >=1.21.11 {
import net.minecraft.client.Minecraft;
//?}
//? if >=1.21.4 {
import net.minecraft.client.renderer.item.ItemStackRenderState;
//?}
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
//?}
//? if >=26.1 {
/*import net.minecraft.client.renderer.state.level.CameraRenderState;
*///?} else if >=1.21.9 {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?}

//? if >=1.21.9 {
/*public final class VocoTableRenderer implements BlockEntityRenderer<VocoTableBlockEntity, VocoTableRenderer.State> {
*///?} else {
public final class VocoTableRenderer implements BlockEntityRenderer<VocoTableBlockEntity> {
//?}
    private final PearlBlockRenderer<VocoTableBlockEntity> blocks;
    //? if >=1.21.9 {
    /*private final ItemModelResolver resolver;
    *///?} else if >=1.21.4 {
    private final ItemStackRenderState itemRenderState = new ItemStackRenderState();
    //?}

    public VocoTableRenderer(BlockEntityRendererProvider.Context context) {
        blocks = new PearlBlockRenderer<>(context);
        //? if >=1.21.9 {
        /*resolver = context.itemModelResolver();
        *///?}
    }

    @Override
    public AABB getRenderBoundingBox(VocoTableBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(0.5D).expandTowards(0, 1, 0);
    }

    @Override
    public int getViewDistance() { return blocks.getViewDistance(); }

    //? if >=1.21.9 {
    /*public static final class State extends PearlBlockRenderer.State {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private float rotation;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VocoTableBlockEntity entity, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        blocks.extractRenderState(entity, state, partialTick, camera, overlay);
        state.item.clear();
        if (!(entity.getLevel() instanceof ClientLevel level) || entity.getDisplayedItem().isEmpty()) return;
        resolver.updateForTopItem(state.item, entity.getDisplayedItem(), ItemDisplayContext.GROUND, level, null, 0);
        state.rotation = (((level.getGameTime() % 400L) + partialTick) * 2.7F) % 360.0F;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        blocks.submit(state, pose, collector, camera);
        if (state.item.isEmpty()) return;
        int light = state.lightCoords;
        float rotation = state.rotation;
    *///?} else {
    @Override
    public void render(VocoTableBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light,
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
        ItemStack stack = entity.getDisplayedItem();
        if (stack.isEmpty() || !(entity.getLevel() instanceof ClientLevel level)) return;
        float rotation = (((level.getGameTime() % 400L) + partialTick) * 2.7F) % 360.0F;
    //?}
        pose.pushPose();
        try {
            pose.translate(0.5D, 1.20D, 0.5D);
            //? if >=26.3 {
            /*pose.rotate(Axis.YP.rotationDegrees(rotation));
            *///?} else {
            pose.mulPose(Axis.YP.rotationDegrees(rotation));
            //?}
            pose.scale(0.82F, 0.82F, 0.82F);
            //? if >=1.21.9 {
            /*state.item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            *///?} else if >=1.21.4 {
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(
                    itemRenderState, stack, ItemDisplayContext.GROUND,
                    //? if <1.21.5 {
                    /*false,
                    *///?}
                    level, null, 0);
            itemRenderState.render(pose, buffers, light, OverlayTexture.NO_OVERLAY);
            //?} else {
            /*Minecraft.getInstance().getItemRenderer().renderStatic(
                    stack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
            *///?}
        } finally {
            pose.popPose();
        }
    }
}


