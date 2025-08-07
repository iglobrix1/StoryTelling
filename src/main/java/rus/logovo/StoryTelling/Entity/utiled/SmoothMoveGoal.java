package rus.logovo.StoryTelling.Entity.utiled;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

public class SmoothMoveGoal extends Goal {
    private final PathfinderMob mob;
    private final Vec3 targetPosition;
    private final double speed;
    private final float minDistanceSquared;
    private int stuckTimer;
    private static final int MAX_STUCK_TIME = 100;
    private static final int PATH_REFRESH_INTERVAL = 20;

    public SmoothMoveGoal(PathfinderMob mob, double x, double y, double z, double speed) {
        this(mob, x, y, z, speed, 0.5F);
    }

    public SmoothMoveGoal(PathfinderMob mob, double x, double y, double z, double speed, float minDistance) {
        this.mob = mob;
        this.targetPosition = new Vec3(x, y, z);
        this.speed = speed;
        this.minDistanceSquared = minDistance * minDistance;
        this.stuckTimer = 0;
    }

    @Override
    public boolean canUse() {
        return mob.distanceToSqr(targetPosition) > minDistanceSquared;
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(targetPosition.x, targetPosition.y, targetPosition.z, speed);
        stuckTimer = 0;
    }

    @Override
    public boolean canContinueToUse() {
        if (mob.distanceToSqr(targetPosition) <= minDistanceSquared) {
            return false;
        }

        if (mob.getDeltaMovement().horizontalDistanceSqr() < 0.001) {
            if (++stuckTimer > MAX_STUCK_TIME) {
                return false;
            }
        } else {
            stuckTimer = 0;
        }

        return true;
    }

    @Override
    public void tick() {
        if (mob.tickCount % PATH_REFRESH_INTERVAL == 0) {
            mob.getNavigation().moveTo(targetPosition.x, targetPosition.y, targetPosition.z, speed);
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().moveTo(mob.getX(), mob.getY(), mob.getZ(), 0.0);
        mob.setSpeed(0.0F);
    }
}