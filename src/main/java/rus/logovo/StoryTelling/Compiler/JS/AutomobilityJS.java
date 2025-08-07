package rus.logovo.StoryTelling.Compiler.JS;

import io.github.foundationgames.automobility.entity.AutomobileEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = "storytelling", bus = EventBusSubscriber.Bus.FORGE)
public class AutomobilityJS {
    private static final Map<AutomobileEntity, Vec3> TARGET_POSITIONS = new ConcurrentHashMap<>();
    private static final Map<AutomobileEntity, Float> MOVEMENT_SPEEDS = new ConcurrentHashMap<>();
    private static final Map<AutomobileEntity, Entity> AUTO_RIDERS = new ConcurrentHashMap<>();
    private static final Map<AutomobileEntity, BoostData> BOOST_DATA = new ConcurrentHashMap<>();
    public static final String id = "automobile";

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            List<AutomobileEntity> autos = new ArrayList<>(TARGET_POSITIONS.keySet());

            for (AutomobileEntity auto : autos) {
                Vec3 target = TARGET_POSITIONS.get(auto);
                Float speed = MOVEMENT_SPEEDS.get(auto);
                Entity rider = AUTO_RIDERS.get(auto);
                BoostData boost = BOOST_DATA.get(auto);

                if (boost != null && !boost.isActive()) {
                    BOOST_DATA.remove(auto);
                    boost = null;
                }

                if (shouldProcessMovement(auto, rider, target, speed)) {
                    if (auto.position().distanceTo(target) < 1.0) {
                        cleanupAuto(auto);
                    } else {
                        float currentSpeed = boost != null ? speed * boost.multiplier : speed;
                        updateMovementAndRotation(auto, rider, target, currentSpeed);
                    }
                } else {
                    cleanupAuto(auto);
                }
            }
        }
    }

    private static boolean shouldProcessMovement(AutomobileEntity auto, Entity rider, Vec3 target, Float speed) {
        return rider != null && rider.isAlive()
                && target != null && speed != null
                && auto.isAlive();
    }

    public static void sit(int npcId) {
        NpcJS npc = NpcJS.getNpcById(npcId);
        if (npc != null) {
            Entity rider = npc.getEntity();
            Level world = rider.level;
            AABB searchArea = new AABB(rider.blockPosition()).inflate(3.0);

            world.getEntitiesOfClass(AutomobileEntity.class, searchArea).stream()
                    .min(Comparator.comparingDouble(auto -> auto.distanceToSqr(rider)))
                    .ifPresent(auto -> {
                        rider.startRiding(auto, true);
                        AUTO_RIDERS.put(auto, rider);
                    });
        }
    }

    public static void moveTo(int npcId, double x, double y, double z, float speed) {
        NpcJS npc = NpcJS.getNpcById(npcId);
        if (npc != null) {
            Entity rider = npc.getEntity();
            Entity vehicle = rider.getVehicle();

            if (vehicle instanceof AutomobileEntity) {
                AutomobileEntity auto = (AutomobileEntity) vehicle;
                Vec3 target = new Vec3(x, y, z);

                TARGET_POSITIONS.put(auto, target);
                MOVEMENT_SPEEDS.put(auto, speed);
                updateMovementAndRotation(auto, rider, target, speed);
            }
        }
    }

    public static void boost(int npcId, float multiplier, int durationSeconds) {
        NpcJS npc = NpcJS.getNpcById(npcId);
        if (npc != null) {
            Entity rider = npc.getEntity();
            Entity vehicle = rider.getVehicle();

            if (vehicle instanceof AutomobileEntity) {
                BOOST_DATA.put((AutomobileEntity) vehicle,
                        new BoostData(multiplier, durationSeconds * 1000L));
            }
        }
    }

    private static void updateMovementAndRotation(AutomobileEntity auto, Entity rider, Vec3 target, float speed) {
        Vec3 current = auto.position();
        Vec3 toTarget = target.subtract(current);

        if (toTarget.length() < 1.0) {
            auto.setDeltaMovement(Vec3.ZERO);
        } else {
            Vec3 direction = toTarget.normalize().scale(speed);
            auto.setDeltaMovement(direction);

            // Calculate yaw rotation
            double dx = target.x - current.x;
            double dz = target.z - current.z;
            float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
            targetYaw = normalizeYaw(targetYaw);

            float currentYaw = auto.getYRot();
            float deltaYaw = normalizeYaw(targetYaw - currentYaw);

            // Smooth rotation
            float newYaw = currentYaw + deltaYaw * 0.4F;
            auto.setYRot(newYaw);
            auto.yRotO = newYaw;

            if (rider != null) {
                rider.setYRot(newYaw);
                rider.yRotO = newYaw;
            }

            auto.move(MoverType.SELF, auto.getDeltaMovement());
        }
    }

    private static float normalizeYaw(float yaw) {
        yaw %= 360.0F;
        return yaw < 0.0F ? yaw + 360.0F : yaw;
    }

    private static void cleanupAuto(AutomobileEntity auto) {
        auto.setDeltaMovement(Vec3.ZERO);
        TARGET_POSITIONS.remove(auto);
        MOVEMENT_SPEEDS.remove(auto);
        BOOST_DATA.remove(auto);

        Entity rider = AUTO_RIDERS.remove(auto);
        if (rider != null) {
            rider.stopRiding();
        }
    }

    private static class BoostData {
        final float multiplier;
        final long endTime;

        BoostData(float multiplier, long durationMillis) {
            this.multiplier = multiplier;
            this.endTime = System.currentTimeMillis() + durationMillis;
        }

        boolean isActive() {
            return System.currentTimeMillis() < endTime;
        }
    }
}