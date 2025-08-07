package rus.logovo.StoryTelling.Dialog;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DialogGUI extends Screen {
    private static final Logger LOGGER = LogManager.getLogger();
    private final String question;
    private final Rest[] options;
    private final EntityRenderDispatcher entityRenderer;
    private final Level level;
    private final Entity entityToRender;
    private long openTime;
    private static final int BACKGROUND_WIDTH = 400;
    private static final int BACKGROUND_HEIGHT = 200;
    private final GUIPositionManager positionManager;
    private static final ResourceLocation DIALOG_BACKGROUND = ResourceLocation.fromNamespaceAndPath("storytelling", "textures/gui/dialog_gui.png");
    private static final ResourceLocation BUTTON_TEXTURE = ResourceLocation.fromNamespaceAndPath("storytelling", "textures/gui/button.png");
    private int backgroundX;
    private int backgroundY;
    private int buttonX;
    private int buttonYOffset;
    private int entityX;
    private int entityY;
    private int textX;
    private int textY;
    private float entityRotationYaw = 0.0F;
    private float entityRotationPitch = 0.0F;
    private float questionRevealProgress = 0.0f;

    public DialogGUI(String question, Rest[] options, Entity entity) {
        super(Component.literal("Dialog"));
        this.question = question;
        this.options = options != null ? options : new Rest[0];
        this.entityRenderer = Minecraft.getInstance() != null ? Minecraft.getInstance().getEntityRenderDispatcher() : null;
        this.level = Minecraft.getInstance() != null ? Minecraft.getInstance().level : null;
        this.entityToRender = entity;
        this.openTime = System.currentTimeMillis();
        this.positionManager = new GUIPositionManager();
        this.loadPositions();
        this.questionRevealProgress = 0.0f;
        if (options == null) {
            LOGGER.warn("DialogGUI created with null options array");
        }
    }

    @Override
    public void tick() {
        super.tick();
        // Увеличиваем прогресс раскрытия текста, но не более 1.0
        if (this.questionRevealProgress < 1.0f) {
            this.questionRevealProgress = Math.min(1.0f, this.questionRevealProgress + this.positionManager.getPositions().speedText);
        }
    }

    private void loadPositions() {
        GUIPositionManager.Positions pos = this.positionManager.getPositions();
        this.backgroundX = pos.backgroundX;
        this.backgroundY = pos.backgroundY;
        this.buttonX = pos.buttonX;
        this.buttonYOffset = pos.buttonYOffset;
        this.entityX = pos.entityX;
        this.entityY = pos.entityY;
        this.textX = pos.textX;
        this.textY = pos.textY;
    }

    public void updatePosition(String element, int x, int y) {
        GUIPositionManager.Positions pos = this.positionManager.getPositions();

        switch(element) {
            case "background":
                pos.backgroundX = x;
                pos.backgroundY = y;
                break;
            case "button":
                pos.buttonX = x;
                pos.buttonYOffset = y;
                break;
            case "entity":
                pos.entityX = x;
                pos.entityY = y;
                break;
            case "text":
                pos.textX = x;
                pos.textY = y;
                break;
        }

        this.positionManager.updatePositions(pos);
        this.loadPositions(); // Перезагружаем позиции
    }

    public void updateSpeedText(float speed) {
        GUIPositionManager.Positions pos = this.positionManager.getPositions();
        pos.speedText = speed;
        this.positionManager.updatePositions(pos);
    }

    private void renderCustomBackground(PoseStack poseStack) {
        if (DIALOG_BACKGROUND != null) {
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, DIALOG_BACKGROUND);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            blit(poseStack, this.backgroundX, this.backgroundY, 0.0F, 0.0F, 400, 200, 400, 200);
        }
    }

    @Override
    protected void init() {
        super.init();

        try {
            int buttonY = this.backgroundY + this.buttonYOffset;
            int maxButtons = Math.min(this.options.length, 6);

            for(int i = 0; i < maxButtons; ++i) {
                final int optionIndex = i; // Create final copy for lambda
                int width = 220;
                int height = 24;
                int y = buttonY + i * 30;
                this.addRenderableWidget(new TexturedButton(this.buttonX, y, width, height,
                        Component.literal(this.options[i].getText()),
                        (btn) -> {
                            try {
                                if (this.options[optionIndex] != null && this.options[optionIndex].getAction() != null) {
                                    this.options[optionIndex].getAction().run();
                                } else {
                                    LOGGER.error("Option action is null for option: {}",
                                            this.options[optionIndex] != null ?
                                                    this.options[optionIndex].getText() : "null");
                                }
                                this.minecraft.setScreen(null);
                            } catch (Exception e) {
                                LOGGER.error("Error executing dialog option action", e);
                                this.minecraft.setScreen(null);
                            }
                        },
                        (long)(i * 50)));
            }
        } catch (Exception e) {
            LOGGER.error("Error initializing dialog GUI", e);
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        try {
            this.renderCustomBackground(poseStack);
            if (this.entityToRender != null && this.entityToRender instanceof LivingEntity) {
                try {
                    this.updateEntityRotation(mouseX, mouseY);
                    int scale = 70;
                    InventoryScreen.renderEntityInInventory(this.entityX, this.entityY, scale,
                            this.entityRotationYaw, this.entityRotationPitch, (LivingEntity)this.entityToRender);
                } catch (Exception e) {
                    LOGGER.error("Error rendering entity in dialog", e);
                }
            }

            // Render partially revealed text based on progress
            int charsToShow = (int)(this.question.length() * this.questionRevealProgress);
            String visibleText = this.question.substring(0, charsToShow);
            drawString(poseStack, this.font, visibleText, this.textX, this.textY, 0xFFFFFF);

            super.render(poseStack, mouseX, mouseY, partialTick);
        } catch (Exception e) {
            LOGGER.error("Error rendering dialog GUI", e);
        }
    }

    private void updateEntityRotation(int mouseX, int mouseY) {
        try {
            float deltaX = (float)(mouseX - this.entityX);
            float deltaY = (float)(mouseY - this.entityY);
            this.entityRotationYaw = -((float)Math.atan2((double)deltaX, (double)40.0F)) * (180F / (float)Math.PI);
            this.entityRotationPitch = -((float)Math.atan2((double)deltaY, (double)40.0F)) * (180F / (float)Math.PI);
            this.entityRotationPitch = Math.min(Math.max(this.entityRotationPitch, -45.0F), 45.0F);
            this.entityRotationYaw = Math.min(Math.max(this.entityRotationYaw, -90.0F), 90.0F);
        } catch (Exception e) {
            LOGGER.error("Error updating entity rotation", e);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    public class TexturedButton extends Button {
        private final long appearDelay;
        private final int targetY;
        private float alpha = 0.3F;

        public TexturedButton(int x, int y, int width, int height, Component message, OnPress onPress, long appearDelay) {
            super(x, y, width, height, message, onPress);
            this.targetY = y;
            this.appearDelay = appearDelay;
            this.alpha = 0.3F;
        }

        private float getProgress() {
            long elapsed = System.currentTimeMillis() - DialogGUI.this.openTime - this.appearDelay;
            return Math.min(1.0F, Math.max(0.0F, (float)elapsed / 300.0F));
        }

        @Override
        public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
            float progress = this.getProgress();
            this.alpha = 0.3F + 0.7F * progress;
            this.y = this.targetY + (int)((1.0F - progress) * 20.0F);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, DialogGUI.BUTTON_TEXTURE);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.alpha);
            blit(poseStack, this.x, this.y, 0.0F, 0.0F, this.width, this.height, this.width, this.height);
            Font font = Minecraft.getInstance().font;
            int textColor = this.getFGColor();
            int textAlpha = (int)(this.alpha * 255.0F) << 24;
            drawCenteredString(poseStack, font, this.getMessage(), this.x + this.width / 2, this.y + (this.height - 8) / 2, textColor | textAlpha);
        }

        @Override
        public int getFGColor() {
            return this.isHovered ? 0xFFFFA0 : 0xFFFFFF;
        }
    }
}