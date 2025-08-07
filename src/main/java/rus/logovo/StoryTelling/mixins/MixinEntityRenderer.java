package rus.logovo.StoryTelling.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;
//import rus.logovo.StoryTelling.Entity.custom.NpcEntity;

@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer<T extends Entity> {

    /**
     * Modifies the display name of NPC entities to be gold-colored
     */
    @ModifyVariable(
            method = "renderNameTag",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private Component modifyDisplayName(Component original, T entity) {
        if (entity instanceof NPCEntity && !(entity instanceof Player) && entity.getCustomName() != null) {
            return entity.getCustomName().copy()
                    .withStyle(style -> style.withColor(0xFFAA00) // Gold color
                            .withItalic(false));
        }
        return original;
    }

    /**
     * Cancels the default name tag rendering for NPC entities
     */
    @Inject(
            method = "renderNameTag",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onRenderNameTag(T entity, Component displayName,
                                 PoseStack poseStack, MultiBufferSource buffer,
                                 int packedLight, CallbackInfo ci) {
        if (entity instanceof NPCEntity && !(entity instanceof Player)) {
            ci.cancel();
        }
    }
}