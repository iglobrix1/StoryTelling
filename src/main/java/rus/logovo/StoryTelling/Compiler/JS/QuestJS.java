package rus.logovo.StoryTelling.Compiler.JS;

import org.mozilla.javascript.annotations.JSFunction;
import rus.logovo.StoryTelling.Dialog.Quest.Quest;
import rus.logovo.StoryTelling.Dialog.Quest.QuestManager;

public class QuestJS {
    public static final String id = "quest";

    @JSFunction
    public String getState(String id) {
        Quest quest = QuestManager.getQuest(id);
        return quest != null ? quest.getState().name() : "NOT_FOUND";
    }

    @JSFunction
    public void addQuest(String id, String title, String description, String reward, String fail) {
        QuestManager.addQuest(new Quest(id, title, description, reward, fail));
    }

    @JSFunction
    public void acceptQuest(String id) {
        QuestManager.acceptQuest(id);
    }

    @JSFunction
    public void completeQuest(String id) {
        QuestManager.completeQuest(id);
    }

    @JSFunction
    public void failQuest(String id) throws Exception {
        QuestManager.failQuest(id);
    }

    @JSFunction
    public void clear() {
        QuestManager.getAllQuests().clear();
    }
}