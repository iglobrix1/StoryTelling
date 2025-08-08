package rus.logovo.StoryTelling.function;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import rus.logovo.StoryTelling.StoryTelling;

public class StoryFunction {
    private final List<TimedScene> scenes = new ArrayList<>();
    private int currentTick = 0;
    private int currentSceneIndex = 0;
    private boolean isActive = false;

    public StoryFunction() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void addScene(Runnable action, int delaySeconds) {
        this.scenes.add(new TimedScene(action, delaySeconds));
        if (!this.isActive && !this.scenes.isEmpty()) {
            this.isActive = true;
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (!this.isActive || event.phase != Phase.END) {
            return;
        }

        if (this.currentSceneIndex >= this.scenes.size()) {
            this.isActive = false;
            return;
        }

        TimedScene currentScene = this.scenes.get(this.currentSceneIndex);
        this.currentTick++;

        if (this.currentTick >= currentScene.delayTicks) {
            currentScene.action.run();
            this.currentTick = 0;
            this.currentSceneIndex++;
        }
    }

    public static void send(String name, String text) {
        if (StoryTelling.serverPlayer != null) {
            StoryTelling.serverPlayer.sendSystemMessage(
                    Component.literal("[" + name + "] " + text)
            );
        }
    }

    public void reset() {
        this.scenes.clear();
        this.currentTick = 0;
        this.currentSceneIndex = 0;
        this.isActive = false;
    }

    private static final class TimedScene {
        final Runnable action;
        final int delayTicks;

        TimedScene(Runnable action, int delaySeconds) {
            this.action = action;
            this.delayTicks = delaySeconds * 20;
        }
    }
}