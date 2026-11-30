package space.anatomyuniverse.musavacca.render;

import net.minecraft.client.Minecraft;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
//? if >=26.3 {
/*import net.minecraft.client.resources.model.geometry.ItemQuads;
*///?}
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.ImbuedBlock;
import space.anatomyuniverse.musavacca.block.entity.renderer.LayeredBlockTint;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
//? if >=26.1 {
/*import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
//?}
//? if >=1.21.5 <26.1 {
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.item.BlockModelWrapper;
//?}
//? if >=1.21.4 {
import java.util.LinkedHashMap;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
//?}
//? if >=1.21.5 {
import com.google.common.base.Suppliers;
import org.joml.Vector3f;
//?}
//? if >=1.21.4 <1.21.5 {
/*import net.minecraft.client.resources.model.DelegateBakedModel;
*///?}
//? if <1.21.5 {
/*import net.minecraft.client.resources.model.BakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.minecraft.client.renderer.RenderType;
*///?}
//? if <1.21.4 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
*///?}

//? if <26.1 {
import net.minecraft.client.renderer.Sheets;
//?}

public final class ImbuedBlockItemModel {
    private ImbuedBlockItemModel() {}

    private record Appearance(BlockState material, int hex) {
        @Nullable
        static Appearance from(ItemStack stack) {
            BlockState material = ImbuedBlock.material(stack);
            int hex = stack.getOrDefault(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.NO_TINT);
            if (!ImbuedBlock.supportedMaterial(material) || !MusavaccaTints.hasTint(hex)) return null;
            return new Appearance(material, hex);
        }
    }

    private static void add(List<BakedQuad> output, List<BakedQuad> source, LayeredBlockTint tint, IntUnaryOperator index) {
        for (BakedQuad quad : source) tint.emit(quad, (face, color) -> {
            BakedQuad colored = color == MusavaccaTints.NO_TINT ? face
                    : LayeredBlockTint.bake(face, 0xFFFFFF, true, false, Vec3.ZERO);
            output.add(LayeredBlockTint.itemTintIndex(colored, color == MusavaccaTints.NO_TINT ? -1 : index.applyAsInt(color)));
        });
    }

    public static void register(ModelEvent.ModifyBakingResult event) {
        var id = BuiltInRegistries.ITEM.getKey(ModBlocks.IMBUED_BLOCK.get().asItem());
        //? if >=1.21.4 {
        Cache<Appearance, ItemModel> cache = CacheBuilder.newBuilder().maximumSize(128).build();
        event.getBakingResult().itemStackModels().computeIfPresent(id, (key, fallback) ->
                (state, stack, resolver, display, level, owner, seed) -> {
                    Appearance appearance = Appearance.from(stack);
                    ItemModel model = appearance == null ? fallback : cache.asMap().computeIfAbsent(appearance, value -> {
                        ItemModel prepared = prepare(value);
                        return prepared == null ? fallback : prepared;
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
                    BakedModel model = prepareFaces(value, color -> color, fallback);
                    return model == null ? List.of() : List.of(model);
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
    @Nullable
    private static ItemModel prepare(Appearance appearance) {
        Map<Integer, Integer> indices = new LinkedHashMap<>();
        IntUnaryOperator index = rgb -> indices.computeIfAbsent(0xFF000000 | rgb, color -> indices.size());
        //? if >=1.21.5 {
        BlockState material = appearance.material();
        LayeredBlockTint tint = LayeredBlockTint.forImbued(appearance.hex());
        var mc = Minecraft.getInstance();
        //? if >=26.1 {
        /*var model = mc.getModelManager().getBlockStateModelSet().get(material);
        List<BlockStateModelPart> parts = new ArrayList<>();
        *///?} else {
        var model = mc.getBlockRenderer().getBlockModel(material);
        List<BlockModelPart> parts = new ArrayList<>();
        //?}
        model.collectParts(RandomSource.create(42), parts);
        if (parts.isEmpty()) return null;
        tint.prepareMaterial(parts, (part, side) -> part.getQuads(side));
        List<BakedQuad> quads = new ArrayList<>();
        for (var part : parts) {
            for (Direction face : Direction.values()) add(quads, part.getQuads(face), tint, index);
            add(quads, part.getQuads(null), tint, index);
        }
        if (quads.isEmpty()) return null;
        //? if >=26.1 {
        /*var particle = parts.getFirst().particleMaterial();
        var extents = Suppliers.ofInstance(CuboidItemModelWrapper.computeExtents(quads));
        boolean animated = quads.stream().anyMatch(quad -> (quad.materialInfo().flags() & BakedQuad.FLAG_ANIMATED) != 0);
        *///?} else {
        var particle = parts.getFirst().particleIcon();
        var extents = Suppliers.ofInstance(BlockModelWrapper.computeExtents(quads));
        //? if >=1.21.9 {
        /*boolean animated = quads.stream().anyMatch(quad -> quad.sprite().contents().isAnimated());
        *///?} else if >=1.21.6 {
        boolean animated = quads.stream().anyMatch(quad -> quad.sprite().isAnimated());
        //?}
        //?}
        //? if >=26.3 {
        /*var itemQuads = ItemQuads.split(quads);
        *///?}
        //?} else {
        /*BakedModel model = prepareFaces(appearance, index);
        if (model == null) return null;
        *///?}
        int[] colors = indices.keySet().stream().mapToInt(Integer::intValue).toArray();
        return (state, stack, resolver, display, level, owner, seed) -> {
            var layer = state.newLayer();
            //? if >=1.21.6 {
            state.appendModelIdentityElement(appearance);
            if (animated) state.setAnimated();
            //?}
            if (stack.hasFoil()) {
                layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
                //? if >=1.21.6 {
                state.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
                state.setAnimated();
                //?}
            }
            //? if >=1.21.5 {
            layer.setUsesBlockLight(true);
            layer.setExtents(extents);
            //? if >=26.3 {
            /*layer.setQuads(itemQuads);
            *///?} else {
            layer.prepareQuadList().addAll(quads);
            //?}
            //? if >=26.1 {
            /*layer.setItemTransform(TRANSFORMS.getOrDefault(display, ItemTransform.NO_TRANSFORM));
            layer.setLocalTransform(IDENTITY);
            layer.setParticleMaterial(particle);
            *///?} else {
            layer.setTransform(TRANSFORMS.getOrDefault(display, ItemTransform.NO_TRANSFORM));
            layer.setParticleIcon(particle);
            //? if >=1.21.11 {
            /*layer.setRenderType(Sheets.translucentBlockItemSheet());
            *///?} else {
            layer.setRenderType(Sheets.translucentItemSheet());
            //?}
            //?}
            //?} else {
            /*layer.setupBlockModel(model, Sheets.translucentItemSheet());
            *///?}
            //? if >=26.1 {
            /*layer.tintLayers().addElements(0, colors);
            *///?} else {
            System.arraycopy(colors, 0, layer.prepareTintLayers(colors.length), 0, colors.length);
            //?}
        };
    }
    //?}

    //? if <1.21.5 {
    /*@Nullable
    private static BakedModel prepareFaces(Appearance appearance, IntUnaryOperator index
            //? if <1.21.4 {
            /^, BakedModel fallback
            ^///?}
    ) {
        BlockState material = appearance.material();
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(material);
        LayeredBlockTint tint = LayeredBlockTint.forImbued(appearance.hex());
        List<List<BakedQuad>> faces = new ArrayList<>(7);
        RandomSource random = RandomSource.create(42);
        for (Direction face : Direction.values()) {
            random.setSeed(42);
            faces.add(model.getQuads(material, face, random, ModelData.EMPTY, null));
        }
        random.setSeed(42);
        faces.add(model.getQuads(material, null, random, ModelData.EMPTY, null));
        if (faces.stream().allMatch(List::isEmpty)) return null;
        tint.prepareMaterial(List.of(faces), (parts, face) -> parts.get(face == null ? 6 : face.ordinal()));
        faces.replaceAll(source -> {
            List<BakedQuad> tinted = new ArrayList<>();
            add(tinted, source, tint, index);
            return List.copyOf(tinted);
        });
        //? if >=1.21.4 {
        return new DelegateBakedModel(model) {
        //?} else {
        /^return new BakedModelWrapper<BakedModel>(fallback) {
        ^///?}
            @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
                return faces.get(side == null ? 6 : side.ordinal());
            }
            @Override public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
                return getQuads(state, side, random);
            }
            //? if <1.21.2 {
            /^@Override public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
                return List.of(Sheets.translucentItemSheet());
            }
            ^///?} else if <1.21.4 {
            /^@Override public List<RenderType> getRenderTypes(ItemStack stack) {
                return List.of(Sheets.translucentItemSheet());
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
