package rus.logovo.StoryTelling.Dialog;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Dialog {
    private static final Logger LOGGER = LogManager.getLogger();
    private final String question;
    private final Rest[] options;

    public Dialog(String question, Rest[] options) {
        this.question = question;
        this.options = options != null ? options : new Rest[0];
    }

    public void close() {
        try {
            Minecraft.getInstance().tell(() -> {
                if (Minecraft.getInstance().screen instanceof DialogGUI) {
                    Minecraft.getInstance().setScreen(null);
                }
            });
            LOGGER.debug("Closed current dialog");
        } catch (Exception e) {
            LOGGER.error("Error closing dialog", e);
        }
    }

    public void show() {
        try {
            Minecraft.getInstance().tell(() -> {
                try {
                    Minecraft.getInstance().setScreen(new DialogGUI(this.question, this.options, null));
                } catch (Exception e) {
                    LOGGER.error("Error showing dialog without entity", e);
                }
            });
        } catch (Exception e) {
            LOGGER.error("Error scheduling dialog show task", e);
        }
    }

    public void show(Entity entity) {
        try {
            Minecraft.getInstance().tell(() -> {
                try {
                    Minecraft.getInstance().setScreen(new DialogGUI(this.question, this.options, entity));
                } catch (Exception e) {
                    LOGGER.error("Error showing dialog with entity", e);
                }
            });
        } catch (Exception e) {
            LOGGER.error("Error scheduling dialog show task with entity", e);
        }
    }
}