package seashyne.shynecore.client;

import net.fabricmc.api.ClientModInitializer;
import seashyne.shynecore.ShyneCore;
import seashyne.shynecore.client.avatar.AvatarRuntime;
import seashyne.shynecore.client.config.ShyneClientSettings;
import seashyne.shynecore.client.network.ShyneClientNetworking;
import seashyne.shynecore.client.render.BbModelEntityRenderer;
import seashyne.shynecore.client.ui.ShyneHudRenderer;
import seashyne.shynecore.client.ui.ShyneKeybinds;
import seashyne.shynecore.client.ui.ShynePauseMenu;

public class ShyneCoreClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ShyneClientSettings.load();
        ShyneClientNetworking.init();
        AvatarRuntime.init();
        BbModelEntityRenderer.init();
        ShyneKeybinds.init();
        ShynePauseMenu.init();
        ShyneHudRenderer.init();
        ShyneCore.LOGGER.info("[ShyneCore] Client initialized with renderer + animation sync + hud + keybinds + avatar runtime.");
    }
}
