package rus.logovo.StoryTelling.Overlay;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class BlackOverlay implements IGuiOverlay {
    private static boolean isEnabled = false;
    private static float alpha = 0.0f;
    private static final float FADE_SPEED = 0.02f;
    private static boolean isFading = false;
    private static boolean targetState = false;
    private static Component title = Component.empty();
    private static Component name = Component.empty();
    private static int titleColor = -1;
    private static int nameColor = -1;
    private static float textScale = 1.0f;
    private static int verticalOffset = 0;

    public static void toggle() {
        targetState = !targetState;
        isFading = true;
    }

    public static void setEnabled(boolean enabled) {
        targetState = enabled;
        isFading = true;
    }

    public static boolean isEnabled() {
        return isEnabled;
    }

    public static void setTitle(Component title) {
        BlackOverlay.title = title;
    }

    public static void setName(Component name) {
        BlackOverlay.name = name;
    }

    public static void setTitleColor(int color) {
        titleColor = color;
    }

    public static void setNameColor(int color) {
        nameColor = color;
    }

    public static void setTextScale(float scale) {
        textScale = scale;
    }

    public static void setVerticalOffset(int offset) {
        verticalOffset = offset;
    }

    @Override
    public void render(ForgeGui gui, PoseStack poseStack, float partialTick, int width, int height) {
        if (isFading) {
            if (targetState) {
                alpha += FADE_SPEED;
                if (alpha >= 1.0f) {
                    alpha = 1.0f;
                    isFading = false;
                    isEnabled = true;
                }
            } else {
                alpha -= FADE_SPEED;
                if (alpha <= 0.0f) {
                    alpha = 0.0f;
                    isFading = false;
                    isEnabled = false;
                }
            }
        }

        if (alpha > 0.0f) {
            int alphaValue = (int)(alpha * 255.0f);
            int color = alphaValue << 24 | 0;
            GuiComponent.fill(poseStack, 0, 0, width, height, color);

            if (!title.getString().isEmpty() || !name.getString().isEmpty()) {
                Font font = Minecraft.getInstance().font;
                poseStack.pushPose();
                poseStack.scale(textScale, textScale, textScale);

                if (!title.getString().isEmpty()) {
                    int titleWidth = font.width(title);
                    int titleX = (int)((float)width / (2.0f * textScale) - (float)(titleWidth / 2));
                    float titleY = (float)height / (2.0f * textScale) - 9.0f - (float)verticalOffset;
                    int finalTitleColor = alphaValue << 24 | titleColor & 0xFFFFFF;
                    font.draw(poseStack, title, (float)titleX, titleY, finalTitleColor);
                }

                if (!name.getString().isEmpty()) {
                    int nameWidth = font.width(name);
                    int nameX = (int)((float)width / (2.0f * textScale) - (float)(nameWidth / 2));
                    int nameY = (int)((float)height / (2.0f * textScale) + (float)verticalOffset);
                    int finalNameColor = alphaValue << 24 | nameColor & 0xFFFFFF;
                    font.draw(poseStack, name, (float)nameX, (float)nameY, finalNameColor);
                }

                poseStack.popPose();
            }
        }
    }

    public static float getAlpha() {
        return alpha;
    }

    public static boolean isAnimating() {
        return isFading;
    }
}