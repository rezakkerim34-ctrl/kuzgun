package com.kuzgun;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class CrystalAura {

    private static final Minecraft mc = Minecraft.getInstance();
    private static final float POWER = 6.0f;

    private int placeTimer;
    private int breakTimer;

    void tick(Player target) {
        if (placeTimer > 0) placeTimer--;
        if (breakTimer > 0) breakTimer--;
        if (breakTimer == 0 && breakBest(target)) breakTimer = Config.crystalBreakDelay + 1;
        if (placeTimer == 0 && placeBest(target)) placeTimer = Config.crystalPlaceDelay + 1;
    }

    private float score(Player target, Vec3 center) {
        return Combat.score(target, center, POWER, null,
                Config.crystalMinDamage, Config.crystalMaxSelfDamage);
    }

    private boolean breakBest(Player target) {
        EndCrystal best = null;
        float bestScore = 0;
        for (EndCrystal crystal : mc.level.getEntitiesOfClass(
                EndCrystal.class, mc.player.getBoundingBox().inflate(8.0))) {
            if (!mc.player.isWithinEntityInteractionRange(crystal.getBoundingBox(), 0.0)) continue;
            float score = score(target, crystal.position());
            if (score > bestScore) {
                bestScore = score;
                best = crystal;
            }
        }
        if (best == null) return false;
        mc.gameMode.attack(mc.player, best);
        mc.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    private boolean placeBest(Player target) {
        boolean offhand = mc.player.getOffhandItem().is(Items.END_CRYSTAL);
        boolean mainHand = mc.player.getMainHandItem().is(Items.END_CRYSTAL);
        int slot = Combat.findHotbar(Items.END_CRYSTAL);
        if (!offhand && !mainHand && (!Config.crystalAutoSwitch || slot == -1)) return false;

        BlockPos best = null;
        float bestScore = 0;
        BlockPos center = mc.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -5, -5), center.offset(5, 5, 5))) {
            BlockState state = mc.level.getBlockState(pos);
            if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK)) continue;
            if (!mc.player.isWithinBlockInteractionRange(pos, 0.0)) continue;

            BlockPos above = pos.above();
            if (!mc.level.isEmptyBlock(above)) continue;
            AABB space = new AABB(above.getX(), above.getY(), above.getZ(),
                    above.getX() + 1, above.getY() + 2, above.getZ() + 1);
            if (!mc.level.getEntities((Entity) null, space).isEmpty()) continue;

            float score = score(target, new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5));
            if (score > bestScore) {
                bestScore = score;
                best = pos.immutable();
            }
        }
        if (best == null) return false;

        if (!offhand) {
            int use = mainHand ? mc.player.getInventory().getSelectedSlot() : slot;
            return Combat.useOnBlock(use, best, Direction.UP);
        }
        Vec3 point = new Vec3(best.getX() + 0.5, best.getY() + 1.0, best.getZ() + 0.5);
        InteractionResult result = mc.gameMode.useItemOn(mc.player, InteractionHand.OFF_HAND,
                new BlockHitResult(point, Direction.UP, best, false));
        if (result.consumesAction()) mc.player.swing(InteractionHand.OFF_HAND);
        return result.consumesAction();
    }
}
