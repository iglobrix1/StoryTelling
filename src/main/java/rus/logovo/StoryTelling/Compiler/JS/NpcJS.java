package rus.logovo.StoryTelling.Compiler.JS;

import com.mojang.math.Vector3f;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeArray;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSConstructor;
import org.mozilla.javascript.annotations.JSFunction;
import rus.logovo.StoryTelling.Entity.ModEntityTypes;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;
import rus.logovo.StoryTelling.Entity.utiled.SmoothMoveGoal;
import rus.logovo.StoryTelling.StoryTelling;

public class NpcJS extends ScriptableObject {
    private static final Logger LOGGER = LogManager.getLogger();
    public static final String id = "npc";
    private static final Map<Integer, NpcJS> npcMap = new HashMap<>();
    private static final List<NpcJS> allNpcs = new ArrayList<>();
    private final Map<String, List<Runnable>> eventHandlers = new HashMap<>();
    private final Map<UUID, CircleTrigger> circleTriggers = new HashMap<>();
    private static final Vector3f RED_COLOR = new Vector3f(1.0F, 0.0F, 0.0F);

    public NPCEntity npcEntity;
    public int npcId;


    @Override
    public String getClassName() {
        return "npc";
    }
    @JSConstructor
    public void jsConstructor(int id, String name, double x, double y, double z, Object resources,
                              double health, double attackDamage, double movementSpeed, double followRange) {
        if (name != null && name.startsWith("{NPC}")) {
            name = name.substring(5).trim();
        }

        this.npcId = id;

        try {
            if (StoryTelling.serverPlayer == null) {
                LOGGER.error("❌ Failed to create NPC: serverPlayer is null");
                if (StoryTelling.serverPlayer != null) {
                    StoryTelling.serverPlayer.sendSystemMessage(
                            Component.literal("NPC creation failed: serverPlayer is null")
                    );
                }
                return;
            }

            ServerLevel level = (ServerLevel) StoryTelling.serverPlayer.level;
            if (level == null) {
                LOGGER.error("❌ Failed to create NPC: server level is null");
                StoryTelling.serverPlayer.sendSystemMessage(
                        Component.literal("NPC creation failed: level is null")
                );
                return;
            }

            this.npcEntity = new NPCEntity(ModEntityTypes.NPC.get(), level);
            this.npcEntity.setPos(x, y, z);
            this.npcEntity.setCustomName(Component.literal(name));
            this.npcEntity.setInvulnerable(true);
            this.npcEntity.setNpcId(id);

            // Устанавливаем атрибуты
            this.npcEntity.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
            this.npcEntity.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(attackDamage);
            this.npcEntity.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(movementSpeed);
            this.npcEntity.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(followRange);
            this.npcEntity.setHealth((float)health);

            npcMap.put(id, this);
            allNpcs.add(this);

            if (resources instanceof NativeArray resourceArray) {
                String modelJson = null;
                String geoJson = null;
                String texture = null;

                if (resourceArray.size() >= 1) {
                    modelJson = (String)resourceArray.get(0);
                }
                if (resourceArray.size() >= 2) {
                    geoJson = (String)resourceArray.get(1);
                }
                if (resourceArray.size() >= 3) {
                    texture = (String)resourceArray.get(2);
                }

                this.npcEntity.setTextures(modelJson, geoJson, texture);
            } else {
                LOGGER.warn("Resources parameter is not an array or is null");
            }

            level.addFreshEntity(this.npcEntity);
            LOGGER.info("NPC created with ID: {}", id);
        } catch (Exception e) {
            LOGGER.error("Error creating NPC", e);
            if (StoryTelling.serverPlayer != null) {
                StoryTelling.serverPlayer.sendSystemMessage(Component.literal("NPC creation failed: " + e.getMessage()));
            }
        }
    }

    @JSConstructor
    public void jsConstructor(int id, String name, double x, double y, double z, Object resources) {
        jsConstructor(id, name, x, y, z, resources, 20.0, 0.3, 0.3, 16.0);
    }

    @JSFunction
    public void setHeal(double health) {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
                this.npcEntity.setHealth((float)health);
            }
        } catch (Exception e) {
            LOGGER.error("Error setting NPC health", e);
        }
    }
    @JSFunction
    public void setName(String name) {
        try {
            if (this.npcEntity != null) {
                // Удаляем префикс {NPC} если он есть
                if (name != null && name.startsWith("{NPC}")) {
                    name = name.substring(5).trim();
                }
                this.npcEntity.setCustomName(Component.literal(name));
            }
        } catch (Exception e) {
            LOGGER.error("Error setting NPC name", e);
        }
    }

    @JSFunction
    public String getName() {
        try {
            if (this.npcEntity != null && this.npcEntity.getCustomName() != null) {
                return this.npcEntity.getCustomName().getString();
            }
            return "";
        } catch (Exception e) {
            LOGGER.error("Error getting NPC name", e);
            return "";
        }
    }
    @JSFunction
    public void stopAnim() {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.stopAnim();
            }
        } catch (Exception e) {
            LOGGER.error("Error stopping animation", e);
        }
    }

    @JSFunction
    public void updateName() {
        try {
            if (this.npcEntity != null && this.npcEntity.isAlive()) {
                String name = this.npcEntity.getName().getString();
                if (name.startsWith("{NPC}")) {
                    name = name.substring(5).trim();
                    this.npcEntity.setCustomName(Component.literal(name));
                }
            }
        } catch (Exception e) {
            LOGGER.error("Error updating NPC name", e);
        }
    }

    @JSFunction
    public Entity getEntity() {
        try {
            return this.npcEntity;
        } catch (Exception e) {
            LOGGER.error("Error getting NPC entity", e);
            return null;
        }
    }

    public void on(String eventName, Runnable handler) {
        try {
            this.eventHandlers.computeIfAbsent(eventName, k -> new ArrayList<>()).add(handler);
        } catch (Exception e) {
            LOGGER.error("Error adding event handler", e);
        }
    }

    public void removeEvent(String eventName) {
        try {
            this.eventHandlers.remove(eventName);
        } catch (Exception e) {
            LOGGER.error("Error removing event", e);
        }
    }

    @JSFunction
    public double getX() {
        try {
            return this.npcEntity != null ? this.npcEntity.getX() : 0.0;
        } catch (Exception e) {
            LOGGER.error("Error getting X coordinate", e);
            return 0.0;
        }
    }

    @JSFunction
    public double getY() {
        try {
            return this.npcEntity != null ? this.npcEntity.getY() : 0.0;
        } catch (Exception e) {
            LOGGER.error("Error getting Y coordinate", e);
            return 0.0;
        }
    }

    @JSFunction
    public double getZ() {
        try {
            return this.npcEntity != null ? this.npcEntity.getZ() : 0.0;
        } catch (Exception e) {
            LOGGER.error("Error getting Z coordinate", e);
            return 0.0;
        }
    }

    @JSFunction
    public void say(String text) {
        try {
            if (this.npcEntity != null && StoryTelling.serverPlayer != null) {
                String name = this.npcEntity.getName() != null ? this.npcEntity.getName().getString() : "NPC";
                StoryTelling.serverPlayer.sendSystemMessage(Component.literal("[" + name + "] " + text));

                ServerLevel level = (ServerLevel)this.npcEntity.level;
                level.playSound(null, this.npcEntity.blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
        } catch (Exception e) {
            LOGGER.error("Error in NPC say method", e);
        }
    }

    public void trigger(String eventName) {
        try {
            List<Runnable> handlers = this.eventHandlers.get(eventName);
            if (handlers != null) {
                // Получаем текущий контекст Rhino
                Context cx = Context.getCurrentContext();
                if (cx == null) {
                    cx = Context.enter();
                }

                try {
                    for (Runnable handler : handlers) {
                        try {
                            handler.run();
                        } catch (Exception e) {
                            LOGGER.error("Error executing event handler for {}", eventName, e);
                        }
                    }
                } finally {
                    if (Context.getCurrentContext() != null) {
                        Context.exit();
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.error("Error triggering event", e);
        }
    }

    public void kill() {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.kill();
            }
        } catch (Exception e) {
            LOGGER.error("Error killing NPC", e);
        }
    }

    public void delete() {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.discard();
                npcMap.remove(this.npcId);
            }
        } catch (Exception e) {
            LOGGER.error("Error deleting NPC", e);
        }
    }

    public void moveTo(double x, double y, double z, double speed) {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.goalSelector.addGoal(1, new SmoothMoveGoal(this.npcEntity, x, y, z, speed, 0.5F));
            }
        } catch (Exception e) {
            LOGGER.error("Error moving NPC", e);
        }
    }

//    public void moveStop() {
//        try {
//            if (this.npcEntity != null) {
//                this.npcEntity.goalSelector.getRunningGoals()
//                        .removeIf(goal -> goal.getGoal() instanceof SmoothMoveGoal);
//                this.npcEntity.getNavigation().stop();
//                this.npcEntity.setSpeed(0.0F);
//            }
//        } catch (Exception e) {
//            LOGGER.error("Error stopping NPC", e);
//        }
//    }

    public void teleport(double x, double y, double z) {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.setPos(x, y, z);
            }
        } catch (Exception e) {
            LOGGER.error("Error teleporting NPC", e);
        }
    }

//    public void lookAtPosition(double x, double y, double z, double speed) {
//        try {
//            if (this.npcEntity != null) {
//                this.npcEntity.goalSelector.getRunningGoals()
//                        .removeIf(goal -> goal.getGoal() instanceof NPCEntity.LookAtPositionGoal);
//                this.npcEntity.goalSelector.addGoal(0, new NPCEntity.LookAtPositionGoal(this.npcEntity, x, y, z, speed));
//            }
//        } catch (Exception e) {
//            LOGGER.error("Error in lookAtPosition", e);
//        }
//    }

    public void setTexture(String textures) {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.setTexture(textures);
            }
        } catch (Exception e) {
            LOGGER.error("Error setting texture", e);
        }
    }

    public void setGeo(String geo) {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.setGeo(geo);
            }
        } catch (Exception e) {
            LOGGER.error("Error setting geo", e);
        }
    }

    public static NpcJS getNpcById(int id) {
        try {
            return npcMap.get(id);
        } catch (Exception e) {
            LOGGER.error("Error getting NPC by ID", e);
            return null;
        }
    }

    public void playAnim(String anim) {
        try {
            if (this.npcEntity != null) {
                this.npcEntity.setPlayAnim(anim);
            }
        } catch (Exception e) {
            LOGGER.error("Error playing animation", e);
        }
    }

  public static void reset() {
        try {
            for (NpcJS npc : new ArrayList<>(allNpcs)) {
                npc.delete();
            }

            if (StoryTelling.serverPlayer != null && StoryTelling.serverPlayer.level != null) {
                ServerLevel level = (ServerLevel) StoryTelling.serverPlayer.level;

                for (Entity entity : level.getAllEntities()) {
                    if (entity instanceof NPCEntity) {
                        entity.discard();
                    }
                }
            }

            npcMap.clear();
            allNpcs.clear();
        } catch (Exception e) {
            LOGGER.error("Error resetting NPCs", e);
        }
  }

  public static List<NpcJS> getAllNpcs() {
      return new ArrayList<>(npcMap.values());
  }

    public UUID addCircleTrigger(double radius, int particles, Runnable callback) {
        UUID id = UUID.randomUUID();
        // Сохраняем текущий контекст и scope для использования в коллбэке
        Context cx = Context.getCurrentContext();
        Scriptable scope = ScriptableObject.getTopLevelScope(this);
        this.circleTriggers.put(id, new CircleTrigger(radius, particles, () -> {
            // Восстанавливаем контекст при вызове коллбэка
            Context.enter(cx);
            try {
                callback.run();
            } finally {
                Context.exit();
            }
        }));
        return id;
    }

  public void deleteCircleTrigger(UUID id) {
      this.circleTriggers.remove(id);
  }

  public void clearAllCircleTriggers() {
      this.circleTriggers.clear();
  }

  public void deleteCircleTriggersByRadius(double radius) {
      this.circleTriggers.entrySet().removeIf(entry -> entry.getValue().radius == radius);
  }

  public void deleteTriggeredCircleTriggers() {
      this.circleTriggers.entrySet().removeIf(entry -> entry.getValue().triggered);
  }

    public void updateCircleTriggers(ServerPlayer player) {
        try {
            if (this.npcEntity == null || !(this.npcEntity.level instanceof ServerLevel)) {
                return;
            }

            ServerLevel level = (ServerLevel)this.npcEntity.level;
            double npcX = this.npcEntity.getX();
            double npcY = this.npcEntity.getY();
            double npcZ = this.npcEntity.getZ();

            for (Map.Entry<UUID, CircleTrigger> entry : this.circleTriggers.entrySet()) {
                try {
                    CircleTrigger trigger = entry.getValue();
                    double distance = player.distanceToSqr(npcX, npcY, npcZ);

                    // Визуализация триггера (частицы)
                    for (int i = 0; i < trigger.particles; ++i) {
                        double angle = (Math.PI * 2D) * i / trigger.particles;
                        double x = npcX + trigger.radius * Math.cos(angle);
                        double z = npcZ + trigger.radius * Math.sin(angle);
                        level.sendParticles(new DustParticleOptions(RED_COLOR, 1.0F),
                                x, npcY + 0.1, z, 1, 0.0, 0.0, 0.0, 0.0);
                    }

                    // Проверка триггера
                    if (distance <= trigger.radius * trigger.radius && !trigger.triggered) {
                        trigger.triggered = true;
                        if (trigger.callback != null) {
                            trigger.callback.run();
                        }
                    } else if (distance > trigger.radius * trigger.radius) {
                        trigger.triggered = false;
                    }
                } catch (Exception e) {
                    LOGGER.error("Error processing circle trigger", e);
                }
            }
        } catch (Exception e) {
            LOGGER.error("Error updating circle triggers", e);
        }
    }

    public void moveStop() {
        npcEntity.goalSelector.removeGoal(new SmoothMoveGoal(npcEntity,npcEntity.getX(),npcEntity.getY(),npcEntity.getZ(),npcEntity.getSpeed()));
    }

    public void lookAtPosition(double v, double v1, double v2, double v3) {
        npcEntity.goalSelector.addGoal(1, new NPCEntity.LookAtPositionGoal(npcEntity, v,v1,v2,v3));
    }

    private static class CircleTrigger {
      final double radius;
      final int particles;
      final Runnable callback;
      boolean triggered = false;

      CircleTrigger(double radius, int particles, Runnable callback) {
          this.radius = radius;
          this.particles = particles;
          this.callback = callback;
      }
  }
}