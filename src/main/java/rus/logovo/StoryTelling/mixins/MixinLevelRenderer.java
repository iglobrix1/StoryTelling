package rus.logovo.StoryTelling.mixins;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rus.logovo.StoryTelling.Compiler.JS.ApiJS;
//import rus.logovo.StoryTelling.Compiler.JS.ApiJS;

@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer {

    /**
     * Cancels level events in protected areas
     */
    @Inject(
            method = "levelEvent",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onLevelEvent(int eventType, BlockPos pos, int data, CallbackInfo ci) {
        if (eventType == 2001 && ApiJS.isInProtectedArea(pos)) {
            ci.cancel();
        }
    }

    /**
     * Cancels particle effects in protected areas when particles are disabled
     */
    @Inject(
            method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onAddParticle(ParticleOptions particleData, boolean force,
                               double x, double y, double z,
                               double xSpeed, double ySpeed, double zSpeed,
                               CallbackInfo ci) {
        BlockPos pos = new BlockPos(x, y, z);
//        if (ApiJS.shouldDisableParticles() && ApiJS.isInProtectedArea(pos)) {
//            ci.cancel();
//        }
    }
}