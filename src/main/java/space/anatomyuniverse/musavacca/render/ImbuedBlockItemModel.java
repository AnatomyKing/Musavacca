package space.anatomyuniverse.musavacca.render;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.ImbuedBlock;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;
import space.anatomyuniverse.musavacca.tint.SpriteTint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;

//? if >=1.21.11 {
/*import net.minecraft.client.renderer.rendertype.RenderType;
*///?} else {
import net.minecraft.client.renderer.RenderType;
//?}
//? if >=26.1 {
/*import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
//?}
//? if >=26.3 {
/*import net.minecraft.client.resources.model.geometry.ItemQuads;
*///?}
//? if >=1.21.5 <26.1 {
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.item.BlockModelWrapper;
//?}
//? if >=1.21.4 {
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
//?}
//? if >=1.21.5 {
import com.google.common.base.Suppliers;
import org.joml.Vector3f;
//?} else {
/*import net.minecraft.client.resources.model.BakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
*///?}
//? if >=1.21.4 <1.21.5 {
/*import net.minecraft.client.resources.model.DelegateBakedModel;
*///?} else if <1.21.4 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
*///?}

public final class ImbuedBlockItemModel {
    private static final Direction[] DIRECTIONS = Direction.values();

    private ImbuedBlockItemModel() {}

    private record Appearance(BlockState material, int hex, long revision) {
        @Nullable
        static Appearance from(ItemStack stack) {
            BlockState material = ImbuedBlock.material(stack);
            int hex = stack.getOrDefault(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.NO_TINT);
            return ImbuedBlock.supportedMaterial(material) && MusavaccaTints.hasTint(hex)
                    ? new Appearance(material, hex, SpriteTint.revision()) : null;
        }
    }

    private record Mesh(List<BakedQuad> quads, Map<RenderType, List<BakedQuad>> groups,
            //? if >=26.1 {
            /*Material.Baked particle
            *///?} else {
            TextureAtlasSprite particle
            //?}
            //? if <1.21.5 {
            /*, BakedModel model
            *///?}
    ) {
        void touch() {
            for (BakedQuad quad : quads) SpriteTint.touch(BlockTint.sprite(quad));
        }
    }

    private static void collect(Function<Direction, List<BakedQuad>> faces, Consumer<BakedQuad> output) {
        for (Direction side : DIRECTIONS) faces.apply(side).forEach(output);
        faces.apply(null).forEach(output);
    }

    @Nullable
    private static Mesh prepare(Appearance appearance) {
        BlockState material = appearance.material();
        var mc = Minecraft.getInstance();
        Map<Boolean, List<BakedQuad>> source = new TreeMap<>();
        //? if >=26.1 {
        /*var model = mc.getModelManager().getBlockStateModelSet().get(material);
        List<BlockStateModelPart> parts = new ArrayList<>();
        *///?} else if >=1.21.5 {
        var model = mc.getBlockRenderer().getBlockModel(material);
        List<BlockModelPart> parts = new ArrayList<>();
        //?}
        //? if >=1.21.5 {
        model.collectParts(RandomSource.create(42), parts);
        for (var part : parts) {
            //? if >=26.1 {
            /*collect(part::getQuads, quad -> source.computeIfAbsent(DirectRenderTypes.translucent(quad.materialInfo().layer()),
                    ignored -> new ArrayList<>()).add(quad));
            *///?} else {
            boolean translucent = DirectRenderTypes.translucent(part.getRenderType(material));
            collect(part::getQuads, source.computeIfAbsent(translucent, ignored -> new ArrayList<>())::add);
            //?}
        }
        //?} else {
        /*BakedModel model = mc.getBlockRenderer().getBlockModel(material);
        for (RenderType layer : model.getRenderTypes(material, RandomSource.create(42), ModelData.EMPTY)) {
            var faces = source.computeIfAbsent(DirectRenderTypes.translucent(layer), ignored -> new ArrayList<>());
            collect(side -> model.getQuads(material, side, RandomSource.create(42), ModelData.EMPTY, layer), faces::add);
        }
        *///?}
        BlockTint tint = BlockTint.forImbued(appearance.hex());
        tint.prepareMaterial(source.values(), (faces, side) -> side == null ? faces : List.of());
        List<BakedQuad> quads = new ArrayList<>();
        Map<RenderType, List<BakedQuad>> groups = new LinkedHashMap<>();
        source.forEach((translucent, faces) -> {
            for (BakedQuad quad : faces) {
                BakedQuad face = tint.apply(quad);
                if (face == null) continue;
                boolean recolored = face != quad;
                BakedQuad colored = BlockTint.bake(face, recolored ? 0xFFFFFF : MusavaccaTints.NO_TINT, recolored, true, Vec3.ZERO);
                RenderType type = DirectRenderTypes.item(BlockTint.sprite(colored).atlasLocation(), translucent);
                //? if >=26.1 {
                /*colored = itemMaterial(colored, type);
                *///?}
                groups.computeIfAbsent(type, ignored -> new ArrayList<>()).add(colored);
                quads.add(colored);
            }
        });
        if (quads.isEmpty()) return null;
        groups.replaceAll((type, faces) -> List.copyOf(faces));
        return new Mesh(List.copyOf(quads), groups,
                //? if >=26.1 {
                /*parts.getFirst().particleMaterial()
                *///?} else if >=1.21.5 {
                parts.getFirst().particleIcon()
                //?} else {
                /*model.getParticleIcon(ModelData.EMPTY), model
                *///?}
        );
    }

    //? if >=26.1 {
    /*private static BakedQuad itemMaterial(BakedQuad quad, RenderType type) {
        var info = quad.materialInfo();
        //? if >=26.3 {
        /^var texture = info.sprite().atlasLocation();
        boolean translucent = DirectRenderTypes.translucent(info.layer());
        ^///?}
        var material = new BakedQuad.MaterialInfo(info.sprite(), info.layer(), type,
                //? if >=26.3 {
                /^DirectRenderTypes.itemGlint(texture, translucent, false),
                DirectRenderTypes.itemGlint(texture, translucent, true),
                info.tintIndex(), info.shadeDirectionOverride(),
                ^///?} else {
                info.tintIndex(), info.shade(),
                //?}
                info.lightEmission(), info.ambientOcclusion());
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(),
                material, quad.bakedNormals(), quad.bakedColors());
    }
    *///?}

    public static void register(ModelEvent.ModifyBakingResult event) {
        var id = BuiltInRegistries.ITEM.getKey(ModBlocks.IMBUED_BLOCK.get().asItem());
        //? if >=1.21.4 {
        Cache<Appearance, ItemModel> cache = CacheBuilder.newBuilder().maximumSize(128).build();
        event.getBakingResult().itemStackModels().computeIfPresent(id, (key, fallback) ->
                (state, stack, resolver, display, level, owner, seed) -> {
                    Appearance appearance = Appearance.from(stack);
                    ItemModel model = appearance == null ? fallback : cache.asMap().computeIfAbsent(appearance, value -> {
                        Mesh mesh = prepare(value);
                        return mesh == null ? fallback : model(value, mesh);
                    });
                    model.update(state, stack, resolver, display, level, owner, seed);
                });
        //?} else {
        /*Cache<Appearance, List<BakedModel>> cache = CacheBuilder.newBuilder().maximumSize(128).build();
        var key = new ModelResourceLocation(id, "inventory");
        event.getModels().computeIfPresent(key, (ignored, fallback) -> new BakedModelWrapper<BakedModel>(fallback) {
            @Override
            public BakedModel applyTransform(ItemDisplayContext display, PoseStack pose, boolean leftHand) {
                BakedModel transformed = super.applyTransform(display, pose, leftHand);
                return transformed == fallback ? this : transformed;
            }

            @Override
            //? if >=1.21.2 {
            public List<BakedModel> getRenderPasses(ItemStack stack) {
            //?} else {
            /^public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            ^///?}
                Appearance appearance = Appearance.from(stack);
                List<BakedModel> passes = appearance == null ? null : cache.asMap().computeIfAbsent(appearance, value -> {
                    Mesh mesh = prepare(value);
                    if (mesh == null) return List.of();
                    List<BakedModel> models = new ArrayList<>();
                    mesh.groups().forEach((type, quads) -> models.add(legacy(fallback, quads, type)));
                    return List.copyOf(models);
                });
                if (passes != null && !passes.isEmpty()) return passes;
                //? if >=1.21.2 {
                return super.getRenderPasses(stack);
                //?} else {
                /^return super.getRenderPasses(stack, fabulous);
                ^///?}
            }
        });
        *///?}
    }

    //? if >=1.21.4 {
    private static ItemModel model(Appearance appearance, Mesh mesh) {
        //? if >=1.21.5 {
        //? if >=26.1 {
        /*var extents = Suppliers.ofInstance(CuboidItemModelWrapper.computeExtents(mesh.quads()));
        *///?} else {
        var extents = Suppliers.ofInstance(BlockModelWrapper.computeExtents(mesh.quads()));
        //?}
        //?}
        //? if >=1.21.6 {
        boolean animated = mesh.quads().stream().anyMatch(quad ->
                //? if >=1.21.9 {
                /*BlockTint.sprite(quad).contents().isAnimated()
                *///?} else {
                BlockTint.sprite(quad).isAnimated()
                //?}
        );
        //?}
        List<ItemModel> layers = new ArrayList<>();
        mesh.groups().forEach((type, quads) -> {
            //? if >=26.3 {
            /*var packed = ItemQuads.split(quads);
            *///?} else if <1.21.5 {
            /*var model = legacy(mesh.model(), quads, type);
            *///?}
            layers.add((state, stack, resolver, display, level, owner, seed) -> {
                var layer = state.newLayer();
                if (stack.hasFoil()) layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
                //? if >=1.21.5 {
                layer.setUsesBlockLight(true);
                layer.setExtents(extents);
                //? if >=26.3 {
                /*layer.setQuads(packed);
                *///?} else {
                layer.prepareQuadList().addAll(quads);
                //?}
                //? if >=26.1 {
                /*layer.setItemTransform(TRANSFORMS.getOrDefault(display, ItemTransform.NO_TRANSFORM));
                layer.setLocalTransform(IDENTITY);
                layer.setParticleMaterial(mesh.particle());
                *///?} else {
                layer.setTransform(TRANSFORMS.getOrDefault(display, ItemTransform.NO_TRANSFORM));
                layer.setParticleIcon(mesh.particle());
                layer.setRenderType(type);
                //?}
                //?} else {
                /*layer.setupBlockModel(model, type);
                *///?}
            });
        });
        return (state, stack, resolver, display, level, owner, seed) -> {
            //? if >=1.21.6 {
            if (animated) mesh.touch();
            //?} else {
            /*mesh.touch();
            *///?}
            //? if >=1.21.6 {
            state.appendModelIdentityElement(appearance);
            if (animated || stack.hasFoil()) state.setAnimated();
            if (stack.hasFoil()) state.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
            //?}
            for (ItemModel layer : layers) layer.update(state, stack, resolver, display, level, owner, seed);
        };
    }
    //?}

    //? if <1.21.5 {
    /*private static BakedModel legacy(BakedModel base, List<BakedQuad> quads, RenderType type) {
        //? if >=1.21.4 {
        return new DelegateBakedModel(base) {
        //?} else {
        /^return new BakedModelWrapper<BakedModel>(base) {
        ^///?}
            @Override
            public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
                if (side != null) return List.of();
                for (BakedQuad quad : quads) SpriteTint.touch(BlockTint.sprite(quad));
                return quads;
            }

            @Override
            public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
                return getQuads(state, side, random);
            }

            //? if <1.21.2 {
            /^@Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
                return List.of(type);
            }
            ^///?} else if <1.21.4 {
            /^@Override public List<RenderType> getRenderTypes(ItemStack stack) {
                return List.of(type);
            }
            ^///?}
        };
    }
    *///?}

    //? if >=1.21.5 {
    //? if >=26.1 {
    /*private static final org.joml.Matrix4fc IDENTITY = new org.joml.Matrix4f();
    *///?}
    private static final ItemTransform THIRD_PERSON = transform(75, 45, 0, 0, 2.5F, 0, 0.375F);
    private static final Map<ItemDisplayContext, ItemTransform> TRANSFORMS = Map.of(
            ItemDisplayContext.GUI, transform(30, 225, 0, 0, 0, 0, 0.625F),
            ItemDisplayContext.GROUND, transform(0, 0, 0, 0, 3, 0, 0.25F),
            ItemDisplayContext.FIXED, transform(0, 0, 0, 0, 0, 0, 0.5F),
            ItemDisplayContext.THIRD_PERSON_LEFT_HAND, THIRD_PERSON,
            ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, THIRD_PERSON,
            ItemDisplayContext.FIRST_PERSON_LEFT_HAND, transform(0, 225, 0, 0, 0, 0, 0.4F),
            ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, transform(0, 45, 0, 0, 0, 0, 0.4F));

    private static ItemTransform transform(float x, float y, float z, float tx, float ty, float tz, float scale) {
        return new ItemTransform(new Vector3f(x, y, z), new Vector3f(tx / 16, ty / 16, tz / 16), new Vector3f(scale));
    }
    //?}
}
