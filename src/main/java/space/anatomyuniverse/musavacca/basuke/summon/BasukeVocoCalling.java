package space.anatomyuniverse.musavacca.basuke.summon;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import space.anatomyuniverse.musavacca.basuke.eating.VocoTableEatingLogic;
import space.anatomyuniverse.musavacca.block.entity.custom.VocoTableBlockEntity;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.entity.mob.basuke.Basuke;
import space.anatomyuniverse.musavacca.item.ModItems;
import space.anatomyuniverse.musavacca.item.custom.OpenVocoCallerItem;
import space.anatomyuniverse.musavacca.item.custom.SimCardItem;
import space.anatomyuniverse.musavacca.teleport.HexTeleportDirectory;

import java.util.UUID;

public final class BasukeVocoCalling {
    private static final String TAG_CALLING_PLAYER_UUID = "musavacca_voco_calling_player_uuid";

    private BasukeVocoCalling() {}

    @Nullable
    public static ActiveCalling findActiveCalling(@NotNull Basuke basuke, @NotNull ServerLevel level, @NotNull ItemStack simCardStack) {
        if (!isColoredSimCard(simCardStack)) return null;
        return findActiveCalling(basuke.getActiveVocoTable(level), level, simCardStack);
    }

    @Nullable
    private static ActiveCalling findActiveCalling(@Nullable VocoTableBlockEntity table, ServerLevel level, ItemStack simCardStack) {
        if (table == null || !isEmptyBananaPhone(table.getDisplayedItem())) return null;
        UUID givingPlayerUuid = readGivingPlayer(simCardStack);
        if (givingPlayerUuid == null) return null;
        int hexColor = simCardStack.get(ModDataComponents.HEX_COLOR.get()) & 0xFFFFFF;
        HexTeleportDirectory.PhoneRegistration registration =
                HexTeleportDirectory.get(level.getServer()).getPhoneRegistrationByHex(hexColor).orElse(null);
        if (registration == null || !registration.ownerUuid().equals(givingPlayerUuid)) {
            return null;
        }
        return new ActiveCalling(hexColor, givingPlayerUuid);
    }

    public static boolean completeActiveCalling(
            @NotNull Basuke basuke, @NotNull ServerLevel level, @NotNull ItemStack simCardStack, @NotNull ActiveCalling expectedCalling) {
        if (!isColoredSimCard(simCardStack)) return false;
        var table = basuke.getActiveVocoTable(level);
        if (table == null || !expectedCalling.equals(findActiveCalling(table, level, simCardStack))) return false;
        ItemStack recoveredSim = simCardStack.copyWithCount(1);
        clearGivingPlayer(recoveredSim);
        ItemStack recoveredPhone = table.getDisplayedItem().copyWithCount(1);
        OpenVocoCallerItem.setSim(recoveredPhone, recoveredSim);
        table.setDisplayedItem(recoveredPhone, 1);
        simCardStack.shrink(1);
        basuke.setItemInHand(InteractionHand.MAIN_HAND, simCardStack.isEmpty() ? ItemStack.EMPTY : simCardStack);
        VocoTableEatingLogic.playCompletionEffects(level, table.getBlockPos());
        return true;
    }

    public static void stampGivingPlayer(@NotNull ItemStack stack, @NotNull UUID playerUuid) {
        if (!isSimCard(stack)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(TAG_CALLING_PLAYER_UUID, playerUuid.toString()));
    }

    public static void clearGivingPlayer(@NotNull ItemStack stack) {
        if (!isSimCard(stack)) return;
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null || !customData.contains(TAG_CALLING_PLAYER_UUID)) {
            return;
        }
        CompoundTag tag = customData.copyTag();
        tag.remove(TAG_CALLING_PLAYER_UUID);
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
            return;
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    @Nullable
    private static UUID readGivingPlayer(@NotNull ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return null;
        CompoundTag tag = customData.copyTag();
        //? if >=1.21.5 {
        String uuidString = tag.getStringOr(TAG_CALLING_PLAYER_UUID, "");
        //?} else {
        /*String uuidString = tag.getString(TAG_CALLING_PLAYER_UUID);
        *///?}
        if (uuidString.isEmpty()) return null;
        try {
            return UUID.fromString(uuidString);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static boolean isSimCard(@NotNull ItemStack stack) {
        return stack.is(ModItems.SIM_CARD.get());
    }

    private static boolean isColoredSimCard(@NotNull ItemStack stack) {
        return isSimCard(stack) && SimCardItem.hasStoredHex(stack);
    }

    private static boolean isEmptyBananaPhone(@NotNull ItemStack stack) {
        return stack.is(ModItems.BANANA_PHONE.get()) && OpenVocoCallerItem.getSim(stack).isEmpty();
    }

    public record ActiveCalling(int hexColor, @NotNull UUID ownerUuid) {
        public ActiveCalling {
            hexColor &= 0xFFFFFF;
        }
    }
}
