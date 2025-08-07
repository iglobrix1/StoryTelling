package rus.logovo.StoryTelling.Compiler.JS;

import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import rus.logovo.StoryTelling.StoryTelling;

@EventBusSubscriber(modid = "storytelling")
public class CameraJS {
    public static final String id = "camera";

    // Camera movement state
    private static double startX;
    private static double startY;
    private static double startZ;
    private static double endX;
    private static double endY;
    private static double endZ;
    private static double lookX;
    private static double lookY;
    private static double lookZ;
    private static double currentX;
    private static double currentY;
    private static double currentZ;
    private static double speed;

    // Player state
    private static double playerStartX;
    private static double playerStartY;
    private static double playerStartZ;
    private static GameType originalGameMode;

    // Control flag
    private static boolean active = false;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == Phase.END && active) {
            updateCamera();
        }
    }

    public static void reset() {
        if (active) {
            active = false;
            if (StoryTelling.serverPlayer != null) {
                StoryTelling.serverPlayer.setPos(playerStartX, playerStartY, playerStartZ);
                StoryTelling.serverPlayer.setGameMode(originalGameMode);
            }
        }
    }

    public void setCamera(double fromX, double fromY, double fromZ,
                          double toX, double toY, double toZ,
                          double lookX, double lookY, double lookZ,
                          double speed) {
        if (StoryTelling.serverPlayer != null) {
            // Set camera path
            startX = fromX;
            startY = fromY;
            startZ = fromZ;
            endX = toX;
            endY = toY;
            endZ = toZ;
            CameraJS.lookX = lookX;
            CameraJS.lookY = lookY;
            CameraJS.lookZ = lookZ;

            // Initialize movement state
            currentX = fromX;
            currentY = fromY;
            currentZ = fromZ;
            CameraJS.speed = speed;

            // Save player state
            playerStartX = StoryTelling.serverPlayer.getX();
            playerStartY = StoryTelling.serverPlayer.getY();
            playerStartZ = StoryTelling.serverPlayer.getZ();
            originalGameMode = StoryTelling.serverPlayer.gameMode.getGameModeForPlayer();

            // Set spectator mode and activate camera
            StoryTelling.serverPlayer.setGameMode(GameType.SPECTATOR);
            active = true;
        }
    }

    private static void updateCamera() {
        // Calculate direction vector
        double dx = endX - currentX;
        double dy = endY - currentY;
        double dz = endZ - currentZ;

        // Calculate distance to target
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (distance < 0.1) {
            // Reached destination
            active = false;
        } else {
            // Calculate normalized movement vector
            double stepX = dx / distance * speed;
            double stepY = dy / distance * speed;
            double stepZ = dz / distance * speed;

            // Update current position
            currentX += stepX;
            currentY += stepY;
            currentZ += stepZ;

            // Move player/camera
            StoryTelling.serverPlayer.setPos(currentX, currentY, currentZ);
            StoryTelling.serverPlayer.lookAt(Anchor.EYES, new Vec3(lookX, lookY, lookZ));
        }
    }

    public void resetCamera() {
        if (StoryTelling.serverPlayer != null) {
            active = false;
            StoryTelling.serverPlayer.setPos(playerStartX, playerStartY, playerStartZ);
            StoryTelling.serverPlayer.setGameMode(originalGameMode);
        }
    }
}