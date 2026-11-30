package com.kuzgun;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.Locale;

/** Ortak yardimcilar: hedef, hasar hesabi, blok koyma. */
final class Combat {

    private static final Minecraft mc = Minecraft.getInstance();
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static Player findTarget() {
        Player best = null;
        double bestDistance = Config.targetRange;
        for (Player player : mc.level.players()) {
            if (player == mc.player || !player.isAlive() || player.isCreative() || player.isSpectator()) continue;
            if (Config.FRIENDS.contains(player.getScoreboardName().toLowerCase(Locale.ROOT))) continue;
            double distance = mc.player.distanceTo(player);
            if (distance <= bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    static float health(Player player) {
        return player.getHealth() + player.getAbsorptionAmount();
    }

    /** 0 = kullanma. Buyuk skor = daha iyi pozisyon. removed = patlamadan once yok olacak blok. */
    static float score(Player target, Vec3 center, float power, BlockPos removed,
                       float minDamage, float maxSelfDamage) {
        float self = damage(mc.player, center, power, removed);
        if (self > maxSelfDamage || health(mc.player) - self < Config.minHealthLeft) return 0;

        float dealt = damage(target, center, power, removed);
        float targetHealth = health(target);
        boolean lethal = dealt >= targetHealth;
        float minimum = targetHealth <= Config.faceplaceHealth ? Config.faceplaceMinDamage : minDamage;
        if (!lethal && (dealt < minimum || dealt <= self)) return 0;

        return Math.max(0.01f, dealt - self * 0.5f) + (lethal ? 100f : 0f);
    }

    /** Patlama hasari tahmini (kristal gucu 6, anchor gucu 5). */
    private static float damage(Player player, Vec3 center, float power, BlockPos removed) {
        double diameter = power * 2.0;
        double distance = Math.sqrt(player.distanceToSqr(center)) / diameter;
        if (distance > 1.0) return 0;

        double impact = (1.0 - distance) * exposure(player, center, removed);
        float damage = (float) ((impact * impact + impact) / 2.0 * 7.0 * diameter + 1.0);

        Difficulty difficulty = mc.level.getDifficulty();
        if (difficulty == Difficulty.PEACEFUL) return 0;
        if (difficulty == Difficulty.EASY) damage = Math.min(damage / 2f + 1f, damage);
        if (difficulty == Difficulty.HARD) damage *= 1.5f;

        DamageSource source = mc.level.damageSources().explosion(null, null);
        damage = CombatRules.getDamageAfterAbsorb(player, damage, source,
                player.getArmorValue(), (float) player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));

        var resistance = player.getEffect(MobEffects.RESISTANCE);
        if (resistance != null) {
            damage = Math.max(damage * (25 - (resistance.getAmplifier() + 1) * 5) / 25f, 0);
        }

        int protection = 0;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack armor = player.getItemBySlot(slot);
            ItemEnchantments enchantments =
                    armor.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                if (entry.getKey().is(Enchantments.PROTECTION)) protection += entry.getIntValue();
                if (entry.getKey().is(Enchantments.BLAST_PROTECTION)) protection += 2 * entry.getIntValue();
            }
        }
        return CombatRules.getDamageAfterMagicAbsorb(damage, protection);
    }

    /** Oyuncunun patlamayi ne kadar gordugu (0..1). */
    private static float exposure(Player player, Vec3 center, BlockPos removed) {
        AABB box = player.getBoundingBox();
        double stepX = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0);
        double stepY = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0);
        double stepZ = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0);
        double offsetX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0;
        double offsetZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;
        int visible = 0;
        int total = 0;
        for (double x = 0; x <= 1.0; x += stepX) {
            for (double y = 0; y <= 1.0; y += stepY) {
                for (double z = 0; z <= 1.0; z += stepZ) {
                    Vec3 from = new Vec3(
                            Mth.lerp(x, box.minX, box.maxX) + offsetX,
                            Mth.lerp(y, box.minY, box.maxY),
                            Mth.lerp(z, box.minZ, box.maxZ) + offsetZ);
                    BlockHitResult hit = mc.level.clip(new ClipContext(
                            from, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                    if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(removed)) visible++;
                    total++;
                }
            }
        }
        return total == 0 ? 0 : (float) visible / total;
    }

    static int findHotbar(Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (mc.player.getInventory().getItem(slot).is(item)) return slot;
        }
        return -1;
    }

    /** Verilen slottaki esyayla bloga sag tiklar, sonra eski slota doner. */
    static boolean useOnBlock(int slot, BlockPos pos, Direction face) {
        Vec3 point = Vec3.atCenterOf(pos).add(
                face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        Inventory inventory = mc.player.getInventory();
        int previous = inventory.getSelectedSlot();
        inventory.setSelectedSlot(slot);
        InteractionResult result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(point, face, pos, false));
        if (result.consumesAction()) mc.player.swing(InteractionHand.MAIN_HAND);
        inventory.setSelectedSlot(previous);
        return result.consumesAction();
    }

    static boolean canPlace(BlockPos pos, Block block) {
        return mc.level.getBlockState(pos).canBeReplaced()
                && mc.level.isUnobstructed(block.defaultBlockState(), pos, CollisionContext.empty())
                && findSupport(pos) != null;
    }

    static boolean place(BlockPos pos, int slot, Block block) {
        if (!canPlace(pos, block)) return false;
        Direction side = findSupport(pos);
        return useOnBlock(slot, pos.relative(side), side.getOpposite());
    }

    private static Direction findSupport(BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos support = pos.relative(side);
            BlockState state = mc.level.getBlockState(support);
            if (state.canBeReplaced() || state.is(Blocks.RESPAWN_ANCHOR)) continue;
            if (mc.level.getBlockEntity(support) != null) continue;
            if (mc.player.isWithinBlockInteractionRange(support, 0.0)) return side;
        }
        return null;
    }
}
