package com.kuzgun;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Anchor koy -> glowstone doldur -> patlat. Nether'da anchor patlamaz. */
final class AnchorAura {

    private static final Minecraft mc = Minecraft.getInstance();
    private static final float POWER = 5.0f;

    private int timer;

    void tick(Player target) {
        if (timer > 0) {
            timer--;
            return;
        }
        if (mc.level.dimension() == Level.NETHER || mc.player.isShiftKeyDown()) return;
        if (mc.player.getOffhandItem().is(Items.GLOWSTONE)) return;
        if (!useExisting(target)) placeNew(target);
    }

    private float score(Player target, BlockPos pos) {
        return Combat.score(target, Vec3.atCenterOf(pos), POWER, pos,
                Config.anchorMinDamage, Config.anchorMaxSelfDamage);
    }

    /** Uygun bir anchor varsa doldurur veya patlatir. */
    private boolean useExisting(Player target) {
        BlockPos best = null;
        float bestScore = 0;
        BlockPos center = mc.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -5, -5), center.offset(5, 5, 5))) {
            if (!mc.level.getBlockState(pos).is(Blocks.RESPAWN_ANCHOR)) continue;
            if (!mc.player.isWithinBlockInteractionRange(pos, 0.0)) continue;
            BlockPos fixed = pos.immutable();
            float score = score(target, fixed);
            if (score > bestScore) {
                bestScore = score;
                best = fixed;
            }
        }
        if (best == null) return false;

        BlockState state = mc.level.getBlockState(best);
        int slot;
        if (state.getValue(RespawnAnchorBlock.CHARGE) == 0) {
            slot = Combat.findHotbar(Items.GLOWSTONE);
        } else {
            slot = detonateSlot();
        }
        if (slot != -1 && Combat.useOnBlock(slot, best, Direction.UP)) timer = Config.anchorDelay;
        return true;
    }

    private int detonateSlot() {
        int anchor = Combat.findHotbar(Items.RESPAWN_ANCHOR);
        if (anchor != -1) return anchor;
        for (int slot = 0; slot < 9; slot++) {
            if (!mc.player.getInventory().getItem(slot).is(Items.GLOWSTONE)) return slot;
        }
        return -1;
    }

    private void placeNew(Player target) {
        int anchor = Combat.findHotbar(Items.RESPAWN_ANCHOR);
        if (anchor == -1 || Combat.findHotbar(Items.GLOWSTONE) == -1) return;

        BlockPos best = null;
        float bestScore = 0;
        BlockPos center = target.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -2, -3), center.offset(3, 3, 3))) {
            BlockPos fixed = pos.immutable();
            if (!Combat.canPlace(fixed, Blocks.RESPAWN_ANCHOR)) continue;
            if (!mc.player.isWithinBlockInteractionRange(fixed, 0.0)) continue;
            float score = score(target, fixed);
            if (score > bestScore) {
                bestScore = score;
                best = fixed;
            }
        }
        if (best != null && Combat.place(best, anchor, Blocks.RESPAWN_ANCHOR)) timer = Config.anchorDelay;
    }
}
