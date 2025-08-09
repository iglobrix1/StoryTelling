package rus.logovo.StoryTelling.Command;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;
import rus.logovo.StoryTelling.Compiler.RhinoLauncher;
import rus.logovo.StoryTelling.Compiler.JS.CameraJS;
import rus.logovo.StoryTelling.Compiler.JS.EventManagerJS;
import rus.logovo.StoryTelling.Compiler.JS.NpcJS;
import rus.logovo.StoryTelling.Compiler.JS.SceneJS;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;
import rus.logovo.StoryTelling.Overlay.BlackOverlay;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;

import static rus.logovo.StoryTelling.StoryTelling.serverPlayer;

public class StoryCommand {
    private static final SuggestionProvider<CommandSourceStack> STORY_FILE_SUGGESTIONS =
            (context, builder) -> {
                MinecraftServer server = context.getSource().getServer();
                File storyDir = new File(server.getServerDirectory(), "saves/" + serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling");
                if (storyDir.exists() && storyDir.isDirectory()) {
                    collectScripts(storyDir, "", builder);
                }
                return CompletableFuture.completedFuture(builder.build());
            };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("StoryTelling")
                        .then(Commands.literal("start")
                                .then(Commands.literal("Rhino")
                                        .then(Commands.argument("code", StringArgumentType.greedyString())
                                                .executes(ctx -> executeRhinoCode(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "code")))))
                                .then(Commands.literal("refresh")
                                        .executes(ctx -> refreshCommand(ctx.getSource())))
                                .then(Commands.literal("pos")
                                        .executes(ctx -> sendPosition(ctx.getSource())))
                                .then(Commands.literal("start")
                                        .executes(ctx -> startStory(ctx.getSource(), null))
                                        .then(Commands.argument("file", StringArgumentType.string())
                                                .suggests(STORY_FILE_SUGGESTIONS)
                                                .executes(ctx -> startStory(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "file"))))
                                        .then(Commands.literal("set_story")
                                                .then(Commands.argument("story_name", StringArgumentType.string())
                                                        .executes(ctx -> setStory(ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "story_name"))))))));
    }

    private static int executeRhinoCode(CommandSourceStack source, String code) {
        serverPlayer.level.getEntitiesOfClass(NPCEntity.class,
                        new AABB(-30000000, -256, -30000000, 30000000, 256, 30000000))
                .forEach(cow -> cow.discard());
        try {
            Context context = Context.enter();
            context.setOptimizationLevel(-1);

            try {
                ScriptableObject scope = context.initStandardObjects();
                RhinoLauncher.initializeCoreComponents(context, scope);
                RhinoLauncher.setupEntityClass(context, scope);

                Object result = context.evaluateString(scope, code, "RhinoCommand", 1, null);
                source.sendSuccess(Component.literal(ChatFormatting.GREEN + "✔ Код выполнен. Результат: " +
                        Context.toString(result)), false);
                return 1;
            } finally {
                Context.exit();
            }
        } catch (Exception e) {
            source.sendFailure(Component.literal(ChatFormatting.RED +
                    "✖ Ошибка выполнения: " + e.getMessage()));
            return 0;
        }
    }

    // Остальные методы остаются без изменений
    private static int refreshCommand(CommandSourceStack source) {
        source.sendSuccess(Component.literal("Привет мир"), false);
        return 1;
    }

    private static int sendPosition(CommandSourceStack source) {
        if (source.getEntity() == null) {
            source.sendFailure(Component.literal(ChatFormatting.RED + "✖ Эта команда может быть выполнена только игроком"));
            return 0;
        }

        Vec3 pos = source.getPosition();
        String positionString = String.format("%.0f, %.0f, %.0f", pos.x, pos.y, pos.z);
        Component message = Component.literal(ChatFormatting.GREEN + "✔ Ваша позиция: ")
                .append(Component.literal(positionString)
                        .withStyle(style -> style
                                .withColor(ChatFormatting.WHITE)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, positionString))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                        Component.literal("Нажмите чтобы скопировать")))));

        source.sendSuccess(message, false);
        return 1;
    }

    private static int startStory(CommandSourceStack source, String fileName) {
        try {
            MinecraftServer server = source.getServer();
            File storyDir = getStoryDirectory(server);
            String actualFileName = (fileName == null) ?
                    getDefaultStoryName(storyDir) : fileName;

            File storyFile = new File(storyDir, actualFileName);
            if (!storyFile.exists() || storyFile.isDirectory()) {
                source.sendFailure(Component.literal(ChatFormatting.RED +
                        "✖ Скрипт не найден: " + actualFileName));
                return 0;
            }

            RhinoLauncher.main(actualFileName);

            source.sendSuccess(Component.literal(ChatFormatting.GREEN +
                    "✔ Запущено: " + actualFileName), false);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal(ChatFormatting.RED +
                    "✖ Ошибка: " + e.getMessage()));
            return 0;
        }
    }

    private static int setStory(CommandSourceStack source, String storyName) {
        try {
            MinecraftServer server = source.getServer();
            File storyDir = getStoryDirectory(server);
            File rootFile = new File(storyDir, "root.json");

            JsonObject rootJson = new JsonObject();
            rootJson.addProperty("story", storyName + ".js");

            try (FileWriter writer = new FileWriter(rootFile)) {
                writer.write(rootJson.toString());
            }

            source.sendSuccess(Component.literal(ChatFormatting.GREEN +
                    "✔ Сюжет установлен: " + storyName + ".js"), false);
            return 1;
        } catch (IOException e) {
            source.sendFailure(Component.literal(ChatFormatting.RED +
                    "✖ Ошибка записи: " + e.getMessage()));
            return 0;
        }
    }

    private static String getDefaultStoryName(File storyDir) throws IOException {
        File rootFile = new File(storyDir, "root.json");
        if (!rootFile.exists()) {
            JsonObject defaultRoot = new JsonObject();
            defaultRoot.addProperty("story", "Main.js");

            try (FileWriter writer = new FileWriter(rootFile)) {
                writer.write(defaultRoot.toString());
            }
        }

        try (FileReader reader = new FileReader(rootFile)) {
            JsonObject rootJson = JsonParser.parseReader(reader).getAsJsonObject();
            return GsonHelper.getAsString(rootJson, "story", "Main.js");
        }
    }

    private static File getStoryDirectory(MinecraftServer server) {
        return new File(server.getServerDirectory(), "saves/" + serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling");
    }

    private static void collectScripts(File directory, String relativePath, SuggestionsBuilder builder) {
        File[] files = directory.listFiles();
        if (files == null) return;

        for (File file : files) {
            String newRelative = relativePath.isEmpty() ?
                    file.getName() : relativePath + "/" + file.getName();

            if (file.isDirectory()) {
                collectScripts(file, newRelative, builder);
            } else if (file.isFile() && file.getName().endsWith(".js")) {
                builder.suggest(newRelative);
            }
        }
    }
}