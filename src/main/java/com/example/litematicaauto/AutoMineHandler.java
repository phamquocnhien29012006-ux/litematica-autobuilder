package com.example.litematicaauto;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement.RequiredEnabled;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import fi.dy.masa.malilib.util.IntBoundingBox;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class AutoMineHandler {
    private static BlockPos currentTarget = null;

    public static void tick(MinecraftClient client, int reach) {
        WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();
        if (schematicWorld == null || client.world == null || client.player == null || client.interactionManager == null) {
            currentTarget = null;
            return;
        }

        ClientPlayerEntity player = client.player;

        if (currentTarget != null) {
            BlockState cur = client.world.getBlockState(currentTarget);
            BlockState sch = schematicWorld.getBlockState(currentTarget);
            if (!isInsideAnyPlacement(currentTarget)
                    || cur.isAir()
                    || cur.getBlock() == sch.getBlock()
                    || player.getEyePos().distanceTo(currentTarget.toCenterPos()) > reach + 1.0) {
                client.interactionManager.cancelBlockBreaking();
                currentTarget = null;
            }
        }

        if (currentTarget == null) {
            BlockPos playerPos = player.getBlockPos();
            for (BlockPos pos : BlockPos.iterateOutwards(playerPos, reach, reach, reach)) {
                if (!client.world.isInBuildLimit(pos)) continue;

                // CHỈ xét các block nằm bên trong khung schematic đang bật
                if (!isInsideAnyPlacement(pos)) continue;

                BlockState realState = client.world.getBlockState(pos);
                if (realState.isAir() || realState.getHardness(client.world, pos) < 0) continue;

                BlockState schematicState = schematicWorld.getBlockState(pos);
                if (schematicState.isAir() || realState.getBlock() != schematicState.getBlock()) {
                    currentTarget = pos.toImmutable();
                    break;
                }
            }
        }

        if (currentTarget != null) {
            selectBestTool(player, client.world.getBlockState(currentTarget));
            Direction side = Direction.UP;
            client.interactionManager.updateBlockBreakingProgress(currentTarget, side);
            player.swingHand(Hand.MAIN_HAND);
        }
    }

    private static boolean isInsideAnyPlacement(BlockPos pos) {
        for (SchematicPlacement placement : DataManager.getSchematicPlacementManager().getAllSchematicsPlacements()) {
            if (!placement.isEnabled()) continue;
            for (IntBoundingBox box : placement.getSubRegionBoxes(RequiredEnabled.PLACEMENT_ENABLED).values()) {
                if (box.containsPos(pos)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void selectBestTool(ClientPlayerEntity player, BlockState state) {
        int bestSlot = player.getInventory().getSelectedSlot();
        float bestSpeed = 1.0F;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            float speed = stack.getMiningSpeedMultiplier(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = i;
            }
        }
        player.getInventory().setSelectedSlot(bestSlot);
    }
}
