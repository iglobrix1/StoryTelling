package rus.logovo.StoryTelling.Compiler.JS;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSConstructor;
import rus.logovo.StoryTelling.Dialog.Rest;
//import rus.logovo.StoryTelling.Dialog.Rest;

public class RestJS extends ScriptableObject {
    private static final Logger LOGGER = LogManager.getLogger();
    public static final String id = "Rest";
    private Rest javaRest;

    @JSConstructor
    public void jsConstructor(String text, Object action) {
        try {
            this.javaRest = new Rest(text, () -> {
                if (action instanceof Function) {
                    Context cx = Context.enter();
                    try {
                        ((Function)action).call(cx, this.getParentScope(), this, new Object[0]);
                    } catch (Exception e) {
                        LOGGER.error("Error executing rest action", e);
                    } finally {
                        Context.exit();
                    }
                }
            });
        } catch (Exception e) {
            LOGGER.error("Error creating RestJS", e);
        }
    }

    public Rest getJavaRest() {
        return this.javaRest;
    }

    @Override
    public String getClassName() {
        return "Rest";
    }
}