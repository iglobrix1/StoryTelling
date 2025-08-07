package rus.logovo.StoryTelling.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rus.logovo.StoryTelling.Compiler.JS.ApiJS;
//import rus.logovo.StoryTelling.Compiler.JS.ApiJS;

@Mixin(ClientLevel.class)
public abstract class MixinClientLevel {

    /**
     * Prevents block breaking animation in protected areas
     * @param entityId The ID of the entity breaking the block
     * @param pos The position of the block being broken
     * @param progress The breaking progress (0-10)
     * @param ci Callback info for mixin cancellation
     */
    @Inject(
            method = "destroyBlockProgress",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onDestroyBlockProgress(int entityId, BlockPos pos, int progress, CallbackInfo ci) {
        if (ApiJS.isInProtectedArea(pos)) {
            ci.cancel();
        }
    }
}