package space.anatomyuniverse.musavacca.render;

import java.util.HashMap;
import java.util.Map;
//? if >=1.21.5 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
//? if >=1.21.6 {
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//?}
//? if >=1.21.11 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.resources.ResourceLocation;
//?}
//? if >=1.21.11 <26.3 {
/*import net.minecraft.client.renderer.rendertype.OutputTarget;
*///?}
//? if >=26.3 {
/*import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.TextureTransform;
*///?} else if >=1.21.11 {
/*import com.mojang.blaze3d.textures.FilterMode;
*///?}
//? if <1.21.5 {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
*///?}

public final class DirectRenderTypes {
    private static final Map<Key, RenderType> TYPES = new HashMap<>();
    //? if >=1.21.11 {
    /*private record Key(Identifier texture, int kind) {}
    *///?} else {
    private record Key(ResourceLocation texture, int kind) {}
    //?}

    private DirectRenderTypes() {}

    public static RenderType block(
            //? if >=1.21.11 {
            /*Identifier texture,
            *///?} else {
            ResourceLocation texture,
            //?}
            //? if >=1.21.6 {
            ChunkSectionLayer layer) {
        int kind = layer == ChunkSectionLayer.SOLID ? 0 : layer == ChunkSectionLayer.CUTOUT ? 1 : 2;
            //?} else {
            /*RenderType layer) {
        int kind = layer == RenderType.solid() ? 0 : layer == RenderType.cutout() || layer == RenderType.cutoutMipped() ? 1 : 2;
            *///?}
        return get(new Key(texture, kind));
    }

    public static RenderType item(
            //? if >=1.21.11 {
            /*Identifier texture,
            *///?} else {
            ResourceLocation texture,
            //?}
            boolean translucent) {
        return get(new Key(texture, translucent ? 4 : 3));
    }

    //? if >=26.3 {
    /*public static RenderType itemGlint(Identifier texture, boolean translucent, boolean special) {
        return get(new Key(texture, (special ? 7 : 5) + (translucent ? 1 : 0)));
    }
    *///?}

    public static void clear() { TYPES.clear(); }

    private static RenderType get(Key key) {
        return TYPES.computeIfAbsent(key, DirectRenderTypes::create);
    }

    private static RenderType create(Key key) {
        boolean item = key.kind() >= 3;
        boolean translucent = key.kind() == 2 || key.kind() == 4 || key.kind() == 6 || key.kind() == 8;
        String name = "musavacca_direct_" + key.kind();
        //? if >=1.21.11 {
        /*//? if >=26.1 {
        /^var itemPipeline = translucent ? RenderPipelines.ITEM_TRANSLUCENT : RenderPipelines.ITEM_CUTOUT;
        ^///?} else {
        var itemPipeline = translucent ? RenderPipelines.ITEM_ENTITY_TRANSLUCENT_CULL : RenderPipelines.ENTITY_CUTOUT;
        //?}
        var pipeline = item ? itemPipeline : (key.kind() == 0 ? RenderTypes.solidMovingBlock()
                : translucent ? RenderTypes.translucentMovingBlock() : RenderTypes.cutoutMovingBlock()).pipeline();
        //? if >=26.3 {
        /^if (key.kind() >= 5) pipeline = key.kind() < 7
                ? (translucent ? RenderPipelines.ITEM_TRANSLUCENT_GLINT : RenderPipelines.ITEM_CUTOUT_GLINT)
                : (translucent ? RenderPipelines.ITEM_TRANSLUCENT_GLINT_SPECIAL : RenderPipelines.ITEM_CUTOUT_GLINT_SPECIAL);
        ^///?}
        var setup = RenderSetup.builder(pipeline).withTexture("Sampler0", key.texture(),
                () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, false))
                .useLightmap();
        if (item) setup.useOverlay().setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
        if (translucent) setup.sortOnUpload();
        //? if <26.3 {
        if (translucent) setup.setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET);
        //?}
        //? if >=26.3 {
        /^if (key.kind() >= 5) setup.withTexture("GlintSampler", ItemFeatureRenderer.ENCHANTED_GLINT_ITEM)
                .setTextureTransform(TextureTransform.GLINT_TEXTURING);
        if (translucent) setup.setOitPipelines(!item ? RenderPipelines.OIT_TRANSLUCENT_BLOCK
                : key.kind() == 6 ? RenderPipelines.OIT_ITEM_GLINT
                : key.kind() == 8 ? RenderPipelines.OIT_ITEM_GLINT_SPECIAL : RenderPipelines.OIT_ITEM);
        ^///?}
        return RenderType.create(name, setup.createRenderSetup());
        *///?} else {
        var setup = RenderType.CompositeState.builder()
                .setTextureState(new RenderStateShard.TextureStateShard(key.texture(),
                        //? if >=1.21.6 {
                        false))
                        //?} else if >=1.21.2 {
                        /*net.minecraft.util.TriState.FALSE, false))
                        *///?} else {
                        /*false, false))
                        *///?}
                .setLightmapState(RenderStateShard.LIGHTMAP);
        if (item) setup.setOverlayState(RenderStateShard.OVERLAY);
        if (translucent) setup.setOutputState(RenderStateShard.ITEM_ENTITY_TARGET);
        //? if >=1.21.5 {
        var pipeline = item ? (translucent ? RenderPipelines.ITEM_ENTITY_TRANSLUCENT_CULL : RenderPipelines.ENTITY_CUTOUT)
                : key.kind() == 0 ? RenderPipelines.SOLID
                : translucent ? RenderPipelines.TRANSLUCENT_MOVING_BLOCK : RenderPipelines.CUTOUT;
        return RenderType.create(name, 1536, false, translucent, pipeline, setup.createCompositeState(item));
        //?} else {
        /*setup.setShaderState(item
                ? (translucent ? RenderStateShard.RENDERTYPE_ITEM_ENTITY_TRANSLUCENT_CULL_SHADER : RenderStateShard.RENDERTYPE_ENTITY_CUTOUT_SHADER)
                : key.kind() == 0 ? RenderStateShard.RENDERTYPE_SOLID_SHADER
                : translucent ? RenderStateShard.RENDERTYPE_TRANSLUCENT_MOVING_BLOCK_SHADER : RenderStateShard.RENDERTYPE_CUTOUT_SHADER)
                .setTransparencyState(translucent ? RenderStateShard.TRANSLUCENT_TRANSPARENCY : RenderStateShard.NO_TRANSPARENCY);
        return RenderType.create(name, item ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.BLOCK,
                VertexFormat.Mode.QUADS, 1536, false, translucent, setup.createCompositeState(item));
        *///?}
        //?}
    }
}
