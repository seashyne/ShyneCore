package seashyne.shynecore.client.ui;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import seashyne.shynecore.client.avatar.AvatarAction;
import seashyne.shynecore.client.avatar.AvatarRuntime;
import seashyne.shynecore.client.avatar.AvatarState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AvatarActionWheelScreen extends Screen {
    private final Screen parent;
    private final int pageIndex;

    public AvatarActionWheelScreen() {
        this(null, 0);
    }

    public AvatarActionWheelScreen(Screen parent) {
        this(parent, 0);
    }

    private AvatarActionWheelScreen(Screen parent, int pageIndex) {
        super(Component.literal("Avatar Actions"));
        this.parent = parent;
        this.pageIndex = Math.max(0, pageIndex);
    }

    @Override
    protected void init() {
        AvatarState state = AvatarRuntime.active();
        int panelWidth = Math.min(360, this.width - 24);
        int x = (this.width - panelWidth) / 2;
        int y = Math.max(28, this.height / 2 - 82);

        if (state == null) {
            Button empty = Button.builder(Component.literal("No active avatar"), ignored -> {})
                .bounds(x, y, panelWidth, 20).build();
            empty.active = false;
            addRenderableWidget(empty);
            addRenderableWidget(Button.builder(Component.literal("Close"), btn -> onClose())
                .bounds(x, y + 28, panelWidth, 20).build());
            return;
        }

        List<Map.Entry<String, List<AvatarAction>>> pages = new ArrayList<>(state.actionsByPage().entrySet());
        if (pages.isEmpty()) {
            pages.add(Map.entry("Actions", List.of()));
        }
        int currentPage = Math.min(pageIndex, pages.size() - 1);
        Map.Entry<String, List<AvatarAction>> page = pages.get(currentPage);

        Button heading = Button.builder(Component.literal(state.avatarId() + "  •  " + page.getKey()), ignored -> {})
            .bounds(x, y, panelWidth, 20).build();
        heading.active = false;
        addRenderableWidget(heading);

        List<AvatarAction> actions = page.getValue().stream().limit(8).toList();
        for (int i = 0; i < actions.size(); i++) {
            AvatarAction action = actions.get(i);
            int column = i % 2;
            int row = i / 2;
            int buttonWidth = panelWidth / 2 - 2;
            int buttonX = x + column * (buttonWidth + 4);
            addRenderableWidget(Button.builder(Component.literal(action.title()), btn -> runAction(action))
                .bounds(buttonX, y + 26 + row * 24, buttonWidth, 20).build());
        }

        int footerY = y + 126;
        Button previous = Button.builder(Component.literal("‹"), btn -> openPage(currentPage - 1))
            .bounds(x, footerY, 40, 20).build();
        previous.active = currentPage > 0;
        addRenderableWidget(previous);

        addRenderableWidget(Button.builder(Component.literal("Close"), btn -> onClose())
            .bounds(x + 44, footerY, panelWidth - 88, 20).build());

        Button next = Button.builder(Component.literal("›"), btn -> openPage(currentPage + 1))
            .bounds(x + panelWidth - 40, footerY, 40, 20).build();
        next.active = currentPage + 1 < pages.size();
        addRenderableWidget(next);
    }

    private void runAction(AvatarAction action) {
        action.callback().run();
        if (action.closeOnUse()) onClose();
    }

    private void openPage(int newPage) {
        if (this.minecraft != null) this.minecraft.setScreen(new AvatarActionWheelScreen(parent, newPage));
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
