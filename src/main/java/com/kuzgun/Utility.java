package com.kuzgun;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Offhand ve Surround. */
final class Utility {

    private static final Minecraft mc = Minecraft.getInstance();

    private BlockPos surroundOrigin;
    private int offhandTimer;

    void offhand() {
        if (offhandTimer > 0) {
            offhandTimer--;
            return;
        }
        // Sandik vb. acikken veya imlecte esya tutarken dokunma
        if (mc.player.containerMenu != mc.player.inventoryMenu
                || !mc.player.containerMenu.getCarried().isEmpty()) return;

        Item wanted = Combat.health(mc.player) <= Config.totemHealth ? Items.TOTEM_OF_UNDYING : configured();
        if (mc.player.getOffhandItem().is(wanted)) return;
        int slot = findInInventory(wanted);
        if (slot == -1 && wanted != Items.TOTEM_OF_UNDYING) { // istenen yoksa totem al
            if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
            slot = findInInventory(Items.TOTEM_OF_UNDYING);
        }
        if (slot == -1) return;
        int menuSlot = slot < 9 ? slot + 36 : slot;
        // 40 = sol el ile yer degistir
        mc.gameMode.handleInventoryMouseClick(
                mc.player.inventoryMenu.containerId, menuSlot, 40, ClickType.SWAP, mc.player);
        offhandTimer = 2;
    }

    private Item configured() {
        return switch (Config.offhandItem) {
            case "gapple" -> Items.GOLDEN_APPLE;
            case "totem" -> Items.TOTEM_OF_UNDYING;
            default -> Items.END_CRYSTAL;
        };
    }

    private int findInInventory(Item item) {
        for (int slot = 0; slot < 36; slot++) {
            if (mc.player.getInventory().getItem(slot).is(item)) return slot;
        }
        return -1;
    }

    void startSurround() {
        if (mc.player != null) surroundOrigin = mc.player.blockPosition();
    }

    void surround() {
        if (!mc.player.blockPosition().equals(surroundOrigin)) { // yerinden ciktin
            Kuzgun.toggle(Feature.SURROUND);
            return;
        }
        if (mc.screen != null || !mc.player.onGround() || mc.player.isUsingItem()) return;
        int slot = Combat.findHotbar(Items.OBSIDIAN);
        if (slot == -1) return;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            // tick basina 1 blok
            if (Combat.place(surroundOrigin.relative(direction), slot, Blocks.OBSIDIAN)) return;
        }
    }
}
