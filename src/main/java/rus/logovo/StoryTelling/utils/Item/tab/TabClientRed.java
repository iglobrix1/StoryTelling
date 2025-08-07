package rus.logovo.StoryTelling.utils.Item.tab;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import rus.logovo.StoryTelling.utils.Item.ModItems;

public class TabClientRed {
    public static final CreativeModeTab StoryCraftTing = new CreativeModeTab("storytelling_tab") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.RESTART_STORY.get());
        }

        @Override
        public String getRecipeFolderName() {
            return "storytelling_recipes";
        }
    };
}