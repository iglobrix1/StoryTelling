//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package rus.logovo.StoryTelling.Key;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
        modid = "storytelling",
        bus = Bus.MOD
)
public class Keybinds {
    public static KeyMapping MY_KEYBIND;
    public static KeyMapping KEY_STORY;

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        MY_KEYBIND = new KeyMapping("open.gui.textedit", Type.KEYSYM, GLFW.GLFW_KEY_INSERT, "StoryTelling");
        KEY_STORY = new KeyMapping("open.gui.questBook", Type.KEYSYM, 72, "StoryTelling");
        event.register(MY_KEYBIND);
        event.register(KEY_STORY);
    }
}
