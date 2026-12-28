package com.example.litematicaauto;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement.RequiredEnabled;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class AutoMineHandler {
    private static BlockPos currentTarget = null;

    public static void tick(MinecraftClient client, int reach) {
        if (!LitematicaAutoClient.autoMineEnabled) {
            currentTarget = null;
            return;
        }
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();
        if (schematicWorld == null) return;

        if (currentTarget != null) {
            if (!isInsideAnyPlacement(currentTarget)
                || !DataManager.getRenderLayerRange().isPositionWithinRange(currentTarget)) {
                currentTarget = null;
            } else {
                BlockState worldState = client.world.getBlockState(currentTarget);
                BlockState schemState = schematicWorld.getBlockState(currentTarget);
                if (worldState.isAir() || worldState.equals(schemState)) {
                    currentTarget = null;
                }
            }
        }

        if (currentTarget == null) {
            currentTarget = findWrongBlock(client, schematicWorld, reach);
        }

        if (currentTarget != null) {
            selectBestTool(client, client.world.getBlockState(currentTarget));
            client.interactionManager.updateBlockBreakingProgress(currentTarget, Direction.UP);
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }

    private static BlockPos findWrongBlock(MinecraftClient client, WorldSchematic schematicWorld, int reach) {
        BlockPos playerPos = client.player.getBlockPos();
        Vec3d eyePos = client.player.getEyePos();
        double maxDistSq = reach * reach;

        for (int dx = -reach; dx <= reach; dx++) {
            for (int dy = -reach; dy <= reach; dy++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    BlockPos pos = playerPos.add(dx, dy, dz);

                    // Chỉ đào block nằm trong bounding box của schematic
                    if (!isInsideAnyPlacement(pos)) continue;

                    // Chỉ đào trong Layer đang hiển thị
                    if (!DataManager.getRenderLayerRange().isPositionWithinRange(pos)) continue;

                    if (eyePos.squaredDistanceTo(Vec3d.ofCenter(pos)) > maxDistSq) continue;

                    BlockState worldState = client.world.getBlockState(pos);
                    if (worldState.isAir() || worldState.getHardness(client.world, pos) < 0) continue;

                    BlockState schemState = schematicWorld.getBlockState(pos);
                    if (!worldState.equals(schemState)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isInsideAnyPlacement(BlockPos pos) {
        for (SchematicPlacement placement : DataManager.getSchematicPlacementManager().getAllSchematicsPlacements()) {
            if (!placement.isEnabled()) continue;
            for (Box box : placement.getSubRegionBoxes(RequiredEnabled.PLACEMENT_ENABLED).values()) {
                BlockPos p1 = box.getPos1();
                BlockPos p2 = box.getPos2();
                if (p1 == null || p2 == null) continue;

                int minX = Math.min(p1.getX(), p2.getX());
                int minY = Math.min(p1.getY(), p2.getY());
                int minZ = Math.min(p1.getZ(), p2.getZ());
                int maxX = Math.max(p1.getX(), p2.getX());
                int maxY = Math.max(p1.getY(), p2.getY());
                int maxZ = Math.max(p1.getZ(), p2.getZ());

                if (pos.getX() >= minX && pos.getX() <= maxX
                    && pos.getY() >= minY && pos.getY() <= maxY
                    && pos.getZ() >= minZ && pos.getZ() <= maxZ) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void selectBestTool(MinecraftClient client, BlockState state) {
        PlayerInventory inv = client.player.getInventory();
        int bestSlot = inv.getSelectedSlot();
        float bestSpeed = 1.0f;

        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getStack(i);
            float speed = stack.getMiningSpeedMultiplier(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = i;
            }
        }
        inv.setSelectedSlot(bestSlot);
    }
}
