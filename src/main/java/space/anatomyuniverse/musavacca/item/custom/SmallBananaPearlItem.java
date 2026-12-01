package space.anatomyuniverse.musavacca.item.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.SmallBananaPearlBlock;

public class SmallBananaPearlItem extends Item {
    public SmallBananaPearlItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        BlockPos clickedPos = context.getClickedPos();
        BlockState clickedState = level.getBlockState(clickedPos);
        BlockPos placePos = clickedPos;
        BlockState newState;
        if (SmallBananaPearlBlock.canAcceptPearl(clickedState)) {
            newState = SmallBananaPearlBlock.increment(clickedState);
        } else {
            BlockPlaceContext placeContext = new BlockPlaceContext(context);
            placePos = placeContext.getClickedPos();
            if (!level.getBlockState(placePos).canBeReplaced(placeContext)) return InteractionResult.PASS;
            Direction facing = context.getHorizontalDirection().getOpposite();
            newState = ModBlocks.SMALL_BANANA_PEARL_BLOCK.get().defaultBlockState()
                    .setValue(SmallBananaPearlBlock.FACING, facing)
                    .setValue(SmallBananaPearlBlock.SMALL_PEARL_AMOUNT, 1);
        }
        if (!level.isClientSide()) {
            if (!level.setBlock(placePos, newState, Block.UPDATE_ALL)) return InteractionResult.PASS;
            playPlaceSound(level, placePos, newState, player);
            if (player == null || !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void playPlaceSound(Level level, BlockPos pos, BlockState state, Player player) {
        SoundType sound = state.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
    }
}
