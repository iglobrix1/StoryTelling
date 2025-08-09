package rus.logovo.StoryTelling.Dialog.TextEdit;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import rus.logovo.StoryTelling.Compiler.RhinoLauncher;
import rus.logovo.StoryTelling.Compiler.JS.CameraJS;
import rus.logovo.StoryTelling.Compiler.JS.EventManagerJS;
import rus.logovo.StoryTelling.Compiler.JS.NpcJS;
import rus.logovo.StoryTelling.Compiler.JS.SceneJS;
import rus.logovo.StoryTelling.StoryTelling;

public class TextEditWithFileList extends Screen {
    private float cursorAlpha = 1.0f;
    private float scrollAnimation = 0f;
    private int targetScrollOffset = 0;
    private int targetFileScrollOffset = 0;
    private float notificationAlpha = 0f;
    private long lastAnimationTime = 0L;
    private float buttonHoverProgress[] = new float[4]; // Для 4 кнопок
    private float selectionAlpha = 1.0f;
    private static final int AVATAR_SIZE = 24;
    private static final int SIDEBAR_WIDTH = 250;
    private static final int LINE_NUMBERS_WIDTH = 50;
    private static final int EDITOR_PADDING = 8;
    private static final int FILE_ITEM_HEIGHT = 20;
    private static final int FILE_ICON_SIZE = 16;
    private static final int TOP_MARGIN = 40;
    private static final int BUTTON_SIZE = 30;
    private static final int BUTTON_SPACING = 10;
    private static final int BACKGROUND_COLOR = -14803426;
    private static final int SIDEBAR_COLOR = -14342874;
    private static final int EDITOR_COLOR = -14803426;
    private static final int LINE_NUMBERS_COLOR = -13816531;
    private static final int HIGHLIGHT_COLOR = -16169103;
    private static final int ACCENT_COLOR = -16746281;
    private static final int TEXT_COLOR = -3355444;
    private static final int BUTTON_COLOR = -12829636;
    private static final int BUTTON_HOVER_COLOR = -11579569;
    private static final int UNSAVED_COLOR = -43691;
    private static final int SAVED_COLOR = -11141291;
    private static final int SELECTION_COLOR = 1999857322;
    private static final ResourceLocation FOLDER_OPEN_ICON = new ResourceLocation("storytelling:textures/gui/folder_open.png");
    private static final ResourceLocation FOLDER_CLOSED_ICON = new ResourceLocation("storytelling:textures/gui/folder_open.png");
    private static final ResourceLocation FILE_ICON = new ResourceLocation("storytelling:textures/gui/file_js.png");
    private static final ResourceLocation START_BUTTON = new ResourceLocation("storytelling:textures/gui/start_button.png");
    private static final ResourceLocation SAVE_BUTTON = new ResourceLocation("storytelling:textures/gui/save_button.png");
    private ScriptNode rootNode;
    private ScriptNode selectedNode = null;
    private final List<StringBuilder> lines = new ArrayList<>();
    private int cursorLine = 0;
    private int cursorCol = 0;
    private int scrollOffset = 0;
    private int fileScrollOffset = 0;
    private boolean showCursor = true;
    private int cursorTimer = 0;
    private boolean isSaved = true;
    private boolean capsLock = false;
    private ScriptNode hoveredNode = null;
    private int hoveredButton = -1;
    private int lineHeight;
    private File scriptsFolder = new File("saves/" + StoryTelling.serverPlayer.level.getServer().getWorldData().getLevelName() + "/StoryTelling");
    private final Map<String, Set<String>> syntaxColors = new HashMap<>();
    private long lastAutoSave = 0L;
    private boolean showSavedIndicator = false;
    private long savedIndicatorTime = 0L;
    private int startButtonX;
    private int delButtonX;
    private int capsButtonX;
    private int saveButtonX;
    private int buttonY = 5;
    private boolean showContextMenu = false;
    private int contextMenuX;
    private int contextMenuY;
    private int selectionStartLine = -1;
    private int selectionStartCol = -1;
    private int selectionEndLine = -1;
    private int selectionEndCol = -1;
    private boolean isSelecting = false;
    private String clipboard = "";
    private boolean showEditorContextMenu = false;
    private int editorContextMenuX;
    private int editorContextMenuY;
    private boolean showRunMessage = false;
    private long runMessageTime = 0L;
    private String runMessage = "";
    private int historyPointer = -1;
    private static final int MAX_HISTORY_SIZE = 100;
    private int lastScrollbarY = 0; // Добавлена недостающая переменная
    private final List<EditorState> history = new ArrayList<>();
    public TextEditWithFileList() {
        super(Component.literal("Редактор скриптов"));
        if (!this.scriptsFolder.exists()) {
            this.scriptsFolder.mkdirs();
        }

        this.rootNode = new ScriptNode(this.scriptsFolder, "", null);
        this.buildTree(this.rootNode);
        this.loadSyntaxColors();
        this.saveToHistory(); // Сохраняем начальное состояние
    }

    private void loadFile() {
        if (this.selectedNode != null && !this.selectedNode.isDirectory) {
            try {
                File file = this.selectedNode.file;
                this.lines.clear();
                Files.readAllLines(file.toPath()).forEach(line -> this.lines.add(new StringBuilder(line)));
                if (this.lines.isEmpty()) {
                    this.lines.add(new StringBuilder("// Начните писать ваш скрипт здесь"));
                }

                this.cursorLine = 0;
                this.cursorCol = 0;
                this.scrollOffset = 0;
                this.clearSelection();
                this.isSaved = true;
                this.saveToHistory(); // Добавлено сохранение в историю
            } catch (IOException e) {
                this.lines.clear();
                this.lines.add(new StringBuilder("// Ошибка загрузки файла: " + e.getMessage()));
                this.isSaved = false;
            }
        }
    }

    private void saveFile() {
        if (this.selectedNode != null && !this.selectedNode.isDirectory) {
            try {
                Files.write(this.selectedNode.file.toPath(), this.lines.stream().map(StringBuilder::toString).toList());
                this.isSaved = true;
                this.showSavedIndicator = true;
                this.savedIndicatorTime = System.currentTimeMillis();
            } catch (IOException e) {
                System.err.println("Ошибка сохранения: " + e.getMessage());
            }
        }
    }

    private void loadSyntaxColors() {
        File file = new File("config/color.json");
        if (file.exists()) {
            try {
                Type type = new TypeToken<Map<String, Set<String>>>() {}.getType();
                this.syntaxColors.clear();
                this.syntaxColors.putAll(new Gson().fromJson(Files.readString(file.toPath()), type));
            } catch (IOException e) {
                System.err.println("Не удалось загрузить color.json: " + e.getMessage());
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        this.lineHeight = 9 + 2;
        this.startButtonX = this.width - 30 - 10;
        this.saveButtonX = this.startButtonX - 30 - 10;
        this.delButtonX = this.saveButtonX - 30 - 10;
        this.capsButtonX = this.delButtonX - 30 - 10;
        this.buttonY = 5;
    }

    private void runScript() {
        if (this.selectedNode != null && !this.selectedNode.isDirectory) {
            if (!this.isSaved) {
                this.saveFile();
            }

            this.runMessage = "Скрипт Запущен: " + this.selectedNode.file.getName();
            this.showRunMessage = true;
            this.runMessageTime = System.currentTimeMillis();
            Minecraft.getInstance().setScreen(null);

            try {
                NpcJS.reset();
                EventManagerJS.reset();
                SceneJS.reset();
                CameraJS.reset();
                RhinoLauncher.main(this.selectedNode.file.getName());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        long currentTime = System.currentTimeMillis();
        float deltaTime = (currentTime - lastAnimationTime) / 1000f;
        lastAnimationTime = currentTime;

        // Анимация курсора
        cursorTimer++;
        if (cursorTimer >= 10) {
            cursorAlpha = cursorAlpha > 0 ? 0 : 1;
            cursorTimer = 0;
        }

        // Плавный скроллинг
        scrollOffset = animateValue(scrollOffset, targetScrollOffset, deltaTime * 20);
        fileScrollOffset = animateValue(fileScrollOffset, targetFileScrollOffset, deltaTime * 20);

        // Анимация уведомлений
        if (showRunMessage) {
            notificationAlpha = Math.min(1.0f, notificationAlpha + deltaTime * 4);
        } else {
            notificationAlpha = Math.max(0.0f, notificationAlpha - deltaTime * 4);
        }

        // Анимация кнопок при наведении
        for (int i = 0; i < buttonHoverProgress.length; i++) {
            buttonHoverProgress[i] = Mth.lerp(
                    deltaTime * 10,
                    buttonHoverProgress[i],
                    (hoveredButton == i) ? 1.0f : 0.0f
            );
        }

        // Мигание выделения при активном выделении
        if (hasSelection()) {
            selectionAlpha = 0.5f + 0.5f * (float) Math.sin(currentTime * 0.01);
        }

        ++this.cursorTimer;
        if (this.cursorTimer >= 20) {
            this.showCursor = !this.showCursor;
            this.cursorTimer = 0;
        }

        if (this.showRunMessage && System.currentTimeMillis() - this.runMessageTime > 3000L) {
            this.showRunMessage = false;
        }

        if (!this.isSaved && System.currentTimeMillis() - this.lastAutoSave > 30000L) {
            this.saveFile();
            this.lastAutoSave = System.currentTimeMillis();
        }

        if (this.showSavedIndicator && System.currentTimeMillis() - this.savedIndicatorTime > 2000L) {
            this.showSavedIndicator = false;
        }
    }
    private int animateValue(int current, int target, float speed) {
        if (Math.abs(current - target) < 0.5) return target;
        return (int) Mth.lerp(speed, current, target);
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(poseStack);
        fill(poseStack, 0, 0, this.width, this.height, BACKGROUND_COLOR);
        this.renderFileTree(poseStack, mouseX, mouseY, partialTicks);
        this.renderEditorArea(poseStack, mouseX, mouseY);
        this.renderTextSelection(poseStack);
        this.renderToolbar(poseStack, mouseX, mouseY);
        if (!lines.isEmpty()) {
            this.renderTextSelection(poseStack);
        }
        this.renderToolbar(poseStack, mouseX, mouseY);
        if (notificationAlpha > 0) {
            int messageWidth = font.width(runMessage);
            int x = (width - messageWidth) / 2;
            int y = height - 50;

            int bgAlpha = (int) (notificationAlpha * 100);
            fill(poseStack, x - 10, y - 5, x + messageWidth + 10, y + 9 + 5,
                    (bgAlpha << 24) | 0x000000);

            int textAlpha = (int) (notificationAlpha * 255);
            font.draw(poseStack, runMessage, x, y, SAVED_COLOR | (textAlpha << 24));
        }

        super.render(poseStack, mouseX, mouseY, partialTicks);
    }

    private void renderTextSelection(PoseStack poseStack) {
        if (!hasSelection() || lines.isEmpty()) return;  // Add lines.isEmpty() check

        // Определяем реальные границы выделения (может быть выделено справа налево)
        int startLine = selectionStartLine;
        int startCol = selectionStartCol;
        int endLine = selectionEndLine;
        int endCol = selectionEndCol;

        // Если выделение идет снизу вверх или справа налево - меняем местами границы
        if (selectionStartLine > selectionEndLine ||
                (selectionStartLine == selectionEndLine && selectionStartCol > selectionEndCol)) {
            startLine = selectionEndLine;
            startCol = selectionEndCol;
            endLine = selectionStartLine;
            endCol = selectionStartCol;
        }

        int editorStartX = 308;
        int alpha = (int) (selectionAlpha * 255) << 24;

        for (int line = startLine; line <= endLine; line++) {
            if (line >= scrollOffset && line < scrollOffset + (height - 40) / lineHeight) {
                int lineY = 40 + (line - scrollOffset) * lineHeight;
                String text = lines.get(line).toString();

                int lineStartCol = (line == startLine) ? startCol : 0;
                int lineEndCol = (line == endLine) ? endCol : text.length();

                lineStartCol = Math.min(lineStartCol, text.length());
                lineEndCol = Math.min(lineEndCol, text.length());

                if (lineStartCol < lineEndCol) {
                    String beforeSelection = text.substring(0, lineStartCol);
                    String selectionText = text.substring(lineStartCol, lineEndCol);
                    int selectionStartX = editorStartX + font.width(beforeSelection);
                    int selectionWidth = font.width(selectionText);

                    fill(poseStack, selectionStartX, lineY,
                            selectionStartX + selectionWidth, lineY + lineHeight,
                            SELECTION_COLOR | alpha);
                }
            }
        }
    }
    private float playerInfoAnimation = 0f; // Добавить в поля класса

    private void renderFileTree(PoseStack poseStack, int mouseX, int mouseY, float partialTicks) {
        fill(poseStack, 0, 40, 250, this.height, SIDEBAR_COLOR);
        fill(poseStack, 0, 0, 250, 40, ACCENT_COLOR);
        LocalPlayer player = Minecraft.getInstance().player;

        // Координаты и размеры аватара
        int avatarX = 10;
        int avatarY = 8;
        int avatarSize = 24;

        if (player != null) {
            // Рендер скина игрока
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, player.getSkinTextureLocation());
            RenderSystem.enableBlend();
            blit(poseStack, avatarX, avatarY, avatarSize, avatarSize, 8.0F, 8.0F, 8, 8, 64, 64);
            blit(poseStack, avatarX, avatarY, avatarSize, avatarSize, 40.0F, 8.0F, 8, 8, 64, 64);
            RenderSystem.disableBlend();

            // Проверка наведения на аватар
            boolean isHoveringAvatar = mouseX >= avatarX && mouseX <= avatarX + avatarSize &&
                    mouseY >= avatarY && mouseY <= avatarY + avatarSize;

            // Анимация появления/скрытия информации
            if (isHoveringAvatar) {
                playerInfoAnimation = Math.min(1f, playerInfoAnimation + partialTicks * 0.2f);
            } else {
                playerInfoAnimation = Math.max(0f, playerInfoAnimation - partialTicks * 0.2f);
            }

            if (playerInfoAnimation > 0) {
                // Получение информации об игроке
                String playerName = player.getScoreboardName();
                int health = (int) player.getHealth();
                int maxHealth = (int) player.getMaxHealth();
                int x = (int) player.getX();
                int y = (int) player.getY();
                int z = (int) player.getZ();

                // Параметры анимации
                float scale = Mth.lerp(playerInfoAnimation, 0.9f, 1.0f);
                float alpha = Mth.lerp(playerInfoAnimation, 0.0f, 1.0f);
                int yOffset = (int) Mth.lerp(playerInfoAnimation, 5, 0);

                // Создание текста
                Component nameText = Component.literal("§6" + playerName);
                Component healthText = Component.literal(String.format("§c❤ %d/%d", health, maxHealth));
                Component coordText = Component.literal(String.format("§7XYZ: %d, %d, %d", x, y, z));

                // Расчет размеров
                int textWidth = Math.max(
                        Math.max(font.width(nameText), font.width(healthText)),
                        font.width(coordText)
                ) + 10;
                int textHeight = 40;
                int panelX = avatarX + avatarSize + 5;
                int panelY = avatarY - 5;

                // Рендер фона с анимацией
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                int bgAlpha = (int)(alpha * 180) << 24;
                fill(poseStack, panelX, panelY + yOffset, panelX + textWidth, panelY + textHeight + yOffset,
                        bgAlpha | 0x1A1A1A);

                // Рендер рамки с анимацией
                int borderAlpha = (int)(alpha * 220) << 24;
                int borderColor = borderAlpha | 0xCCCCCC;
                fill(poseStack, panelX, panelY + yOffset, panelX + textWidth, panelY + yOffset + 1, borderColor); // верх
                fill(poseStack, panelX, panelY + textHeight + yOffset - 1, panelX + textWidth, panelY + textHeight + yOffset, borderColor); // низ
                fill(poseStack, panelX, panelY + yOffset, panelX + 1, panelY + textHeight + yOffset, borderColor); // лево
                fill(poseStack, panelX + textWidth - 1, panelY + yOffset, panelX + textWidth, panelY + textHeight + yOffset, borderColor); // право

                // Анимация иконки сердца
                float heartPulse = health < maxHealth * 0.3f ?
                        (float) Math.sin(System.currentTimeMillis() / 200.0) * 0.3f + 0.7f :
                        1.0f;

                // Рендер текста с анимацией
                int textAlpha = (int)(alpha * 255) << 24;
                poseStack.pushPose();
                poseStack.translate(panelX + 5, panelY + 8 + yOffset, 0);
                poseStack.scale(scale, scale, 1f);

                // Имя игрока
                font.draw(poseStack, nameText, 0, 0, 0xFFFFFF | textAlpha);

                // Здоровье с анимацией пульса
                int heartColor = health < maxHealth * 0.3f ?
                        0xFF0000 | ((int)(heartPulse * 255) << 24) :
                        0xFF5555 | textAlpha;
                font.draw(poseStack, "❤ ", 0, 10, heartColor);
                font.draw(poseStack, healthText, font.width("❤ "), 10, 0xFFFFFF | textAlpha);

                // Координаты
                font.draw(poseStack, coordText, 0, 20, 0xAAAAAA | textAlpha);

                poseStack.popPose();
                RenderSystem.disableBlend();
            }
        }

        this.hoveredNode = null;
        int yPos = 50 - this.fileScrollOffset;

        for(ScriptNode child : this.rootNode.children) {
            yPos = this.renderTreeNode(poseStack, child, 15, yPos, 0, mouseX, mouseY);
            if (yPos > this.height) {
                break;
            }
        }

        this.renderFileScrollbar(poseStack);
    }

    private int renderTreeNode(PoseStack poseStack, ScriptNode node, int x, int y, int depth, int mouseX, int mouseY) {
        if (y + 20 < 40) {
            return y + 20;
        } else if (y > this.height) {
            return y;
        } else {
            boolean isHovered = mouseX >= 0 && mouseX < 250 && mouseY >= y && mouseY < y + 20;
            if (isHovered) {
                this.hoveredNode = node;
            }

            node.screenY = y;
            boolean isSelected = this.selectedNode == node;
            if (isSelected || isHovered) {
                fill(poseStack, 0, y, 250, y + 20, isSelected ? HIGHLIGHT_COLOR : -12959932);
            }

            int iconX = x + depth * 15;
            ResourceLocation icon = node.isDirectory ? (node.expanded ? FOLDER_OPEN_ICON : FOLDER_CLOSED_ICON) : FILE_ICON;
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, icon);
            RenderSystem.enableBlend();
            blit(poseStack, iconX, y + 2, 0.0F, 0.0F, 16, 16, 16, 16);
            RenderSystem.disableBlend();
            String fileName = node.file.getName();
            int textX = iconX + 16 + 5;
            int maxWidth = 250 - textX - 10;
            if (this.font.width(fileName) > maxWidth) {
                fileName = this.font.plainSubstrByWidth(fileName, maxWidth - this.font.width("...")) + "...";
            }

            this.font.draw(poseStack, fileName, textX, y + (20 - 9) / 2 + 1, TEXT_COLOR);
            if (node.isDirectory) {
                String arrow = node.expanded ? "▼" : "▶";
                this.font.draw(poseStack, arrow, iconX - 10, y + (20 - 9) / 2 + 1, TEXT_COLOR);
            }

            y += 20;
            if (node.isDirectory && node.expanded) {
                for(ScriptNode child : node.children) {
                    y = this.renderTreeNode(poseStack, child, x, y, depth + 1, mouseX, mouseY);
                    if (y > this.height) {
                        break;
                    }
                }
            }

            return y;
        }
    }

    private void renderEditorArea(PoseStack poseStack, int mouseX, int mouseY) {
        int editorStartX = 250;
        int editorWidth = this.width - 250;
        fill(poseStack, editorStartX, 40, this.width, this.height, EDITOR_COLOR);
        fill(poseStack, editorStartX, 40, editorStartX + 50, this.height, LINE_NUMBERS_COLOR);
        int yStart = 40;
        int visibleLines = (this.height - 40) / this.lineHeight;

        // Add bounds checking for scrollOffset
        int startLine = Math.max(0, Math.min(this.scrollOffset, this.lines.size() - 1));
        int endLine = Math.min(startLine + visibleLines, this.lines.size());

        for(int i = startLine; i < endLine; ++i) {
            String lineText = this.lines.get(i).toString();
            String lineNum = String.valueOf(i + 1);
            int lineNumX = editorStartX + 50 - this.font.width(lineNum) - 8;
            this.font.draw(poseStack, lineNum, lineNumX, yStart, -8026747);

            if (i == this.cursorLine) {
                float intensity = 0.2f + 0.1f * (float) Math.sin(System.currentTimeMillis() * 0.002);
                int bgColor = (int) (intensity * 255) << 24 | (-14013138 & 0x00FFFFFF);
                fill(poseStack, editorStartX + 50, yStart,
                        width, yStart + lineHeight, bgColor);
            }

            if (cursorAlpha > 0 && i == cursorLine && !isSelecting) {
                int cursorX = editorStartX + 50 + 8 + font.width(lineText.substring(0, Math.min(cursorCol, lineText.length())));
                int alpha = (int) (cursorAlpha * 255) << 24;
                fill(poseStack, cursorX, yStart, cursorX + 1, yStart + 9, 0xFFFFFFFF | alpha);
            }

            this.drawColoredLine(poseStack, lineText, editorStartX + 50 + 8, yStart);
            yStart += this.lineHeight;
        }

        this.renderEditorScrollbar(poseStack, editorStartX);
    }

    private void renderToolbar(PoseStack poseStack, int mouseX, int mouseY) {
        fill(poseStack, 250, 0, this.width, 40, -13421773);
        this.renderIconButton(poseStack, this.saveButtonX, this.buttonY, SAVE_BUTTON, 2, mouseX, mouseY);
        this.renderIconButton(poseStack, this.startButtonX, this.buttonY, START_BUTTON, 3, mouseX, mouseY);
        int statusX = 270;
        int statusY = (40 - 9) / 2 + 1;
        if (notificationAlpha > 0) {
            int alpha = (int) (notificationAlpha * 255) << 24;

            if (showSavedIndicator) {
                font.draw(poseStack, "✓ Сохранено", statusX, statusY, SAVED_COLOR | alpha);
            } else if (!isSaved) {
                font.draw(poseStack, "● Не сохранено", statusX, statusY, UNSAVED_COLOR | alpha);
            }
        }
        if (this.showSavedIndicator) {
            this.font.draw(poseStack, "✓ Сохранено", statusX, statusY, SAVED_COLOR);
        } else if (!this.isSaved) {
            this.font.draw(poseStack, "● Не сохранено", statusX, statusY, UNSAVED_COLOR);
        }
        if (Screen.hasControlDown()) {
            this.font.draw(poseStack, "Ctrl+Del: Удалить строку", 350, 15, 0xFFFFFF);
        }
    }

    private int interpolateColor(int color1, int color2, float progress) {
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;

        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;

        int r = (int) (r1 + (r2 - r1) * progress);
        int g = (int) (g1 + (g2 - g1) * progress);
        int b = (int) (b1 + (b2 - b1) * progress);

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void renderFileScrollbar(PoseStack poseStack) {
        int totalHeight = this.calculateTreeHeight(this.rootNode, 0);
        int visibleHeight = this.height - 40 - 10;
        if (totalHeight > visibleHeight) {
            int scrollbarHeight = (int)((float)visibleHeight / (float)totalHeight * (float)visibleHeight);
            float scrollProgress = (float) fileScrollOffset / totalHeight;
            int scrollbarY = 50 + (int) (scrollProgress * visibleHeight);

            int animatedY = (int) Mth.lerp(0.2f, lastScrollbarY, scrollbarY);
            lastScrollbarY = animatedY;

            fill(poseStack, 242, 40, 250, this.height, 1429418803);
            fill(poseStack, 244, animatedY, 248, animatedY + scrollbarHeight, -7829368);
        }
    }

    private int calculateTreeHeight(ScriptNode node, int height) {
        height += 20;
        if (node.isDirectory && node.expanded) {
            for(ScriptNode child : node.children) {
                height = this.calculateTreeHeight(child, height);
            }
        }
        return height;
    }

    private void renderEditorScrollbar(PoseStack poseStack, int editorStartX) {
        int editorHeight = this.height - 40;
        int contentHeight = this.lines.size() * this.lineHeight;
        if (contentHeight > editorHeight) {
            int scrollbarHeight = Math.max(editorHeight * editorHeight / contentHeight, 30);
            int maxScroll = Math.max(1, this.lines.size() - editorHeight / this.lineHeight);
            int scrollbarY = 40 + (int)((float)(editorHeight - scrollbarHeight) * ((float)this.scrollOffset / (float)maxScroll));
            fill(poseStack, this.width - 8, 40, this.width, this.height, 1429418803);
            fill(poseStack, this.width - 6, scrollbarY, this.width - 2, scrollbarY + scrollbarHeight, -7829368);
        }
    }

    private void drawColoredLine(PoseStack poseStack, String line, int x, int y) {
        int offsetX = x;
        String[] tokens = line.split("(?=(\"[^\"]*\"|'[^']*'|//|\\s|\\b-?\\d+\\b|\\[|\\]|\\(|\\)|,|;|\\.|=>|\\{|\\}))|(?<=\\s|\\b-?\\d+\\b|\\[|\\]|\\(|\\)|,|;|\\.|=>|\\{|\\})");

        // Флаг для отслеживания, находимся ли мы после ключевого слова function
        boolean afterFunction = false;

        for (String token : tokens) {
            if (token.isEmpty()) continue;

            Color color = Color.WHITE;

            // Если предыдущий токен был "function" и текущий токен - имя функции
            if (afterFunction && !token.trim().isEmpty() && !token.equals("(")) {
                color = new Color(0x4EC9B0); // Зеленый для имени функции
                afterFunction = false; // Сбрасываем флаг после обработки имени
            }
            // Ключевое слово function
            else if (token.equals("function")) {
                color = new Color(0x6756D6); // Фиолетовый
                afterFunction = true; // Устанавливаем флаг, что следующий токен - имя функции
            }
            // Строки в кавычках
            else if ((token.startsWith("'") && token.endsWith("'")) ||
                    (token.startsWith("\"") && token.endsWith("\""))) {
                color = new Color(0xCE9178); // Оранжевый
            }
            // Остальные правила подсветки...
            else if (token.equals("Entity")) {
                color = new Color(0x4EC9B0);
            }
            else if (token.startsWith("npc")) {
                color = new Color(0x4EC9B0);
            }
            // Number highlighting
            else if (token.matches("-?\\d+")) {
                color = new Color(0xB5CEA8); // Green
            }
            // Square brackets
            else if (token.equals("[") || token.equals("]")) {
                color = new Color(0xDCDCAA); // Yellow
            }
            // Parentheses and semicolon combinations
            else if (token.equals(");")) {
                this.font.draw(poseStack, ")", offsetX, y, -16777216 | new Color(0xDCDCAA).getRGB());
                offsetX += this.font.width(")");
                this.font.draw(poseStack, ";", offsetX, y, -16777216 | Color.WHITE.getRGB());
                offsetX += this.font.width(";");
                continue;
            }
            // Arrow function
            else if (token.equals("=>")) {
                color = new Color(0x569CD6); // Blue
            }
            // Curly braces
            else if (token.equals("{") || token.equals("}")) {
                color = new Color(0xDCDCAA); // Yellow
            }
            // Single parentheses
            else if (token.equals("(") || token.equals(")")) {
                color = new Color(0xDCDCAA); // Yellow
            }
            // Dots
            else if (token.equals(".")) {
                color = new Color(0xD4D4D4); // Light gray
            }
            // Other symbols
            else if (token.equals(",") || token.equals(";")) {
                color = Color.WHITE;
            }
            // new keyword
            else if (token.equals("new")) {
                color = new Color(0x569CD6); // Blue
            }
            else if (HIGHLIGHTED_FUNCTIONS.contains(token)) {
                color = new Color(0x4EC9B0); // Teal
            }
            else if (PER.contains(token)) {
                color = new Color(0xCE9178); // Teal
            }

            this.font.draw(poseStack, token, offsetX, y, -16777216 | color.getRGB());
            offsetX += this.font.width(token);
        }
    }

    private void handleBackspace() {
        if (this.hasSelection()) {
            saveToHistory();
            this.deleteSelection();
        } else {
            // Add bounds checking
            if (this.cursorLine >= 0 && this.cursorLine < this.lines.size()) {
                StringBuilder currentLine = this.lines.get(this.cursorLine);

                if (this.cursorCol > 0) {
                    saveToHistory();
                    // Check if we can delete the character
                    if (currentLine.length() > 0 && this.cursorCol <= currentLine.length()) {
                        currentLine.deleteCharAt(this.cursorCol - 1);
                        this.cursorCol--;
                    }
                } else if (this.cursorLine > 0) {
                    saveToHistory();
                    // Merge with previous line
                    StringBuilder prevLine = this.lines.get(this.cursorLine - 1);
                    this.cursorCol = prevLine.length();
                    prevLine.append(currentLine);
                    this.lines.remove(this.cursorLine);
                    this.cursorLine--;
                }
                this.ensureCursorVisible();
                this.isSaved = false;
            }
            else if (!this.lines.isEmpty()) {
            }
        }
        if (this.lines.isEmpty()) {
            this.lines.add(new StringBuilder());
            this.cursorLine = 0;
            this.cursorCol = 0;
        }
    }
    private static final Set<String> PER = Set.of(
            "false","true",
            "var","val"
    );
    private static final Set<String> HIGHLIGHTED_FUNCTIONS = Set.of(
            // Entity/NPC functions
            "time","set","complete",
            "npc", "getNpc", "Rest", "scene",
            "say", "setHeal", "getHeal", "setName", "getName", "kill",
            "getX", "getY", "getZ", "moveStop", "moveTo", "teleport", "setTexture",
            "setGeo", "playAnim", "stopAnim", "addCircleTrigger", "deleteCircleTrigger",
            "event", "removeEvent", "checkPlayerBackAtNpc", "delete", "getEntity",
            "lookAtPosition",

            // Player functions
            "player", "start", "stop", "evManager", "on", "if", "==", "<", ">",
            "getRotationYaw", "scanForChest", "removeItemsFromChest", "scanForBlock",
            "getItemPlayer", "hasItemInInventory", "giveItem", "getPlayerName",
            "getPlayer",

            // Screen/UI functions
            "getScreen", "Screen", "show",

            // Camera functions
            "camera",


            // System functions
            "require", "getEvManager",

            // API classes
            "PlayerJS", "SceneJS", "NpcJS", "ApiJS", "CameraJS", "QuestJS",
            "EventManagerJS", "RestJS", "ScreenJS", "AutomobilityJS", "OverlayJS",
            "ParticleJS", "SoundJS", "TimeJS",

            // ApiJS functions
            "api", "setDisableParticles", "shouldDisableParticles", "setProtectedArea",
            "isInProtectedArea", "createExplosion", "executeCommand",
            "getWorldName", "getTime", "setBlock", "executeStory", "toggleDoor",
            "test", "createItem"
    );
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.showContextMenu = false;
        this.showEditorContextMenu = false;
        if (mouseX < 250 && mouseY > 40 && this.hoveredNode != null) {
            if (button == 0) {
                if (this.hoveredNode.isDirectory) {
                    this.hoveredNode.expanded = !this.hoveredNode.expanded;
                } else {
                    this.selectedNode = this.hoveredNode;
                    this.loadFile();
                }
                return true;
            }

            if (button == 1) {
                this.selectedNode = this.hoveredNode;
                this.showContextMenu = true;
                this.contextMenuX = (int)mouseX;
                this.contextMenuY = (int)mouseY;
                return true;
            }
        }

        if (this.showContextMenu && mouseX >= this.contextMenuX && mouseX <= this.contextMenuX + 150
                && mouseY >= this.contextMenuY && mouseY <= this.contextMenuY + 80) {
            int option = (int)((mouseY - this.contextMenuY) / 20.0F);
            switch (option) {
                case 0:
                    this.createNewFile();
                    break;
                case 1:
                    this.createNewFolder();
                    break;
                case 2:
                    this.renameSelected();
                    break;
                case 3:
                    this.deleteSelected();
                    break;
            }
            this.showContextMenu = false;
            return true;
        } else {
            if (button == 0) {
                if (mouseX >= this.capsButtonX && mouseX < this.capsButtonX + 30
                        && mouseY >= this.buttonY && mouseY < this.buttonY + 30) {
                    this.capsLock = !this.capsLock;
                    return true;
                }

                if (mouseX >= this.delButtonX && mouseX < this.delButtonX + 30
                        && mouseY >= this.buttonY && mouseY < this.buttonY + 30) {
                    this.handleDelete();
                    return true;
                }

                if (mouseX >= this.saveButtonX && mouseX < this.saveButtonX + 30
                        && mouseY >= this.buttonY && mouseY < this.buttonY + 30) {
                    this.saveFile();
                    return true;
                }

                if (mouseX >= this.startButtonX && mouseX < this.startButtonX + 30
                        && mouseY >= this.buttonY && mouseY < this.buttonY + 30) {
                    this.runScript();
                    return true;
                }
            }

            if (mouseX > 300 && mouseY > 40) {
                int clickedLine = this.scrollOffset + (int)((mouseY - 40) / this.lineHeight);
                if (clickedLine < this.lines.size()) {
                    if (button == 0) {
                        int clickedCol = this.getCursorPositionFromMouse(mouseX, mouseY);

                        if (Screen.hasShiftDown()) {
                            if (!this.hasSelection()) {
                                this.startSelection(this.cursorLine, this.cursorCol);
                            }
                            this.setSelectionEnd(clickedLine, clickedCol);
                        } else {
                            this.clearSelection();
                            this.cursorLine = clickedLine;
                            this.cursorCol = clickedCol;
                            this.isSelecting = true;
                            this.startSelection(clickedLine, clickedCol);
                        }
                    } else if (button == 1) {
                        this.cursorLine = clickedLine;
                        this.cursorCol = this.getCursorPositionFromMouse(mouseX, mouseY);
                        this.showEditorContextMenu = true;
                        this.editorContextMenuX = (int)mouseX;
                        this.editorContextMenuY = (int)mouseY;
                    }

                    this.cursorTimer = 0;
                    this.showCursor = true;
                    return true;
                } else {
                    // Клик по пустому месту ниже последней строки
                    if (!this.lines.isEmpty()) {
                        this.clearSelection();
                        this.cursorLine = this.lines.size() - 1;
                        this.cursorCol = this.lines.get(this.cursorLine).length();
                        this.ensureCursorVisible();
                        this.cursorTimer = 0;
                        this.showCursor = true;
                        return true;
                    }

                }

            }

            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.isSelecting && mouseX > 300 && mouseY > 40) {
            int draggedLine = this.scrollOffset + (int)((mouseY - 40) / this.lineHeight);
            if (draggedLine >= 0 && draggedLine < this.lines.size()) {
                int draggedCol = this.getCursorPositionFromMouse(mouseX, mouseY);
                this.setSelectionEnd(draggedLine, draggedCol);
                this.cursorLine = draggedLine;
                this.cursorCol = draggedCol;
                this.ensureCursorVisible();
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.isSelecting) {
            this.isSelecting = false;
            return true;
        } else if (button == 1 && this.showEditorContextMenu) {
            if (mouseX >= this.editorContextMenuX && mouseX <= this.editorContextMenuX + 120
                    && mouseY >= this.editorContextMenuY && mouseY <= this.editorContextMenuY + 60) {
                int option = (int)((mouseY - this.editorContextMenuY) / 20.0F);
                switch (option) {
                    case 0:
                        this.cutSelection();
                        break;
                    case 1:
                        this.copySelection();
                        break;
                    case 2:
                        this.pasteClipboard();
                        break;
                }
            }
            this.showEditorContextMenu = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void createNewFile() {
        if (this.selectedNode != null) {
            ScriptNode parentNode = this.selectedNode.isDirectory ? this.selectedNode : this.findParentNode(this.rootNode, this.selectedNode);
            if (parentNode == null) {
                parentNode = this.rootNode;
            }

            File parentDir = parentNode.file;
            File newFile = new File(parentDir, "новый_скрипт.js");

            try {
                if (newFile.createNewFile()) {
                    Files.write(newFile.toPath(), Collections.singletonList("// Новый скрипт"));
                    String relativePath = parentNode.relativePath.isEmpty() ? newFile.getName() : parentNode.relativePath + "/" + newFile.getName();
                    ScriptNode newNode = new ScriptNode(newFile, relativePath, parentNode);
                    newNode.parent = parentNode;
                    parentNode.children.add(newNode);
                    parentNode.children.sort(Comparator.comparing(n -> n.file.getName()));
                    parentNode.expanded = true;
                    this.selectedNode = newNode;
                    this.loadFile();
                }
            } catch (IOException e) {
                System.err.println("Ошибка создания файла: " + e.getMessage());
            }
        }
    }

    private void createNewFolder() {
        if (this.selectedNode != null) {
            ScriptNode parentNode = this.selectedNode.isDirectory ? this.selectedNode : this.findParentNode(this.rootNode, this.selectedNode);
            if (parentNode == null) {
                parentNode = this.rootNode;
            }

            File parentDir = parentNode.file;
            File newFolder = new File(parentDir, "новая_папка");
            if (newFolder.mkdir()) {
                String relativePath = parentNode.relativePath.isEmpty() ? newFolder.getName() : parentNode.relativePath + "/" + newFolder.getName();
                ScriptNode newNode = new ScriptNode(newFolder, relativePath, parentNode);
                newNode.parent = parentNode;
                parentNode.children.add(newNode);
                parentNode.children.sort(Comparator.comparing(n -> n.file.getName()));
                parentNode.expanded = true;
                this.selectedNode = newNode;
            }
        }
    }

    private ScriptNode findParentNode(ScriptNode currentNode, ScriptNode targetNode) {
        if (currentNode.children.contains(targetNode)) {
            return currentNode;
        } else {
            for(ScriptNode child : currentNode.children) {
                if (child.isDirectory && child.expanded) {
                    ScriptNode found = this.findParentNode(child, targetNode);
                    if (found != null) {
                        return found;
                    }
                }
            }
            return null;
        }
    }

    private void renameSelected() {
        // Implementation for renaming files/folders
    }

    private void deleteSelected() {
        if (this.selectedNode != null) {
            if (this.selectedNode.file.delete()) {
                this.selectedNode = null;
                this.lines.clear();
                this.buildTree(this.rootNode);
            }
        }
    }

    private int getCursorPositionFromMouse(double mouseX, double mouseY) {
        int editorStartX = 308;
        if (this.lines.isEmpty()) {
            return 0;
        }

        // Ограничиваем курсор в пределах строк
        int line = Math.min(this.scrollOffset + (int)((mouseY - 40) / this.lineHeight),
                this.lines.size() - 1);
        String lineText = this.lines.get(line).toString();
        double relativeX = mouseX - editorStartX;
        int lineWidth = this.font.width(lineText);

        // Если клик за пределами текста - возвращаем конец строки
        if (relativeX > lineWidth) {
            return lineText.length();
        }

        int currentWidth = 0;
        for(int i = 0; i < lineText.length(); ++i) {
            int charWidth = this.font.width(lineText.substring(i, i + 1));
            if (relativeX < currentWidth + charWidth / 2) {
                return i;
            }
            currentWidth += charWidth;
        }

        return lineText.length();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX < 250) {
            targetFileScrollOffset = (int) Math.max(0, targetFileScrollOffset - delta * 5);
        } else {
            int maxScroll = Math.max(0, lines.size() - (height - 40) / lineHeight);
            targetScrollOffset = Mth.clamp(
                    targetScrollOffset + (delta > 0 ? -1 : 1),
                    0,
                    maxScroll
            );
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.selectedNode != null && !this.selectedNode.isDirectory) {
            switch (keyCode) {
                case 88: // X (Cut)
                    this.cutSelection();
                    return true;
                case 261: // DEL (Delete key)
                    this.deleteCurrentLine();
                    return true;
            }
            switch (keyCode) {
                case 65: // A
                    if (Screen.hasControlDown()) {
                        this.selectAll();
                        return true;
                    }
                    break;
                case 67: // C
                    if (Screen.hasControlDown()) {
                        this.copySelection();
                        return true;
                    }
                    break;
                case 83: // S
                    if (Screen.hasControlDown()) {
                        this.saveFile();
                        return true;
                    }
                    break;
                case 86: // V
                    if (Screen.hasControlDown()) {
                        this.pasteClipboard();
                        return true;
                    }
                    break;
                case 88: // X
                    if (Screen.hasControlDown()) {
                        this.cutSelection();
                        return true;
                    }
                    break;
                case 90: // Z
                    if (Screen.hasControlDown()) {
                        this.undo();
                        return true;
                    }
                    break;
                case 89: // Y
                    if (Screen.hasControlDown()) {
                        this.redo();
                        return true;
                    }
                    break;
                case 256: // ESC
                    this.onClose();
                    return true;
            }

            switch (keyCode) {
                case 257: // Enter
                    this.splitLine();
                    break;
                case 258: // Tab
                    this.insertTab();
                    break;
                case 259: // Backspace
                    this.handleBackspace();
                    break;
                case 261: // Delete
                    this.handleDelete();
                    break;
                case 262: // Right
                    this.moveRight();
                    break;
                case 263: // Left
                    this.moveLeft();
                    break;
                case 264: // Down
                    this.moveDown();
                    break;
                case 265: // Up
                    this.moveUp();

            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    private void deleteCurrentLine() {
        if (this.lines.isEmpty()) return;

        saveToHistory();

        if (this.hasSelection()) {
            this.deleteSelection();
        } else {
            this.lines.remove(this.cursorLine);

            // Если удалили последнюю строку - добавляем новую пустую
            if (this.lines.isEmpty()) {
                this.lines.add(new StringBuilder());
            }

            // Корректируем позицию курсора
            this.cursorLine = Math.min(this.cursorLine, this.lines.size() - 1);
            this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
            this.clearSelection();
            this.isSaved = false;
        }
    }
    private void undo() {
        if (historyPointer > 0) {
            historyPointer--;
            restoreFromHistory();
        }
    }

    private void redo() {
        if (historyPointer < history.size() - 1) {
            historyPointer++;
            restoreFromHistory();
        }
    }

    private boolean hasSelection() {
        return this.selectionStartLine != -1 && this.selectionEndLine != -1;
    }
    private void clearSelection() {
        this.selectionStartLine = -1;
        this.selectionStartCol = -1;
        this.selectionEndLine = -1;
        this.selectionEndCol = -1;
        this.isSelecting = false;
    }

    private void startSelection(int line, int col) {
        this.selectionStartLine = line;
        this.selectionStartCol = col;
        this.selectionEndLine = line;
        this.selectionEndCol = col;
    }

    private void setSelectionEnd(int line, int col) {
        this.selectionEndLine = line;
        this.selectionEndCol = col;
    }


    private String getSelectedText() {
        if (!this.hasSelection()) {
            return "";
        }

        int startLine = Math.min(this.selectionStartLine, this.selectionEndLine);
        int endLine = Math.max(this.selectionStartLine, this.selectionEndLine);
        int startCol = startLine == this.selectionStartLine ? this.selectionStartCol : this.selectionEndCol;
        int endCol = endLine == this.selectionEndLine ? this.selectionEndCol : this.selectionStartCol;

        if (startLine == endLine && startCol > endCol) {
            int temp = startCol;
            startCol = endCol;
            endCol = temp;
        }

        StringBuilder selectedText = new StringBuilder();
        for (int i = startLine; i <= endLine; i++) {
            String lineText = this.lines.get(i).toString();
            if (i == startLine && i == endLine) {
                selectedText.append(lineText.substring(startCol, endCol));
            } else if (i == startLine) {
                selectedText.append(lineText.substring(startCol));
            } else if (i == endLine) {
                selectedText.append(lineText.substring(0, endCol));
            } else {
                selectedText.append(lineText);
            }

            if (i < endLine) {
                selectedText.append("\n");
            }
        }

        return selectedText.toString();
    }

    private void copySelection() {
        if (this.hasSelection()) {
            this.clipboard = this.getSelectedText();
        } else {
            this.clipboard = this.lines.get(this.cursorLine).toString();
        }
    }

    private void cutSelection() {
        if (this.hasSelection()) {
            this.copySelection();
            this.deleteSelection();
        }
        if (this.lines.isEmpty()) {
            return; // Нечего вырезать, если список строк пуст
        }

        if (this.hasSelection()) {
            this.copySelection();
            this.deleteSelection();
        } else {
            this.clipboard = this.lines.get(this.cursorLine).toString();
            this.lines.remove(this.cursorLine);
            if (this.lines.isEmpty()) {
                this.lines.add(new StringBuilder());
            }
            this.cursorLine = Math.min(this.cursorLine, this.lines.size() - 1);
            this.cursorCol = 0;
            this.clearSelection();
            this.isSaved = false;
        }
    }

    private void deleteSelection() {
        if (this.hasSelection()) {
            int startLine = Math.min(this.selectionStartLine, this.selectionEndLine);
            int endLine = Math.max(this.selectionStartLine, this.selectionEndLine);
            int startCol = startLine == this.selectionStartLine ? this.selectionStartCol : this.selectionEndCol;
            int endCol = endLine == this.selectionEndLine ? this.selectionEndCol : this.selectionStartCol;

            if (startLine == endLine && startCol > endCol) {
                int temp = startCol;
                startCol = endCol;
                endCol = temp;
            }

            if (startLine == endLine) {
                StringBuilder line = this.lines.get(startLine);
                line.delete(startCol, endCol);
            } else {
                StringBuilder firstLine = this.lines.get(startLine);
                StringBuilder lastLine = this.lines.get(endLine);
                firstLine.delete(startCol, firstLine.length());
                lastLine.delete(0, endCol);
                firstLine.append(lastLine);

                for (int i = endLine; i > startLine; i--) {
                    this.lines.remove(i);
                }
            }

            this.cursorLine = startLine;
            this.cursorCol = startCol;
            this.clearSelection();
            this.isSaved = false;
        }
    }

    private void pasteClipboard() {
        if (!this.clipboard.isEmpty()) {
            saveToHistory();
            if (this.hasSelection()) {
                this.deleteSelection();
            }

            String[] pasteLines = this.clipboard.split("\n");
            if (pasteLines.length == 1) {
                this.lines.get(this.cursorLine).insert(this.cursorCol, pasteLines[0]);
                this.cursorCol += pasteLines[0].length();
            } else {
                StringBuilder currentLine = this.lines.get(this.cursorLine);
                String afterCursor = currentLine.substring(this.cursorCol);
                currentLine.setLength(this.cursorCol);
                currentLine.append(pasteLines[0]);

                for (int i = 1; i < pasteLines.length - 1; i++) {
                    this.lines.add(this.cursorLine + i, new StringBuilder(pasteLines[i]));
                }

                int lastIndex = this.cursorLine + pasteLines.length - 1;
                this.lines.add(lastIndex, new StringBuilder(pasteLines[pasteLines.length - 1]).append(afterCursor));
                this.cursorLine = lastIndex;
                this.cursorCol = pasteLines[pasteLines.length - 1].length();
            }

            this.isSaved = false;
            this.ensureCursorVisible();
        }
    }

    // Новый метод для сохранения состояния в историю
    private void saveToHistory() {
        if (historyPointer < history.size() - 1) {
            history.subList(historyPointer + 1, history.size()).clear();
        }

        history.add(new EditorState(lines, cursorLine, cursorCol, scrollOffset));
        historyPointer = history.size() - 1;

        if (history.size() > MAX_HISTORY_SIZE) {
            history.remove(0);
            historyPointer--;
        }
    }


    private void selectAll() {
        if (!this.lines.isEmpty()) {
            this.selectionStartLine = 0;
            this.selectionStartCol = 0;
            this.selectionEndLine = this.lines.size() - 1;
            this.selectionEndCol = this.lines.get(this.lines.size() - 1).length();

            // Добавьте прокрутку к началу
            this.scrollOffset = 0;
            this.cursorLine = 0;
            this.cursorCol = 0;
        }
    }
    private void restoreFromHistory() {
        if (historyPointer >= 0 && historyPointer < history.size()) {
            EditorState state = history.get(historyPointer);

            lines.clear();
            for (String line : state.lines) {
                lines.add(new StringBuilder(line));
            }

            cursorLine = state.cursorLine;
            cursorCol = state.cursorCol;
            scrollOffset = state.scrollOffset;

            ensureCursorVisible();
            isSaved = false;
        }
    }
    private void splitLine() {
        saveToHistory();
        StringBuilder currentLine = this.lines.get(this.cursorLine);
        this.lines.add(this.cursorLine + 1, new StringBuilder(currentLine.substring(this.cursorCol)));
        currentLine.setLength(this.cursorCol);
        this.cursorLine++;
        this.cursorCol = 0;
        this.ensureCursorVisible();
        this.isSaved = false;
    }

    private void insertTab() {
        saveToHistory();
        this.lines.get(this.cursorLine).insert(this.cursorCol, "    ");
        this.cursorCol += 4;
        this.isSaved = false;
    }
    private void handleDelete() {
        if (this.hasSelection()) {
            saveToHistory();
            this.deleteSelection();
        } else {
            StringBuilder currentLine = this.lines.get(this.cursorLine);
            if (this.cursorCol < currentLine.length()) {
                saveToHistory();
                currentLine.deleteCharAt(this.cursorCol);
            } else if (this.cursorLine < this.lines.size() - 1) {
                saveToHistory();
                currentLine.append(this.lines.remove(this.cursorLine + 1));
            }
            this.isSaved = false;
        }
    }

    private void moveLeft() {
        if (this.hasSelection()) {
            this.cursorLine = Math.min(this.selectionStartLine, this.selectionEndLine);
            this.cursorCol = this.selectionStartLine < this.selectionEndLine ? this.selectionStartCol : this.selectionEndCol;
            this.clearSelection();
        } else {
            if (this.cursorCol > 0) {
                this.cursorCol--;
            } else if (this.cursorLine > 0) {
                this.cursorLine--;
                this.cursorCol = this.lines.get(this.cursorLine).length();
                this.ensureCursorVisible();
            }
        }
    }

    private void moveRight() {
        if (this.hasSelection()) {
            this.cursorLine = Math.max(this.selectionStartLine, this.selectionEndLine);
            this.cursorCol = this.selectionStartLine < this.selectionEndLine ? this.selectionEndCol : this.selectionStartCol;
            this.clearSelection();
        } else {
            StringBuilder currentLine = this.lines.get(this.cursorLine);
            // Можно переместиться за последний символ в строке
            if (this.cursorCol < currentLine.length()) {
                this.cursorCol++;
            } else if (this.cursorLine < this.lines.size() - 1) {
                this.cursorLine++;
                this.cursorCol = 0;
                this.ensureCursorVisible();
            }
        }
    }

    private void renderIconButton(PoseStack poseStack, int x, int y, ResourceLocation icon, int buttonId, int mouseX, int mouseY) {
        boolean isHovered = mouseX >= x && mouseX < x + 30 && mouseY >= y && mouseY < y + 30;
        float progress = buttonHoverProgress[buttonId];
        int baseColor = interpolateColor(BUTTON_COLOR, BUTTON_HOVER_COLOR, progress);

        // Убрано дублирование заливки
        fill(poseStack, x, y, x + 30, y + 30, baseColor);

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, icon);
        RenderSystem.enableBlend();
        blit(poseStack, x + 5, y + 5, 0.0F, 0.0F, 20, 20, 20, 20);
        RenderSystem.disableBlend();

        if (isHovered) {
            this.hoveredButton = buttonId;
        }
    }

    private void moveDown() {
        if (this.cursorLine < this.lines.size() - 1) {
            this.cursorLine++;
            this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
            this.ensureCursorVisible();

            // Плавное скрытие/появление курсора
            cursorAlpha = 0;
            new Thread(() -> {
                try {
                    Thread.sleep(80);
                    cursorAlpha = 1;
                } catch (InterruptedException e) {}
            }).start();
        }
    }

    private void moveUp() {
        if (this.cursorLine > 0) {
            this.cursorLine--;
            this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
            this.ensureCursorVisible();

            // Ensure cursorLine doesn't go negative
            this.cursorLine = Math.max(0, this.cursorLine);

            // Плавное скрытие/появление курсора
            cursorAlpha = 0;
            new Thread(() -> {
                try {
                    Thread.sleep(80);
                    cursorAlpha = 1;
                } catch (InterruptedException e) {}
            }).start();
        }
    }

    private void ensureCursorVisible() {
        int visibleLines = (height - 40) / lineHeight;
        if (cursorLine < targetScrollOffset) {
            targetScrollOffset = Math.max(0, cursorLine);  // Ensure doesn't go negative
        } else if (cursorLine >= targetScrollOffset + visibleLines) {
            targetScrollOffset = Math.max(0, cursorLine - visibleLines + 1);
        }
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.selectedNode != null && !this.selectedNode.isDirectory
                && !Character.isISOControl(codePoint)) {

            saveToHistory(); // Сохраняем состояние перед изменением

            // Обновленный блок: сначала обрабатываем выделение
            if (this.hasSelection()) {
                this.deleteSelection();
                // После удаления выделения нужно обновить текущую строку
                this.cursorLine = Math.min(this.cursorLine, this.lines.size() - 1);
                StringBuilder currentLineAfterDelete = this.lines.get(this.cursorLine);
                this.cursorCol = Math.min(this.cursorCol, currentLineAfterDelete.length());
            }

            // Если файл пустой - добавляем строку
            if (this.lines.isEmpty()) {
                this.lines.add(new StringBuilder());
                this.cursorLine = 0;
                this.cursorCol = 0;
            }

            // Получаем актуальную строку после всех операций
            this.cursorLine = Math.min(this.cursorLine, this.lines.size() - 1);
            StringBuilder currentLine = this.lines.get(this.cursorLine);
            this.cursorCol = Math.min(this.cursorCol, currentLine.length());

            char c = this.capsLock ? Character.toUpperCase(codePoint) : codePoint;
            currentLine.insert(this.cursorCol, c);
            this.cursorCol++;
            this.isSaved = false;
            return true;
        }
        return false;
    }

    private void buildTree(ScriptNode node) {
        File[] files = node.file.listFiles();
        if (files != null) {
            Arrays.sort(files, (f1, f2) -> {
                if (f1.isDirectory() && !f2.isDirectory()) {
                    return -1;
                } else if (!f1.isDirectory() && f2.isDirectory()) {
                    return 1;
                }
                return f1.getName().compareToIgnoreCase(f2.getName());
            });

            for (File file : files) {
                if (file.isDirectory() || file.getName().endsWith(".js")) {
                    String childRelativePath = node.relativePath.isEmpty() ? file.getName() : node.relativePath + "/" + file.getName();
                    ScriptNode child = new ScriptNode(file, childRelativePath, node);
                    node.children.add(child);
                    if (file.isDirectory()) {
                        this.buildTree(child);
                    }
                }
            }
        }
    }

    private static class ScriptNode {
        final File file;
        final String relativePath;
        final List<ScriptNode> children = new ArrayList<>();
        final boolean isDirectory;
        boolean expanded = true;
        int screenY = -1;
        ScriptNode parent;

        ScriptNode(File file, String relativePath, ScriptNode parent) {
            this.file = file;
            this.isDirectory = file.isDirectory();
            this.relativePath = relativePath;
            this.parent = parent;
        }
    }
    private static class EditorState {
        final List<String> lines;
        final int cursorLine;
        final int cursorCol;
        final int scrollOffset;

        EditorState(List<StringBuilder> lines, int cursorLine, int cursorCol, int scrollOffset) {
            this.lines = new ArrayList<>();
            for (StringBuilder sb : lines) {
                this.lines.add(sb.toString());
            }
            this.cursorLine = cursorLine;
            this.cursorCol = cursorCol;
            this.scrollOffset = scrollOffset;
        }
    }
}