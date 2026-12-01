package space.anatomyuniverse.musavacca.basuke.craft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.basuke.craft.VocoTableCraftingRecipes.Recipe;
import space.anatomyuniverse.musavacca.basuke.eating.VocoTableEatingLogic;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;
import space.anatomyuniverse.musavacca.entity.mob.basuke.Basuke;

public final class VocoTableCrafting {
    private VocoTableCrafting() {}

    @Nullable
    public static Recipe findActiveRecipe(@NotNull Basuke basuke, @NotNull ServerLevel level, @NotNull ItemStack edibleStack) {
        if (edibleStack.isEmpty()) return null;
        return findActiveRecipe(basuke.getActiveVocoTable(level), level, edibleStack);
    }

    @Nullable
    private static Recipe findActiveRecipe(@Nullable VocoTableBlockEntity table, ServerLevel level, ItemStack edibleStack) {
        if (table == null) return null;
        ItemStack displayedStack = table.getDisplayedItem();
        if (displayedStack.isEmpty()) return null;
        Recipe recipe = VocoTableCraftingRecipes.findMatchingRecipe(level, displayedStack, edibleStack);
        if (recipe == null) return null;
        long count = (long) table.getDisplayedItemCount() * recipe.resultCount();
        if (count > Integer.MAX_VALUE || (count > 1 && recipe.createResultStack().getMaxStackSize() <= 1)) return null;
        return recipe;
    }

    public static boolean completeActiveRecipe(
            @NotNull Basuke basuke, @NotNull ServerLevel level, @NotNull ItemStack edibleStack, @NotNull Recipe recipe) {
        var table = basuke.getActiveVocoTable(level);
        if (table == null || !recipe.sameAs(findActiveRecipe(table, level, edibleStack))) return false;
        int count = table.getDisplayedItemCount() * recipe.resultCount();
        table.setDisplayedItem(recipe.createResultStack(), count);
        edibleStack.shrink(1);
        basuke.setItemInHand(InteractionHand.MAIN_HAND, edibleStack.isEmpty() ? ItemStack.EMPTY : edibleStack);
        VocoTableEatingLogic.playCompletionEffects(level, table.getBlockPos());
        return true;
    }
}
