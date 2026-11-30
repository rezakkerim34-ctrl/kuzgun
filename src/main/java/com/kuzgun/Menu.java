package com.kuzgun;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Sag Shift ile acilan menu. */
final class Menu extends Screen {

    Menu() {
        super(Component.literal("Kuzgun"));
    }

    @Override
    protected void init() {
        Feature[] features = Feature.values();
        int top = this.height / 2 - 60;
        for (int i = 0; i < features.length; i++) {
            Feature feature = features[i];
            int x = this.width / 2 - 124 + (i % 2) * 128;
            int y = top + (i / 2) * 24;
            this.addRenderableWidget(Button.builder(label(feature), button -> {
                Kuzgun.toggle(feature);
                button.setMessage(label(feature));
            }).bounds(x, y, 120, 20).build());
        }
    }

    private static Component label(Feature feature) {
        return Component.literal(feature.title + ": " + (feature.enabled ? "ACIK" : "KAPALI"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
