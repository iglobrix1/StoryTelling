package rus.logovo.StoryTelling.Entity.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;
import rus.logovo.StoryTelling.Entity.utiled.ExternalModelUManager;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;
import software.bernie.geckolib3.core.processor.IBone;
import software.bernie.geckolib3.model.AnimatedGeoModel;
import software.bernie.geckolib3.model.provider.data.EntityModelData;

import java.util.List;

import static rus.logovo.StoryTelling.StoryTelling.MODID;
import static rus.logovo.StoryTelling.StoryTelling.serverPlayer;

public class NPCModel extends AnimatedGeoModel<NPCEntity> implements ResourceManagerReloadListener {
    private static final ResourceLocation DEFAULT_TEXTURE = new ResourceLocation(MODID, "textures/entity/npc1.png");

    @Override
    public ResourceLocation getModelResource(NPCEntity entity) {
        return new ResourceLocation(MODID, "geo/" + entity.getGeo());
    }

    @Override
    public ResourceLocation getTextureResource(NPCEntity entity) {
        String textureFileName = entity.getTexture();
        if (textureFileName != null && !textureFileName.isEmpty()) {
            String path = "saves/" + serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling/textures/entity/" + textureFileName;
            return ExternalModelUManager.loadTextureFromFile(path, textureFileName);
        }
        return DEFAULT_TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(NPCEntity entity) {
        return new ResourceLocation(MODID, "animations/" + entity.getAnimAnim());
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
    }

    @Override
    public void setLivingAnimations(NPCEntity animatable, Integer instanceId, AnimationEvent event) {
        super.setLivingAnimations(animatable, instanceId, event);

        IBone head = this.getAnimationProcessor().getBone("Head");
        if (head != null) {
            List<EntityModelData> extraData = event.getExtraDataOfType(EntityModelData.class);
            if (!extraData.isEmpty()) {
                EntityModelData data = extraData.get(0);
                head.setRotationX(data.headPitch * ((float)Math.PI / 180F));
                head.setRotationY(data.netHeadYaw * ((float)Math.PI / 180F));
            }
        }
    }
}