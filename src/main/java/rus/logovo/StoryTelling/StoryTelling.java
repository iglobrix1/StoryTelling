package rus.logovo.StoryTelling;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.Mixins;
import rus.logovo.StoryTelling.Command.StoryCommand;
import rus.logovo.StoryTelling.Compiler.JS.CameraJS;
import rus.logovo.StoryTelling.Compiler.JS.EventManagerJS;
import rus.logovo.StoryTelling.Compiler.JS.NpcJS;
import rus.logovo.StoryTelling.Compiler.JS.SceneJS;
import rus.logovo.StoryTelling.Compiler.RhinoLauncher;
import rus.logovo.StoryTelling.Dialog.Quest.Quest;
import rus.logovo.StoryTelling.Dialog.Quest.QuestBookScreen;
import rus.logovo.StoryTelling.Dialog.Quest.QuestManager;
import rus.logovo.StoryTelling.Dialog.TextEdit.TextEditWithFileList;
import rus.logovo.StoryTelling.Dialog.WARNING.ClientScreenHandler;
import rus.logovo.StoryTelling.Effect.TimeEffect;
import rus.logovo.StoryTelling.Entity.ModEntityTypes;
import rus.logovo.StoryTelling.Entity.client.NPCRenderer;
import rus.logovo.StoryTelling.Entity.custom.NPCEntity;
import rus.logovo.StoryTelling.Key.Keybinds;
import rus.logovo.StoryTelling.Overlay.BlackOverlay;
import rus.logovo.StoryTelling.utils.Item.ModItems;
import software.bernie.geckolib3.GeckoLib;

@Mod("storytelling")
public class StoryTelling {
    public static final String MODID = "storytelling";
    public static ServerPlayer serverPlayer;

    public StoryTelling() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Register setup methods
        modEventBus.addListener(this::setup);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::onClientSetup);

        // Register registries
        ModEntityTypes.register(modEventBus);
        ModItems.register(modEventBus);
        TimeEffect.register(modEventBus);

        // Register event handlers
        MinecraftForge.EVENT_BUS.register(TimeEffect.class);
        MinecraftForge.EVENT_BUS.register(ClientScreenHandler.class);

        // Initialize mixins
        MixinBootstrap.init();
        Mixins.addConfiguration("storytelling.mixins.json");

        // Initialize GeckoLib
        GeckoLib.initialize();
    }

    private void setup(FMLCommonSetupEvent event) {
        System.out.println("[StoryTelling] Network setup complete");
    }

    private void clientSetup(FMLClientSetupEvent event) {
        QuestManager.loadQuests();
    }

    public void onClientSetup(FMLClientSetupEvent event) {
        System.err.println(getAsciiArt());
    }

    private String getAsciiArt() {
        return " #####                            #######                                         ####### #######    #    #     #    ### #     #       # #######  #####  ####### \n" +
                "#     # #####  ####  #####  #   #    #    ###### #      #      # #    #  ####        #    #         # #   ##   ##     #  ##    #       # #       #     #    #    \n" +
                "#         #   #    # #    #  # #     #    #      #      #      # ##   # #    #       #    #        #   #  # # # #     #  # #   #       # #       #          #    \n" +
                " #####    #   #    # #    #   #      #    #####  #      #      # # #  # #            #    #####   #     # #  #  #     #  #  #  #       # #####   #          #    \n" +
                "      #   #   #    # #####    #      #    #      #      #      # #  # # #  ###       #    #       ####### #     #     #  #   # # #     # #       #          #    \n" +
                "#     #   #   #    # #   #    #      #    #      #      #      # #   ## #    #       #    #       #     # #     #     #  #    ## #     # #       #     #    #    \n" +
                " #####    #    ####  #    #   #      #    ###### ###### ###### # #    #  ####        #    ####### #     # #     #    ### #     #  #####  #######  #####     #    \n" +
                "                                                                                                                                                                 \n" +
                "#     # ####### #       #       ####### ### ### ### ### \n" +
                "#     # #       #       #       #     # ### ### ### ### \n" +
                "#     # #       #       #       #     # ### ### ### ### \n" +
                "####### #####   #       #       #     #  #   #   #   #  \n" +
                "#     # #       #       #       #     #                 \n" +
                "#     # #       #       #       #     # ### ### ### ### \n" +
                "#     # ####### ####### ####### ####### ### ### ### ### \n" +
                "                                                        \n";
    }

    @Mod.EventBusSubscriber(modid = MODID)
    public static class ModEvents {
        @SubscribeEvent
        public static void onCommandRegister(RegisterCommandsEvent event) {
            StoryCommand.register(event.getDispatcher());
        }
    }

    @Mod.EventBusSubscriber
    public static class DialogEventHandler {
        public static final Gson gson = new Gson();
        public static JsonObject rootObject;
        public static final File baseDir = new File("StoryTelling");

        @SubscribeEvent
        public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
            if (!event.getLevel().isClientSide()) {
                Player player = event.getEntity();
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer) player;
                    if (event.getHand() == InteractionHand.MAIN_HAND) {
                        Entity target = event.getTarget();
                        if (target instanceof NPCEntity) {
                            NPCEntity npcEntity = (NPCEntity) target;
                            ItemStack itemInHand = serverPlayer.getMainHandItem();
                            if (itemInHand.getItem() == ModItems.DELETE_NPC.get()) {
                                npcEntity.remove(Entity.RemovalReason.DISCARDED);
                            }
                        }
                    }
                }
            }
        }

        @SubscribeEvent
        public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer) {
                StoryTelling.serverPlayer = (ServerPlayer) event.getEntity();
                createScriptFiles();
            }
        }

        @SubscribeEvent
        public static void onBlockBreak(BlockEvent.BreakEvent event) {
        }

        private static void createScriptFiles() {
            if (!baseDir.exists()) {
                baseDir.mkdirs();
            }

            createFileIfNotExists(new File(baseDir, "Main.js"), "// Main script\n");
            createModuleFiles();
            createTextureFiles();
            processRootJson();
        }

        private static void createModuleFiles() {
            File moduleDir = new File(baseDir, "module");
            if (!moduleDir.exists()) {
                moduleDir.mkdirs();
            }
            createFileIfNotExists(new File(moduleDir, "custom.js"), "// Custom module\n");
        }

        private static void createTextureFiles() {
            File texturesDir = new File(baseDir, "textures/entity");
            if (!texturesDir.exists()) {
                texturesDir.mkdirs();
            }

            File npcTexture = new File(texturesDir, "npc.png");
            if (!npcTexture.exists()) {
                try {
                    URL url = new URL("https://minecraft-inside.ru/skins/download/272647/");
                    Path targetPath = npcTexture.toPath();
                    Files.copy(url.openStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
                    System.out.println("npc.png successfully downloaded.");
                } catch (IOException e) {
                    System.err.println("Failed to download npc.png: " + e.getMessage());
                }
            }
        }

        private static void processRootJson() {
            File rootJson = new File(baseDir, "root.json");
            try {
                if (rootJson.exists() && rootJson.length() != 0L) {
                    String content = Files.readString(rootJson.toPath());
                    rootObject = JsonParser.parseString(content).getAsJsonObject();
                    if (!rootObject.has("story")) {
                        rootObject.addProperty("story", "Main.js");
                        writeJsonToFile(rootJson, rootObject);
                    }
                } else {
                    rootObject = new JsonObject();
                    rootObject.addProperty("story", "Main.js");
                    writeJsonToFile(rootJson, rootObject);
                }

                if (StoryTelling.serverPlayer != null) {
                    String storyValue = rootObject.get("story").getAsString();
                    RhinoLauncher.main(storyValue);
                }
            } catch (Exception e) {
                System.err.println("Error processing root.json: " + e.getMessage());
            }
        }

        private static void createFileIfNotExists(File file, String content) {
            if (!file.exists()) {
                try (FileWriter writer = new FileWriter(file)) {
                    writer.write(content);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        private static void writeJsonToFile(File file, JsonObject jsonObject) throws IOException {
            try (FileWriter writer = new FileWriter(file)) {
                gson.toJson(jsonObject, writer);
            }
        }

        @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
        public static class OverlayRegistry {
            @SubscribeEvent
            public static void registerOverlays(RegisterGuiOverlaysEvent event) {
               event.registerAboveAll("black_overlay", new BlackOverlay());
            }
        }
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
           EntityRenderers.register(ModEntityTypes.NPC.get(), NPCRenderer::new);
        }
    }

    @Mod.EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class KeyInputHandler {
        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null && mc.gameMode != null) {
                if (Keybinds.MY_KEYBIND.isDown() && mc.gameMode.getPlayerMode() == GameType.CREATIVE) {
                    mc.execute(() -> mc.setScreen(new TextEditWithFileList()));
                }

                if (Keybinds.KEY_STORY.isDown()) {
                    mc.execute(() -> mc.setScreen(new QuestBookScreen()));
                }
            }
        }
    }
}