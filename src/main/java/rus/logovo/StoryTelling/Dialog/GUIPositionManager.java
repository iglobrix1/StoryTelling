package rus.logovo.StoryTelling.Dialog;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.minecraft.client.Minecraft;

public class GUIPositionManager {
    private static final String CONFIG_FILE = "pos.json";
    private static final int DEFAULT_BACKGROUND_WIDTH = 400;
    private static final int DEFAULT_BACKGROUND_HEIGHT = 200;
    private static final float DEFAULT_SPEED_TEXT = 0.02f; // Default value
    private Positions positions;
    private final Minecraft minecraft = Minecraft.getInstance();

    public GUIPositionManager() {
        this.positions = this.loadPositions();
    }

    private Positions loadPositions() {
        int screenWidth = minecraft != null && minecraft.getWindow() != null ?
                minecraft.getWindow().getGuiScaledWidth() : 800;
        int screenHeight = minecraft != null && minecraft.getWindow() != null ?
                minecraft.getWindow().getGuiScaledHeight() : 600;

        Positions loadedPositions = new Positions(screenWidth, screenHeight);

        try {
            Path configPath = Paths.get(this.minecraft.gameDirectory.getPath(), "config", CONFIG_FILE);
            if (!configPath.toFile().exists()) {
                this.savePositions(loadedPositions);
                return loadedPositions;
            }

            JsonObject json = JsonParser.parseReader(new FileReader(configPath.toFile())).getAsJsonObject();

            if (json.has("backgroundX")) loadedPositions.backgroundX = json.get("backgroundX").getAsInt();
            if (json.has("backgroundY")) loadedPositions.backgroundY = json.get("backgroundY").getAsInt();
            if (json.has("buttonX")) loadedPositions.buttonX = json.get("buttonX").getAsInt();
            if (json.has("buttonYOffset")) loadedPositions.buttonYOffset = json.get("buttonYOffset").getAsInt();
            if (json.has("entityX")) loadedPositions.entityX = json.get("entityX").getAsInt();
            if (json.has("entityY")) loadedPositions.entityY = json.get("entityY").getAsInt();
            if (json.has("textX")) loadedPositions.textX = json.get("textX").getAsInt();
            if (json.has("textY")) loadedPositions.textY = json.get("textY").getAsInt();
            if (json.has("speedText")) loadedPositions.speedText = json.get("speedText").getAsFloat();

        } catch (Exception e) {
            System.err.println("Error loading positions: " + e.getMessage());
            e.printStackTrace();
        }

        return loadedPositions;
    }

    public void savePositions(Positions positions) {
        try {
            Path configPath = Paths.get(this.minecraft.gameDirectory.getPath(), "config", CONFIG_FILE);
            configPath.getParent().toFile().mkdirs();

            JsonObject json = new JsonObject();
            json.addProperty("backgroundX", positions.backgroundX);
            json.addProperty("backgroundY", positions.backgroundY);
            json.addProperty("buttonX", positions.buttonX);
            json.addProperty("buttonYOffset", positions.buttonYOffset);
            json.addProperty("entityX", positions.entityX);
            json.addProperty("entityY", positions.entityY);
            json.addProperty("textX", positions.textX);
            json.addProperty("textY", positions.textY);
            json.addProperty("speedText", positions.speedText);

            try (FileWriter writer = new FileWriter(configPath.toFile())) {
                new GsonBuilder()
                        .setPrettyPrinting()
                        .create()
                        .toJson(json, writer);
            }
        } catch (Exception e) {
            System.err.println("Error saving positions: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public Positions getPositions() {
        return this.positions;
    }

    public void updatePositions(Positions newPositions) {
        this.positions = newPositions;
        this.savePositions(newPositions);
    }

    public static class Positions {
        public int backgroundX;
        public int backgroundY;
        public int buttonX;
        public int buttonYOffset;
        public int entityX;
        public int entityY;
        public int textX;
        public int textY;
        public float speedText;

        public Positions(int screenWidth, int screenHeight) {
            this.backgroundX = (screenWidth - DEFAULT_BACKGROUND_WIDTH) / 2;
            this.backgroundY = (screenHeight - DEFAULT_BACKGROUND_HEIGHT) / 2;
            this.buttonX = (screenWidth + DEFAULT_BACKGROUND_WIDTH) / 2 - 220 - 30;
            this.buttonYOffset = 60;
            this.entityX = (screenWidth - DEFAULT_BACKGROUND_WIDTH) / 2 - 100;
            this.entityY = (screenHeight - DEFAULT_BACKGROUND_HEIGHT) / 2 + 100;
            this.textX = screenWidth / 2;
            this.textY = (screenHeight - DEFAULT_BACKGROUND_HEIGHT) / 2 + 40;
            this.speedText = DEFAULT_SPEED_TEXT;
        }
    }
}