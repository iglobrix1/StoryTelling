package rus.logovo.StoryTelling.Entity.custom;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

public class SmoothMoveControl extends MoveControl {
    private final Mob mob;
    private final float maxRotationPerTick;

    public SmoothMoveControl(Mob mob, float maxRotationPerTick) {
        super(mob);
        this.mob = mob;
        this.maxRotationPerTick = maxRotationPerTick;
    }

    @Override
    public void tick() {
        if (this.operation == Operation.MOVE_TO) {
            double dx = this.wantedX - this.mob.getX();
            double dz = this.wantedZ - this.mob.getZ();
            double dy = this.wantedY - this.mob.getY();
            double distanceSqr = dx * dx + dz * dz;

            if (distanceSqr < 0.01) {
                this.operation = Operation.WAIT;
                this.mob.setSpeed(0.0F);
                return;
            }

            // Calculate target yaw angle
            float targetYaw = (float)(Mth.atan2(dz, dx) * (180F / (float)Math.PI) - 90.0F);
            float yawDiff = Mth.wrapDegrees(targetYaw - this.mob.getYRot());

            // Apply smooth rotation
            this.mob.setYRot(this.mob.getYRot() + Mth.clamp(yawDiff, -this.maxRotationPerTick, this.maxRotationPerTick));
            this.mob.yBodyRot = this.mob.getYRot();
            this.mob.yHeadRot = this.mob.getYRot();

            float speed = (float)(this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
            this.mob.setSpeed(speed);

            if (Math.abs(yawDiff) < 30.0F) {
                this.mob.setSpeed(speed);
            } else {
                this.mob.setSpeed(0.0F);
            }

            // Handle vertical movement
            if (dy != 0.0F) {
                float targetPitch = (float)(-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180D / Math.PI)));
                this.mob.setXRot(this.clampRotation(this.mob.getXRot(), targetPitch, 5.0F));
            }
        } else {
            this.mob.setSpeed(0.0F);
        }
    }

    private float clampRotation(float current, float target, float maxStep) {
        float step = Mth.wrapDegrees(target - current);
        return current + Mth.clamp(step, -maxStep, maxStep);
    }

    public double getTargetX() {
        return this.wantedX;
    }

    public double getTargetY() {
        return this.wantedY;
    }

    public double getTargetZ() {
        return this.wantedZ;
    }
}