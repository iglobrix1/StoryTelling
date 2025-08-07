package rus.logovo.StoryTelling.Dialog.Quest;

import net.minecraft.client.Minecraft;

public class Quest {
    private String id;
    private String title;
    private String description;
    private String reward;
    private String fail;
    private QuestState state;

    public Quest(String id, String title, String description, String reward, String fail) {
        this.state = QuestState.AVAILABLE;
        this.id = id;
        this.title = title;
        this.description = description;
        this.reward = reward;
        this.fail = fail != null ? fail : "";
    }

    public String getFail() {
        return this.fail;
    }

    public void show() {
        if (this.state == QuestState.AVAILABLE || this.state == QuestState.IN_PROGRESS) {
            Minecraft.getInstance().submit(() -> Minecraft.getInstance().setScreen(new QuestGui(this)));
        }
    }

    public String getId() {
        return this.id;
    }

    public String getTitle() {
        return this.title;
    }

    public String getDescription() {
        return this.description;
    }

    public String getReward() {
        return this.reward;
    }

    public QuestState getState() {
        return this.state;
    }

    public void setState(QuestState state) {
        this.state = state;
    }

    public void accept() {
        if (this.state == QuestState.AVAILABLE) {
            this.state = QuestState.IN_PROGRESS;
            QuestNotifications.showAcceptNotification(this);
        }
    }

    public enum QuestState {
        AVAILABLE,
        IN_PROGRESS,
        COMPLETED,
        FAILED
    }
}