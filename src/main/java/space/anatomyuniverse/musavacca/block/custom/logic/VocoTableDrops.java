package space.anatomyuniverse.musavacca.block.custom.logic;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.block.ModBlocks;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoReceptorLogic.ReceptorPosition;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;

@EventBusSubscriber(modid = MusaCore.MOD_ID)
public final class VocoTableDrops {
    private VocoTableDrops() {}

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!event.getState().is(ModBlocks.VOCO_TABLE.get()) || !(event.getBlockEntity() instanceof VocoTableBlockEntity table)) return;
        var pos = event.getPos();
        for (ReceptorPosition receptor : ReceptorPosition.values()) {
            var candle = table.candle(receptor);
            if (candle == null) continue;
            Vec3 drop = VocoTableCandleVoxelShapes.dropPosition(event.getLevel(), pos, receptor, candle);
            dropStacks(event, drop, candle.item(), candle.count());
        }
        if (table.hasDisplayedItem()) {
            Vec3 drop = new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
            dropStacks(event, drop, table.getDisplayedItem(), table.getDisplayedItemCount());
        }
    }

    private static void dropStacks(BlockDropsEvent event, Vec3 pos, ItemStack item, int remaining) {
        int maxStackSize = Math.max(1, item.getMaxStackSize());
        while (remaining > 0) {
            int count = Math.min(remaining, maxStackSize);
            event.getDrops().add(new ItemEntity(event.getLevel(), pos.x, pos.y, pos.z, item.copyWithCount(count)));
            remaining -= count;
        }
    }
}
