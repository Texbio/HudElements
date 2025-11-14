package com.t.hudelements;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import org.lwjgl.glfw.GLFW;

public class HudElementsConfigScreen extends Screen {
    private final Screen parent;

    // Cached gamemode - set once when screen opens
    private GameType cachedGamemode;

    // Action bar positioning (absolute pixel coordinates)
    private int actionBarX;
    private int actionBarY;
    private boolean draggingActionBar = false;
    private int actionBarDragOffsetX;
    private int actionBarDragOffsetY;

    // Item name positioning (absolute pixel coordinates)
    private int itemNameX;
    private int itemNameY;
    private boolean draggingItemName = false;
    private int itemNameDragOffsetX;
    private int itemNameDragOffsetY;

    // Dimensions
    private static final int ACTION_BAR_WIDTH = 182;
    private static final int ACTION_BAR_HEIGHT = 18;
    private static final int ITEM_NAME_WIDTH = 120;
    private static final int ITEM_NAME_HEIGHT = 16;

    // Snap settings
    private static final int SNAP_DISTANCE = 6;
    private int defaultCenterX;
    private int defaultActionBarY;
    private int defaultItemNameY;

    // Checkboxes
    private Checkbox customRenderCheckbox;
    private Checkbox disableCompensationCheckbox;

    // Live preview update timer
    private int tickCounter = 0;
    private static final int UPDATE_INTERVAL = 10; // Update every 0.5 seconds

    public HudElementsConfigScreen(Screen parent) {
        super(Component.literal("HUD Elements Configuration"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        // Cache gamemode immediately - this never changes while screen is open
        this.cachedGamemode = this.minecraft.gameMode != null ? this.minecraft.gameMode.getPlayerMode() : GameType.SURVIVAL;

        // Calculate default positions based on cached gamemode
        updateDefaultPositions();

        // Load current positions from config
        // Config stores offsets from center, we convert to absolute positions for display
        this.actionBarX = this.defaultCenterX + HudElementsConfig.INSTANCE.actionBarOffsetX;
        this.actionBarY = this.defaultActionBarY + HudElementsConfig.INSTANCE.actionBarOffsetY;

        this.itemNameX = this.defaultCenterX + HudElementsConfig.INSTANCE.itemNameOffsetX;
        this.itemNameY = this.defaultItemNameY + HudElementsConfig.INSTANCE.itemNameOffsetY;

        // Add "Reset" button - top left
        this.addRenderableWidget(Button.builder(
                        Component.literal("Reset"),
                        button -> {
                            this.actionBarX = this.defaultCenterX;
                            this.actionBarY = this.defaultActionBarY;
                            this.itemNameX = this.defaultCenterX;
                            this.itemNameY = this.defaultItemNameY;
                        })
                .bounds(10, 10, 80, 20)
                .build()
        );

        // Add "Cancel" button - below Reset
        this.addRenderableWidget(Button.builder(
                        Component.literal("Cancel"),
                        button -> {
                            // Don't save, just return
                            this.minecraft.setScreen(this.parent);
                        })
                .bounds(10, 35, 80, 20)
                .build()
        );

        // === TOP RIGHT CHECKBOXES ===
        int checkboxWidth = 250;
        int checkboxX = this.width - checkboxWidth - 10;
        int firstCheckboxY = 10;
        int secondCheckboxY = 35;

        // Checkbox 1: "Custom Render"
        this.customRenderCheckbox = this.addRenderableWidget(
                Checkbox.builder(
                                Component.literal("Custom Render"),
                                this.font
                        )
                        .pos(checkboxX, firstCheckboxY)
                        .selected(HudElementsConfig.INSTANCE.customRender)
                        .onValueChange((checkbox, checked) -> {
                            HudElementsConfig.INSTANCE.customRender = checked;
                        })
                        .build()
        );

        // Checkbox 2: "Disable Gamemode Compensation"
        this.disableCompensationCheckbox = this.addRenderableWidget(
                Checkbox.builder(
                                Component.literal("Disable Gamemode Compensation"),
                                this.font
                        )
                        .pos(checkboxX, secondCheckboxY)
                        .selected(HudElementsConfig.INSTANCE.disableGamemodeCompensation)
                        .onValueChange((checkbox, checked) -> {
                            HudElementsConfig.INSTANCE.disableGamemodeCompensation = checked;
                            // Update default positions to reflect the change
                            updateDefaultPositions();
                        })
                        .build()
        );
    }

    /**
     * Get default Y for action bar based on gamemode
     */
    private int getDefaultActionBarY(GameType gamemode) {
        return this.height - 68; // Always same for action bar
    }

    /**
     * Get default Y for item name based on gamemode
     */
    private int getDefaultItemNameY(GameType gamemode) {
        int baseY = this.height - 59;

        // Add +14 in creative/spectator
        if (gamemode == GameType.CREATIVE || gamemode == GameType.SPECTATOR) {
            baseY += 14;
        }

        return baseY;
    }

    /**
     * Updates default positions based on cached gamemode and compensation setting
     */
    private void updateDefaultPositions() {
        this.defaultCenterX = this.width / 2;
        this.defaultActionBarY = getDefaultActionBarY(this.cachedGamemode);
        this.defaultItemNameY = getDefaultItemNameY(this.cachedGamemode);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xC0101010);
    }

    @Override
    public void tick() {
        super.tick();

        // Update default positions periodically for live preview
        tickCounter++;
        if (tickCounter >= UPDATE_INTERVAL) {
            updateDefaultPositions();
            tickCounter = 0;
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        // Instructions
        guiGraphics.drawCenteredString(this.font, "Drag boxes to position HUD elements", this.width / 2, 50, 0xFFFFFF);
        guiGraphics.drawCenteredString(this.font, "Hold SHIFT to snap to center", this.width / 2, 65, 0xAAAAAA);

        // Show cached gamemode
        String gamemodeText = "Gamemode (Cached): " + this.cachedGamemode.getName();
        guiGraphics.drawCenteredString(this.font, gamemodeText, this.width / 2, 80, 0xFFFF55);

        // Status indicator
        String status;
        int statusColor;

        if (HudElementsConfig.INSTANCE.customRender) {
            if (HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
                status = "Mode: Custom + Compensation OFF";
                statusColor = 0xFFAA00;
            } else {
                status = "Mode: Custom + Compensation ON";
                statusColor = 0x55FF55;
            }
        } else {
            if (HudElementsConfig.INSTANCE.disableGamemodeCompensation) {
                status = "Mode: Minecraft + Manual Compensation";
                statusColor = 0x55AAFF;
            } else {
                status = "Mode: Pure Passthrough";
                statusColor = 0xAAAAAA;
            }
        }
        guiGraphics.drawCenteredString(this.font, status, this.width / 2, 95, statusColor);

        // Guide lines when shift held
        boolean shiftHeld = GLFW.glfwGetKey(this.minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS ||
                GLFW.glfwGetKey(this.minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;

        if (shiftHeld) {
            if (this.draggingActionBar) {
                guiGraphics.fill(this.defaultCenterX, 0, this.defaultCenterX + 1, this.height, 0x80FFFFFF);
                guiGraphics.fill(0, this.defaultActionBarY, this.width, this.defaultActionBarY + 1, 0x80FFFFFF);
            } else if (this.draggingItemName) {
                guiGraphics.fill(this.defaultCenterX, 0, this.defaultCenterX + 1, this.height, 0x80FFFFFF);
                guiGraphics.fill(0, this.defaultItemNameY, this.width, this.defaultItemNameY + 1, 0x80FFFFFF);
            }
        }

        // Render action bar box
        int actionBarBoxX = this.actionBarX - ACTION_BAR_WIDTH / 2;
        int actionBarBoxY = this.actionBarY - ACTION_BAR_HEIGHT / 2;
        guiGraphics.fill(actionBarBoxX, actionBarBoxY, actionBarBoxX + ACTION_BAR_WIDTH, actionBarBoxY + ACTION_BAR_HEIGHT, 0xB300FF00);

        String actionBarText = "Action Bar Message";
        int actionBarTextWidth = this.font.width(actionBarText);
        guiGraphics.drawString(this.font, actionBarText, this.actionBarX - actionBarTextWidth / 2, this.actionBarY - 4, 0xFFFFFF);

        // Render item name box
        int itemNameBoxX = this.itemNameX - ITEM_NAME_WIDTH / 2;
        int itemNameBoxY = this.itemNameY - ITEM_NAME_HEIGHT / 2;
        guiGraphics.fill(itemNameBoxX, itemNameBoxY, itemNameBoxX + ITEM_NAME_WIDTH, itemNameBoxY + ITEM_NAME_HEIGHT, 0xB300D4FF);

        String itemNameText = "Diamond Pickaxe";
        int itemNameTextWidth = this.font.width(itemNameText);
        guiGraphics.drawString(this.font, itemNameText, this.itemNameX - itemNameTextWidth / 2, this.itemNameY - 4, 0x55FFFF);

        // Render widgets
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Check action bar
            int actionBarBoxX = this.actionBarX - ACTION_BAR_WIDTH / 2;
            int actionBarBoxY = this.actionBarY - ACTION_BAR_HEIGHT / 2;
            if (mouseX >= actionBarBoxX && mouseX <= actionBarBoxX + ACTION_BAR_WIDTH &&
                    mouseY >= actionBarBoxY && mouseY <= actionBarBoxY + ACTION_BAR_HEIGHT) {
                this.draggingActionBar = true;
                this.actionBarDragOffsetX = (int) mouseX - this.actionBarX;
                this.actionBarDragOffsetY = (int) mouseY - this.actionBarY;
                return true;
            }

            // Check item name
            int itemNameBoxX = this.itemNameX - ITEM_NAME_WIDTH / 2;
            int itemNameBoxY = this.itemNameY - ITEM_NAME_HEIGHT / 2;
            if (mouseX >= itemNameBoxX && mouseX <= itemNameBoxX + ITEM_NAME_WIDTH &&
                    mouseY >= itemNameBoxY && mouseY <= itemNameBoxY + ITEM_NAME_HEIGHT) {
                this.draggingItemName = true;
                this.itemNameDragOffsetX = (int) mouseX - this.itemNameX;
                this.itemNameDragOffsetY = (int) mouseY - this.itemNameY;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.draggingActionBar = false;
            this.draggingItemName = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        boolean shiftHeld = GLFW.glfwGetKey(this.minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS ||
                GLFW.glfwGetKey(this.minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;

        if (this.draggingActionBar) {
            int newX = (int) mouseX - this.actionBarDragOffsetX;
            int newY = (int) mouseY - this.actionBarDragOffsetY;

            if (shiftHeld) {
                if (Math.abs(mouseX - this.defaultCenterX) <= SNAP_DISTANCE) newX = this.defaultCenterX;
                if (Math.abs(mouseY - this.defaultActionBarY) <= SNAP_DISTANCE) newY = this.defaultActionBarY;
            }

            this.actionBarX = Math.max(ACTION_BAR_WIDTH / 2, Math.min(this.width - ACTION_BAR_WIDTH / 2, newX));
            this.actionBarY = Math.max(ACTION_BAR_HEIGHT / 2, Math.min(this.height - ACTION_BAR_HEIGHT / 2, newY));
            return true;
        }

        if (this.draggingItemName) {
            int newX = (int) mouseX - this.itemNameDragOffsetX;
            int newY = (int) mouseY - this.itemNameDragOffsetY;

            if (shiftHeld) {
                if (Math.abs(mouseX - this.defaultCenterX) <= SNAP_DISTANCE) newX = this.defaultCenterX;
                if (Math.abs(mouseY - this.defaultItemNameY) <= SNAP_DISTANCE) newY = this.defaultItemNameY;
            }

            this.itemNameX = Math.max(ITEM_NAME_WIDTH / 2, Math.min(this.width - ITEM_NAME_WIDTH / 2, newX));
            this.itemNameY = Math.max(ITEM_NAME_HEIGHT / 2, Math.min(this.height - ITEM_NAME_HEIGHT / 2, newY));
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public void onClose() {
        // Calculate offsets from center based on CACHED gamemode
        HudElementsConfig.INSTANCE.actionBarOffsetX = this.actionBarX - this.defaultCenterX;
        HudElementsConfig.INSTANCE.actionBarOffsetY = this.actionBarY - this.defaultActionBarY;

        HudElementsConfig.INSTANCE.itemNameOffsetX = this.itemNameX - this.defaultCenterX;
        HudElementsConfig.INSTANCE.itemNameOffsetY = this.itemNameY - this.defaultItemNameY;

        // Save the cached gamemode
        HudElementsConfig.INSTANCE.configuredInGamemode = this.cachedGamemode.getName().toUpperCase();

        HudElementsConfig.INSTANCE.save();
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}