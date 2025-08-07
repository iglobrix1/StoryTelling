package rus.logovo.StoryTelling.Compiler.JS.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import rus.logovo.StoryTelling.Compiler.JS.NpcJS;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;

@EventBusSubscriber
public class InteractEvent {

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        // Only handle events on the server side
        if (!event.getLevel().isClientSide()) {
            if (event.getEntity() instanceof ServerPlayer) {
                if (event.getHand() == InteractionHand.MAIN_HAND) {
                    Entity target = event.getTarget();
                    if (target instanceof NPCEntity) {
                        NPCEntity npcEntity = (NPCEntity) target;
                        triggerNpcEvent(npcEntity, "Interact");
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        // Only handle events on the server side
        if (!event.getEntity().level.isClientSide()) {
            LivingEntity entity = event.getEntity();
            if (entity instanceof NPCEntity) {
                NPCEntity npcEntity = (NPCEntity) entity;
                if (event.getSource().getEntity() instanceof ServerPlayer) {
                    triggerNpcEvent(npcEntity, "Attack");
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (player instanceof ServerPlayer serverPlayer) {
            for (NpcJS npc : NpcJS.getAllNpcs()) {
                npc.updateCircleTriggers(serverPlayer);
            }
        }
    }

    private static void triggerNpcEvent(NPCEntity npcEntity, String eventName) {
        int id = npcEntity.getNpcId();
        NpcJS npc = NpcJS.getNpcById(id);
        if (npc != null) {
            npc.trigger(eventName);
        }
    }
}