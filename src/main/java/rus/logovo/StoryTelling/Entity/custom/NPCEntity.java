package rus.logovo.StoryTelling.Entity.custom;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.builder.ILoopType;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;

public class NPCEntity extends PathfinderMob implements IAnimatable {
    private final AnimationFactory factory = new AnimationFactory(this);
    private int npcId;

    public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<String> GEO = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<String> ANIM = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<String> PLAY_ANIM = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<String> ANIM_IDLE = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<String> ANIM_WALK = SynchedEntityData.defineId(NPCEntity.class, EntityDataSerializers.STRING);

    public static int t;

    public NPCEntity(EntityType<? extends NPCEntity> type, Level level) {
        super(type, level);
        this.moveControl = new SmoothMoveControl(this, 10.0F);
    }

    public int getNpcId() {
        return this.npcId;
    }

    public void setNpcId(int npcId) {
        this.npcId = npcId;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        if (this.hasCustomName()) {
            String name = this.getCustomName().getString();
            if (name.startsWith("{NPC}")) {
                name = name.substring(5).trim();
                this.setCustomName(Component.literal(name));
            }
        }
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        if (name != null) {
            String nameStr = name.getString();
            if (nameStr.startsWith("{NPC}")) {
                nameStr = nameStr.substring(5).trim();
                super.setCustomName(Component.literal(nameStr));
                return;
            }
        }
        super.setCustomName(name);
    }

    public void setTextures(String modelJson, String geoJson, String texture) {
        this.setAnim(modelJson + ".story.json");
        this.setGeo(geoJson + ".geo.json");
        this.setTexture(texture + ".png");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 0.3)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    // Для совместимости оставьте старый метод
    public static AttributeSupplier setAttributes() {
        return createAttributes().build();
    }

    // Новый метод с параметрами
    public static AttributeSupplier setAttributes(double health, double attackDamage,
                                                  double movementSpeed, double followRange) {
        return createAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, attackDamage)
                .add(Attributes.MOVEMENT_SPEED, movementSpeed)
                .add(Attributes.FOLLOW_RANGE, followRange)
                .build();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(TEXTURE, "npc.png");
        this.entityData.define(GEO, "npc.geo.json");
        this.entityData.define(PLAY_ANIM, "");
        this.entityData.define(ANIM, "npc.story.json");
        this.entityData.define(ANIM_IDLE, "story.npc.idle");
        this.entityData.define(ANIM_WALK, "story.npc.walk");
    }

    public String getAnimWalk() {
        return this.entityData.get(ANIM_WALK);
    }

    public void setAnimWalk(String anim) {
        this.entityData.set(ANIM_WALK, anim);
    }

    public String getAnimIdle() {
        return this.entityData.get(ANIM_IDLE);
    }

    public void setAnimIdle(String anim) {
        this.entityData.set(ANIM_IDLE, anim);
    }

    public String getAnimAnim() {
        return this.entityData.get(ANIM);
    }

    public void setAnim(String anim) {
        this.entityData.set(ANIM, anim);
    }

    public String getAnim() {
        return this.entityData.get(PLAY_ANIM);
    }

    public void setPlayAnim(String anim) {
        this.entityData.set(PLAY_ANIM, anim);
    }

    public void setGeo(String geo) {
        this.entityData.set(GEO, geo);
    }

    public String getGeo() {
        return this.entityData.get(GEO);
    }

    public void setTexture(String texture) {
        this.entityData.set(TEXTURE, texture);
    }

    public String getTexture() {
        return this.entityData.get(TEXTURE);
    }

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime == 20) {
            this.remove(RemovalReason.KILLED);
            this.dropExperience();
        }
    }

    @Override
    public void registerControllers(AnimationData data) {
        data.addAnimationController(new AnimationController(this, "movement_controller", 5.0F, this::playanim));
        AnimationController<NPCEntity> specialController = new AnimationController(this, "special_controller", 5.0F, this::handleMovementAnim);
        specialController.setAnimationSpeed(1.0F);
        data.addAnimationController(specialController);
    }

    private PlayState playanim(AnimationEvent event) {
        event.getController().transitionLengthTicks = 15.0F;
        String currentAnim = this.getAnim();
        if (currentAnim.isEmpty()) {
            event.getController().markNeedsReload();
            return PlayState.STOP;
        } else {
            event.getController().setAnimation(new AnimationBuilder().addAnimation(currentAnim));
            return PlayState.CONTINUE;
        }
    }

    private <E extends IAnimatable> PlayState handleMovementAnim(AnimationEvent<E> event) {
        float speed = event.getLimbSwingAmount();
        if (speed > 0.01F) {
            event.getController().setAnimationSpeed(1.0F + speed * 0.5F);
            event.getController().setAnimation(new AnimationBuilder().addAnimation(this.getAnimWalk(), ILoopType.EDefaultLoopTypes.LOOP));
        } else {
            event.getController().setAnimationSpeed(1.0F);
            event.getController().setAnimation(new AnimationBuilder().addAnimation(this.getAnimIdle(), ILoopType.EDefaultLoopTypes.LOOP));
        }
        return PlayState.CONTINUE;
    }

    public void stopAnim() {
        this.setPlayAnim("");
        this.entityData.set(PLAY_ANIM, "");
    }

    @Override
    public AnimationFactory getFactory() {
        return this.factory;
    }

    @Override
    public Component getDisplayName() {
        Component customName = this.getCustomName();
        return customName != null ? customName : super.getDisplayName();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void registerGoals() {
        // Пустая реализация, можно добавить цели AI
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        boolean result = super.doHurtTarget(entity);
        if (entity instanceof LivingEntity target) {
            target.hurt(DamageSource.mobAttack(this), 1.0F);
        }
        return result;
    }

    @Override
    public void aiStep() {
        super.aiStep();
    }

    public static class LookAtPositionGoal extends Goal {
        private final NPCEntity npc;
        private final double targetX;
        private final double targetY;
        private final double targetZ;
        private final double lookSpeed;

        public LookAtPositionGoal(NPCEntity npc, double targetX, double targetY, double targetZ, double lookSpeed) {
            this.npc = npc;
            this.targetX = targetX;
            this.targetY = targetY;
            this.targetZ = targetZ;
            this.lookSpeed = lookSpeed;
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return true;
        }

        @Override
        public void tick() {
            this.npc.getLookControl().setLookAt(this.targetX, this.targetY, this.targetZ, (float)this.lookSpeed, (float)this.npc.getMaxHeadXRot());
        }
    }
}