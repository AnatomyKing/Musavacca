package space.anatomyuniverse.musavacca.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;

import java.util.List;
import java.util.function.Consumer;

//? if >=1.21.10 {
/*import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
*///?}
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else if >=1.21.10 <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?} else {
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
//?}
//? if >=1.21.10 {
/*import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.client.event.RegisterDebugEntriesEvent;
*///?}

@EventBusSubscriber(modid = MusaCore.MOD_ID, value = Dist.CLIENT)
public final class HexDebugOverlay {
    private HexDebugOverlay() {}

    private static DataComponentMap getLookedAtComponents() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockEntity blockEntity = mc.level.getBlockEntity(hit.getBlockPos());
        if (blockEntity == null) return null;
        var type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
        return type != null && type.getNamespace().equals("minecraft") ? blockEntity.components() : blockEntity.collectComponents();
    }

    private static void addHexDebugLines(Consumer<String> sink) {
        DataComponentMap components = getLookedAtComponents();
        if (components == null) return;
        Integer hex = components.get(ModDataComponents.HEX_COLOR.get());
        if (hex != null) {
            sink.accept("hex_color: " + MusavaccaTints.formatHex(hex));
        }
        List<Integer> multi = components.get(ModDataComponents.MULTI_HEX_COLOR.get());
        if (multi == null) return;
        sink.accept("multi_hex_color:");
        for (int index = 0; index < multi.size(); index++) {
            int color = MusavaccaTints.multiColor(multi, index);
            sink.accept("  [" + index + "]: " + (color == MusavaccaTints.NO_TINT ? "none" : MusavaccaTints.formatHex(color)));
        }
    }

    //? if >=1.21.10 {
    /*@SubscribeEvent
    public static void registerDebugEntries(RegisterDebugEntriesEvent event) {
        //? if >=1.21.11 {
        /^Identifier id = Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "hex_debug_overlay");
        ^///?} else {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "hex_debug_overlay");
        //?}
        event.register(
                id,
                new DebugScreenEntry() {
                    @Override
                    public void display(DebugScreenDisplayer displayer, Level level, LevelChunk clientChunk, LevelChunk serverChunk) {
                        addHexDebugLines(displayer::addLine);
                    }

                    @Override
                    public boolean isAllowed(boolean reducedDebugInfo) {
                        return true;
                    }
                });
    }
    *///?}
    //? if <1.21.10 {
    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        addHexDebugLines(event.getRight()::add);
    }
    //?}
}
