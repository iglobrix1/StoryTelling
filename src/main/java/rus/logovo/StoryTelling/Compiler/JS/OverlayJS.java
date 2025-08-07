package rus.logovo.StoryTelling.Compiler.JS;

import net.minecraft.network.chat.Component;
import org.mozilla.javascript.annotations.JSFunction;
import rus.logovo.StoryTelling.Overlay.BlackOverlay;

public class OverlayJS {
    public static String id = "overlay";

    @JSFunction
    public void toggle() {
        BlackOverlay.toggle();
    }

    @JSFunction
    public void toggle(String titled, String titled2) {
       BlackOverlay.toggle();
       BlackOverlay.setTitle(Component.literal(titled));
       BlackOverlay.setName(Component.literal(titled2));
    }
}