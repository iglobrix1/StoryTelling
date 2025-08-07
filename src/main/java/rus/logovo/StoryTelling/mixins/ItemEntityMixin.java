package rus.logovo.StoryTelling.mixins;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

    private static final String PICKUP_TAG = "StoryTelling.PickupAllowed";

    /**
     * Prevents players from picking up items marked with restricted pickup flag
     * @param player The player trying to pick up the item
     * @param ci Callback info for mixin cancellation
     */
    @Inject(
            method = "playerTouch",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onPlayerTouch(Player player, CallbackInfo ci) {
        ItemEntity itemEntity = (ItemEntity)(Object)this;
        CompoundTag persistentData = itemEntity.getPersistentData();

        if (persistentData.contains(PICKUP_TAG) && !persistentData.getBoolean(PICKUP_TAG)) {
            ci.cancel();
        }
    }
}