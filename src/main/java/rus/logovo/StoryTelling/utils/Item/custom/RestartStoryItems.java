package rus.logovo.StoryTelling.utils.Item.custom;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import rus.logovo.StoryTelling.StoryTelling;
import rus.logovo.StoryTelling.Compiler.RhinoLauncher;
import rus.logovo.StoryTelling.Compiler.JS.CameraJS;
import rus.logovo.StoryTelling.Compiler.JS.EventManagerJS;
import rus.logovo.StoryTelling.Compiler.JS.NpcJS;
import rus.logovo.StoryTelling.Compiler.JS.SceneJS;
import rus.logovo.StoryTelling.StoryTelling.DialogEventHandler;

public class RestartStoryItems extends Item {
    private static File rootJson;

    public RestartStoryItems(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND) {
            // Инициализируем путь к root.json перед использованием
            rootJson = new File("saves/" + StoryTelling.serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling/root.json");
            restartStory();
        }
        return super.use(level, player, hand);
    }

    public static void restartStory() {
        try {
            initializeRootJson();

            if (StoryTelling.serverPlayer != null) {
                String storyValue = DialogEventHandler.rootObject.get("story").getAsString();
                notifyPlayer(storyValue);
                RhinoLauncher.main(storyValue);
            }
        } catch (Exception e) {
            Minecraft.getInstance().player.sendSystemMessage(Component.literal(ChatFormatting.RED + "Error processing root.json: " + e.getMessage()));
        }
    }

    private static void initializeRootJson() throws Exception {
        if (rootJson.exists() && rootJson.length() != 0L) {
            String content = Files.readString(rootJson.toPath());
            DialogEventHandler.rootObject = JsonParser.parseString(content).getAsJsonObject();

            if (!DialogEventHandler.rootObject.has("story")) {
                updateRootJsonWithDefaultStory();
            }
        } else {
            DialogEventHandler.rootObject = new JsonObject();
            updateRootJsonWithDefaultStory();
        }
    }

    private static void updateRootJsonWithDefaultStory() throws Exception {
        DialogEventHandler.rootObject.addProperty("story", "Main.js");
        try (FileWriter writer = new FileWriter(rootJson)) {
            DialogEventHandler.gson.toJson(DialogEventHandler.rootObject, writer);
        }
    }

    private static void notifyPlayer(String storyName) {
        StoryTelling.serverPlayer.displayClientMessage(
                Component.literal(ChatFormatting.GREEN + "✔ Сюжет: " + storyName + " запущен"),
                false
        );
    }
}