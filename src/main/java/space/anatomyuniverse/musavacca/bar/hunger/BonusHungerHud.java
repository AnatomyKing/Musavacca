package space.anatomyuniverse.musavacca.bar.hunger;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
//? if >=1.21.6 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
//?}

public final class BonusHungerHud {
    private static final RandomSource RANDOM = RandomSource.create();
    //? if >=1.21.11 {
    /*private static final Identifier FOOD_EMPTY = Identifier.fromNamespaceAndPath("minecraft", "hud/food_empty");
    private static final Identifier FOOD_HALF = Identifier.fromNamespaceAndPath("minecraft", "hud/food_half");
    private static final Identifier FOOD_FULL = Identifier.fromNamespaceAndPath("minecraft", "hud/food_full");
    private static final Identifier FOOD_EMPTY_HUNGER = Identifier.fromNamespaceAndPath("minecraft", "hud/food_empty_hunger");
    private static final Identifier FOOD_HALF_HUNGER = Identifier.fromNamespaceAndPath("minecraft", "hud/food_half_hunger");
    private static final Identifier FOOD_FULL_HUNGER = Identifier.fromNamespaceAndPath("minecraft", "hud/food_full_hunger");

    *///?} else {
    private static final ResourceLocation FOOD_EMPTY = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/food_empty");
    private static final ResourceLocation FOOD_HALF = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/food_half");
    private static final ResourceLocation FOOD_FULL = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/food_full");
    private static final ResourceLocation FOOD_EMPTY_HUNGER = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/food_empty_hunger");
    private static final ResourceLocation FOOD_HALF_HUNGER = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/food_half_hunger");
    private static final ResourceLocation FOOD_FULL_HUNGER = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/food_full_hunger");

    //?}
    private BonusHungerHud() {}

    //? if >=26.1 {
    /*public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    *///?} else {
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
    //?}
        Minecraft minecraft = Minecraft.getInstance();
        //? if >=26.2 {
        /*var hud = minecraft.gui.hud;
        if (hud.isHidden()) return;
        *///?} else {
        var hud = minecraft.gui;
        if (minecraft.options.hideGui) return;
        //?}
        Player player = minecraft.player;
        if (player == null) return;
        if (!ClientBonusHungerData.isActive()) return;
        if (player.isSpectator() || player.getAbilities().instabuild) return;
        if (shouldHideForMountHealth(player)) return;
        int capacity = ClientBonusHungerData.getCapacity();
        int food = ClientBonusHungerData.getFood();
        float saturation = ClientBonusHungerData.getSaturation();
        boolean hungerEffect = player.hasEffect(MobEffects.HUNGER);
        var emptySprite = hungerEffect ? FOOD_EMPTY_HUNGER : FOOD_EMPTY;
        var halfSprite = hungerEffect ? FOOD_HALF_HUNGER : FOOD_HALF;
        var fullSprite = hungerEffect ? FOOD_FULL_HUNGER : FOOD_FULL;
        int right = graphics.guiWidth() / 2 + 91;
        int baseY = graphics.guiHeight() - hud.rightHeight;
        boolean jitter = saturation <= 0.0F && player.tickCount % (food * 3 + 1) == 0;
        RANDOM.setSeed((long) player.tickCount * 312871L);
        for (int slot = 0; slot < (capacity + 1) / 2; slot++) {
            int x = right - slot * 8 - 9;
            int y = baseY + (jitter ? RANDOM.nextInt(3) - 1 : 0);
            int points = food - slot * 2;
            drawSprite(graphics, emptySprite, x, y);
            if (points > 0) drawSprite(graphics, points >= 2 ? fullSprite : halfSprite, x, y);
        }
        hud.rightHeight += 10;
    }

    private static boolean shouldHideForMountHealth(Player player) {
        return player.getVehicle() instanceof LivingEntity vehicle && vehicle.isAlive() && vehicle.getMaxHealth() > 0.0F;
    }

    //? if >=26.1 {
    /*private static void drawSprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y) {
    *///?} else if >=1.21.11 <26.1 {
    /*private static void drawSprite(GuiGraphics graphics, Identifier sprite, int x, int y) {
    *///?} else {
    private static void drawSprite(GuiGraphics graphics, ResourceLocation sprite, int x, int y) {
    //?}
        //? if >=1.21.6 {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 9, 9);
        //?} else if >=1.21.2 <1.21.6 {
        /*graphics.blitSprite(RenderType::guiTextured, sprite, x, y, 9, 9);
        *///?} else {
        /*graphics.blitSprite(sprite, x, y, 9, 9);
        *///?}
    }
}
