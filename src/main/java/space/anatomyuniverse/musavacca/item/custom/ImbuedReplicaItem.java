package space.anatomyuniverse.musavacca.item.custom;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import space.anatomyuniverse.musavacca.component.ModDataComponents;

public final class ImbuedReplicaItem extends BlockItem {
    public ImbuedReplicaItem(Block block, Properties properties) {
        super(block, properties
                //? if >=1.21.2 {
                .useBlockDescriptionPrefix()
                //?}
        );
    }

    @Override
    public Component getName(ItemStack stack) {
        var material = stack.get(ModDataComponents.ORIGINAL_STATE.get());
        String shape = material != null && material.getBlock() instanceof StairBlock ? "imbued_stairs"
                : material != null && material.getBlock() instanceof SlabBlock ? "imbued_slab" : "imbued_block";
        return Component.translatable("block.musavacca." + shape);
    }
}
