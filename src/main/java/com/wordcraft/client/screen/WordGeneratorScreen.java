package com.wordcraft.client.screen;

import com.wordcraft.client.render.WordcraftPreviewClient;
import com.wordcraft.config.CharsetManager;
import com.wordcraft.network.GenerateWordPayload;
import com.wordcraft.network.PreviewWordPayload;
import com.wordcraft.network.SaveWordPayload;
import com.wordcraft.util.WordcraftText;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class WordGeneratorScreen extends Screen {
    private final BlockPos generatorPos;
    private EditBox input;
    private List<String> previewLines = Collections.emptyList();
    private Set<Character> missingChars = Collections.emptySet();
    private String status = "";
    private boolean savedOnClose = false;
    private int selectedDirectionIndex = 0;
    private Button directionButton;
    private EditBox searchBox;
    private MaterialGrid materialGrid;
    private final List<MaterialOption> allMaterials = new ArrayList<>();
    private final List<MaterialOption> filteredMaterials = new ArrayList<>();
    private MaterialOption selectedMaterial;
    private int leftPanelWidth;
    private int rightPanelWidth;
    private int leftX;
    private int rightX;
    private int topY;

    private static final Direction[] DIRECTIONS = new Direction[]{
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };
    private static final String[] DIRECTION_LABELS = new String[]{
            "北", "东", "南", "西"
    };

    public WordGeneratorScreen(BlockPos pos) {
        super(Component.literal("WordCraft 生成器"));
        this.generatorPos = pos;
    }

    @Override
    protected void init() {
        leftPanelWidth = 160;
        rightPanelWidth = 200;
        int panelGap = 20;
        int totalWidth = leftPanelWidth + panelGap + rightPanelWidth;
        leftX = (this.width - totalWidth) / 2;
        rightX = leftX + leftPanelWidth + panelGap;
        topY = this.height / 2 - 80;

        buildMaterialPool();

        input = new EditBox(this.font, rightX, topY, rightPanelWidth, 20, Component.literal("输入单词"));
        input.setMaxLength(WordcraftText.MAX_WORD_LENGTH);
        input.setFilter(s -> s.length() <= WordcraftText.MAX_WORD_LENGTH);
        this.addRenderableWidget(input);

        this.addRenderableWidget(Button.builder(Component.literal("取消"), button -> closeScreen())
                .bounds(rightX, topY + 60, 60, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("预览"), button -> updatePreview())
                .bounds(rightX + 70, topY + 60, 60, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("生成"), button -> sendGenerate())
                .bounds(rightX + 140, topY + 60, 60, 20)
                .build());
        directionButton = this.addRenderableWidget(Button.builder(Component.literal("方向"), button -> cycleDirection())
                .bounds(rightX, topY + 30, 80, 20)
                .build());

        searchBox = new EditBox(this.font, leftX, topY + 30, leftPanelWidth, 20, Component.literal("搜索材质"));
        searchBox.setResponder(this::applyFilter);
        this.addRenderableWidget(searchBox);

        materialGrid = this.addRenderableWidget(new MaterialGrid(leftX, topY + 55, leftPanelWidth, 140));

        setInitialFocus(input);
        loadStoredWord();
        if (selectedMaterial == null && !allMaterials.isEmpty()) {
            selectedMaterial = allMaterials.get(0);
        }
        applyFilter(searchBox.getValue());
        updateOptionLabels();
    }

    private void closeScreen() {
        saveWordIfNeeded();
        Minecraft.getInstance().setScreen(null);
    }

    private void updatePreview() {
        String word = WordcraftText.cleanWord(input.getValue());
        if (word.isEmpty()) {
            this.previewLines = Collections.emptyList();
            this.status = "请输入要生成的单词。";
            return;
        }
        this.previewLines = buildPreview(word);
        if (missingChars.isEmpty()) {
            this.status = "预览完成。";
        } else {
            this.status = "缺少字符：" + missingChars;
        }
        String blockId = WordcraftText.blockId(currentBlockState());
        int direction2d = currentDirection().get2DDataValue();
        savedOnClose = true;
        ClientPlayNetworking.send(new PreviewWordPayload(generatorPos, word, blockId, direction2d));
        WordcraftPreviewClient.setPreview(generatorPos, word, blockId, direction2d);
        Minecraft.getInstance().setScreen(null);
    }

    private void sendGenerate() {
        String word = WordcraftText.cleanWord(input.getValue());
        if (word.isEmpty()) {
            this.status = "请输入要生成的单词。";
            return;
        }
        String blockId = WordcraftText.blockId(currentBlockState());
        int direction2d = currentDirection().get2DDataValue();
        ClientPlayNetworking.send(new GenerateWordPayload(generatorPos, word, blockId, direction2d));
        WordcraftPreviewClient.clearPreview(generatorPos);
        this.status = "生成请求已发送。";
        savedOnClose = true;
        closeScreen();
    }

    private void saveWordIfNeeded() {
        if (!savedOnClose) {
            String word = WordcraftText.cleanWord(input.getValue());
            String blockId = WordcraftText.blockId(currentBlockState());
            int direction2d = currentDirection().get2DDataValue();
            ClientPlayNetworking.send(new SaveWordPayload(generatorPos, word, blockId, direction2d));
            savedOnClose = true;
        }
    }

    private void loadStoredWord() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        var be = level.getBlockEntity(generatorPos);
        if (be instanceof com.wordcraft.block.entity.WordGeneratorBlockEntity generator) {
            input.setValue(generator.getStoredWord());
            selectedDirectionIndex = findDirectionIndex(generator.getDirection2d());
            selectMaterialById(generator.getBlockId());
        }
    }

    private void buildMaterialPool() {
        allMaterials.clear();
        var blockGetter = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level : EmptyBlockGetter.INSTANCE;
        BlockPos pos = BlockPos.ZERO;
        for (var block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            if (state.isAir()) {
                continue;
            }
            if (state.hasBlockEntity()) {
                continue;
            }
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            if (!state.isCollisionShapeFullBlock(blockGetter, pos)) {
                continue;
            }
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (id == null) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (!(item instanceof BlockItem)) {
                continue;
            }
            ItemStack icon = new ItemStack(item);
            String name = block.getName().getString();
            allMaterials.add(new MaterialOption(state, id.toString(), name, icon));
        }
        allMaterials.sort(Comparator.comparing(option -> option.name));
        if (selectedMaterial == null && !allMaterials.isEmpty()) {
            selectedMaterial = allMaterials.get(0);
        }
    }

    private void applyFilter(String query) {
        filteredMaterials.clear();
        String needle = query == null ? "" : query.trim().toLowerCase();
        for (MaterialOption option : allMaterials) {
            if (needle.isEmpty() || option.nameLower.contains(needle) || option.blockId.contains(needle)) {
                filteredMaterials.add(option);
            }
        }
        if (materialGrid != null) {
            materialGrid.refresh();
        }
    }

    private void selectMaterialById(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return;
        }
        for (MaterialOption option : allMaterials) {
            if (option.blockId.equals(blockId)) {
                selectedMaterial = option;
                return;
            }
        }
    }

    private void cycleDirection() {
        selectedDirectionIndex = (selectedDirectionIndex + 1) % DIRECTIONS.length;
        updateOptionLabels();
    }

    private void updateOptionLabels() {
        if (directionButton != null) {
            String label = DIRECTION_LABELS[selectedDirectionIndex % DIRECTION_LABELS.length];
            directionButton.setMessage(Component.literal("方向: " + label));
        }
    }

    private BlockState currentBlockState() {
        return selectedMaterial == null ? WordcraftText.DEFAULT_BLOCK : selectedMaterial.state;
    }

    private Direction currentDirection() {
        return DIRECTIONS[selectedDirectionIndex % DIRECTIONS.length];
    }

    private int findDirectionIndex(int direction2d) {
        Direction dir = Direction.from2DDataValue(direction2d);
        for (int i = 0; i < DIRECTIONS.length; i++) {
            if (DIRECTIONS[i] == dir) {
                return i;
            }
        }
        return 0;
    }

    private List<String> buildPreview(String word) {
        List<String> lines = new ArrayList<>(WordcraftText.CHAR_HEIGHT);
        Set<Character> missing = new LinkedHashSet<>();
        for (int row = 0; row < WordcraftText.CHAR_HEIGHT; row++) {
            StringBuilder line = new StringBuilder();
            for (char c : word.toCharArray()) {
                boolean[][] pattern = CharsetManager.getPattern(c);
                if (pattern == null) {
                    missing.add(c);
                    line.append("?????");
                } else {
                    for (int col = 0; col < WordcraftText.CHAR_WIDTH; col++) {
                        line.append(pattern[row][col] ? "#" : ".");
                    }
                }
                line.append(" ");
            }
            lines.add(line.toString());
        }
        this.missingChars = missing;
        return lines;
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int centerX = this.width / 2;

        context.drawCenteredString(this.font, "WordCraft 文字生成器", centerX, this.height / 2 - 80, 0xFFFFFF);
        input.render(context, mouseX, mouseY, delta);

        int selectX = leftX;
        int selectY = topY;
        context.fill(selectX, selectY, selectX + leftPanelWidth, selectY + 22, 0xAA000000);
        if (selectedMaterial != null) {
            context.renderItem(selectedMaterial.icon, selectX + 3, selectY + 3);
            context.drawString(this.font, selectedMaterial.name, selectX + 24, selectY + 7, 0xFFFFFFFF, false);
        } else {
            context.drawString(this.font, "未选择", selectX + 6, selectY + 7, 0xFFFFFFFF, false);
        }

        int startY = topY + 90;
        for (int i = 0; i < previewLines.size(); i++) {
            context.drawString(this.font, previewLines.get(i), rightX, startY + i * 10, 0xA0FFC0, true);
        }
        if (!status.isEmpty()) {
            context.drawString(this.font, status, rightX, startY - 16, 0xFFEA7A, true);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        closeScreen();
    }

    private final class MaterialGrid extends AbstractScrollArea {
        private final int cellSize = 20;
        private final int padding = 2;

        private MaterialGrid(int x, int y, int width, int height) {
            super(x, y, width, height, Component.literal("materials"));
        }

        private int columns() {
            int usable = Math.max(1, width - 6);
            return Math.max(1, usable / cellSize);
        }

        private int rows() {
            int cols = columns();
            return (filteredMaterials.size() + cols - 1) / cols;
        }

        private void refresh() {
            setScrollAmount(0);
            refreshScrollAmount();
        }

        @Override
        protected int contentHeight() {
            return rows() * cellSize + padding;
        }

        @Override
        protected double scrollRate() {
            return cellSize;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(getX(), getY(), getRight(), getBottom(), 0xAA000000);
            graphics.enableScissor(getX(), getY(), getRight(), getBottom());
            int cols = columns();
            int scroll = (int) scrollAmount();
            for (int i = 0; i < filteredMaterials.size(); i++) {
                int row = i / cols;
                int col = i % cols;
                int x = getX() + padding + col * cellSize;
                int y = getY() + padding + row * cellSize - scroll;
                if (y + cellSize < getY() || y > getBottom()) {
                    continue;
                }
                MaterialOption option = filteredMaterials.get(i);
                boolean hovered = mouseX >= x && mouseX < x + cellSize && mouseY >= y && mouseY < y + cellSize;
                boolean selected = selectedMaterial != null && selectedMaterial.blockId.equals(option.blockId);
                if (selected) {
                    graphics.fill(x - 1, y - 1, x + cellSize - 1, y + cellSize - 1, 0xFF4AA3FF);
                } else if (hovered) {
                    graphics.fill(x - 1, y - 1, x + cellSize - 1, y + cellSize - 1, 0xFF777777);
                }
                graphics.renderItem(option.icon, x + 1, y + 1);
            }
            graphics.disableScissor();
            renderScrollbar(graphics, mouseX, mouseY);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narration) {
            narration.add(NarratedElementType.TITLE, "材质列表");
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
            if (!visible || !isMouseOver(event.x(), event.y())) {
                return false;
            }
            if (updateScrolling(event)) {
                return true;
            }
            if (event.button() != 0) {
                return false;
            }
            int index = getIndexAt(event.x(), event.y());
            if (index >= 0 && index < filteredMaterials.size()) {
                selectedMaterial = filteredMaterials.get(index);
                return true;
            }
            return false;
        }

        private int getIndexAt(double mouseX, double mouseY) {
            int cols = columns();
            int scroll = (int) scrollAmount();
            int localX = (int) (mouseX - getX() - padding);
            int localY = (int) (mouseY - getY() - padding + scroll);
            if (localX < 0 || localY < 0) {
                return -1;
            }
            int col = localX / cellSize;
            int row = localY / cellSize;
            if (col >= cols) {
                return -1;
            }
            int index = row * cols + col;
            return index;
        }
    }

    private static final class MaterialOption {
        private final BlockState state;
        private final String blockId;
        private final String name;
        private final String nameLower;
        private final ItemStack icon;

        private MaterialOption(BlockState state, String blockId, String name, ItemStack icon) {
            this.state = state;
            this.blockId = blockId;
            this.name = name;
            this.nameLower = name.toLowerCase();
            this.icon = icon;
        }
    }
}
