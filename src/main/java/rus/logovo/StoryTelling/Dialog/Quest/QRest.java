//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package rus.logovo.StoryTelling.Dialog.Quest;

public class QRest {
    private final String text;
    private final Runnable action;
    private final String questId;

    public QRest(String text, Runnable action, String questId) {
        this.text = text;
        this.action = action;
        this.questId = questId;
    }

    public String getText() {
        return this.text;
    }

    public Runnable getAction() {
        return this.action;
    }

    public String getQuestId() {
        return this.questId;
    }
}
