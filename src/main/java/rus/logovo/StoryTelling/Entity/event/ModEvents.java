package rus.logovo.StoryTelling.Entity.event;

import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import rus.logovo.StoryTelling.Entity.ModEntityTypes;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;
import rus.logovo.StoryTelling.StoryTelling;

@Mod.EventBusSubscriber(modid = StoryTelling.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {
    @SubscribeEvent
    public static void entityAttributeEvent(EntityAttributeCreationEvent event) {
        event.put(ModEntityTypes.NPC.get(), NPCEntity.setAttributes());
    }
}