package space.anatomyuniverse.musavacca.bar.hunger;

//? if >=1.21.11 {
/*import net.minecraft.world.level.gamerules.GameRules;
*///?} else {
import net.minecraft.world.level.GameRules;
//?}
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import space.anatomyuniverse.musavacca.bar.ModAttachments;
import space.anatomyuniverse.musavacca.item.ModItems;
import space.anatomyuniverse.musavacca.item.custom.potassium.PotassiumItem;

public final class BonusHungerEvents {
    private BonusHungerEvents() {}

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            refreshPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            refreshPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!hasBonusHunger(player)) return;
        ItemStack stack = event.getItemStack();
        FoodProperties food = getFoodProperties(stack);
        if (food == null || player.getFoodData().needsFood() || food.canAlwaysEat() || !PotassiumItem.allowsBonusEating(stack, player)) return;
        if (player.level().isClientSide()) {
            if (!ClientBonusHungerData.needsFood()) return;
            player.startUsingItem(event.getHand());
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        BonusHungerData data = getBonusHungerData(serverPlayer);
        if (!data.needsFood()) return;
        data.setForceBonusEating(true);
        serverPlayer.startUsingItem(event.getHand());
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFinishUsingItem(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!hasBonusHunger(player)) return;
        ItemStack stack = event.getItem();
        FoodProperties food = getFoodProperties(stack);
        if (food == null) return;
        BonusHungerData data = getBonusHungerData(player);
        data.queueFinishedFood(food.nutrition(), food.saturation(), data.isForceBonusEating(), food.canAlwaysEat());
        data.setForceBonusEating(false);
        player.setData(ModAttachments.BONUS_HUNGER, data);
    }

    @SubscribeEvent
    public static void onStopUsingItem(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(ModAttachments.BONUS_HUNGER)) {
            BonusHungerData data = player.getData(ModAttachments.BONUS_HUNGER);
            data.setForceBonusEating(false);
        }
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BonusHungerData data = getBonusHungerData(player);
        boolean active = data.getCapacity() > 0;
        if (!data.isBaseSnapshotReady()) {
            data.rememberBaseSnapshot(player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel());
            sendSync(player, data, active);
            return;
        }
        boolean changed = false;
        if (active) {
            changed |= applyPendingFinishedFood(player, data);
            changed |= absorbVanillaFoodDrainIntoBonus(player, data);
            changed |= tickBonusNaturalRegeneration(player, data);
        } else {
            data.resetTickTimer();
            data.setForceBonusEating(false);
            data.clearPendingFinishedFood();
        }
        data.rememberBaseSnapshot(player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel());
        if (changed) {
            player.setData(ModAttachments.BONUS_HUNGER, data);
        }
        if (data.shouldSync(active)) {
            sendSync(player, data, active);
        }
    }

    private static void refreshPlayer(ServerPlayer player) {
        BonusHungerData data = getBonusHungerData(player);
        data.rememberBaseSnapshot(player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel());
        sendSync(player, data, data.getCapacity() > 0);
    }

    private static BonusHungerData getBonusHungerData(ServerPlayer player) {
        BonusHungerData data = player.getData(ModAttachments.BONUS_HUNGER);
        if (data.setCapacity(getCapacity(player))) {
            player.setData(ModAttachments.BONUS_HUNGER, data);
        }
        return data;
    }

    private static FoodProperties getFoodProperties(ItemStack stack) {
        //? if >=1.21.2 {
        if (!stack.has(DataComponents.CONSUMABLE)) return null;
        //?} else {
        /*if (!stack.has(DataComponents.FOOD)) return null;
        *///?}
        return stack.get(DataComponents.FOOD);
    }

    private static boolean applyPendingFinishedFood(ServerPlayer player, BonusHungerData data) {
        if (!data.hasPendingFinishedFood()) return false;
        int nutrition = data.getPendingFoodNutrition();
        float saturation = data.getPendingFoodSaturation();
        boolean forceBonusFood = data.isPendingForceBonusFood();
        boolean canAlwaysEat = data.isPendingCanAlwaysEat();
        data.clearPendingFinishedFood();
        if (nutrition <= 0) return true;
        int nutritionForBonus = nutrition;
        if (!forceBonusFood) {
            int vanillaFoodBeforeEating = data.getLastBaseFood();
            int vanillaFoodAfterEating = player.getFoodData().getFoodLevel();
            int vanillaFoodGain = Math.max(0, vanillaFoodAfterEating - vanillaFoodBeforeEating);
            nutritionForBonus = Math.max(0, nutrition - vanillaFoodGain);
        }
        if (nutritionForBonus <= 0) return true;
        if (!data.needsFood() && !data.needsSaturation() && !canAlwaysEat) return true;
        if (!data.needsFood() && !canAlwaysEat && player.getFoodData().needsFood()) return true;
        float vanillaSaturationGain = Math.max(0.0F, player.getFoodData().getSaturationLevel() - data.getLastBaseSaturation());
        data.eat(nutritionForBonus, Math.max(0.0F, saturation - vanillaSaturationGain));
        return true;
    }

    private static boolean absorbVanillaFoodDrainIntoBonus(ServerPlayer player, BonusHungerData data) {
        FoodData vanillaFood = player.getFoodData();
        float currentBaseSaturation = vanillaFood.getSaturationLevel();
        int previousBaseFood = data.getLastBaseFood();
        float previousBaseSaturation = data.getLastBaseSaturation();
        boolean changed = false;
        if (currentBaseSaturation + 0.0001F < previousBaseSaturation && data.hasUsableEnergy()) {
            float missingSaturation = previousBaseSaturation - currentBaseSaturation;
            float restoredSaturation = data.drainSaturation(missingSaturation);
            if (restoredSaturation > 0.0F) {
                vanillaFood.setSaturation(Math.min(previousBaseSaturation, currentBaseSaturation + restoredSaturation));
                changed = true;
            }
        }
        int currentBaseFood = vanillaFood.getFoodLevel();
        if (currentBaseFood < previousBaseFood && data.hasUsableEnergy()) {
            int missingFood = previousBaseFood - currentBaseFood;
            int restoredFood = data.drainFood(missingFood);
            if (restoredFood > 0) {
                vanillaFood.setFoodLevel(Math.min(previousBaseFood, currentBaseFood + restoredFood));
                vanillaFood.setSaturation(Math.min(vanillaFood.getSaturationLevel(), vanillaFood.getFoodLevel()));
                changed = true;
            }
        }
        return changed;
    }

    private static boolean tickBonusNaturalRegeneration(ServerPlayer player, BonusHungerData data) {
        //? if >=1.21.11 {
        /*if (!((ServerLevel) player.level()).getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION)) {
        *///?} else {
        if (!((ServerLevel) player.level()).getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)) {
        //?}
            data.resetTickTimer();
            return false;
        }
        int capacity = data.getCapacity();
        if (capacity == 0 || player.getHealth() >= player.getMaxHealth()) {
            data.resetTickTimer();
            return false;
        }
        float scale = capacity / (float) BonusHungerData.MAX_FOOD;
        boolean canDrainFood = player.level().getDifficulty() != Difficulty.PEACEFUL;
        if (data.getFood() >= capacity && data.getSaturation() > 0.0F) {
            data.increaseTickTimer();
            if (data.getTickTimer() >= 10) {
                float saturationSlice = Math.min(data.getSaturation(), 6.0F * scale);
                float healAmount = saturationSlice / 6.0F;
                if (healAmount > 0.0F) {
                    player.heal(healAmount);
                    data.addExhaustion(saturationSlice, canDrainFood);
                }
                data.resetTickTimer();
                return true;
            }
            return false;
        }
        if (data.getFood() * 10 >= capacity * 9) {
            data.increaseTickTimer();
            if (data.getTickTimer() >= 80) {
                player.heal(scale);
                data.addExhaustion(6.0F * scale, canDrainFood);
                data.resetTickTimer();
                return true;
            }
            return false;
        }
        data.resetTickTimer();
        return false;
    }

    private static boolean hasBonusHunger(Player player) {
        return getCapacity(player) > 0;
    }

    public static int getCapacity(Player player) {
        int pieces = 0;
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.POTASSIUM_HELMET)) pieces++;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.POTASSIUM_CHESTPLATE)) pieces++;
        if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.POTASSIUM_LEGGINGS)) pieces++;
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.POTASSIUM_BOOTS)) pieces++;
        return pieces * BonusHungerData.FOOD_PER_PIECE;
    }

    private static void sendSync(ServerPlayer player, BonusHungerData data, boolean active) {
        PacketDistributor.sendToPlayer(player, new BonusHungerSyncPayload(data.getFood(), data.getSaturation(), active));
        data.markSynced(active);
    }
}
