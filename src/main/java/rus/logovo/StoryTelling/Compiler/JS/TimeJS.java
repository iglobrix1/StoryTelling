package rus.logovo.StoryTelling.Compiler.JS;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import rus.logovo.StoryTelling.StoryTelling;
import rus.logovo.StoryTelling.Effect.TimeEffect;

@EventBusSubscriber(modid = "storytelling")
public class TimeJS {
    public static final String id = "time";
    private static final Logger LOGGER = LogManager.getLogger();
    private static final Map<UUID, Runnable> completionCallbacks = new HashMap<>();
    private static final Map<UUID, Boolean> silentFlags = new HashMap<>();
    private static UUID currentPlayerId = null;

    /**
     * Sets a timer for the specified duration and registers a callback to be executed upon completion.
     *
     * @param seconds The duration of the timer in seconds.
     * @param runnable The callback to execute when the timer completes.
     */
    public void set(int seconds, Runnable runnable) {
        if (StoryTelling.serverPlayer == null) {
            LOGGER.error("Server player is null, cannot set timer");
            return;
        }

        UUID playerId = StoryTelling.serverPlayer.getUUID();
        currentPlayerId = playerId;

        // Complete any existing timer silently
        complete(true);

        LOGGER.info("Setting timer for {} seconds for player: {}", seconds, playerId);
        MobEffectInstance effect = new MobEffectInstance(
                TimeEffect.TIME_EFFECT.get(),
                seconds * 20, // Convert seconds to ticks
                0,
                false,
                true,
                true
        );

        StoryTelling.serverPlayer.addEffect(effect);

        if (runnable != null) {
            completionCallbacks.put(playerId, runnable);
        }
    }

    /**
     * Completes the timer, optionally silently (without executing the callback).
     *
     * @param silent If true, the callback will not be executed.
     */
    public void complete(boolean silent) {
        if (StoryTelling.serverPlayer == null) {
            LOGGER.error("Server player is null, cannot complete timer");
            return;
        }

        UUID playerId = StoryTelling.serverPlayer.getUUID();
        LOGGER.info("Completing timer for player: {}, silent: {}", playerId, silent);

        if (silent) {
            silentFlags.put(playerId, true);
        }

        // Remove the time effect if present
        if (StoryTelling.serverPlayer.hasEffect(TimeEffect.TIME_EFFECT.get())) {
            StoryTelling.serverPlayer.removeEffect(TimeEffect.TIME_EFFECT.get());
        }

        // Execute callback if not silent
        if (!silent) {
            Runnable callback = completionCallbacks.remove(playerId);
            if (callback != null) {
                LOGGER.info("Executing callback for player: {}", playerId);
                callback.run();
            }
        }

        // Cleanup
        silentFlags.remove(playerId);
        completionCallbacks.remove(playerId);
    }

    /**
     * Completes the timer and executes the callback.
     */
    public void complete() {
        complete(false);
    }

    /**
     * Handles the event when the time effect expires naturally.
     *
     * @param event The MobEffectEvent.Expired event.
     */
    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance().getEffect() != TimeEffect.TIME_EFFECT.get() || event.getEntity() == null) {
            return;
        }

        // Skip if the effect expired on the client side
        if (event.getEntity().level.isClientSide) {
            return;
        }

        UUID playerId = event.getEntity().getUUID();
        LOGGER.info("Time effect EXPIRED for player: {}", playerId);

        // Execute callback if not silent
        if (!silentFlags.containsKey(playerId)) {
            Runnable callback = completionCallbacks.remove(playerId);
            if (callback != null) {
                LOGGER.info("Executing natural callback for player: {}", playerId);
                callback.run();
            }
        }

        // Cleanup
        silentFlags.remove(playerId);
        completionCallbacks.remove(playerId);
    }
}