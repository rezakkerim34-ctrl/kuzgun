package com.kuzgun;

// Kuzgun - Fabric 1.21.11, Mojang mappings
// Tek oyunculu, kendi sunucun veya hileye izin veren sunucular icin.

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

public class Kuzgun implements ClientModInitializer {

    private static final Visuals VISUALS = new Visuals();
    private static final Utility UTILITY = new Utility();

    private final CrystalAura crystalAura = new CrystalAura();
    private final AnchorAura anchorAura = new AnchorAura();
    private KeyMapping menuKey;
    private ClientLevel lastLevel;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("kuzgun", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Kuzgun Menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        for (Feature feature : Feature.values()) {
            feature.binding = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                    "Kuzgun " + feature.title, InputConstants.Type.KEYSYM, feature.defaultKey, category));
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("kuzgun", "hud"),
                (graphics, delta) -> VISUALS.renderHud(graphics));
    }

    static void toggle(Feature feature) {
        feature.enabled = !feature.enabled;
        Config.load(); // ac/kapat yapinca config yeniden okunur
        if (feature == Feature.SURROUND && feature.enabled) UTILITY.startSurround();
        VISUALS.refresh(feature);
        say(feature.title + ": " + (feature.enabled ? "ACIK" : "KAPALI"), true);
    }

    static void say(String text, boolean actionBar) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("[Kuzgun] " + text), actionBar);
        }
    }

    private void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            Feature.CRYSTAL.enabled = false;
            Feature.ANCHOR.enabled = false;
            Feature.SURROUND.enabled = false;
            lastLevel = null;
            VISUALS.clear();
            return;
        }
        if (mc.level != lastLevel) { // dunya / boyut degisti
            lastLevel = mc.level;
            VISUALS.clear();
        }
        while (menuKey.consumeClick()) mc.setScreen(new Menu());
        for (Feature feature : Feature.values()) {
            while (feature.binding.consumeClick()) toggle(feature);
        }
        VISUALS.tick();

        if (!mc.player.isAlive() || mc.player.isSpectator()) {
            Feature.SURROUND.enabled = false;
            return;
        }
        if (Feature.OFFHAND.enabled) UTILITY.offhand();
        if (Feature.SURROUND.enabled) UTILITY.surround();

        // Menu acikken veya yemek yerken savas ozellikleri durur
        if (mc.screen != null || mc.player.isUsingItem()) return;
        if (!Feature.CRYSTAL.enabled && !Feature.ANCHOR.enabled) return;
        Player target = Combat.findTarget();
        if (target == null) return;
        if (Feature.CRYSTAL.enabled) crystalAura.tick(target);
        if (Feature.ANCHOR.enabled) anchorAura.tick(target);
    }
}
