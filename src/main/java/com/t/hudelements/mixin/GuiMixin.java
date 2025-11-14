package com.t.hudelements.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.t.hudelements.HudElementsConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Gui.class, priority = 1500)
public abstract class GuiMixin {

    @Shadow
    private Component overlayMessageString;

    @Shadow
    private int overlayMessageTime;

    @Shadow
    private boolean animateOverlayMessageColor;

    @Shadow
    public int leftHeight;

    @Shadow
    public int rightHeight;

    @Shadow
    private int toolHighlightTimer;

    @Shadow
    private ItemStack lastToolHighlight;

    @Shadow
    protected abstract Font getFont();

    /**
     * Get default Y position for action bar based on gamemode
     */
    private int getDefaultActionBarY(int screenHeight, GameType gamemode) {
        // Action bar is always at screenHeight - 68 in all gamemodes
        return screenHeight - 68;
    }

    /**
     * Get default Y position for item name based on gamemode
     */
    private int getDefaultItemNameY(int screenHeight, GameType gamemode) {
        int baseY = screenHeight - 59;

        // Add +14 in creative/spectator
        if (gamemode == GameType.CREATIVE || gamemode == GameType.SPECTATOR) {
            baseY += 14;
        }

        return baseY;
    }

    /**
     * Calculate gamemode compensation offset
     * Returns the difference between configured gamemode and current gamemode
     */
    private int calculateGamemodeCompensation(int screenHeight, boolean isActionBar) {
        if (!HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
            return 0; // No compensation
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) {
            return 0;
        }

        GameType currentGamemode = mc.gameMode.getPlayerMode();
        GameType configuredGamemode = GameType.byName(HudElementsConfig.INSTANCE.configuredInGamemode.toLowerCase());

        if (configuredGamemode == null) {
            configuredGamemode = GameType.SURVIVAL;
        }

        // Calculate default Y for both gamemodes
        int configuredDefaultY;
        int currentDefaultY;

        if (isActionBar) {
            configuredDefaultY = getDefaultActionBarY(screenHeight, configuredGamemode);
            currentDefaultY = getDefaultActionBarY(screenHeight, currentGamemode);
        } else {
            configuredDefaultY = getDefaultItemNameY(screenHeight, configuredGamemode);
            currentDefaultY = getDefaultItemNameY(screenHeight, currentGamemode);
        }

        // Return the difference (configured - current)
        return configuredDefaultY - currentDefaultY;
    }

    // === ACTION BAR MIXINS ===

    @Inject(
            method = "renderOverlayMessage",
            at = @At("HEAD"),
            cancellable = true
    )
    private void renderActionBar(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (HudElementsConfig.INSTANCE.customRender) {
            // Custom rendering - cancel Minecraft's render and do our own
            ci.cancel();
            customRenderActionBar(guiGraphics, deltaTracker);
        } else if (HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
            // Let Minecraft render but apply manual gamemode compensation
            applyGamemodeCompensationToActionBar(guiGraphics);
        }
        // else: pure passthrough, let Minecraft handle everything
    }

    @Inject(
            method = "renderOverlayMessage",
            at = @At("RETURN")
    )
    private void restoreActionBarPose(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        // Restore pose if we applied compensation
        if (!HudElementsConfig.INSTANCE.customRender && HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
            guiGraphics.pose().popPose();
        }
    }

    private void customRenderActionBar(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        Font font = this.getFont();
        if (this.overlayMessageString != null && this.overlayMessageTime > 0) {
            float f = (float)this.overlayMessageTime - deltaTracker.getGameTimeDeltaPartialTick(false);
            int alpha = (int)(f * 255.0F / 20.0F);
            if (alpha > 255) {
                alpha = 255;
            }

            if (alpha > 8) {
                Minecraft mc = Minecraft.getInstance();
                int screenWidth = guiGraphics.guiWidth();
                int screenHeight = guiGraphics.guiHeight();
                GameType currentGamemode = mc.gameMode != null ? mc.gameMode.getPlayerMode() : GameType.SURVIVAL;

                // Calculate position based on compensation setting
                int centerX = screenWidth / 2;
                int centerY;

                if (HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
                    // Use configured gamemode's default
                    GameType configuredGamemode = GameType.byName(HudElementsConfig.INSTANCE.configuredInGamemode.toLowerCase());
                    if (configuredGamemode == null) configuredGamemode = GameType.SURVIVAL;
                    centerY = getDefaultActionBarY(screenHeight, configuredGamemode);
                } else {
                    // Use current gamemode's default
                    centerY = getDefaultActionBarY(screenHeight, currentGamemode);
                }

                // Apply configured offsets
                int x = centerX + HudElementsConfig.INSTANCE.actionBarOffsetX;
                int y = centerY + HudElementsConfig.INSTANCE.actionBarOffsetY;

                // Calculate color
                int color;
                if (this.animateOverlayMessageColor) {
                    color = Mth.hsvToArgb(f / 50.0F, 0.7F, 0.6F, alpha);
                } else {
                    color = FastColor.ARGB32.color(alpha, -1);
                }

                // Render the text
                int textWidth = font.width(this.overlayMessageString);
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(x, y, 0.0F);
                guiGraphics.drawStringWithBackdrop(font, this.overlayMessageString, -textWidth / 2, -4, textWidth, color);
                guiGraphics.pose().popPose();
            }
        }
    }

    private void applyGamemodeCompensationToActionBar(GuiGraphics guiGraphics) {
        if (this.overlayMessageString != null && this.overlayMessageTime > 0) {
            int compensation = calculateGamemodeCompensation(guiGraphics.guiHeight(), true);
            if (compensation != 0) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(0, compensation, 0);
            }
        }
    }

    // === ITEM NAME MIXINS ===

    @Inject(
            method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void renderItemName(GuiGraphics guiGraphics, int yShift, CallbackInfo ci) {
        if (HudElementsConfig.INSTANCE.customRender) {
            // Custom rendering - cancel Minecraft's render and do our own
            ci.cancel();
            customRenderItemName(guiGraphics);
        } else if (HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
            // Let Minecraft render but apply manual gamemode compensation
            applyGamemodeCompensationToItemName(guiGraphics);
        }
        // else: pure passthrough, let Minecraft handle everything
    }

    @Inject(
            method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V",
            at = @At("RETURN")
    )
    private void restoreItemNamePose(GuiGraphics guiGraphics, int yShift, CallbackInfo ci) {
        // Restore pose if we applied compensation
        if (!HudElementsConfig.INSTANCE.customRender && HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
            guiGraphics.pose().popPose();
        }
    }

    private void customRenderItemName(GuiGraphics guiGraphics) {
        if (this.toolHighlightTimer > 0 && !this.lastToolHighlight.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            int screenWidth = guiGraphics.guiWidth();
            int screenHeight = guiGraphics.guiHeight();
            GameType currentGamemode = mc.gameMode != null ? mc.gameMode.getPlayerMode() : GameType.SURVIVAL;

            // Build the component
            net.minecraft.network.chat.MutableComponent mutablecomponent = Component.empty()
                    .append(this.lastToolHighlight.getHoverName())
                    .withStyle(this.lastToolHighlight.getRarity().getStyleModifier());

            if (this.lastToolHighlight.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
                mutablecomponent.withStyle(net.minecraft.ChatFormatting.ITALIC);
            }

            Component highlightTip = this.lastToolHighlight.getHighlightTip(mutablecomponent);

            // Calculate position based on compensation setting
            int centerX = screenWidth / 2;
            int centerY;

            if (HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
                // Use configured gamemode's default
                GameType configuredGamemode = GameType.byName(HudElementsConfig.INSTANCE.configuredInGamemode.toLowerCase());
                if (configuredGamemode == null) configuredGamemode = GameType.SURVIVAL;
                centerY = getDefaultItemNameY(screenHeight, configuredGamemode);
            } else {
                // Use current gamemode's default
                centerY = getDefaultItemNameY(screenHeight, currentGamemode);
            }

            // Apply configured offsets
            int x = centerX + HudElementsConfig.INSTANCE.itemNameOffsetX;
            int y = centerY + HudElementsConfig.INSTANCE.itemNameOffsetY;

            // Calculate alpha
            int alpha = (int)((float)this.toolHighlightTimer * 256.0F / 10.0F);
            if (alpha > 255) {
                alpha = 255;
            }

            if (alpha > 0) {
                // Get font (check for custom font)
                Font font = IClientItemExtensions.of(this.lastToolHighlight).getFont(
                        this.lastToolHighlight,
                        IClientItemExtensions.FontContext.SELECTED_ITEM_NAME
                );
                if (font == null) {
                    font = this.getFont();
                }

                int textWidth = font.width(highlightTip);
                guiGraphics.drawStringWithBackdrop(font, highlightTip, x - textWidth / 2, y, textWidth, FastColor.ARGB32.color(alpha, -1));
            }
        }
    }

    private void applyGamemodeCompensationToItemName(GuiGraphics guiGraphics) {
        if (this.toolHighlightTimer > 0 && !this.lastToolHighlight.isEmpty()) {
            int compensation = calculateGamemodeCompensation(guiGraphics.guiHeight(), false);
            if (compensation != 0) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(0, compensation, 0);
            }
        }
    }
}