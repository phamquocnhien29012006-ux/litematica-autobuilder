package com.example.litematicaauto;

import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Tự động tìm block thiếu trong schematic Litematica quanh người chơi,
 * tính toán góc nhìn (yaw/pitch) & hitVec (top/bottom slab, facing, axis)
 * để server vanilla đặt ra đúng hướng của BlockState.
 */
public class AutoPlaceHandler {

    public static void tick(MinecraftClient client, int reach) {
        WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();
        if (schematicWorld == null || client.world == null || client.player == null || client.interactionManager == null) {
            return;
        }

        ClientPlayerEntity player = client.player;
        BlockPos playerPos = player.getBlockPos();

        for (BlockPos pos : BlockPos.iterateOutwards(playerPos, reach, reach, reach)) {
            if (!client.world.isInBuildLimit(pos)) continue;

            BlockState current = client.world.getBlockState(pos);
            if (!current.isAir() && !current.isReplaceable()) continue;

            BlockState target = schematicWorld.getBlockState(pos);
            if (target.isAir()) continue;

            int slot = findMatchingBlockSlot(player, target);
            if (slot == -1) continue;

            Direction placeSide = findSupportSide(client, pos);
            if (placeSide == null) continue;

            BlockPos neighbor = pos.offset(placeSide);
            Direction hitFace = placeSide.getOpposite();

            // Tính toán hitVec chuẩn cho Slab (nửa trên/nửa dưới) và Stairs
            Vec3d hitVec = computeHitVec(neighbor, hitFace, target);

            // Tính toán góc xoay người chơi (yaw/pitch) để đặt đúng hướng Facing / Axis
            float[] rot = computeRequiredRotation(player, target, hitVec);

            // Gửi gói xoay trước khi đặt block
            player.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    rot[0], rot[1], player.isOnGround(), player.horizontalCollision
            ));

            // Chọn đúng slot hotbar
            player.getInventory().selectedSlot = slot;

            BlockHitResult hitResult = new BlockHitResult(hitVec, hitFace, neighbor, false);
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hitResult);
            player.swingHand(Hand.MAIN_HAND);
            return; // Đặt 1 block mỗi chu kỳ delay
        }
    }

    private static int findMatchingBlockSlot(ClientPlayerEntity player, BlockState target) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) continue;
            if (blockItem.getBlock() == target.getBlock()) {
                return i;
            }
        }
        return -1;
    }

    private static Direction findSupportSide(MinecraftClient client, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.offset(dir);
            if (!client.world.getBlockState(neighbor).isAir() && !client.world.getBlockState(neighbor).isReplaceable()) {
                return dir;
            }
        }
        return null;
    }

    private static Vec3d computeHitVec(BlockPos neighbor, Direction hitFace, BlockState target) {
        double x = neighbor.getX() + 0.5 + hitFace.getOffsetX() * 0.5;
        double y = neighbor.getY() + 0.5 + hitFace.getOffsetY() * 0.5;
        double z = neighbor.getZ() + 0.5 + hitFace.getOffsetZ() * 0.5;

        if (target.getBlock() instanceof SlabBlock && target.contains(Properties.SLAB_TYPE)) {
            SlabType type = target.get(Properties.SLAB_TYPE);
            if (hitFace.getAxis().isHorizontal()) {
                y = neighbor.getY() + (type == SlabType.TOP ? 0.8 : 0.2);
            }
        }
        return new Vec3d(x, y, z);
    }

    private static float[] computeRequiredRotation(ClientPlayerEntity player, BlockState target, Vec3d hitVec) {
        // Mặc định nhìn về hitVec
        Vec3d eyes = player.getEyePos();
        double dx = hitVec.x - eyes.x;
        double dy = hitVec.y - eyes.y;
        double dz = hitVec.z - eyes.z;
        double distXZ = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, distXZ));

        // Nếu block có thuộc tính hướng ngang (Stairs, Furnace, Chest, Repeater, Observer...)
        if (target.contains(Properties.HORIZONTAL_FACING)) {
            Direction facing = target.get(Properties.HORIZONTAL_FACING);
            // Một số block (như lò, rương, observer) quay ngược mặt về phía người chơi
            yaw = facing.getOpposite().getPositiveHorizontalDegrees();
        } else if (target.contains(Properties.FACING)) {
            Direction facing = target.get(Properties.FACING);
            if (facing == Direction.UP) pitch = 90.0F;
            else if (facing == Direction.DOWN) pitch = -90.0F;
            else yaw = facing.getOpposite().getPositiveHorizontalDegrees();
        }

        return new float[]{yaw, pitch};
    }
}
