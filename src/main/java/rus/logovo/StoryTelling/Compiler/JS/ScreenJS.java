package rus.logovo.StoryTelling.Compiler.JS;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSConstructor;
import org.mozilla.javascript.annotations.JSFunction;
import rus.logovo.StoryTelling.Dialog.Dialog;
import rus.logovo.StoryTelling.Dialog.DialogGUI;
import rus.logovo.StoryTelling.Dialog.Rest;

public class ScreenJS extends ScriptableObject {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Map<Integer, Dialog> screens = new HashMap<>();
    private Dialog dialog;
    public static final String id = "Screen";

    @Override
    public String getClassName() {
        return "Screen";
    }

    @JSConstructor
    public void jsConstructor(int id, String question, Scriptable restArray) {
        try {
            if (restArray == null) {
                LOGGER.warn("Rest options array is null, using empty array");
                screens.put(id, new Dialog(question, new Rest[0]));
                return;
            }

            Object lenObj = restArray.get("length", restArray);
            if (!(lenObj instanceof Number)) {
                LOGGER.error("Rest options is not an array");
                return;
            }

            int length = ((Number) lenObj).intValue();
            Rest[] rests = new Rest[length];

            for (int i = 0; i < length; i++) {
                Object restObj = restArray.get(i, restArray);
                if (restObj instanceof RestJS) {
                    rests[i] = ((RestJS) restObj).getJavaRest();
                } else {
                    LOGGER.error("Invalid Rest object at index {}: {}", i, restObj != null ? restObj.getClass().getName() : "null");
                }
            }

            screens.put(id, new Dialog(question, rests));
            LOGGER.info("Screen created with ID: {}", id);
        } catch (Exception e) {
            LOGGER.error("Error creating screen", e);
        }
    }

    @JSFunction
    public static void close(int id) {
        try {
            Dialog removedDialog = screens.remove(id);
            if (removedDialog != null) {
                LOGGER.debug("Closed dialog with ID: {}", id);
                Minecraft.getInstance().tell(() -> {
                    if (Minecraft.getInstance().screen instanceof DialogGUI) {
                        Minecraft.getInstance().setScreen(null);
                    }
                });
            } else {
                LOGGER.warn("No dialog found with ID: {}", id);
            }
        } catch (Exception e) {
            LOGGER.error("Error closing dialog with ID: " + id, e);
        }
    }

    public static ScreenJS getScreen(int id, Context cx, Scriptable scope) {
        try {
            Dialog dialog = screens.get(id);
            if (dialog != null) {
                ScreenJS screen = (ScreenJS) cx.newObject(scope, "Screen");
                screen.setDialog(dialog);
                return screen;
            }
        } catch (Exception e) {
            LOGGER.error("Error creating screen wrapper", e);
        }
        return null;
    }

    @JSFunction
    public void show(Object entityObj) {
        if (Minecraft.getInstance() == null) {
            LOGGER.error("Cannot show dialog - not on client side!");
            return;
        }
        try {
            if (this.dialog == null) {
                LOGGER.error("Dialog is null!");
                return;
            }

            Player clientPlayer = Minecraft.getInstance().player;
            if (entityObj instanceof Entity) {
                LOGGER.debug("Showing dialog with NPC entity");
                this.dialog.show((Entity) entityObj);
            } else if (entityObj instanceof String && "player".equals(entityObj)) {
                if (clientPlayer != null) {
                    LOGGER.debug("Showing dialog with player entity");
                    this.dialog.show(clientPlayer);
                } else {
                    LOGGER.debug("Player is null, showing dialog without entity");
                    this.dialog.show();
                }
            } else if (entityObj instanceof PlayerJS) {
                if (clientPlayer != null) {
                    LOGGER.debug("Showing dialog with player entity");
                    this.dialog.show(clientPlayer);
                } else {
                    LOGGER.debug("Player is null, showing dialog without entity");
                    this.dialog.show();
                }
            } else {
                LOGGER.debug("Showing dialog without entity");
                this.dialog.show();
            }
        } catch (Exception e) {
            LOGGER.error("Error showing dialog", e);
        }
    }

    private void setDialog(Dialog dialog) {
        this.dialog = dialog;
    }
}