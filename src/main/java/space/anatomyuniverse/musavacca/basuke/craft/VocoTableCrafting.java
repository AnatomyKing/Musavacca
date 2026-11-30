package space.anatomyuniverse.musavacca.basuke.craft;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.basuke.craft.VocoTableCraftingRecipes.Recipe;
import space.anatomyuniverse.musavacca.basuke.eating.VocoTableEatingLogic;
import space.anatomyuniverse.musavacca.block.custom.VocoTableBlock;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;
import space.anatomyuniverse.musavacca.entity.mob.basuke.Basuke;

public final class VocoTableCrafting {
    private VocoTableCrafting() {}

    @Nullable
    public static Recipe findActiveRecipe(@NotNull Basuke basuke, @NotNull ServerLevel level, @NotNull ItemStack edibleStack) {
        if (edibleStack.isEmpty() || !basuke.isBoundToVocoTable()) {
            return null;
        }
        BlockPos tablePos = basuke.getVocoTablePos();
        if (tablePos == null) return null;
        BlockState state = level.getBlockState(tablePos);
        if (!(state.getBlock() instanceof VocoTableBlock)
                || !state.hasProperty(VocoTableBlock.ROTARY_DIALERS)
                || !state.getValue(VocoTableBlock.ROTARY_DIALERS)) {
            return null;
        }
        if (!(level.getBlockEntity(tablePos) instanceof VocoTableBlockEntity tableBe)) {
            return null;
        }
        ItemStack displayedStack = tableBe.getDisplayedItem();
        if (displayedStack.isEmpty()) return null;
        Recipe recipe = VocoTableCraftingRecipes.findMatchingRecipe(level, displayedStack, edibleStack);
        if (recipe == null) return null;
        ItemStack resultStack = recipe.createResultStack();
        long count = (long) tableBe.getDisplayedItemCount() * recipe.resultCount();
        if (count > Integer.MAX_VALUE || (count > 1 && resultStack.getMaxStackSize() <= 1)) return null;
        return recipe;
    }

    public static boolean completeActiveRecipe(
            @NotNull Basuke basuke, @NotNull ServerLevel level, @NotNull ItemStack edibleStack, @NotNull Recipe recipe) {
        BlockPos tablePos = basuke.getVocoTablePos();
        if (tablePos == null) return false;
        if (!(level.getBlockEntity(tablePos) instanceof VocoTableBlockEntity tableBe)) {
            return false;
        }
        if (!recipe.sameAs(findActiveRecipe(basuke, level, edibleStack))) return false;
        ItemStack resultStack = recipe.createResultStack();
        int count = tableBe.getDisplayedItemCount() * recipe.resultCount();
        tableBe.setDisplayedItem(resultStack, count);
        edibleStack.shrink(1);
        basuke.setItemInHand(InteractionHand.MAIN_HAND, edibleStack.isEmpty() ? ItemStack.EMPTY : edibleStack);
        VocoTableEatingLogic.playCompletionEffects(level, tablePos);
        return true;
    }
}
