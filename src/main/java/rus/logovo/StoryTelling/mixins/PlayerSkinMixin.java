package rus.logovo.StoryTelling.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
public abstract class PlayerSkinMixin {
    private static final ResourceLocation CUSTOM_SKIN = new ResourceLocation("storytelling", "textures/entity/steve.png");

    @Inject(
            method = "getSkinLocation",
            at = @At("HEAD"),
            cancellable = true
    )
    public void getCustomSkin(CallbackInfoReturnable<ResourceLocation> cir) {
        if (((PlayerInfo)(Object)this).getProfile().getId().equals(Minecraft.getInstance().player.getGameProfile().getId())) {
            cir.setReturnValue(CUSTOM_SKIN);
        }
    }
}