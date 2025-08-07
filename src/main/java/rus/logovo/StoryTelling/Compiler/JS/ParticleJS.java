package rus.logovo.StoryTelling.Compiler.JS;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import rus.logovo.StoryTelling.StoryTelling;

public class ParticleJS {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    public static String id = "particle";

    public static void createParticle(String particleId, int x, int y, int z, int count) {
        try {
            if (StoryTelling.serverPlayer == null || !(StoryTelling.serverPlayer.level instanceof ServerLevel)) {
                LOGGER.warn("Не удалось создать частицы: игрок или уровень не инициализированы");
                return;
            }

            ServerLevel level = (ServerLevel)StoryTelling.serverPlayer.level;
            ParticleOptions particle = getParticleType(particleId);
            if (particle == null) {
                return;
            }

            level.sendParticles(particle, (double)x, (double)y, (double)z, count, 0.0F, 0.0F, 0.0F, 0.0F);
        } catch (Exception e) {
            LOGGER.error("Ошибка при создании частиц", e);
        }
    }

    public static void createBeam(String particleId, int particlesCount, int x1, int y1, int z1, int x2, int y2, int z2, int durationMs) {
        try {
            if (StoryTelling.serverPlayer == null || !(StoryTelling.serverPlayer.level instanceof ServerLevel)) {
                LOGGER.warn("Не удалось создать луч частиц: игрок или уровень не инициализированы");
                return;
            }

            if (particlesCount <= 0) {
                return;
            }

            ServerLevel level = (ServerLevel)StoryTelling.serverPlayer.level;
            ParticleOptions particle = getParticleType(particleId);
            if (particle == null) {
                return;
            }

            Vec3 start = new Vec3((double)x1, (double)y1, (double)z1);
            Vec3 end = new Vec3((double)x2, (double)y2, (double)z2);
            Vec3 direction = end.subtract(start);
            double distance = direction.length();
            direction = direction.normalize();
            long delayBetweenParticles = Math.max(1L, (long)durationMs / (long)particlesCount);
            int particlesPerTick = Math.max(1, particlesCount / 20);
            List<Vec3> positions = new ArrayList<>();

            for(int i = 0; i < particlesCount; ++i) {
                double ratio = (double)i / (double)particlesCount;
                positions.add(start.add(direction.scale(distance * ratio)));
            }

            Future<?>[] taskHolder = new Future[1];
            taskHolder[0] = scheduler.scheduleAtFixedRate(() -> {
                ServerPlayer player = StoryTelling.serverPlayer;
                if (player != null && player.level instanceof ServerLevel) {
                    for(int i = 0; i < particlesPerTick && !positions.isEmpty(); ++i) {
                        Vec3 pos = positions.remove(0);
                        level.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0.0F, 0.0F, 0.0F, 0.0F);
                    }

                    if (positions.isEmpty() && taskHolder[0] != null) {
                        taskHolder[0].cancel(false);
                    }
                } else {
                    if (taskHolder[0] != null) {
                        taskHolder[0].cancel(false);
                    }
                }
            }, 0L, delayBetweenParticles, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            LOGGER.error("Ошибка при создании луча частиц", e);
        }
    }

    public static void createSwirl(String particleId, int centerX, int centerY, int centerZ, int radius, int height, int particlesCount, int durationMs, int speed) {
        try {
            if (StoryTelling.serverPlayer == null || !(StoryTelling.serverPlayer.level instanceof ServerLevel)) {
                LOGGER.warn("Не удалось создать вихрь: игрок или уровень не инициализированы");
                return;
            }

            ServerLevel level = (ServerLevel)StoryTelling.serverPlayer.level;
            ParticleOptions particle = getParticleType(particleId);
            if (particle == null) {
                return;
            }

            List<SwirlParticle> particles = new ArrayList<>();

            for(int i = 0; i < particlesCount; ++i) {
                int angle = (int)((Math.PI * 2D) * (double)i / (double)particlesCount);
                particles.add(new SwirlParticle(angle, radius, height));
            }

            long startTime = System.currentTimeMillis();
            long endTime = startTime + (long)durationMs;
            scheduler.scheduleAtFixedRate(() -> {
                if (System.currentTimeMillis() > endTime) {
                    throw new RuntimeException("Cancel task");
                } else {
                    ServerPlayer player = StoryTelling.serverPlayer;
                    if (player != null && player.level instanceof ServerLevel) {
                        int progress = (int)((double)(System.currentTimeMillis() - startTime) / 1000.0F * (double)speed);

                        for(SwirlParticle p : particles) {
                            int x = (int)((double)centerX + Math.cos((double)(p.angle + progress)) * (double)p.radius);
                            int z = (int)((double)centerZ + Math.sin((double)(p.angle + progress)) * (double)p.radius);
                            int y = (int)((double)centerY + Math.sin((double)progress * 0.5F) * (double)p.height);
                            level.sendParticles(particle, (double)x, (double)y, (double)z, 1, 0.0F, 0.0F, 0.0F, 0.0F);
                        }
                    }
                }
            }, 0L, 50L, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            LOGGER.error("Ошибка при создании вихря частиц", e);
        }
    }

    private static ParticleOptions getParticleType(String particleId) {
        ResourceLocation location = new ResourceLocation(particleId);
        ParticleType<?> particleType = ForgeRegistries.PARTICLE_TYPES.getValue(location);
        if (particleType == null) {
            LOGGER.error("Тип частиц не найден: " + particleId);
            return null;
        } else {
            try {
                return (ParticleOptions)particleType;
            } catch (ClassCastException e) {
                LOGGER.error("Неподдерживаемый тип частиц: " + particleId);
                return null;
            }
        }
    }

    private static class SwirlParticle {
        public int angle;
        public int radius;
        public int height;

        public SwirlParticle(int angle, int radius, int height) {
            this.angle = angle;
            this.radius = radius;
            this.height = height;
        }
    }
}