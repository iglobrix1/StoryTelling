package rus.logovo.StoryTelling.Dialog.WARNING;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import java.util.List;

public class BetaWarningScreen extends Screen {
    private static final Component TITLE = Component.literal("Бета версия");
    private static final Component MESSAGE = Component.literal(
            "Добрый день! Вас приветствует StoryTelling Experiment. " +
                    "Наш проект создан исключительно в развлекательных целях.\nУдачи."
    );
    private static final Component BUTTON_TEXT = Component.literal("ОК");

    private static final int BUTTON_WIDTH = 100;
    private static final int BUTTON_HEIGHT = 20;
    private static final int TEXT_PADDING = 40;
    private static final int LINE_HEIGHT = 9;
    private static final int MESSAGE_OFFSET_Y = -60;
    private static final int BUTTON_OFFSET_Y = 20;
    private static final int TEXT_COLOR = 0xFFFFFF; // White

    private final Screen parent;

    public BetaWarningScreen(Screen parent) {
        super(TITLE);
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        // Calculate button position (centered horizontally)
        int buttonX = (this.width - BUTTON_WIDTH) / 2;
        int buttonY = (this.height / 2) + BUTTON_OFFSET_Y;

        this.addRenderableWidget(new Button(
                buttonX,
                buttonY,
                BUTTON_WIDTH,
                BUTTON_HEIGHT,
                BUTTON_TEXT,
                button -> {
                    BetaFlagManager.disableBetaMessage();
                    this.minecraft.setScreen(this.parent);
                }
        ));
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(poseStack);

        int textWidth = this.width - TEXT_PADDING;
        int startY = (this.height / 2) + MESSAGE_OFFSET_Y;

        // Split message into multiple lines if needed
        List<FormattedCharSequence> lines = this.font.split(MESSAGE, textWidth);

        // Draw each line of text
        for (int i = 0; i < lines.size(); i++) {
            drawCenteredString(
                    poseStack,
                    this.font,
                    lines.get(i),
                    this.width / 2,
                    startY + i * LINE_HEIGHT,
                    TEXT_COLOR
            );
        }

        super.render(poseStack, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}