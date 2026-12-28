package com.example.litematicaauto;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class AutoPlaceHandler {
    private static final int RANGE = 5;
    private static final int PLACE_DELAY_TICKS = 0;   // 0 = đặt liên tục mỗi tick
    private static final int MAX_BLOCKS_PER_TICK = 4; // Tăng lên 6-8 nếu chơi Singleplayer

    private static int tickCooldown = 0;

    public static void tick(MinecraftClient client) {
        if (!LitematicaAutoClient.autoPlaceEnabled) return;
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        if (tickCooldown > 0) {
            tickCooldown--;
            return;
        }

        WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();
        if (schematicWorld == null) return;

        BlockPos playerPos = client.player.getBlockPos();
        int placedThisTick = 0;

        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dy = -RANGE; dy <= RANGE; dy++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    if (placedThisTick >= MAX_BLOCKS_PER_TICK) {
                        tickCooldown = PLACE_DELAY_TICKS;
                        return;
                    }

                    BlockPos pos = playerPos.add(dx, dy, dz);

                    // Chỉ đặt những block đang hiển thị trong Layer hiện tại (Single Layer / Layer Range / ...)
                    if (!DataManager.getRenderLayerRange().isPositionWithinRange(pos)) {
                        continue;
                    }

                    // Kiểm tra khoảng cách thực tế tới mắt người chơi
                    Vec3d eyePos = client.player.getEyePos();
                    Vec3d center = Vec3d.ofCenter(pos);
                    if (eyePos.squaredDistanceTo(center) > 25.0) continue;

                    BlockState desiredState = schematicWorld.getBlockState(pos);
                    if (desiredState.isAir()) continue;

                    BlockState currentState = client.world.getBlockState(pos);
                    if (!currentState.isAir() && !currentState.isReplaceable()) continue;

                    Item neededItem = desiredState.getBlock().asItem();
                    int slot = findItemInHotbar(client.player.getInventory(), neededItem);
                    if (slot == -1) continue;

                    Direction face = getPreferredFace(desiredState);
                    Vec3d hitVec = computeHitVec(pos, desiredState, face);

                    float prevYaw = client.player.getYaw();
                    float prevPitch = client.player.getPitch();
                    int prevSlot = client.player.getInventory().getSelectedSlot();

                    applyFacingRotation(client, desiredState);
                    client.player.getInventory().setSelectedSlot(slot);

                    BlockHitResult hit = new BlockHitResult(hitVec, face, pos, false);
                    client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
                    client.player.swingHand(Hand.MAIN_HAND);

                    // Khôi phục góc nhìn và slot ban đầu
                    client.player.getInventory().setSelectedSlot(prevSlot);
                    client.player.setYaw(prevYaw);
                    client.player.setPitch(prevPitch);

                    placedThisTick++;
                }
            }
        }

        if (placedThisTick > 0) {
            tickCooldown = PLACE_DELAY_TICKS;
        }
    }

    private static int findItemInHotbar(PlayerInventory inv, Item item) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) {
                return i;
            }
        }
        return -1;
    }

    private static Direction getPreferredFace(BlockState state) {
        if (state.contains(Properties.SLAB_TYPE)) {
            SlabType type = state.get(Properties.SLAB_TYPE);
            return type == SlabType.TOP ? Direction.DOWN : Direction.UP;
        }
        if (state.contains(Properties.FACING)) {
            return state.get(Properties.FACING);
        }
        return Direction.UP;
    }

    private static Vec3d computeHitVec(BlockPos pos, BlockState state, Direction face) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;

        if (state.getBlock() instanceof SlabBlock && state.contains(Properties.SLAB_TYPE)) {
            SlabType type = state.get(Properties.SLAB_TYPE);
            y = type == SlabType.TOP ? pos.getY() + 0.75 : pos.getY() + 0.25;
        }

        return new Vec3d(x, y, z);
    }

    private static void applyFacingRotation(MinecraftClient client, BlockState state) {
        if (client.player == null) return;

        if (state.contains(Properties.HORIZONTAL_FACING)) {
            Direction dir = state.get(Properties.HORIZONTAL_FACING).getOpposite();
            client.player.setYaw(dir.getPositiveHorizontalDegrees());
        } else if (state.contains(Properties.FACING)) {
            Direction dir = state.get(Properties.FACING).getOpposite();
            if (dir == Direction.UP) {
                client.player.setPitch(-90.0f);
            } else if (dir == Direction.DOWN) {
                client.player.setPitch(90.0f);
            } else {
                client.player.setYaw(dir.getPositiveHorizontalDegrees());
            }
        }
    }
}
