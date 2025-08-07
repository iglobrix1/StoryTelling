package rus.logovo.StoryTelling.Dialog.Quest;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public class QuestGui extends Screen {
    private final Quest quest;
    private final ItemStack rewardStack;
    private List<FormattedCharSequence> descriptionLines;
    private boolean showAbandonConfirm = false;

    public QuestGui(Quest quest) {
        super(Component.literal(quest.getTitle()));
        this.quest = quest;
        this.rewardStack = this.createRewardStack(quest.getReward());
    }

    private ItemStack createRewardStack(String rewardId) {
        try {
            ResourceLocation location = new ResourceLocation(rewardId);
            Item item = ForgeRegistries.ITEMS.getValue(location);
            if (item != null) {
                return new ItemStack(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return new ItemStack(Items.BARRIER);
    }

    @Override
    protected void init() {
        super.init();
        this.descriptionLines = this.font.split(Component.literal(this.quest.getDescription()), this.width - 50);
        int y = 60 + this.descriptionLines.size() * 12;
        y += 12;

        if (this.showAbandonConfirm) {
            Button confirmButton = new Button(this.width / 2 - 100, y, 90, 20,
                    Component.literal("Подтвердить").withStyle(style -> style.withColor(16733525)),
                    (btn) -> {
                        try {
                            QuestManager.failQuest(this.quest.getId());
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                        this.minecraft.setScreen(null);
                    });
            this.addRenderableWidget(confirmButton);

            Button cancelButton = new Button(this.width / 2 + 10, y, 90, 20,
                    Component.literal("Отмена"),
                    (btn) -> {
                        this.showAbandonConfirm = false;
                        this.clearWidgets();
                        this.init();
                    });
            this.addRenderableWidget(cancelButton);
            y += 25;
        } else {
            if (this.quest.getState() == Quest.QuestState.AVAILABLE) {
                Button acceptButton = new Button(this.width / 2 - 100, y, 200, 20,
                        Component.literal("Взять задание"),
                        (btn) -> {
                            QuestManager.acceptQuest(this.quest.getId());
                            this.minecraft.setScreen(null);
                        });
                this.addRenderableWidget(acceptButton);
                y += 25;
            }

            if (this.quest.getState() == Quest.QuestState.IN_PROGRESS) {
                Button abandonButton = new Button(this.width / 2 - 100, y, 200, 20,
                        Component.literal("Отказаться от задания").withStyle(style -> style.withColor(16733525)),
                        (btn) -> {
                            this.showAbandonConfirm = true;
                            this.clearWidgets();
                            this.init();
                        });
                this.addRenderableWidget(abandonButton);
                y += 25;
            }
        }

        Button closeButton = new Button(this.width / 2 - 100, y, 200, 20,
                Component.literal("Закрыть"),
                (btn) -> this.minecraft.setScreen(null));
        this.addRenderableWidget(closeButton);
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(poseStack);
        super.render(poseStack, mouseX, mouseY, partialTicks);

        drawCenteredString(poseStack, this.font, this.quest.getTitle(), this.width / 2, 20, 16777215);

        String rewardText = "Награда: " + QuestManager.getItemDisplayName(this.quest.getReward());
        int rewardTextWidth = this.font.width(rewardText);
        int rewardX = this.width / 2 - rewardTextWidth / 2 - 10;
        this.font.draw(poseStack, rewardText, (float)rewardX, 40.0F, 16766720);

        int iconX = rewardX + rewardTextWidth + 5;
        int iconY = 32;
        this.minecraft.getItemRenderer().renderGuiItem(this.rewardStack, iconX, iconY);

        if (this.isHovering(iconX, iconY, 16, 16, mouseX, mouseY)) {
            this.renderTooltip(poseStack, this.rewardStack, mouseX, mouseY);
        }

        int y = 60;
        for (FormattedCharSequence line : this.descriptionLines) {
            drawCenteredString(poseStack, this.font, line, this.width / 2, y, 10526880);
            y += 12;
        }

        String statusText = "";
        int statusColor = 16777215;
        switch (this.quest.getState()) {
            case AVAILABLE:
                statusText = "ДОСТУПЕН";
                statusColor = 5614335;
                break;
            case IN_PROGRESS:
                statusText = "В ПРОЦЕССЕ";
                statusColor = 5635925;
                break;
            case COMPLETED:
                statusText = "ЗАВЕРШЕН";
                statusColor = 43520;
                break;
            case FAILED:
                statusText = "ПРОВАЛЕН";
                statusColor = 16733525;
        }

        this.font.draw(poseStack, "СТАТУС: " + statusText, (float)(this.width / 2 - 100), (float)y, statusColor);

        if (this.showAbandonConfirm) {
            drawCenteredString(poseStack, this.font, "Вы уверены, что хотите отказаться?", this.width / 2, y + 30, 16733525);
        }
    }

    private boolean isHovering(int x, int y, int width, int height, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}