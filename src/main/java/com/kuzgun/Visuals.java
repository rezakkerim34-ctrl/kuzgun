package com.kuzgun;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** StorageESP, PlayerESP, HoleESP, BaseFinder ve HUD. */
final class Visuals {

    private static final Minecraft mc = Minecraft.getInstance();
    private static final int SCAN_INTERVAL = 20; // tick
    private static final int HOLE_RANGE = 8;
    private static final int MAX_BOXES = 2000;

    private record Box(AABB area, int color) {}

    private final List<Box> storage = new ArrayList<>();
    private final List<Box> holes = new ArrayList<>();
    private final Set<ChunkPos> reported = new HashSet<>();
    private int timer;

    void clear() {
        storage.clear();
        holes.clear();
        reported.clear();
        timer = 0;
    }

    void refresh(Feature changed) {
        if (changed == Feature.BASE_FINDER) reported.clear();
        timer = 0;
    }

    void tick() {
        if (timer-- <= 0) {
            timer = SCAN_INTERVAL;
            scanStorage();
            scanHoles();
        }
        draw();
    }

    private void scanStorage() {
        storage.clear();
        boolean esp = Feature.STORAGE_ESP.enabled;
        boolean finder = Feature.BASE_FINDER.enabled;
        if (!esp && !finder) return;

        int radius = mc.options.getEffectiveRenderDistance();
        ChunkPos center = mc.player.chunkPosition();
        for (int x = center.x - radius; x <= center.x + radius; x++) {
            for (int z = center.z - radius; z <= center.z + radius; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                int score = 0;
                int containers = 0;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    int color;
                    int weight;
                    if (entity instanceof ShulkerBoxBlockEntity) { color = 0xFFFF55FF; weight = 6; }
                    else if (entity instanceof EnderChestBlockEntity) { color = 0xFF8000FF; weight = 3; }
                    else if (entity instanceof ChestBlockEntity) { color = 0xFFFFAA00; weight = 1; }
                    else if (entity instanceof BarrelBlockEntity) { color = 0xFFAA6633; weight = 1; }
                    else if (entity instanceof HopperBlockEntity) { color = 0xFFAAAAAA; weight = 2; }
                    else continue;
                    score += weight;
                    containers++;
                    if (esp && storage.size() < MAX_BOXES) {
                        storage.add(new Box(new AABB(entity.getBlockPos()), color));
                    }
                }
                // Koy, trial chamber gibi dogal yapilar yanlis alarm verebilir
                if (finder && score >= Config.baseThreshold && reported.add(new ChunkPos(x, z))) {
                    Kuzgun.say("Olasi base: X=" + ((x << 4) + 8) + " Z=" + ((z << 4) + 8)
                            + " (" + containers + " depo, puan " + score + ")", false);
                }
            }
        }
    }

    private void scanHoles() {
        holes.clear();
        if (!Feature.HOLE_ESP.enabled) return;
        BlockPos center = mc.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-HOLE_RANGE, -4, -HOLE_RANGE),
                center.offset(HOLE_RANGE, 4, HOLE_RANGE))) {
            if (!mc.level.isEmptyBlock(pos) || !mc.level.isEmptyBlock(pos.above())) continue;
            boolean safe = true;
            boolean allBedrock = true;
            for (Direction direction : Direction.values()) {
                if (direction == Direction.UP) continue;
                BlockState state = mc.level.getBlockState(pos.relative(direction));
                if (state.is(Blocks.OBSIDIAN)) {
                    allBedrock = false;
                } else if (!state.is(Blocks.BEDROCK)) {
                    safe = false;
                    break;
                }
            }
            // yesil = tam bedrock, kirmizi = obsidyenli
            if (safe) {
                holes.add(new Box(new AABB(pos.getX(), pos.getY(), pos.getZ(),
                        pos.getX() + 1, pos.getY() + 0.1, pos.getZ() + 1),
                        allBedrock ? 0xFF55FF55 : 0xFFFF5555));
            }
        }
    }

    private void draw() {
        if (!Feature.STORAGE_ESP.enabled && !Feature.HOLE_ESP.enabled && !Feature.PLAYER_ESP.enabled) return;
        // setAlwaysOnTop = duvar arkasindan gorunur
        try (var scope = mc.collectPerTickGizmos()) {
            for (Box box : storage) {
                Gizmos.cuboid(box.area(), GizmoStyle.stroked(box.color())).setAlwaysOnTop();
            }
            for (Box box : holes) {
                Gizmos.cuboid(box.area(), GizmoStyle.stroked(box.color())).setAlwaysOnTop();
            }
            if (Feature.PLAYER_ESP.enabled) {
                for (Player player : mc.level.players()) {
                    if (player == mc.player || !player.isAlive() || player.isSpectator()) continue;
                    Gizmos.cuboid(player.getBoundingBox(), GizmoStyle.stroked(0xFFFFFF55)).setAlwaysOnTop();
                }
            }
        }
    }

    void renderHud(GuiGraphics graphics) {
        if (!Feature.HUD.enabled || mc.player == null || mc.options.hideGui) return;
        BlockPos pos = mc.player.blockPosition();
        int totems = mc.player.getInventory().countItem(Items.TOTEM_OF_UNDYING);
        graphics.drawString(mc.font, "Kuzgun", 4, 4, 0xFFFF55FF);
        graphics.drawString(mc.font, "XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ(), 4, 16, 0xFFFFFFFF);
        graphics.drawString(mc.font, "Totem: " + totems, 4, 28, 0xFFFFFFFF);
        int y = 44;
        for (Feature feature : Feature.values()) {
            if (!feature.enabled || feature == Feature.HUD) continue;
            graphics.drawString(mc.font, feature.title, 4, y, 0xFF55FF55);
            y += 11;
        }
    }
}
