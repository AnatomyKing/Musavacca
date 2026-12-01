package space.anatomyuniverse.musavacca.basuke.eating;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.basuke.craft.VocoTableCrafting;
import space.anatomyuniverse.musavacca.basuke.craft.VocoTableCraftingRecipes.Recipe;
import space.anatomyuniverse.musavacca.basuke.summon.BasukeVocoCalling;
import space.anatomyuniverse.musavacca.block.custom.logic.GlinsterLogic;
import space.anatomyuniverse.musavacca.entity.mob.basuke.Basuke;

public final class VocoTableEatingLogic {
    public static final int DEFAULT_EATING_TIME_TICKS = 28;

    private VocoTableEatingLogic() {}

    @Nullable
    public static Action findActiveAction(@NotNull Basuke basuke, @NotNull ServerLevel level, @NotNull ItemStack heldStack) {
        BasukeVocoCalling.ActiveCalling activeCalling = BasukeVocoCalling.findActiveCalling(basuke, level, heldStack);
        if (activeCalling != null) return new CallingAction(activeCalling);
        Recipe recipe = VocoTableCrafting.findActiveRecipe(basuke, level, heldStack);
        return recipe == null ? null : new CraftingAction(recipe);
    }

    public static void beforeItemInteraction(@NotNull Basuke basuke, @NotNull Player player, @NotNull InteractionHand hand) {
        if (basuke.level().isClientSide() || !player.getItemInHand(hand).isEmpty()) {
            return;
        }
        BasukeVocoCalling.clearGivingPlayer(basuke.getMainHandItem());
    }

    public static void afterItemInteraction(@NotNull Basuke basuke, @NotNull Player player, boolean wasHoldingNothing) {
        if (basuke.level().isClientSide() || !wasHoldingNothing) {
            return;
        }
        ItemStack heldStack = basuke.getMainHandItem();
        BasukeVocoCalling.stampGivingPlayer(heldStack, player.getUUID());
    }

    public static void playCompletionEffects(ServerLevel level, BlockPos tablePos) {
        GlinsterLogic.burst(level, tablePos);
        double x = tablePos.getX() + 0.5D;
        double y = tablePos.getY() + 1.20D;
        double z = tablePos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.85F, 1.35F);
        level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.65F);
    }

    public interface Action {
        default int eatingTimeTicks() {
            return DEFAULT_EATING_TIME_TICKS;
        }

        default boolean sameAs(@Nullable Action other) {
            return this.equals(other);
        }

        boolean complete(Basuke basuke, ServerLevel level, ItemStack heldStack);
    }

    private record CraftingAction(@NotNull Recipe recipe) implements Action {
        @Override
        public boolean sameAs(@Nullable Action other) {
            return other instanceof CraftingAction crafting && this.recipe.sameAs(crafting.recipe);
        }

        @Override
        public boolean complete(Basuke basuke, ServerLevel level, ItemStack heldStack) {
            return VocoTableCrafting.completeActiveRecipe(basuke, level, heldStack, this.recipe);
        }
    }

    private record CallingAction(@NotNull BasukeVocoCalling.ActiveCalling activeCalling) implements Action {
        @Override
        public boolean complete(Basuke basuke, ServerLevel level, ItemStack heldStack) {
            return BasukeVocoCalling.completeActiveCalling(basuke, level, heldStack, this.activeCalling);
        }
    }
}
