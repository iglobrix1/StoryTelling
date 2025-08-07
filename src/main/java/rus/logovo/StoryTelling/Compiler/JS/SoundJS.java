package rus.logovo.StoryTelling.Compiler.JS;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import rus.logovo.StoryTelling.StoryTelling;

public class SoundJS {
    private static final Logger LOGGER = LogManager.getLogger();
    public static final String id = "sound";

    /**
     * Plays a sound at specified coordinates
     * @param soundId The ID of the sound to play
     * @param volume The volume of the sound (0.0-1.0)
     * @param x X coordinate
     * @param y Y coordinate
     * @param z Z coordinate
     */
    public static void playSound(String soundId, float volume, double x, double y, double z) {
        try {
            if (StoryTelling.serverPlayer == null || !(StoryTelling.serverPlayer.level instanceof ServerLevel)) {
                LOGGER.warn("Failed to play sound: player or level not initialized");
                return;
            }

            ServerLevel level = (ServerLevel) StoryTelling.serverPlayer.level;
            ResourceLocation location = new ResourceLocation(soundId);
            SoundEvent soundEvent = ForgeRegistries.SOUND_EVENTS.getValue(location);

            if (soundEvent == null) {
                LOGGER.error("Sound not found: " + soundId);
                return;
            }

            level.playSound(null, x, y, z, soundEvent, SoundSource.MASTER, volume, 1.0F);
        } catch (Exception e) {
            LOGGER.error("Error playing sound", e);
        }
    }
}