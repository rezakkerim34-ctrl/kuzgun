package com.kuzgun;

import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

enum Feature {
    CRYSTAL("CrystalAura", GLFW.GLFW_KEY_B),
    ANCHOR("AnchorAura", GLFW.GLFW_KEY_K),
    OFFHAND("Offhand", GLFW.GLFW_KEY_R),
    SURROUND("Surround", GLFW.GLFW_KEY_V),
    STORAGE_ESP("StorageESP", GLFW.GLFW_KEY_N),
    PLAYER_ESP("PlayerESP", GLFW.GLFW_KEY_J),
    HOLE_ESP("HoleESP", GLFW.GLFW_KEY_H),
    BASE_FINDER("BaseFinder", GLFW.GLFW_KEY_M),
    HUD("HUD", GLFW.GLFW_KEY_U);

    final String title;
    final int defaultKey;
    boolean enabled;
    KeyMapping binding;

    Feature(String title, int defaultKey) {
        this.title = title;
        this.defaultKey = defaultKey;
    }
}
