package rus.logovo.StoryTelling.Dialog.Quest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import rus.logovo.StoryTelling.Compiler.RhinoLauncher;

public class QuestManager {
    private static final String FILE_NAME = "quests.txt";
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, Quest> quests = new ConcurrentHashMap<>();

    public static void saveQuests() {
        try (Writer writer = new FileWriter("quests.txt")) {
            gson.toJson(new ArrayList<>(quests.values()), writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void addQuest(Quest quest) {
        quests.put(quest.getId(), quest);
        saveQuests();
    }

    public static Quest getQuest(String questId) {
        return quests.get(questId);
    }

    public static String getItemDisplayName(String itemId) {
        try {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
            if (item != null) {
                MutableComponent component = MutableComponent.create(item.getName(new ItemStack(item)).getContents());
                return component.getString();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return itemId.contains(":") ? itemId.split(":")[1].replace("_", " ") : itemId.replace("_", " ");
    }

    public static void acceptQuest(String questId) {
        Quest quest = quests.get(questId);
        if (quest != null && quest.getState() == Quest.QuestState.AVAILABLE) {
            quest.accept();
            saveQuests();
        }
    }

    public static void completeQuest(String questId) {
        Quest quest = quests.get(questId);
        if (quest != null && quest.getState() == Quest.QuestState.IN_PROGRESS) {
            quest.setState(Quest.QuestState.COMPLETED);
            QuestNotifications.showCompletionNotification(quest);
            giveReward(quest);
            saveQuests();
        }
    }

    public static void loadQuests() {
        File file = new File("quests.txt");
        if (!file.exists()) {
            System.out.println("Файл квестов не найден, создаем новый");
            saveQuests();
        } else {
            try (Reader reader = new FileReader(file)) {
                Type type = new TypeToken<List<Map<String, String>>>() {}.getType();
                List<Map<String, String>> rawQuests = gson.fromJson(reader, type);
                if (rawQuests != null) {
                    for(Map<String, String> rawQuest : rawQuests) {
                        Quest quest = new Quest(
                                rawQuest.get("id"),
                                rawQuest.get("title"),
                                rawQuest.get("description"),
                                rawQuest.get("reward"),
                                rawQuest.get("fail")
                        );

                        if (rawQuest.containsKey("state")) {
                            quest.setState(Quest.QuestState.valueOf(rawQuest.get("state")));
                        }

                        quests.put(quest.getId(), quest);
                        System.out.println("Загружен квест: " + quest.getId() + ", fail=" + quest.getFail());
                    }
                    return;
                }
                System.err.println("Файл квестов пуст или содержит невалидный JSON");
            } catch (Exception e) {
                System.err.println("Ошибка загрузки квестов: " + e.getMessage());
            }
        }
    }

    public static void failQuest(String questId) throws Exception {
        Quest quest = quests.get(questId);
        if (quest != null && quest.getState() == Quest.QuestState.IN_PROGRESS) {
            quest.setState(Quest.QuestState.FAILED);
            QuestNotifications.showFailureNotification(quest);
            RhinoLauncher.main(quest.getFail());
            saveQuests();
        }
    }

    private static void giveReward(Quest quest) {
        if (quest.getState() == Quest.QuestState.COMPLETED) {
            Item rewardItem = getItemFromString(quest.getReward());
            if (rewardItem != Items.AIR) {
                ItemStack rewardStack = new ItemStack(rewardItem, 1);
                if (Minecraft.getInstance().player != null) {
                    boolean added = Minecraft.getInstance().player.getInventory().add(rewardStack);
                    if (!added) {
                        Minecraft.getInstance().player.drop(rewardStack, false);
                    }
//                    Minecraft.getInstance().player.playSound(
//                            SoundEvents.ENTITY_PLAYER_LEVELUP,
//                            0.5F,
//                            0.8F + Minecraft.getInstance().player.getRandom().nextFloat() * 0.4F
//                    );
                }
                System.out.println("Выдана награда за квест " + quest.getTitle() + ": " + getItemDisplayName(quest.getReward()));
            }
        }
    }

    public static Item getItemFromString(String itemId) {
        String[] parts = itemId.split(":");
        if (parts.length == 2) {
            ResourceLocation location = new ResourceLocation(parts[0], parts[1]);
            Item item = ForgeRegistries.ITEMS.getValue(location);
            return item != null ? item : Items.AIR;
        } else {
            return Items.AIR;
        }
    }

    public static List<Quest> getAllQuests() {
        return new ArrayList<>(quests.values());
    }
}