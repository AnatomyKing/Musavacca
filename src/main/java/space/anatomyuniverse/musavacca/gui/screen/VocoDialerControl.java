package space.anatomyuniverse.musavacca.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import space.anatomyuniverse.musavacca.MusaCore;
import space.anatomyuniverse.musavacca.bar.balance.ClientBalanceData;
import space.anatomyuniverse.musavacca.gui.menu.VocoDialerMenu;
import space.anatomyuniverse.musavacca.teleport.PearlGlyph;

import java.util.Arrays;
import java.util.UUID;
import java.util.function.IntConsumer;
//? if <1.21.2 {
/*import com.mojang.blaze3d.systems.RenderSystem;
*///?}
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else if <1.21.6 {
/*import com.mojang.math.Axis;
*///?}
//? if <26.1 {
import net.minecraft.client.gui.GuiGraphics;
//?}
//? if >=1.21.6 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else if <1.21.2 {
/*import net.minecraft.client.renderer.GameRenderer;
*///?}
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
//?}

public final class VocoDialerControl {
    //? if >=1.21.11 {
    /*private static final Identifier BLUE_SPRITE_TEXTURE = guiTexture("blue_sprite");
    private static final Identifier BASE_TEXTURE = guiTexture("base");
    private static final Identifier BASE_LETTERS_TEXTURE = guiTexture("base_letters");
    private static final Identifier DISK_TEXTURE = guiTexture("disk");
    private static final Identifier STOPPER_BACK_TEXTURE = guiTexture("stopper_back");
    private static final Identifier STOPPER_FRONT_TEXTURE = guiTexture("stopper_front");
    *///?} else {
    private static final ResourceLocation BLUE_SPRITE_TEXTURE = guiTexture("blue_sprite");
    private static final ResourceLocation BASE_TEXTURE = guiTexture("base");
    private static final ResourceLocation BASE_LETTERS_TEXTURE = guiTexture("base_letters");
    private static final ResourceLocation DISK_TEXTURE = guiTexture("disk");
    private static final ResourceLocation STOPPER_BACK_TEXTURE = guiTexture("stopper_back");
    private static final ResourceLocation STOPPER_FRONT_TEXTURE = guiTexture("stopper_front");
    //?}
    private static final int DISK_X = Math.round(78.0F - 52.0F);
    private static final int DISK_Y = Math.round(78.0F - 52.0F);
    private static final int DIAL_HOLE_HALF_COVERED_COUNT = 14 * 14 / 2;
    private static final float STOPPER_MAX_SWING_ANGLE_RADIANS = -(float) (Math.PI / 2.0D);
    private static final Rect MIDDLE_BUTTON = new Rect(66, 66, 90, 91);
    private static final int DRAWER_TRAVEL = 51;
    private static final Rect[] DRAWER_BUTTONS = {new Rect(111, 23, 121, 36), new Rect(137, 23, 147, 36)};
    private static final GlyphTextures[] GLYPH_TEXTURES = Arrays.stream(PearlGlyph.values()).map(GlyphTextures::new).toArray(GlyphTextures[]::new);
    private static final DialEntry[] DIAL_ENTRIES = {
        new DialEntry(new Hole(83, 33), 1, 10),
        new DialEntry(new Hole(83, 8), 2, 11),
        new DialEntry(new Hole(58, 8), 3, 12),
        new DialEntry(new Hole(32, 8), 4, 13),
        new DialEntry(new Hole(8, 8), 5, 14),
        new DialEntry(new Hole(8, 33), 6, 15),
        new DialEntry(new Hole(8, 58), 7, (-1)),
        new DialEntry(new Hole(8, 83), 8, (-1)),
        new DialEntry(new Hole(33, 83), 9, (-1)),
        new DialEntry(new Hole(58, 83), 0, (-1))
    };
    private static final Rect[] STOPPER_RECTS = {new Rect(157, 85, 167, 94), new Rect(91, 94, 167, 106)};
    private final IntConsumer buttonSender;
    private float diskAngleRadians = 0.0F;
    private float previousDragMouseAngleRadians = 0.0F;
    private float stopperAngleRadians = 0.0F;
    private float returnSpeedRadiansPerSecond = 2.85F;
    private boolean stopperSwinging = false;
    private long stopperSwingStartNanos = 0L;
    private boolean draggingDisk = false;
    private boolean returningToStart = false;
    private boolean lettersBase = false;
    private boolean drawerOpen = false;
    private float drawerProgress = 0.0F;
    private int drawerOffset = 0;
    private int drawerTravel = DRAWER_TRAVEL;
    private long drawerUpdateNanos = 0L;
    private final PearlGlyph[] drawerGlyphs = new PearlGlyph[2];
    private UUID drawerToken = VocoDialerMenu.NO_SELECTION;
    private boolean drawerSelectable = false;
    private int pressedDrawerButton = -1;
    private DialEntry activeDialEntry = null;
    private DialEntry returningDialEntry = null;
    private ReturnReason returnReason = ReturnReason.NONE;
    private long lastReturnUpdateNanos = 0L;
    private int warningOffset;
    private int warningColor = 0xFFFFFFFF;
    private boolean glyphWarning;

    public VocoDialerControl(IntConsumer buttonSender) {
        this.buttonSender = buttonSender;
    }

    private void updateChoices(VocoDialerMenu menu) {
        if (!this.drawerToken.equals(menu.getChoiceToken())) {
            this.drawerToken = menu.getChoiceToken();
            this.pressedDrawerButton = -1;
        }
        boolean open = menu.hasChoices() || this.glyphWarning;
        if (open) {
            for (int index = 0; index < this.drawerGlyphs.length; index++) this.drawerGlyphs[index] = PearlGlyph.byId(menu.getChoiceGlyph(index));
        }
        if (this.drawerOpen != open) {
            this.drawerOpen = open;
            this.drawerUpdateNanos = System.nanoTime();
        }
        this.drawerSelectable = menu.canChoose();
    }

    private void updateWarning(long elapsed) {
        if (elapsed < 0L || elapsed >= 600_000_000L) {
            this.warningOffset = 0;
            this.warningColor = 0xFFFFFFFF;
            return;
        }
        this.warningOffset = elapsed < 300_000_000L
                ? (int) Math.round(2.0 * Math.sin(elapsed / 1_000_000_000.0 * Math.PI * 30.0) * (1.0 - elapsed / 300_000_000.0)) : 0;
        int channel = 32 + (int) Math.round(223.0 * Math.max(0L, elapsed - 450_000_000L) / 150_000_000.0);
        this.warningColor = 0xFFFF0000 | channel << 8 | channel;
    }

    int warningOffset() {
        return this.glyphWarning ? 0 : this.warningOffset;
    }

    int warningColor() {
        return this.glyphWarning ? 0xFFFFFFFF : this.warningColor;
    }

    //? if >=1.21.11 {
    /*private static Identifier guiTexture(String fileName) {
        return Identifier.fromNamespaceAndPath(MusaCore.MOD_ID, "textures/gui/rotary_dialer/" + fileName + ".png");
    *///?} else {
    private static ResourceLocation guiTexture(String fileName) {
        return ResourceLocation.fromNamespaceAndPath(MusaCore.MOD_ID, "textures/gui/rotary_dialer/" + fileName + ".png");
    //?}
    }

    //? if >=26.1 {
    /*public void render(GuiGraphicsExtractor graphics, VocoDialerMenu menu, int guiX, int guiY) {
    *///?} else {
    public void render(GuiGraphics graphics, VocoDialerMenu menu, int guiX, int guiY) {
    //?}
        this.updateAnimations();
        long started = menu.getUnavailableSince();
        long elapsed = started == 0L ? 600_000_000L : System.nanoTime() - started;
        this.updateWarning(elapsed);
        this.glyphWarning = menu.hasFailedGlyphs() && elapsed >= 0L && elapsed < 600_000_000L;
        this.updateChoices(menu);
        this.updateDrawerAnimation(graphics.guiWidth() - guiX - 157);
        //? if <1.21.6 {
        /*graphics.pose().pushPose();
        //? if <1.21.2 {
        /^RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        ^///?}
        *///?}
        this.blitTexture(graphics, BLUE_SPRITE_TEXTURE, guiX + 105 + this.drawerOffset, guiY + 16, 52, 29, 0xFFFFFFFF);
        this.nextLayer(graphics);
        for (int i = 0; i < DRAWER_BUTTONS.length; i++) {
            Rect rect = this.drawerButton(i);
            PearlGlyph glyph = this.drawerGlyphs[i];
            if (glyph == null) continue;
            GlyphTextures textures = GLYPH_TEXTURES[glyph.ordinal()];
            this.blitTexture(graphics, this.pressedDrawerButton == i ? textures.pressed() : textures.normal(),
                    guiX + this.drawerOffset + rect.minX() + (this.glyphWarning ? this.warningOffset : 0), guiY + rect.minY(),
                    10, 13, this.glyphWarning ? this.warningColor : 0xFFFFFFFF);
        }
        this.nextLayer(graphics);
        this.blitStopper(graphics, STOPPER_BACK_TEXTURE, guiX, guiY);
        this.nextLayer(graphics);
        this.blitTexture(graphics, this.lettersBase ? BASE_LETTERS_TEXTURE : BASE_TEXTURE, guiX, guiY, 157, 164, 0xFFFFFFFF);
        this.nextLayer(graphics);
        this.blitDisk(graphics, guiX, guiY);
        this.nextLayer(graphics);
        this.blitStopper(graphics, STOPPER_FRONT_TEXTURE, guiX, guiY);
        //? if <1.21.6 {

        /*//? if <1.21.2 {
        /^RenderSystem.disableBlend();
        ^///?}
        graphics.pose().popPose();
        *///?}
    }

    //? if >=26.1 {
    /*private void blitDisk(GuiGraphicsExtractor graphics, int guiX, int guiY) {
    *///?} else {
    private void blitDisk(GuiGraphics graphics, int guiX, int guiY) {
    //?}
        int offset = this.warningOffset();
        this.blitRotatedTexture(graphics, DISK_TEXTURE, guiX + DISK_X + offset, guiY + DISK_Y, 105, 105,
                guiX + 78.0F + offset, guiY + 78.0F, this.diskAngleRadians, this.warningColor());
    }

    //? if >=26.1 {
    /*private void blitStopper(GuiGraphicsExtractor graphics, Identifier texture, int guiX, int guiY) {
    *///?} else if >=1.21.11 <26.1 {
    /*private void blitStopper(GuiGraphics graphics, Identifier texture, int guiX, int guiY) {
    *///?} else {
    private void blitStopper(GuiGraphics graphics, ResourceLocation texture, int guiX, int guiY) {
    //?}
        this.blitRotatedTexture(
                graphics, texture, guiX + 91, guiY + 85, 76, 21, guiX + 91 + 65.0F, guiY + 85 + 10.0F, this.stopperAngleRadians, 0xFFFFFFFF);
    }

    //? if >=26.1 {
    /*private void blitRotatedTexture(
            GuiGraphicsExtractor graphics,
            Identifier texture,
            int x,
            int y,
            int width,
            int height,
            float axisX,
            float axisY,
            float angleRadians, int color) {
    *///?} else if >=1.21.11 <26.1 {
    /*private void blitRotatedTexture(
            GuiGraphics graphics, Identifier texture, int x, int y, int width, int height, float axisX, float axisY, float angleRadians, int color) {
    *///?} else {
    private void blitRotatedTexture(
            GuiGraphics graphics,
            ResourceLocation texture,
            int x,
            int y,
            int width,
            int height,
            float axisX,
            float axisY,
            float angleRadians, int color) {
    //?}
        var pose = graphics.pose();
        //? if >=1.21.6 {
        pose.pushMatrix();
        pose.translate(axisX, axisY);
        pose.rotate(angleRadians);
        pose.translate(-axisX, -axisY);
        //?} else {
        /*pose.pushPose();
        pose.translate(axisX, axisY, 0.0F);
        pose.mulPose(Axis.ZP.rotation(angleRadians));
        pose.translate(-axisX, -axisY, 0.0F);
        *///?}
        this.blitTexture(graphics, texture, x, y, width, height, color);
        //? if >=1.21.6 {
        pose.popMatrix();
        //?} else {
        /*pose.popPose();
        *///?}
    }

    //? if >=26.1 {
    /*private void blitTexture(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int width, int height, int color) {
    *///?} else if >=1.21.11 <26.1 {
    /*private void blitTexture(GuiGraphics graphics, Identifier texture, int x, int y, int width, int height, int color) {
    *///?} else {
    private void blitTexture(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height, int color) {
    //?}
        //? if >=1.21.6 {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, width, height, width, height, color);
        //?} else if >=1.21.2 <1.21.6 {
        /*graphics.blit(RenderType::guiTextured, texture, x, y, 0.0F, 0.0F, width, height, width, height, color);
        *///?} else {
        /*if (color != 0xFFFFFFFF) graphics.setColor(1.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        graphics.blit(texture, x, y, 0.0F, 0.0F, width, height, width, height);
        if (color != 0xFFFFFFFF) graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        *///?}
    }

    //? if >=26.1 {
    /*private void nextLayer(GuiGraphicsExtractor graphics) {
    *///?} else {
    private void nextLayer(GuiGraphics graphics) {
    //?}
        //? if >=1.21.6 {
        graphics.nextStratum();
        //?} else {
        /*graphics.pose().translate(0.0F, 0.0F, 1.0F);
        *///?}
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, int guiX, int guiY) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (mouseX >= guiX + 157 && this.drawerOffset > 0) {
            for (int i = 0; i < DRAWER_BUTTONS.length; i++) {
                if (!this.isMouseInsideRect(mouseX, mouseY, guiX + this.drawerOffset, guiY, this.drawerButton(i))) continue;
                if (this.drawerSelectable && this.drawerProgress == 1.0F && this.drawerGlyphs[i] != null) {
                    this.pressedDrawerButton = i;
                    this.drawerSelectable = false;
                    this.buttonSender.accept(VocoDialerMenu.BUTTON_CHOICE_0 + i);
                }
                return true;
            }
        }
        if (this.isMouseInsideRect(mouseX, mouseY, guiX, guiY, MIDDLE_BUTTON)) {
            this.lettersBase = !this.lettersBase;
            this.cancel();
            return true;
        }
        if (this.stopperSwinging || this.returningToStart || this.draggingDisk) return this.isInsideDialer(mouseX, mouseY, guiX, guiY);
        if (this.isMouseInsideStopper(mouseX, mouseY, guiX, guiY)) {
            this.startStopperSwing();
            return true;
        }
        DialEntry clickedEntry = this.findDialEntryAtMouse(mouseX, mouseY, guiX, guiY);
        if (clickedEntry == null) return false;
        this.draggingDisk = true;
        this.activeDialEntry = clickedEntry;
        this.returningDialEntry = null;
        this.returnReason = ReturnReason.NONE;
        this.previousDragMouseAngleRadians = normalizeRadians(this.angleFromDialAxis(mouseX, mouseY, guiX, guiY));
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, int guiX, int guiY) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.pressedDrawerButton >= 0) return true;
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !this.draggingDisk || this.activeDialEntry == null) return false;
        float currentMouseAngleRadians = normalizeRadians(this.angleFromDialAxis(mouseX, mouseY, guiX, guiY));
        float clockwiseDeltaRadians = signedShortestAngleDelta(this.previousDragMouseAngleRadians, currentMouseAngleRadians);
        if (clockwiseDeltaRadians > 0.0F && this.applyClockwiseDragSafely(clockwiseDeltaRadians)) return true;
        this.previousDragMouseAngleRadians = currentMouseAngleRadians;
        return true;
    }

    public boolean mouseReleased(int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && this.pressedDrawerButton >= 0) {
            this.pressedDrawerButton = -1;
            return true;
        }
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !this.draggingDisk) return false;
        if (this.diskAngleRadians > 0.0001F) this.startReturningToStart(ReturnReason.RELEASED_EARLY);
        else this.stopDraggingWithoutReturn();
        return true;
    }

    private boolean isInsideDialer(double mouseX, double mouseY, int guiX, int guiY) {
        return mouseX >= guiX && mouseX < guiX + 157 && mouseY >= guiY && mouseY < guiY + 164;
    }

    private boolean applyClockwiseDragSafely(float totalDeltaRadians) {
        float remaining = totalDeltaRadians;
        while (remaining > 0.0F) {
            float step = Math.min(0.01F, remaining);
            float previousSafeAngle = this.diskAngleRadians;
            this.diskAngleRadians = normalizeRadians(this.diskAngleRadians + step);
            if (this.isActiveHoleHalfCoveredByStopper()) {
                this.diskAngleRadians = previousSafeAngle;
                this.startReturningToStart(ReturnReason.HIT_STOPPER);
                return true;
            }
            remaining -= step;
        }
        return false;
    }

    private void updateDrawerAnimation(int availableWidth) {
        if (this.drawerUpdateNanos != 0L) {
            long now = System.nanoTime();
            float step = (now - this.drawerUpdateNanos) / 220_000_000.0F;
            this.drawerProgress = Math.max(0.0F, Math.min(1.0F, this.drawerProgress + (this.drawerOpen ? step : -step)));
            this.drawerUpdateNanos = this.drawerProgress == (this.drawerOpen ? 1.0F : 0.0F) ? 0L : now;
        }
        this.drawerTravel = Math.max(0, Math.min(DRAWER_TRAVEL, availableWidth));
        this.drawerOffset = Math.round(this.drawerTravel * easeInOutSine(this.drawerProgress));
    }

    private Rect drawerButton(int index) {
        if (this.drawerTravel == DRAWER_TRAVEL) return DRAWER_BUTTONS[index];
        int x = 157 - this.drawerTravel + Math.max(0, (this.drawerTravel - 10) / 2);
        int y = 17 + 14 * index;
        return new Rect(x, y, x + 10, y + 13);
    }

    private void updateAnimations() {
        if (!this.returningToStart && !this.stopperSwinging) return;
        long now = System.nanoTime();
        this.updateReturnAnimation(now);
        this.updateStopperSwingAnimation(now);
    }

    private void updateReturnAnimation(long now) {
        if (!this.returningToStart) return;
        if (this.lastReturnUpdateNanos == 0L) {
            this.lastReturnUpdateNanos = now;
            return;
        }
        float deltaSeconds = (now - this.lastReturnUpdateNanos) / 1_000_000_000.0F;
        this.lastReturnUpdateNanos = now;
        this.diskAngleRadians -= this.returnSpeedRadiansPerSecond * deltaSeconds;
        if (this.diskAngleRadians > 0.0F) return;
        ReturnReason finishedReason = this.returnReason;
        DialEntry finishedEntry = this.returningDialEntry;
        this.diskAngleRadians = 0.0F;
        this.returningToStart = false;
        this.returnReason = ReturnReason.NONE;
        this.returningDialEntry = null;
        this.lastReturnUpdateNanos = 0L;
        this.onDialReturnedToStart(finishedReason, finishedEntry);
    }

    private void updateStopperSwingAnimation(long now) {
        if (!this.stopperSwinging) return;
        long elapsedNanos = now - this.stopperSwingStartNanos;
        if (elapsedNanos >= 280_000_000L) {
            this.stopperSwinging = false;
            this.stopperSwingStartNanos = 0L;
            this.stopperAngleRadians = 0.0F;
            this.buttonSender.accept(VocoDialerMenu.BUTTON_CLEAR);
            return;
        }
        float progress = elapsedNanos / (float) 280_000_000L;
        float swingProgress = progress < 0.5F ? easeInOutSine(progress * 2.0F) : 1.0F - easeInOutSine((progress - 0.5F) * 2.0F);
        this.stopperAngleRadians = swingProgress * STOPPER_MAX_SWING_ANGLE_RADIANS;
    }

    private void startStopperSwing() {
        this.stopperSwinging = true;
        this.stopperSwingStartNanos = System.nanoTime();
        this.stopperAngleRadians = 0.0F;
    }

    private void onDialReturnedToStart(ReturnReason reason, DialEntry entry) {
        if (reason != ReturnReason.HIT_STOPPER || entry == null) return;
        int nibble = entry.nibble(this.lettersBase);
        if (nibble >= 0) this.buttonSender.accept(nibble);
    }

    private void startReturningToStart(ReturnReason reason) {
        this.returningDialEntry = this.activeDialEntry;
        this.returnReason = reason;
        this.draggingDisk = false;
        this.activeDialEntry = null;
        this.returnSpeedRadiansPerSecond = getReturnSpeedForBalance(ClientBalanceData.getBalance());
        this.returningToStart = true;
        this.lastReturnUpdateNanos = 0L;
    }

    private static float getReturnSpeedForBalance(int balance) {
        double doublings = Math.log1p(Math.max(0, balance)) / Math.log(2.0D);
        return 2.85F * (1.0F + 0.10F * (float) doublings);
    }

    private void stopDraggingWithoutReturn() {
        this.draggingDisk = false;
        this.activeDialEntry = null;
        this.previousDragMouseAngleRadians = 0.0F;
    }

    public void cancel() {
        this.pressedDrawerButton = -1;
        this.draggingDisk = false;
        this.returningToStart = false;
        this.activeDialEntry = null;
        this.returningDialEntry = null;
        this.returnReason = ReturnReason.NONE;
        this.lastReturnUpdateNanos = 0L;
        this.previousDragMouseAngleRadians = 0.0F;
        this.diskAngleRadians = 0.0F;
        this.returnSpeedRadiansPerSecond = 2.85F;
        this.stopperSwinging = false;
        this.stopperSwingStartNanos = 0L;
        this.stopperAngleRadians = 0.0F;
    }

    private DialEntry findDialEntryAtMouse(double mouseX, double mouseY, int guiX, int guiY) {
        Point point = this.mouseToUnrotatedDiskLocal(mouseX, mouseY, guiX, guiY);
        if (point.x < 0.0D || point.x >= 105 || point.y < 0.0D || point.y >= 105) return null;
        for (DialEntry entry : DIAL_ENTRIES) if (entry.hole.contains(point.x, point.y)) return entry;
        return null;
    }

    private Point mouseToUnrotatedDiskLocal(double mouseX, double mouseY, int guiX, int guiY) {
        double axisScreenX = guiX + 78.0F;
        double axisScreenY = guiY + 78.0F;
        double dx = mouseX - axisScreenX;
        double dy = mouseY - axisScreenY;
        double cos = Math.cos(-this.diskAngleRadians);
        double sin = Math.sin(-this.diskAngleRadians);
        return new Point(axisScreenX + dx * cos - dy * sin - (guiX + DISK_X), axisScreenY + dx * sin + dy * cos - (guiY + DISK_Y));
    }

    private boolean isActiveHoleHalfCoveredByStopper() {
        if (this.activeDialEntry == null) return false;
        int coveredPixels = 0;
        double cos = Math.cos(this.diskAngleRadians);
        double sin = Math.sin(this.diskAngleRadians);
        Hole hole = this.activeDialEntry.hole;
        for (int pixelY = 0; pixelY < 14; pixelY++) {
            for (int pixelX = 0; pixelX < 14; pixelX++) {
                double unrotatedGuiX = DISK_X + hole.x + pixelX + 0.5D;
                double unrotatedGuiY = DISK_Y + hole.y + pixelY + 0.5D;
                double dx = unrotatedGuiX - 78.0F;
                double dy = unrotatedGuiY - 78.0F;
                double rotatedGuiX = 78.0F + dx * cos - dy * sin;
                double rotatedGuiY = 78.0F + dx * sin + dy * cos;
                if (this.isGuiLocalPointInsideStopper(rotatedGuiX, rotatedGuiY) && ++coveredPixels >= DIAL_HOLE_HALF_COVERED_COUNT)
                    return true;
            }
        }
        return false;
    }

    private boolean isMouseInsideStopper(double mouseX, double mouseY, int guiX, int guiY) {
        return this.isGuiLocalPointInsideStopper(mouseX - guiX, mouseY - guiY);
    }

    private boolean isMouseInsideRect(double mouseX, double mouseY, int guiX, int guiY, Rect rect) {
        return rect.contains(mouseX - guiX, mouseY - guiY);
    }

    private boolean isGuiLocalPointInsideStopper(double guiLocalX, double guiLocalY) {
        for (Rect rect : STOPPER_RECTS) if (rect.contains(guiLocalX, guiLocalY)) return true;
        return false;
    }

    private float angleFromDialAxis(double mouseX, double mouseY, int guiX, int guiY) {
        return (float) Math.atan2(mouseY - (guiY + 78.0F), mouseX - (guiX + 78.0F));
    }

    private static float easeInOutSine(float t) {
        return (float) (-(Math.cos(Math.PI * t) - 1.0D) / 2.0D);
    }

    private static float normalizeRadians(float angle) {
        float fullTurn = (float) (Math.PI * 2.0D);
        angle %= fullTurn;
        return angle < 0.0F ? angle + fullTurn : angle;
    }

    private static float signedShortestAngleDelta(float previousAngle, float currentAngle) {
        float halfTurn = (float) Math.PI;
        float fullTurn = (float) (Math.PI * 2.0D);
        float delta = currentAngle - previousAngle;
        while (delta <= -halfTurn) delta += fullTurn;
        while (delta > halfTurn) delta -= fullTurn;
        return delta;
    }

    //? if >=1.21.11 {
    /*private record GlyphTextures(Identifier normal, Identifier pressed) {
    *///?} else {
    private record GlyphTextures(ResourceLocation normal, ResourceLocation pressed) {
    //?}
        private GlyphTextures(PearlGlyph glyph) {
            this(guiTexture("pearl_" + glyph.suffix()), guiTexture("pearl_" + glyph.suffix() + "_pressed"));
        }
    }

    private enum ReturnReason {
        NONE,
        RELEASED_EARLY,
        HIT_STOPPER
    }

    private record Point(double x, double y) {}

    private record Rect(int minX, int minY, int maxX, int maxY) {
        private boolean contains(double pointX, double pointY) {
            return pointX >= this.minX && pointX < this.maxX && pointY >= this.minY && pointY < this.maxY;
        }
    }

    private record Hole(int x, int y) {
        private boolean contains(double pointX, double pointY) {
            return pointX >= this.x && pointX < this.x + 14 && pointY >= this.y && pointY < this.y + 14;
        }
    }

    private record DialEntry(Hole hole, int numberNibble, int letterNibble) {
        private int nibble(boolean lettersMode) {
            return lettersMode ? this.letterNibble : this.numberNibble;
        }
    }
}
