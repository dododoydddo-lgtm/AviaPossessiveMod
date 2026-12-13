package com.example.aviamod;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public class SanctuaryBuilder {

    public static void ensureIslandsExist(ServerWorld world) {
        BlockPos center = new BlockPos(0, 81, 0);

        // Only build once if center platform isn't there yet
        if (!world.getBlockState(center).isAir()) {
            return;
        }

        // Build safe 7x7 landing island at (0, 81, 0)
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                world.setBlockState(center.add(x, -1, z), Blocks.DIRT.getDefaultState());
                world.setBlockState(center.add(x, 0, z), Blocks.GRASS_BLOCK.getDefaultState());
            }
        }

        // Build oak bridges extending outward in 4 directions to connect nearby floating islands
        for (int i = 4; i <= 24; i++) {
            // North & South bridges
            for (int w = -1; w <= 1; w++) {
                world.setBlockState(center.add(w, 0, i), Blocks.OAK_PLANKS.getDefaultState());
                world.setBlockState(center.add(w, 0, -i), Blocks.OAK_PLANKS.getDefaultState());
            }
            world.setBlockState(center.add(-1, 1, i), Blocks.OAK_FENCE.getDefaultState());
            world.setBlockState(center.add(1, 1, i), Blocks.OAK_FENCE.getDefaultState());
            world.setBlockState(center.add(-1, 1, -i), Blocks.OAK_FENCE.getDefaultState());
            world.setBlockState(center.add(1, 1, -i), Blocks.OAK_FENCE.getDefaultState());

            // East & West bridges
            for (int w = -1; w <= 1; w++) {
                world.setBlockState(center.add(i, 0, w), Blocks.OAK_PLANKS.getDefaultState());
                world.setBlockState(center.add(-i, 0, w), Blocks.OAK_PLANKS.getDefaultState());
            }
            world.setBlockState(center.add(i, 1, -1), Blocks.OAK_FENCE.getDefaultState());
            world.setBlockState(center.add(i, 1, 1), Blocks.OAK_FENCE.getDefaultState());
            world.setBlockState(center.add(-i, 1, -1), Blocks.OAK_FENCE.getDefaultState());
            world.setBlockState(center.add(-i, 1, 1), Blocks.OAK_FENCE.getDefaultState());
        }

        // Spawn passive animals for extra meat drops
        CowEntity cow = new CowEntity(EntityType.COW, world);
        cow.refreshPositionAndAngles(2.5, 82.0, -2.5, 0, 0);
        world.spawnEntity(cow);

        PigEntity pig = new PigEntity(EntityType.PIG, world);
        pig.refreshPositionAndAngles(-2.5, 82.0, 2.5, 0, 0);
        world.spawnEntity(pig);
    }
}
