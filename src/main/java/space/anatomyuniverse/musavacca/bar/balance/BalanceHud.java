package space.anatomyuniverse.musavacca.bar.balance;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.bar.hunger.ClientBonusHungerData;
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

public final class BalanceHud {
    //? if >=1.21.11 {
    /*private static final Identifier[] PEARL_ICON_LAYERS = {
    *///?} else {
    private static final ResourceLocation[] PEARL_ICON_LAYERS = {
    //?}
            sprite("hud/pearl_husk"), sprite("hud/pearl")};

    private BalanceHud() {}

    //? if >=26.1 {
    /*public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
    *///?} else {
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
    //?}
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        int required = ClientBalanceData.getWarningAmount();
        if (required > 0 ? !canWarn(minecraft, player) || hasScreen(minecraft) : !shouldRender(minecraft, player)) return;
        int alpha = required > 0 ? ClientBalanceData.getWarningAlpha() : 255;
        if (alpha < 4) return;
        //? if >=26.2 {
        /*var hud = minecraft.gui.hud;
        *///?} else {
        var hud = minecraft.gui;
        //?}
        int height = required > 0 ? Math.max(49, hud.rightHeight) : hud.rightHeight;
        draw(graphics, minecraft, required > 0 ? required : ClientBalanceData.getBalance(), alpha, graphics.guiHeight() - height);
        hud.rightHeight = height + 10;
    }

    //? if >=26.1 {
    /*public static void renderWarning(GuiGraphicsExtractor graphics) {
    *///?} else {
    public static void renderWarning(GuiGraphics graphics) {
    //?}
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        int required = ClientBalanceData.getWarningAmount();
        int alpha = ClientBalanceData.getWarningAlpha();
        if (required <= 0 || alpha < 4 || !canWarn(minecraft, player)) return;
        //? if >=1.21.6 {
        graphics.nextStratum();
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        *///?}
        draw(graphics, minecraft, required, alpha, warningY(graphics, player));
        //? if <1.21.6 {
        /*graphics.flush();
        graphics.pose().popPose();
        *///?}
    }

    //? if >=26.1 {
    /*private static void draw(GuiGraphicsExtractor graphics, Minecraft minecraft, int amount, int alpha, int y) {
    *///?} else {
    private static void draw(GuiGraphics graphics, Minecraft minecraft, int amount, int alpha, int y) {
    //?}
        Font font = minecraft.font;
        String text = Integer.toString(amount);
        int textWidth = font.width(text);
        int totalWidth = textWidth + 1 + 9;
        int right = graphics.guiWidth() / 2 + 91;
        int textX = right - totalWidth;
        int iconX = textX + textWidth + 1;
        drawOutlinedString(graphics, font, text, textX, y + 1, alpha);
        drawSpriteLayers(graphics, PEARL_ICON_LAYERS, iconX, y, alpha);
    }

    private static boolean hasScreen(Minecraft minecraft) {
        //? if >=26.2 {
        /*return minecraft.gui.screen() != null;
        *///?} else {
        return minecraft.screen != null;
        //?}
    }

    private static boolean canWarn(Minecraft minecraft, Player player) {
        //? if >=26.2 {
        /*return !minecraft.gui.hud.isHidden()
        *///?} else {
        return !minecraft.options.hideGui
        //?}
                && player != null && minecraft.level != null;
    }

    private static boolean shouldRender(Minecraft minecraft, Player player) {
        //? if >=26.2 {
        /*return !minecraft.gui.hud.isHidden()
        *///?} else {
        return !minecraft.options.hideGui
        //?}
                && player != null
                && ClientBalanceData.isActive()
                && !player.isSpectator()
                && !player.getAbilities().instabuild
                && !hasVisibleMountHealth(player);
    }

    //? if >=26.1 {
    /*private static int warningY(GuiGraphicsExtractor graphics, Player player) {
    *///?} else {
    private static int warningY(GuiGraphics graphics, Player player) {
    //?}
        int y = graphics.guiHeight() - 49;
        if (player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() < player.getMaxAirSupply()) {
            y -= 10;
        }
        if (ClientBonusHungerData.isActive()) {
            y -= 10;
        }
        return y;
    }

    private static boolean hasVisibleMountHealth(Player player) {
        return player.getVehicle() instanceof LivingEntity vehicle && vehicle.isAlive() && vehicle.getMaxHealth() > 0.0F;
    }

    //? if >=26.1 {
    /*private static void drawSpriteLayers(GuiGraphicsExtractor graphics, Identifier[] sprites, int x, int y, int alpha) {
    *///?} else if >=1.21.11 <26.1 {
    /*private static void drawSpriteLayers(GuiGraphics graphics, Identifier[] sprites, int x, int y, int alpha) {
    *///?} else {
    private static void drawSpriteLayers(GuiGraphics graphics, ResourceLocation[] sprites, int x, int y, int alpha) {
    //?}
        for (var sprite : sprites) {
            drawSprite(graphics, sprite, x, y, alpha);
        }
    }

    //? if >=26.1 {
    /*private static void drawSprite(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int alpha) {
    *///?} else if >=1.21.11 <26.1 {
    /*private static void drawSprite(GuiGraphics graphics, Identifier sprite, int x, int y, int alpha) {
    *///?} else {
    private static void drawSprite(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int alpha) {
    //?}
        //? if >=1.21.6 {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 9, 9, alpha << 24 | 0xFFFFFF);
        //?} else if >=1.21.2 <1.21.6 {
        /*graphics.blitSprite(RenderType::guiTextured, sprite, x, y, 9, 9, alpha << 24 | 0xFFFFFF);
        *///?} else {
        /*graphics.setColor(1, 1, 1, alpha / 255.0F);
        graphics.blitSprite(sprite, x, y, 9, 9);
        graphics.setColor(1, 1, 1, 1);
        *///?}
    }

    //? if >=26.1 {
    /*private static void drawOutlinedString(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int alpha) {
        graphics.text(font, text, x + 1, y, alpha << 24, false);
        graphics.text(font, text, x - 1, y, alpha << 24, false);
        graphics.text(font, text, x, y + 1, alpha << 24, false);
        graphics.text(font, text, x, y - 1, alpha << 24, false);
        graphics.text(font, text, x, y, alpha << 24 | 0xD5C349, false);
    *///?} else {
    private static void drawOutlinedString(GuiGraphics graphics, Font font, String text, int x, int y, int alpha) {
        graphics.drawString(font, text, x + 1, y, alpha << 24, false);
        graphics.drawString(font, text, x - 1, y, alpha << 24, false);
        graphics.drawString(font, text, x, y + 1, alpha << 24, false);
        graphics.drawString(font, text, x, y - 1, alpha << 24, false);
        graphics.drawString(font, text, x, y, alpha << 24 | 0xD5C349, false);
    //?}
    }

    //? if >=1.21.11 {
    /*private static Identifier sprite(String path) {
        return Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, path);
    *///?} else {
    private static ResourceLocation sprite(String path) {
        return ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, path);
    //?}
    }
}
