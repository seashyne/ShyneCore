package seashyne.shynecore.client.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import seashyne.shynecore.client.config.ShyneClientSettings;

import java.util.List;
import java.util.function.BooleanSupplier;

public class ShyneSettingsScreen extends Screen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("shyne-core", "textures/gui/shyne_core_logo.png");
    private static final int NAV_WIDTH = 104;
    private static final int CONTENT_WIDTH = 300;
    private static final int GAP = 8;
    private static final int PANEL_HEIGHT = 230;

    private final Screen parent;
    private Category category = Category.INTERFACE;
    private int panelX;
    private int panelY;

    public ShyneSettingsScreen(Screen parent) {
        super(Component.translatable("screen.shyne_core.settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(NAV_WIDTH + GAP + CONTENT_WIDTH, this.width - 24);
        panelX = (this.width - panelWidth) / 2;
        panelY = Math.max(18, (this.height - PANEL_HEIGHT) / 2);

        int navWidth = Math.min(NAV_WIDTH, Math.max(82, panelWidth / 4));
        int contentX = panelX + navWidth + GAP;
        int contentWidth = panelWidth - navWidth - GAP;

        int navY = panelY + 57;
        addCategoryButton(Category.INTERFACE, panelX + 8, navY, navWidth - 16);
        addCategoryButton(Category.VISUALS, panelX + 8, navY + 24, navWidth - 16);
        addCategoryButton(Category.ADVANCED, panelX + 8, navY + 48, navWidth - 16);

        List<Setting> settings = settingsFor(category);
        int rowY = panelY + 57;
        for (int i = 0; i < settings.size(); i++) {
            Setting setting = settings.get(i);
            int y = rowY + i * 36;
            addToggle(setting, contentX + contentWidth - 62, y + 6, 54);
        }

        int footerY = panelY + PANEL_HEIGHT - 28;
        addRenderableWidget(Button.builder(Component.translatable("screen.shyne_core.avatars"), btn -> {
            if (this.minecraft != null) this.minecraft.setScreen(new AvatarManagerScreen(this));
        }).tooltip(Tooltip.create(Component.translatable("screen.shyne_core.avatars.tooltip")))
            .bounds(panelX + 8, footerY, 108, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.shyne_core.reset"), btn -> {
            ShyneClientSettings.resetDefaults();
            rebuildWidgets();
        }).tooltip(Tooltip.create(Component.translatable("screen.shyne_core.reset.tooltip")))
            .bounds(panelX + panelWidth - 174, footerY, 76, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), btn -> onClose())
            .bounds(panelX + panelWidth - 94, footerY, 86, 20).build());
    }

    private void addCategoryButton(Category value, int x, int y, int width) {
        Component label = Component.translatable(value.translationKey)
            .withStyle(value == category ? ChatFormatting.AQUA : ChatFormatting.WHITE);
        Button button = Button.builder(label, btn -> {
            category = value;
            rebuildWidgets();
        }).bounds(x, y, width, 20).build();
        button.active = value != category;
        addRenderableWidget(button);
    }

    private void addToggle(Setting setting, int x, int y, int width) {
        boolean enabled = setting.getter.getAsBoolean();
        Button button = Button.builder(toggleLabel(enabled), btn -> {
            boolean next = !setting.getter.getAsBoolean();
            setting.setter.set(next);
            ShyneClientSettings.save();
            btn.setMessage(toggleLabel(next));
        }).tooltip(Tooltip.create(Component.translatable(setting.descriptionKey)))
            .bounds(x, y, width, 20).build();
        addRenderableWidget(button);
    }

    private Component toggleLabel(boolean value) {
        return Component.literal(value ? "ON" : "OFF")
            .withStyle(value ? ChatFormatting.AQUA : ChatFormatting.GRAY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int panelWidth = Math.min(NAV_WIDTH + GAP + CONTENT_WIDTH, this.width - 24);
        int navWidth = Math.min(NAV_WIDTH, Math.max(82, panelWidth / 4));
        int contentX = panelX + navWidth + GAP;
        int contentWidth = panelWidth - navWidth - GAP;

        graphics.fill(0, 0, this.width, this.height, 0x88030918);
        graphics.fillGradient(panelX, panelY, panelX + panelWidth, panelY + PANEL_HEIGHT, 0xF20A1630, 0xF2071026);
        graphics.outline(panelX, panelY, panelWidth, PANEL_HEIGHT, 0xFF22D7E8);
        graphics.fill(panelX + navWidth, panelY + 48, panelX + navWidth + 1, panelY + PANEL_HEIGHT - 36, 0x5532D8EA);

        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO, panelX + 9, panelY + 8, 0, 0, 32, 32, 1280, 1280);
        graphics.text(this.font, Component.translatable("screen.shyne_core.title").withStyle(ChatFormatting.AQUA), panelX + 48, panelY + 9, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.translatable("screen.shyne_core.subtitle"), panelX + 48, panelY + 24, 0xFF91A7C6, false);
        graphics.fill(panelX + 8, panelY + 46, panelX + panelWidth - 8, panelY + 47, 0x6632D8EA);

        graphics.text(this.font, Component.translatable(category.translationKey).withStyle(ChatFormatting.AQUA), contentX + 6, panelY + 48, 0xFFFFFFFF, false);
        List<Setting> settings = settingsFor(category);
        for (int i = 0; i < settings.size(); i++) {
            Setting setting = settings.get(i);
            int y = panelY + 57 + i * 36;
            if (i % 2 == 0) graphics.fill(contentX, y, contentX + contentWidth, y + 32, 0x2419BFD1);
            graphics.text(this.font, Component.translatable(setting.nameKey), contentX + 7, y + 5, 0xFFF3F7FF, false);
            graphics.text(this.font, Component.translatable(setting.descriptionKey), contentX + 7, y + 18, 0xFF8195B4, false);
        }

        graphics.text(this.font, Component.translatable("screen.shyne_core.saved_hint"), panelX + 123, panelY + PANEL_HEIGHT - 21, 0xFF7188A8, false);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private List<Setting> settingsFor(Category value) {
        return switch (value) {
            case INTERFACE -> List.of(
                new Setting("setting.shyne_core.hud", "setting.shyne_core.hud.desc", () -> ShyneClientSettings.hudEnabled, v -> ShyneClientSettings.hudEnabled = v),
                new Setting("setting.shyne_core.compact_hud", "setting.shyne_core.compact_hud.desc", () -> ShyneClientSettings.hudCompact, v -> ShyneClientSettings.hudCompact = v),
                new Setting("setting.shyne_core.profile", "setting.shyne_core.profile.desc", () -> ShyneClientSettings.hudShowProfile, v -> ShyneClientSettings.hudShowProfile = v),
                new Setting("setting.shyne_core.skill_bar", "setting.shyne_core.skill_bar.desc", () -> ShyneClientSettings.hudShowSkillBar, v -> ShyneClientSettings.hudShowSkillBar = v)
            );
            case VISUALS -> List.of(
                new Setting("setting.shyne_core.avatar_models", "setting.shyne_core.avatar_models.desc", () -> ShyneClientSettings.renderAttachments, v -> ShyneClientSettings.renderAttachments = v),
                new Setting("setting.shyne_core.effects", "setting.shyne_core.effects.desc", () -> ShyneClientSettings.autoPlayVisuals, v -> ShyneClientSettings.autoPlayVisuals = v),
                new Setting("setting.shyne_core.hints", "setting.shyne_core.hints.desc", () -> ShyneClientSettings.renderUiHints, v -> ShyneClientSettings.renderUiHints = v)
            );
            case ADVANCED -> List.of(
                new Setting("setting.shyne_core.debug", "setting.shyne_core.debug.desc", () -> ShyneClientSettings.renderDebugLines, v -> ShyneClientSettings.renderDebugLines = v)
            );
        };
    }

    @Override
    public void onClose() {
        ShyneClientSettings.save();
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private enum Category {
        INTERFACE("screen.shyne_core.category.interface"),
        VISUALS("screen.shyne_core.category.visuals"),
        ADVANCED("screen.shyne_core.category.advanced");

        private final String translationKey;

        Category(String translationKey) {
            this.translationKey = translationKey;
        }
    }

    private record Setting(String nameKey, String descriptionKey, BooleanSupplier getter, BooleanSetter setter) {}

    @FunctionalInterface
    private interface BooleanSetter {
        void set(boolean value);
    }
}
