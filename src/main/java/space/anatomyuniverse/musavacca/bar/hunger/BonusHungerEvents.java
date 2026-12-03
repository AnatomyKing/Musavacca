package space.anatomyuniverse.musavacca.bar.hunger;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import space.anatomyuniverse.musavacca.bar.ModAttachments;
import space.anatomyuniverse.musavacca.item.ModItems;
import space.anatomyuniverse.musavacca.item.custom.potassium.PotassiumItem;

public final class BonusHungerEvents {
    private BonusHungerEvents() {}

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) refreshPlayer(player);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) refreshPlayer(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (player.isSpectator() || player.isUsingItem() || player.canEat(false) || !needsBonusFood(player)) return;
        ItemStack stack = event.getItemStack();
        FoodProperties food = getFoodProperties(stack, player);
        if (food == null || food.canAlwaysEat() || stack.getUseDuration(player) <= 0 || !PotassiumItem.allowsBonusEating(stack, player)) return;
        //? if >=1.21.2 {
        if (player.getCooldowns().isOnCooldown(stack)) return;
        //?} else {
        /*if (player.getCooldowns().isOnCooldown(stack.getItem())) return;
        *///?}
        player.startUsingItem(event.getHand());
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onStartUsingItem(LivingEntityUseItemEvent.Start event) {
        if (event.getDuration() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (getFoodProperties(event.getItem(), player) != null) data(player).reconcile(player.getFoodData());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinishUsingItem(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getItem();
        if (!stack.has(DataComponents.FOOD)) return;
        FoodProperties food = getFoodProperties(stack, player);
        if (food == null) return;
        data(player).eatOverflow(player.getFoodData(), food.nutrition(), food.saturation());
    }

    @SubscribeEvent
    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player) data(player).reconcile(player.getFoodData());
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BonusHungerData data = data(player);
        data.reconcile(player.getFoodData());
        data.heal(player);
        data.sync(player, false);
    }

    public static boolean canEat(Player player) {
        return !player.isSpectator() && (player.getFoodData().needsFood() || needsBonusFood(player));
    }

    private static boolean needsBonusFood(Player player) {
        if (getCapacity(player) == 0) return false;
        return player instanceof ServerPlayer serverPlayer ? data(serverPlayer).needsFood()
                : player.level().isClientSide() && ClientBonusHungerData.needsFood();
    }

    private static void refreshPlayer(ServerPlayer player) {
        BonusHungerData data = data(player);
        data.remember(player.getFoodData());
        data.sync(player, true);
    }

    private static BonusHungerData data(ServerPlayer player) {
        BonusHungerData data = player.getData(ModAttachments.BONUS_HUNGER);
        data.setCapacity(getCapacity(player));
        return data;
    }

    private static FoodProperties getFoodProperties(ItemStack stack, Player player) {
        //? if >=1.21.2 {
        return stack.has(DataComponents.CONSUMABLE) ? stack.get(DataComponents.FOOD) : null;
        //?} else {
        /*return stack.getFoodProperties(player);
        *///?}
    }

    public static int getCapacity(Player player) {
        int pieces = 0;
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.POTASSIUM_HELMET)) pieces++;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.POTASSIUM_CHESTPLATE)) pieces++;
        if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.POTASSIUM_LEGGINGS)) pieces++;
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.POTASSIUM_BOOTS)) pieces++;
        return pieces * BonusHungerData.FOOD_PER_PIECE;
    }
}
