package space.anatomyuniverse.musavacca.basuke.craft;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.ImbuedBlock;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.item.ModItems;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

import java.util.Set;

public final class VocoTableCraftingRecipes {
    private static final Set<String> WOOD_SHAPES =
            Set.of("stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "button", "pressure_plate",
                    "sign", "hanging_sign", "mosaic", "mosaic_stairs", "mosaic_slab");

    private VocoTableCraftingRecipes() {}

    @Nullable
    public static Recipe findMatchingRecipe(ServerLevel level, ItemStack displayed, ItemStack ingredient) {
        if (displayed.isEmpty() || ingredient.isEmpty()) return null;
        if (ingredient.is(ModBlocks.HEX_BLOCK.get().asItem()))
            return recipe(displayed, ingredient, colorResult(displayed, ingredient));
        if (displayed.is(ModItems.FRACTURED_POTASSIUM_UPGRADE_SMITHING_TEMPLATE.get())
                && ingredient.is(ModItems.POTASSIUM_INGOT.get()))
            return recipe(displayed, ingredient, new ItemStack(ModItems.POTASSIUM_UPGRADE_SMITHING_TEMPLATE.get()));

        boolean imbued = displayed.is(ModBlocks.IMBUED_BLOCK.get().asItem());
        ItemStack source = imbued ? materialItem(displayed) : displayed;
        ItemStack sample = imbued && ingredient.is(ModBlocks.IMBUED_BLOCK.get().asItem()) ? materialItem(ingredient) : ingredient;
        if (source.isEmpty() || sample.isEmpty()) return null;
        if (!ItemStack.isSameItemSameComponents(source, new ItemStack(source.getItem()))) return null;
        ItemStack result = shapeResult(level, source, sample);
        if (imbued && !result.isEmpty()) {
            BlockState material = ImbuedBlock.materialForImbuing(result);
            if (material == null) return null;
            ItemStack replica = displayed.copyWithCount(result.getCount());
            replica.set(ModDataComponents.ORIGINAL_STATE.get(), material);
            replica.remove(DataComponents.BLOCK_STATE);
            result = replica;
        }
        return recipe(displayed, ingredient, result);
    }

    private static ItemStack colorResult(ItemStack displayed, ItemStack flower) {
        int hex = MusavaccaTints.stored(flower.getOrDefault(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.NO_TINT));
        boolean colored = MusavaccaTints.hasTint(hex);
        ItemStack result;
        if (displayed.is(ModItems.MUSAVACCA_DOOR.get()) || displayed.is(ModItems.MUSAVACCA_IMBUED_DOOR.get())) {
            var door = colored ? ModItems.MUSAVACCA_IMBUED_DOOR.get() : ModItems.MUSAVACCA_DOOR.get();
            result = displayed.transmuteCopy(door, 1);
            result.set(DataComponents.BLOCK_STATE, door.getDefaultInstance().get(DataComponents.BLOCK_STATE));
        } else if (displayed.is(ModItems.SIM_CARD.get()) || displayed.is(ModBlocks.MUSAVACCA_TRAPDOOR.get().asItem())) {
            result = displayed.copyWithCount(1);
        } else {
            BlockState material = ImbuedBlock.materialForImbuing(displayed);
            if (material == null) return ItemStack.EMPTY;
            if (!colored) return displayed.is(ModBlocks.IMBUED_BLOCK.get().asItem()) ? ImbuedBlock.restore(displayed) : ItemStack.EMPTY;
            result = displayed.transmuteCopy(ModBlocks.IMBUED_BLOCK.get(), 1);
            result.set(ModDataComponents.ORIGINAL_STATE.get(), material);
            result.remove(DataComponents.BLOCK_STATE);
        }
        if (colored) result.set(ModDataComponents.HEX_COLOR.get(), hex);
        else result.remove(ModDataComponents.HEX_COLOR.get());
        return result;
    }

    private static ItemStack materialItem(ItemStack stack) {
        BlockState material = ImbuedBlock.materialForImbuing(stack);
        return material == null ? ItemStack.EMPTY : new ItemStack(material.getBlock());
    }

    private static ItemStack shapeResult(ServerLevel level, ItemStack source, ItemStack sample) {
        SingleRecipeInput input = new SingleRecipeInput(source.copyWithCount(1));
        //? if >=1.21.2 {
        var recipes = level.recipeAccess().recipeMap().byType(RecipeType.STONECUTTING);
        //?} else {
        /*var recipes = level.getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING);
        *///?}
        for (var holder : recipes) {
            StonecutterRecipe stonecutting = holder.value();
            if (!stonecutting.matches(input, level)) continue;
            //? if >=26.1 {
            /*ItemStack result = stonecutting.assemble(input);
            *///?} else {
            ItemStack result = stonecutting.assemble(input, level.registryAccess());
            //?}
            if (result.isEmpty() || !result.is(sample.getItem()) || result.is(source.getItem())) continue;
            if (!ItemStack.isSameItemSameComponents(result, new ItemStack(result.getItem()))) continue;
            return result;
        }
        var from = BuiltInRegistries.ITEM.getKey(source.getItem());
        var to = BuiltInRegistries.ITEM.getKey(sample.getItem());
        if (!from.getNamespace().equals(to.getNamespace()) || !from.getPath().endsWith("_planks")) return ItemStack.EMPTY;
        String wood = from.getPath().substring(0, from.getPath().length() - "_planks".length());
        String prefix = wood + "_";
        if (!to.getPath().startsWith(prefix)) return ItemStack.EMPTY;
        String shape = to.getPath().substring(prefix.length());
        return WOOD_SHAPES.contains(shape) ? new ItemStack(sample.getItem(), shape.endsWith("slab") ? 2 : 1) : ItemStack.EMPTY;
    }

    @Nullable
    private static Recipe recipe(ItemStack displayed, ItemStack ingredient, ItemStack result) {
        if (result.isEmpty() || (result.getCount() == 1 && ItemStack.isSameItemSameComponents(displayed, result))) return null;
        return new Recipe(displayed.copyWithCount(1), ingredient.copyWithCount(1), result);
    }

    public record Recipe(ItemStack display, ItemStack ingredient, ItemStack result) {
        public int resultCount() {
            return result.getCount();
        }

        public ItemStack createResultStack() {
            return result.copyWithCount(1);
        }

        public boolean sameAs(@Nullable Recipe other) {
            return other != null && ItemStack.matches(display, other.display)
                    && ItemStack.matches(ingredient, other.ingredient) && ItemStack.matches(result, other.result);
        }
    }
}
