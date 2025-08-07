package rus.logovo.StoryTelling.Dialog.WARNING;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class BetaFlagManager {
    private static final Path FILE_PATH = Paths.get("config/storytelling/bits.txt");
    private static final String ENABLED_FLAG = "1";
    private static final String DISABLED_FLAG = "0";

    public static boolean shouldShowBetaMessage() {
        try {
            if (!Files.exists(FILE_PATH)) {
                createBetaFlagFile();
                return true;
            }
            return isBetaFlagEnabled();
        } catch (IOException e) {
            handleIOException(e);
            return false;
        }
    }

    public static void disableBetaMessage() {
        try {
            Files.writeString(FILE_PATH, DISABLED_FLAG);
        } catch (IOException e) {
            handleIOException(e);
        }
    }

    private static void createBetaFlagFile() throws IOException {
        Files.createDirectories(FILE_PATH.getParent());
        Files.writeString(FILE_PATH, ENABLED_FLAG);
    }

    private static boolean isBetaFlagEnabled() throws IOException {
        String content = Files.readString(FILE_PATH).trim();
        return content.equals(ENABLED_FLAG);
    }

    private static void handleIOException(IOException e) {
        // Можно добавить логирование или другую обработку ошибок
        e.printStackTrace();
    }
}