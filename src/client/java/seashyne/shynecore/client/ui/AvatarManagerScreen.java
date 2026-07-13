package seashyne.shynecore.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import seashyne.shynecore.client.avatar.AvatarCatalogEntry;
import seashyne.shynecore.client.avatar.AvatarRuntime;
import seashyne.shynecore.client.avatar.AvatarState;

import java.util.List;

public class AvatarManagerScreen extends Screen {
    private static final int PAGE_SIZE = 5;

    private final Screen parent;
    private final int page;

    public AvatarManagerScreen(Screen parent) {
        this(parent, 0);
    }

    private AvatarManagerScreen(Screen parent, int page) {
        super(Component.literal("Shyne Avatars"));
        this.parent = parent;
        this.page = Math.max(0, page);
    }

    @Override
    protected void init() {
        AvatarRuntime.refreshCatalog();
        List<AvatarCatalogEntry> catalog = AvatarRuntime.catalog();
        AvatarState active = AvatarRuntime.active();
        int totalPages = Math.max(1, (catalog.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int currentPage = Math.min(page, totalPages - 1);
        int panelWidth = Math.min(360, this.width - 24);
        int x = (this.width - panelWidth) / 2;
        int y = Math.max(24, this.height / 2 - 104);

        Button heading = Button.builder(Component.literal(
            catalog.isEmpty() ? "No avatars installed" : "Choose an avatar  •  " + catalog.size() + " available"
        ), ignored -> {}).bounds(x, y, panelWidth, 20).build();
        heading.active = false;
        addRenderableWidget(heading);

        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, catalog.size());
        for (int i = start; i < end; i++) {
            AvatarCatalogEntry entry = catalog.get(i);
            boolean isActive = active != null && active.avatarId().equalsIgnoreCase(entry.id());
            String version = entry.version() == null || entry.version().isBlank() ? "" : "  v" + entry.version();
            String label = (isActive ? "✓ " : "") + entry.name() + version;
            addRenderableWidget(Button.builder(Component.literal(label), btn -> activate(entry))
                .bounds(x, y + 26 + (i - start) * 22, panelWidth, 20).build());
        }

        int controlsY = y + 140;
        if (totalPages > 1) {
            Button previous = Button.builder(Component.literal("‹ Previous"), btn -> openPage(currentPage - 1))
                .bounds(x, controlsY, 86, 20).build();
            previous.active = currentPage > 0;
            addRenderableWidget(previous);

            Button pageLabel = Button.builder(Component.literal("Page " + (currentPage + 1) + " / " + totalPages), ignored -> {})
                .bounds(x + 90, controlsY, panelWidth - 180, 20).build();
            pageLabel.active = false;
            addRenderableWidget(pageLabel);

            Button next = Button.builder(Component.literal("Next ›"), btn -> openPage(currentPage + 1))
                .bounds(x + panelWidth - 86, controlsY, 86, 20).build();
            next.active = currentPage + 1 < totalPages;
            addRenderableWidget(next);
            controlsY += 24;
        }

        Button reload = Button.builder(Component.literal(active == null ? "No active avatar" : "Reload " + active.avatarId()), btn -> {
            AvatarRuntime.reloadActive(Minecraft.getInstance());
            openPage(currentPage);
        }).bounds(x, controlsY, panelWidth / 2 - 2, 20).build();
        reload.active = active != null;
        addRenderableWidget(reload);

        Button mask = Button.builder(maskLabel(active), btn -> {
            AvatarState current = AvatarRuntime.active();
            if (current != null) current.setFirstPersonMasking(!current.firstPersonMasking());
            openPage(currentPage);
        }).bounds(x + panelWidth / 2 + 2, controlsY, panelWidth / 2 - 2, 20).build();
        mask.active = active != null;
        addRenderableWidget(mask);

        Button wheel = Button.builder(Component.literal("Open Action Wheel"), btn -> {
            if (this.minecraft != null) this.minecraft.setScreen(new AvatarActionWheelScreen(this));
        }).bounds(x, controlsY + 24, panelWidth / 2 - 2, 20).build();
        wheel.active = active != null && !active.actions().isEmpty();
        addRenderableWidget(wheel);

        addRenderableWidget(Button.builder(Component.literal("Back"), btn -> onClose())
            .bounds(x + panelWidth / 2 + 2, controlsY + 24, panelWidth / 2 - 2, 20).build());
    }

    private Component maskLabel(AvatarState active) {
        return Component.literal("First-person mask: " + (active != null && active.firstPersonMasking() ? "ON" : "OFF"));
    }

    private void activate(AvatarCatalogEntry entry) {
        AvatarRuntime.activateAvatar(entry.id(), Minecraft.getInstance());
        openPage(page);
    }

    private void openPage(int newPage) {
        if (this.minecraft != null) this.minecraft.setScreen(new AvatarManagerScreen(parent, newPage));
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }
}
