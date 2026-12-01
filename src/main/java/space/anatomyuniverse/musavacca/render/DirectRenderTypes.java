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
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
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
    private enum Pass {
        SOLID(false, false), CUTOUT(false, false), TRANSLUCENT(false, true),
        ITEM_CUTOUT(true, false), ITEM_TRANSLUCENT(true, true),
        GLINT_CUTOUT(true, false), GLINT_TRANSLUCENT(true, true),
        SPECIAL_GLINT_CUTOUT(true, false), SPECIAL_GLINT_TRANSLUCENT(true, true);

        final boolean item;
        final boolean translucent;

        Pass(boolean item, boolean translucent) {
            this.item = item;
            this.translucent = translucent;
        }
    }

    private static final Map<Key, RenderType> TYPES = new HashMap<>();
    //? if >=1.21.11 {
    /*private record Key(Identifier texture, Pass pass) {}
    *///?} else {
    private record Key(ResourceLocation texture, Pass pass) {}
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
        boolean solid = layer == ChunkSectionLayer.SOLID;
            //?} else {
            /*RenderType layer) {
        boolean solid = layer == RenderType.solid();
            *///?}
        return get(new Key(texture, solid ? Pass.SOLID : translucent(layer) ? Pass.TRANSLUCENT : Pass.CUTOUT));
    }

    static boolean translucent(
            //? if >=1.21.6 {
            ChunkSectionLayer layer) {
        return switch (layer) {
            case SOLID, CUTOUT -> false;
            //? if <1.21.11 {
            case CUTOUT_MIPPED -> false;
            //?}
            case null, default -> true;
        };
            //?} else {
            /*RenderType layer) {
        return layer != RenderType.solid() && layer != RenderType.cutout() && layer != RenderType.cutoutMipped();
            *///?}
    }

    public static RenderType item(
            //? if >=1.21.11 {
            /*Identifier texture,
            *///?} else {
            ResourceLocation texture,
            //?}
            boolean translucent) {
        return get(new Key(texture, translucent ? Pass.ITEM_TRANSLUCENT : Pass.ITEM_CUTOUT));
    }

    //? if >=26.3 {
    /*public static RenderType itemGlint(Identifier texture, boolean translucent, boolean special) {
        Pass pass = special ? (translucent ? Pass.SPECIAL_GLINT_TRANSLUCENT : Pass.SPECIAL_GLINT_CUTOUT)
                : (translucent ? Pass.GLINT_TRANSLUCENT : Pass.GLINT_CUTOUT);
        return get(new Key(texture, pass));
    }
    *///?}

    public static void clear() { TYPES.clear(); }

    private static RenderType get(Key key) {
        return TYPES.computeIfAbsent(key, DirectRenderTypes::create);
    }

    private static RenderType create(Key key) {
        Pass pass = key.pass();
        boolean item = pass.item;
        boolean translucent = pass.translucent;
        String name = "musavacca_direct_" + pass.ordinal();
        //? if >=1.21.11 {
        /*//? if >=26.1 {
        /^var itemPipeline = translucent ? RenderPipelines.ITEM_TRANSLUCENT : RenderPipelines.ITEM_CUTOUT;
        ^///?} else {
        var itemPipeline = translucent ? RenderPipelines.ITEM_ENTITY_TRANSLUCENT_CULL : RenderPipelines.ENTITY_CUTOUT;
        //?}
        var pipeline = item ? itemPipeline : (pass == Pass.SOLID ? RenderTypes.solidMovingBlock()
                : translucent ? RenderTypes.translucentMovingBlock() : RenderTypes.cutoutMovingBlock()).pipeline();
        //? if >=26.3 {
        /^boolean glint = pass == Pass.GLINT_CUTOUT || pass == Pass.GLINT_TRANSLUCENT;
        boolean specialGlint = pass == Pass.SPECIAL_GLINT_CUTOUT || pass == Pass.SPECIAL_GLINT_TRANSLUCENT;
        if (glint) pipeline = translucent ? RenderPipelines.ITEM_TRANSLUCENT_GLINT : RenderPipelines.ITEM_CUTOUT_GLINT;
        if (specialGlint) pipeline = translucent ? RenderPipelines.ITEM_TRANSLUCENT_GLINT_SPECIAL : RenderPipelines.ITEM_CUTOUT_GLINT_SPECIAL;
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
        /^if (glint || specialGlint) setup.withTexture("GlintSampler", ItemFeatureRenderer.ENCHANTED_GLINT_ITEM)
                .setTextureTransform(TextureTransform.GLINT_TEXTURING);
        if (translucent) setup.setOitPipelines(!item ? RenderPipelines.OIT_TRANSLUCENT_BLOCK
                : glint ? RenderPipelines.OIT_ITEM_GLINT
                : specialGlint ? RenderPipelines.OIT_ITEM_GLINT_SPECIAL : RenderPipelines.OIT_ITEM);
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
                : pass == Pass.SOLID ? RenderPipelines.SOLID
                : translucent ? RenderPipelines.TRANSLUCENT_MOVING_BLOCK : RenderPipelines.CUTOUT;
        return RenderType.create(name, 1536, false, translucent, pipeline, setup.createCompositeState(item));
        //?} else {
        /*setup.setShaderState(item
                ? (translucent ? RenderStateShard.RENDERTYPE_ITEM_ENTITY_TRANSLUCENT_CULL_SHADER : RenderStateShard.RENDERTYPE_ENTITY_CUTOUT_SHADER)
                : pass == Pass.SOLID ? RenderStateShard.RENDERTYPE_SOLID_SHADER
                : translucent ? RenderStateShard.RENDERTYPE_TRANSLUCENT_MOVING_BLOCK_SHADER : RenderStateShard.RENDERTYPE_CUTOUT_SHADER)
                .setTransparencyState(translucent ? RenderStateShard.TRANSLUCENT_TRANSPARENCY : RenderStateShard.NO_TRANSPARENCY);
        return RenderType.create(name, item ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.BLOCK,
                VertexFormat.Mode.QUADS, 1536, false, translucent, setup.createCompositeState(item));
        *///?}
        //?}
    }
}
