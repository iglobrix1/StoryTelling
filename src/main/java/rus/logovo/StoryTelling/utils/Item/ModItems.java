package rus.logovo.StoryTelling.utils.Item;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import rus.logovo.StoryTelling.utils.Item.custom.RestartStoryItems;
import rus.logovo.StoryTelling.utils.Item.tab.TabClientRed;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS;
    public static final RegistryObject<Item> DELETE_NPC;
    public static final RegistryObject<Item> RESTART_STORY;

    public static RegistryObject<Item> createNewItem(String name) {
        return ITEMS.register(name, () -> new Item((new Item.Properties()).tab(TabClientRed.StoryCraftTing).stacksTo(1)));
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    static {
        ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "storytelling");
        DELETE_NPC = ITEMS.register("delete_npc", () -> new Item((new Item.Properties()).tab(TabClientRed.StoryCraftTing).stacksTo(1)));
        RESTART_STORY = ITEMS.register("restart_story", () -> new RestartStoryItems((new Item.Properties()).tab(TabClientRed.StoryCraftTing).stacksTo(1)));
    }
}