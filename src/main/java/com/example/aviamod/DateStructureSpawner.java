package com.avia.mod;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleCakeBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class DateStructureSpawner {

    public static BlockPos lastDateCakePos = null;

    public static void spawnDateSetup(ServerWorld world, ServerPlayerEntity player) {
        // Place the center of the 3x3 table 3 blocks in front of the player
        Direction facing = player.getHorizontalFacing();
        BlockPos center = player.getBlockPos().offset(facing, 3);

        // 1. Build the 3x3 oak plank table
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos tablePos = center.add(dx, 0, dz);
                world.setBlockState(tablePos, Blocks.OAK_PLANKS.getDefaultState());
            }
        }

        // 2. Place a cake with a lit white candle in the middle of the table
        BlockPos cakePos = center.up();
        lastDateCakePos = cakePos;
        BlockState litCandleCake = Blocks.WHITE_CANDLE_CAKE.getDefaultState()
                .with(CandleCakeBlock.LIT, true);
        world.setBlockState(cakePos, litCandleCake);

        // 3. Place an oak stair chair on the far side of the table facing the player
        BlockPos chairPos = center.offset(facing, 2);
        BlockState chairState = Blocks.OAK_STAIRS.getDefaultState()
                .with(StairsBlock.FACING, facing.getOpposite());
        world.setBlockState(chairPos, chairState);

        // 4. Spawn Avia right on the chair facing the player
        AviaEntity avia = AviaMod.AVIA_ENTITY.create(world);
        if (avia != null) {
            avia.refreshPositionAndAngles(
                    chairPos.getX() + 0.5,
                    chairPos.getY() + 0.5,
                    chairPos.getZ() + 0.5,
                    facing.getOpposite().asRotation(),
                    0.0F
            );
            world.spawnEntity(avia);
        }
    }
}

