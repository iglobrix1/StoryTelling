package rus.logovo.StoryTelling.Entity.utiled;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

import static rus.logovo.StoryTelling.StoryTelling.MODID;

public class ExternalModelUManager {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final ResourceLocation FALLBACK_TEXTURE = new ResourceLocation(MODID, "textures/entity/npc.png");

    /**
     * Loads a texture from a file and registers it as a dynamic texture
     * @param filePath Path to the texture file
     * @param textureName Name to register the texture under
     * @return ResourceLocation for the loaded texture, or fallback texture if loading fails
     */
    public static ResourceLocation loadTextureFromFile(String filePath, String textureName) {
        File textureFile = new File(filePath);

        if (!textureFile.exists()) {
            LOGGER.warn("Texture file not found: {}", filePath);
            return FALLBACK_TEXTURE;
        }

        try (FileInputStream fis = new FileInputStream(textureFile)) {
            NativeImage image = NativeImage.read(fis);
            DynamicTexture texture = new DynamicTexture(image);
            ResourceLocation resourceLocation = new ResourceLocation(MODID, "dynamic/" + textureName);

            Minecraft.getInstance().getTextureManager().register(resourceLocation, texture);
            return resourceLocation;
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.error("Failed to load texture from file: {}", filePath, e);
            return FALLBACK_TEXTURE;
        }
    }
}