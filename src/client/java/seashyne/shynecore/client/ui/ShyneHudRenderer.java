package seashyne.shynecore.client.ui;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import seashyne.shynecore.ShyneCore;
import seashyne.shynecore.client.avatar.AvatarRuntime;
import seashyne.shynecore.client.config.ShyneClientSettings;
import seashyne.shynecore.client.state.ClientAnimationState;
import seashyne.shynecore.power.PowerState;
import seashyne.shynecore.profile.PlayerProfile;
import seashyne.shynecore.skill.SkillDefinition;

import java.util.List;
import java.util.Map;

public final class ShyneHudRenderer {
    private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath(ShyneCore.MOD_ID, "combat_hud");
    private static final List<String> SLOTS = List.of("primary", "secondary", "utility", "ultimate");

    private ShyneHudRenderer() {}

    public static void init() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, HUD_ID, ShyneHudRenderer::extract);
    }

    private static void extract(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        if (!ShyneClientSettings.hudEnabled) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        PowerState power = ClientAnimationState.getPowerState(client.player.getUUID());
        PlayerProfile profile = ClientAnimationState.getProfile(client.player.getUUID());

        if (ShyneClientSettings.hudCompact) {
            drawCompact(graphics, client, power, profile, width, height);
            return;
        }

        if (ShyneClientSettings.hudShowProfile) {
            String avatar = AvatarRuntime.active() == null ? "Vanilla" : AvatarRuntime.active().avatarId();
            String profileText = profile == null
                ? avatar
                : "Lv." + profile.level() + "  " + safe(profile.playerClass(), avatar);
            int boxWidth = Math.max(84, client.font.width(profileText) + 12);
            graphics.fill(6, height - 58, 6 + boxWidth, height - 38, 0xA6101826);
            graphics.outline(6, height - 58, boxWidth, 20, 0xCC45B8FF);
            graphics.text(client.font, profileText, 12, height - 52, 0xFFF2F7FF);
        }

        drawMana(graphics, client, power, width, height - 53, 146);
        if (ShyneClientSettings.hudShowSkillBar) drawSkillBar(graphics, client, profile, width, height - 78);
    }

    private static void drawCompact(
        GuiGraphicsExtractor graphics,
        Minecraft client,
        PowerState power,
        PlayerProfile profile,
        int width,
        int height
    ) {
        String level = profile == null ? "" : "Lv." + profile.level() + "  ";
        String mana = power == null ? "Mana --" : "Mana " + Math.round(power.mana()) + "/" + Math.round(power.maxMana());
        String text = level + mana;
        int boxWidth = client.font.width(text) + 12;
        int x = (width - boxWidth) / 2;
        graphics.fill(x, height - 48, x + boxWidth, height - 32, 0xA6101826);
        graphics.text(client.font, text, x + 6, height - 44, 0xFFB8E7FF);
    }

    private static void drawMana(GuiGraphicsExtractor graphics, Minecraft client, PowerState power, int width, int y, int barWidth) {
        double mana = power == null ? 0 : power.mana();
        double maxMana = power == null ? 0 : power.maxMana();
        float ratio = maxMana <= 0 ? 0 : (float) Math.max(0, Math.min(1, mana / maxMana));
        int x = (width - barWidth) / 2;
        graphics.fill(x, y, x + barWidth, y + 9, 0xC0101826);
        graphics.fill(x + 1, y + 1, x + 1 + Math.round((barWidth - 2) * ratio), y + 8, 0xFF278DDE);
        graphics.outline(x, y, barWidth, 9, 0xCC9EDCFF);
        String label = maxMana <= 0 ? "Mana --" : Math.round(mana) + " / " + Math.round(maxMana);
        graphics.centeredText(client.font, label, width / 2, y - 2, 0xFFFFFFFF);
    }

    private static void drawSkillBar(GuiGraphicsExtractor graphics, Minecraft client, PlayerProfile profile, int width, int y) {
        Map<String, String> equipped = profile == null || profile.equippedSkills() == null ? Map.of() : profile.equippedSkills();
        int slotWidth = 66;
        int gap = 3;
        int total = slotWidth * SLOTS.size() + gap * (SLOTS.size() - 1);
        int startX = (width - total) / 2;
        String[] keys = {"Z", "X", "C", "V"};

        for (int i = 0; i < SLOTS.size(); i++) {
            String slot = SLOTS.get(i);
            String skillId = findEquipped(equipped, slot);
            SkillDefinition skill = skillId == null ? null : ClientAnimationState.getSkill(skillId);
            String name = skill == null ? (skillId == null ? "Empty" : skillId) : skill.displayName();
            if (name.length() > 9) name = name.substring(0, 8) + "…";
            int x = startX + i * (slotWidth + gap);
            graphics.fill(x, y, x + slotWidth, y + 20, 0xB0121B2B);
            graphics.outline(x, y, slotWidth, 20, skill == null ? 0x885D6A7A : 0xCC54C7FF);
            graphics.text(client.font, keys[i], x + 4, y + 6, 0xFFFFD36A);
            graphics.text(client.font, name, x + 17, y + 6, 0xFFF2F7FF);
        }
    }

    private static String findEquipped(Map<String, String> equipped, String slot) {
        for (Map.Entry<String, String> entry : equipped.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(slot)) return entry.getValue();
        }
        return null;
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
