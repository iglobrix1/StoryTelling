package rus.logovo.StoryTelling.Dialog.Quest;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class QuestBookScreen extends Screen {
    public QuestBookScreen() {
        super(Component.literal("Книга квестов"));
    }

    protected void init() {
        super.init();
        List<Quest> allQuests = QuestManager.getAllQuests();
        int y = 40;

        for(Quest quest : allQuests) {
            String status = "";
            var ref = new Object() {
                int color = 16777215; // White
            };
            switch (quest.getState()) {
                case AVAILABLE:
                    status = " [Доступен]";
                    ref.color = 5614335; // Light blue
                    break;
                case IN_PROGRESS:
                    status = " [В процессе]";
                    ref.color = 5635925; // Yellow-green
                    break;
                case COMPLETED:
                    status = " [Завершен]";
                    ref.color = 43520; // Green
                    break;
                case FAILED:
                    status = " [Провален]";
                    ref.color = 16733525; // Red
            }

            Button button = new Button(
                    this.width / 2 - 100,
                    y,
                    200,
                    20,
                    Component.literal(quest.getTitle() + status).withStyle(style -> style.withColor(ref.color)),
                    (btn) -> quest.show()
            );
            this.addRenderableWidget(button);
            y += 25;
        }

        Button closeButton = new Button(
                this.width / 2 - 100,
                y + 10,
                200,
                20,
                Component.literal("Закрыть"),
                (btn) -> this.minecraft.setScreen(null)
        );
        this.addRenderableWidget(closeButton);
    }

    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(poseStack);
        super.render(poseStack, mouseX, mouseY, partialTicks);
        drawCenteredString(
                poseStack,
                this.font,
                "Активные квесты",
                this.width / 2,
                20,
                16777215 // White
        );
    }
}