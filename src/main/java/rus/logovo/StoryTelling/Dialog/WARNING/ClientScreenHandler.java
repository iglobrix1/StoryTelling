package rus.logovo.StoryTelling.Dialog.WARNING;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public class ClientScreenHandler {
    private static boolean hasShownWarning = false;

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (shouldShowBetaWarning(event)) {
            showBetaWarningScreen(event.getScreen());
        }
    }

    private static boolean shouldShowBetaWarning(ScreenEvent.Init.Post event) {
        return !hasShownWarning &&
                event.getScreen() instanceof TitleScreen &&
                BetaFlagManager.shouldShowBetaMessage();
    }

    private static void showBetaWarningScreen(Screen parentScreen) {
        Minecraft.getInstance().setScreen(new BetaWarningScreen(parentScreen));
        hasShownWarning = true;
    }
}