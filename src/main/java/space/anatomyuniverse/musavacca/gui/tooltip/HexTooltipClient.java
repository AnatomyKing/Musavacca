package space.anatomyuniverse.musavacca.gui.tooltip;

import com.mojang.datafixers.util.Either;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.component.ModDataComponents;
import space.anatomyuniverse.musavacca.gui.screen.VocoCallerScreen;
import space.anatomyuniverse.musavacca.tint.MusavaccaTints;
import space.anatomyuniverse.musavacca.item.PearlIgniter;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
//? if >=1.21.6 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else if >=1.21.2 {
/*import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

public final class HexTooltipClient implements ClientTooltipComponent {
    private static final int CAP_WIDTH = 5;
    private static final int POST_HEIGHT = 15;
    private static final int HEX_WIDTH = 31;
    private static final int HEX_HEIGHT = 11;
    private static final int MIN_WIDTH = HEX_WIDTH + CAP_WIDTH * 2;
    //? if >=1.21.11 {
    /*private static final Identifier POST_LEFT = sprite("post_left");
    private static final Identifier POST_MIDDLE = sprite("post_middle");
    private static final Identifier POST_RIGHT = sprite("post_right");
    private static final Identifier HEX_BAR = sprite("hex_bar");
    *///?} else {
    private static final ResourceLocation POST_LEFT = sprite("post_left");
    private static final ResourceLocation POST_MIDDLE = sprite("post_middle");
    private static final ResourceLocation POST_RIGHT = sprite("post_right");
    private static final ResourceLocation HEX_BAR = sprite("hex_bar");
    //?}
    private final int hex;
    //? if <1.21.2 {
    /*private int legacyWidth = MIN_WIDTH;
    *///?}

    private HexTooltipClient(HexTooltip tooltip) {
        this.hex = tooltip.hex();
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(HexTooltipClient::registerTooltips);
        NeoForge.EVENT_BUS.addListener(HexTooltipClient::gather);
        NeoForge.EVENT_BUS.addListener(HexTooltipClient::onCrosshair);
        //? if <1.21.2 {
        /*NeoForge.EVENT_BUS.addListener(HexTooltipClient::measure);
        *///?}
    }

    private static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(HexTooltip.class, HexTooltipClient::new);
    }

    private static void gather(RenderTooltipEvent.GatherComponents event) {
        int hex = MusavaccaTints.stored(event.getItemStack().getOrDefault(ModDataComponents.HEX_COLOR.get(), MusavaccaTints.NO_TINT));
        var elements = event.getTooltipElements();
        if (!MusavaccaTints.hasTint(hex) || elements.isEmpty()) return;
        elements.add(1, Either.right(new HexTooltip(hex)));
    }

    //? if <1.21.2 {
    /*private static void measure(RenderTooltipEvent.Pre event) {
        for (ClientTooltipComponent component : event.getComponents()) {
            if (!(component instanceof HexTooltipClient tooltip)) continue;
            int width = MIN_WIDTH;
            for (ClientTooltipComponent other : event.getComponents()) width = Math.max(width, other.getWidth(event.getFont()));
            tooltip.legacyWidth = width;
        }
    }
    *///?}

    @Override
    public int getWidth(Font font) {
        return MIN_WIDTH;
    }

    @Override
    //? if >=1.21.2 {
    public int getHeight(Font font) {
    //?} else {
    /*public int getHeight() {
    *///?}
        return POST_HEIGHT + 8;
    }

    @Override
    //? if >=26.1 {
    /*public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
    *///?} else if >=1.21.2 {
    public void renderImage(Font font, int x, int y, int width, int height, GuiGraphics graphics) {
    //?} else {
    /*public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        int width = this.legacyWidth;
    *///?}
        graphics.fill(x + 3, y + 8, x + width - 3, y + 12, MusavaccaTints.opaqueRgb(this.hex));
        blit(graphics, POST_LEFT, x, y + 6, CAP_WIDTH, POST_HEIGHT);
        blit(graphics, POST_MIDDLE, x + CAP_WIDTH, y + 6, width - CAP_WIDTH * 2, POST_HEIGHT);
        blit(graphics, POST_RIGHT, x + width - CAP_WIDTH, y + 6, CAP_WIDTH, POST_HEIGHT);
        drawHexBar(graphics, x + (width - HEX_WIDTH) / 2, y, this.hex);
    }

    private static void onCrosshair(RenderGuiLayerEvent.Post event) {
        if (!event.getName().equals(VanillaGuiLayers.CROSSHAIR)) return;
        Minecraft minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || minecraft.level == null || player.isSpectator()
                || minecraft.getCameraEntity() != player || !minecraft.options.getCameraType().isFirstPerson()) return;
        //? if >=26.2 {
        /*if (minecraft.gui.hud.isHidden() || minecraft.gui.screen() != null) return;
        *///?} else {
        if (minecraft.options.hideGui || minecraft.screen != null) return;
        //?}
        if (!PearlIgniter.is(player.getMainHandItem()) && !PearlIgniter.is(player.getOffhandItem())) return;
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        int hex = PearlIgniter.getTargetHex(player, hit);
        if (!MusavaccaTints.hasTint(hex)) return;
        var graphics = event.getGuiGraphics();
        drawHexBar(graphics, (graphics.guiWidth() - HEX_WIDTH) / 2, graphics.guiHeight() / 2 - HEX_HEIGHT - 9, hex);
    }

    //? if >=26.1 {
    /*private static void drawHexBar(GuiGraphicsExtractor graphics, int x, int y, int hex) {
    *///?} else {
    private static void drawHexBar(GuiGraphics graphics, int x, int y, int hex) {
    //?}
        blit(graphics, HEX_BAR, x, y, HEX_WIDTH, HEX_HEIGHT);
        VocoCallerScreen.drawHexCode(graphics, MusavaccaTints.formatHex(hex).substring(1), x + 3, y + 3);
    }

    //? if >=1.21.11 {
    /*private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "tooltip/" + name);
    }
    *///?} else {
    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "tooltip/" + name);
    }
    //?}

    //? if >=26.1 {
    /*private static void blit(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
    *///?} else if >=1.21.11 {
    /*private static void blit(GuiGraphics graphics, Identifier sprite, int x, int y, int width, int height) {
    *///?} else {
    private static void blit(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
    //?}
        //? if >=1.21.6 {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
        //?} else if >=1.21.2 {
        /*graphics.blitSprite(RenderType::guiTextured, sprite, x, y, width, height);
        *///?} else {
        /*graphics.blitSprite(sprite, x, y, width, height);
        *///?}
    }
}
