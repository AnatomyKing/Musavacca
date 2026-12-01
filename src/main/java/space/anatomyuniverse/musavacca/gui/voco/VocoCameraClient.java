package space.anatomyuniverse.musavacca.gui.voco;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
//? if >=26.3 {
/*import net.neoforged.neoforge.client.event.ExtractBlockScreenEffectEvent;
*///?} else {
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
//?}
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.entity.EntityEvent;
import space.anatomyuniverse.musavacca.block.custom.logic.VocoDustRide;

public final class VocoCameraClient {
    private static Editor session;
    private static CameraType originalCameraType;
    private static boolean rideEyeHeight;
    private static boolean sneakReleased;

    private VocoCameraClient() {}

    private record Editor(VocoCameraStartPayload target, LocalPlayer player, ClientLevel level, float yaw, float pitch) {
        boolean matches(Minecraft minecraft) {
            return player == minecraft.player && level == minecraft.level;
        }
    }

    public static boolean isActive() {
        return session != null || isRiding(Minecraft.getInstance());
    }

    public static void start(VocoCameraStartPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        syncCamera(minecraft);
        if (minecraft.player == null || minecraft.level == null || isRiding(minecraft)
                || minecraft.getCameraEntity() != minecraft.player) return;
        if (session != null) finish();
        LocalPlayer player = minecraft.player;
        session = new Editor(payload, player, minecraft.level, player.getYRot(), player.getXRot());
        sneakReleased = !minecraft.options.keyShift.isDown();
        enterFirstPerson(minecraft);
    }

    private static void syncCamera(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        boolean riding = isRiding(minecraft);
        if (session != null && (!session.matches(minecraft) || minecraft.getCameraEntity() != player
                || riding || screenOpen(minecraft))) finish();
        if (rideEyeHeight != riding) {
            rideEyeHeight = riding;
            if (player != null) player.refreshDimensions();
        }
        if (session != null || riding && minecraft.getCameraEntity() == player) {
            enterFirstPerson(minecraft);
        } else restorePerspective(minecraft);
    }

    private static boolean isRiding(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        return player != null && player.level() == minecraft.level && VocoDustRide.isRiding(player)
                && player.getVehicle().level() == minecraft.level && !player.getVehicle().isRemoved();
    }

    private static boolean ridingView() {
        Minecraft minecraft = Minecraft.getInstance();
        return isRiding(minecraft) && minecraft.getCameraEntity() == minecraft.player;
    }

    private static boolean screenOpen(Minecraft minecraft) {
        //? if >=26.2 {
        /*return minecraft.gui.screen() != null;
        *///?} else {
        return minecraft.screen != null;
        //?}
    }

    private static void enterFirstPerson(Minecraft minecraft) {
        if (originalCameraType == null) originalCameraType = minecraft.options.getCameraType();
        if (minecraft.options.getCameraType() != CameraType.FIRST_PERSON) minecraft.options.setCameraType(CameraType.FIRST_PERSON);
    }

    public static void onCameraSize(EntityEvent.Size event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!rideEyeHeight || event.getEntity() != minecraft.player || !isRiding(minecraft)) return;
        event.setNewSize(event.getNewSize().withEyeHeight(VocoDustRide.TRAIL_EYE_HEIGHT));
    }

    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        syncCamera(Minecraft.getInstance());
    }

    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        syncCamera(minecraft);
        if (session == null || screenOpen(minecraft)) return;
        if (!minecraft.options.keyShift.isDown()) sneakReleased = true;
        else if (sneakReleased) {
            save(true);
            return;
        }
        minecraft.options.keyUp.setDown(false);
        minecraft.options.keyDown.setDown(false);
        minecraft.options.keyLeft.setDown(false);
        minecraft.options.keyRight.setDown(false);
        minecraft.options.keyJump.setDown(false);
        minecraft.options.keySprint.setDown(false);
    }

    public static void onClientTickPost(ClientTickEvent.Post event) {
        syncCamera(Minecraft.getInstance());
    }

    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (session == null || event.getAction() != InputConstants.PRESS) return;
        Minecraft minecraft = Minecraft.getInstance();
        syncCamera(minecraft);
        if (session == null || screenOpen(minecraft)) return;
        int button = event.getButton();
        if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
            event.setCanceled(true);
            save(button == InputConstants.MOUSE_BUTTON_RIGHT);
        }
    }

    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!isRiding(minecraft) || screenOpen(minecraft)) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        finish();
    }

    public static void onPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        finish();
    }

    //? if >=1.21.9 {
    /*public static void onRenderPlayer(RenderPlayerEvent.Pre<?> event) {
    *///?} else {
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
    //?}
        //? if >=1.21.2 {
        var level = Minecraft.getInstance().level;
        Entity player = level == null ? null : level.getEntity(event.getRenderState().id);
        //?} else {
        /*Entity player = event.getEntity();
        *///?}
        if (!VocoDustRide.isRiding(player)) return;
        //? if >=1.21.2 {
        event.getRenderState().isInvisible = true;
        event.getRenderState().displayFireAnimation = false;
        //?}
        //? if >=1.21.9 {
        /*event.getRenderState().shadowRadius = 0.0F;
        event.getRenderState().shadowPieces.clear();
        *///?}
        event.setCanceled(true);
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (session != null || ridingView()) event.setCanceled(true);
    }

    //? if >=26.3 {
    /*public static void onBlockScreenEffect(ExtractBlockScreenEffectEvent event) {
    *///?} else {
    public static void onBlockScreenEffect(RenderBlockScreenEffectEvent event) {
    //?}
        if (session != null || ridingView()) event.setCanceled(true);
    }

    public static void onGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (session == null && !ridingView()) return;
        if (event.getName().equals(VanillaGuiLayers.OVERLAY_MESSAGE)) {
            var graphics = event.getGuiGraphics();
            int width = graphics.guiWidth();
            int height = graphics.guiHeight();
            graphics.fill(0, 0, width, height, 0x18D7B84E);
            for (int x = 0; x < width; x += 6) graphics.fill(x, 0, x + 1, height, 0x0AE7C85B);
            for (int y = 0; y < height; y += 6) graphics.fill(0, y, width, y + 1, 0x0AE7C85B);
            if (session == null) return;
            var font = Minecraft.getInstance().font;
            String controls = "Left-click: save | Right-click or Sneak: restore default";
            //? if >=26.1 {
            /*graphics.centeredText(font, controls, width / 2, height - 65, 0xFFFFFFFF);
            *///?} else {
            graphics.drawCenteredString(font, controls, width / 2, height - 65, 0xFFFFFFFF);
            //?}
        }
        event.setCanceled(true);
    }

    private static void save(boolean resetToDefault) {
        LocalPlayer player = session.player();
        float yaw = Mth.wrapDegrees(player.getYRot());
        float pitch = Mth.clamp(player.getXRot(), -90.0F, 90.0F);
        var target = session.target();
        player.connection.send(new VocoCameraSelectionPayload(target.pos(), target.receptorId(), yaw, pitch, resetToDefault));
        finish();
    }

    private static void restorePerspective(Minecraft minecraft) {
        if (originalCameraType != null && minecraft.options.getCameraType() == CameraType.FIRST_PERSON)
            minecraft.options.setCameraType(originalCameraType);
        originalCameraType = null;
    }

    private static void finish() {
        Minecraft minecraft = Minecraft.getInstance();
        if (session != null && session.matches(minecraft)) {
            minecraft.player.setYRot(session.yaw());
            minecraft.player.setXRot(session.pitch());
            minecraft.player.setYHeadRot(session.yaw());
            minecraft.player.setYBodyRot(session.yaw());
        }
        restorePerspective(minecraft);
        session = null;
        sneakReleased = false;
        if (rideEyeHeight) {
            rideEyeHeight = false;
            if (minecraft.player != null) minecraft.player.refreshDimensions();
        }
    }
}
