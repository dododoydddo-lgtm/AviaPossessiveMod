package com.avia.mod;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class HouseUpgrader {

    public static void buildCozyHouse(ServerWorld world, ServerPlayerEntity player, boolean saidYes) {
        BlockPos center = player.getBlockPos();
        int halfW = 4;
        int halfD = 4;
        int wallHeight = 4;

        // 1. Clear the old 1x1 to 5x5 starter box & make room for the cottage
        for (int dx = -halfW - 1; dx <= halfW + 1; dx++) {
            for (int dz = -halfD - 1; dz <= halfD + 1; dz++) {
                for (int dy = 0; dy <= wallHeight + 5; dy++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (!world.getBlockState(pos).isOf(Blocks.BEDROCK)) {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }

        // 2. Floor (Oak Planks with Stone Brick border)
        for (int dx = -halfW; dx <= halfW; dx++) {
            for (int dz = -halfD; dz <= halfD; dz++) {
                BlockPos floorPos = center.add(dx, -1, dz);
                boolean isEdge = Math.abs(dx) == halfW || Math.abs(dz) == halfD;
                world.setBlockState(floorPos, (isEdge ? Blocks.STONE_BRICKS : Blocks.OAK_PLANKS).getDefaultState());
            }
        }

        // 3. Walls, Stripped Oak Corner Pillars & Glass Pane Windows
        for (int dy = 0; dy < wallHeight; dy++) {
            for (int dx = -halfW; dx <= halfW; dx++) {
                for (int dz = -halfD; dz <= halfD; dz++) {
                    boolean isXWall = Math.abs(dx) == halfW;
                    boolean isZWall = Math.abs(dz) == halfD;
                    if (!isXWall && !isZWall) continue;

                    BlockPos wallPos = center.add(dx, dy, dz);

                    if (isXWall && isZWall) {
                        world.setBlockState(wallPos, Blocks.STRIPPED_OAK_LOG.getDefaultState());
                    } else if (dy == 0) {
                        world.setBlockState(wallPos, Blocks.COBBLESTONE.getDefaultState());
                    } else if ((dy == 1 || dy == 2) && (Math.abs(dx) == 2 || Math.abs(dz) == 2)) {
                        world.setBlockState(wallPos, Blocks.GLASS_PANE.getDefaultState());
                    } else {
                        world.setBlockState(wallPos, Blocks.SPRUCE_PLANKS.getDefaultState());
                    }
                }
            }
        }

        // 4. Pitched Dark Oak Stair Roof & Gable Ends
        for (int step = 0; step <= halfW + 1; step++) {
            int y = wallHeight + step;
            int span = halfW + 1 - step;
            for (int dz = -halfD - 1; dz <= halfD + 1; dz++) {
                BlockState westStair = Blocks.DARK_OAK_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST);
                BlockState eastStair = Blocks.DARK_OAK_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST);
                world.setBlockState(center.add(-span, y, dz), westStair);
                world.setBlockState(center.add(span, y, dz), eastStair);

                if (Math.abs(dz) == halfD && step < halfW) {
                    for (int fillX = -span + 1; fillX <= span - 1; fillX++) {
                        world.setBlockState(center.add(fillX, y, dz), Blocks.SPRUCE_PLANKS.getDefaultState());
                    }
                }
            }
        }

        // 5. Front Oak Door (South side) + Porch Lanterns
        BlockPos doorBottom = center.add(0, 0, halfD);
        world.setBlockState(doorBottom, Blocks.OAK_DOOR.getDefaultState()
                .with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        world.setBlockState(doorBottom.up(), Blocks.OAK_DOOR.getDefaultState()
                .with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        world.setBlockState(center.add(-1, 2, halfD + 1), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));
        world.setBlockState(center.add(1, 2, halfD + 1), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));

        // 6. Cozy Furnished Interior
        placeBed(world, center.add(-3, 0, -3), Direction.NORTH);
        placeBed(world, center.add(-2, 0, -3), Direction.NORTH);

        world.setBlockState(center.add(3, 0, -3), Blocks.BOOKSHELF.getDefaultState());
        world.setBlockState(center.add(3, 1, -3), Blocks.BOOKSHELF.getDefaultState());
        world.setBlockState(center.add(2, 0, -3), Blocks.CRAFTING_TABLE.getDefaultState());
        world.setBlockState(center.add(3, 0, -2), Blocks.FURNACE.getDefaultState());
        world.setBlockState(center.add(3, 0, 0), Blocks.CHEST.getDefaultState());
        world.setBlockState(center.add(3, 0, 1), Blocks.CHEST.getDefaultState());

        for (int cx = -1; cx <= 1; cx++) {
            for (int cz = -1; cz <= 1; cz++) {
                world.setBlockState(center.add(cx, 0, cz), Blocks.PINK_CARPET.getDefaultState());
            }
        }

        world.setBlockState(center.add(0, wallHeight + 2, 0), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));

        // 7. Magic Trick Sparkles & Sound
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, center.getX(), center.getY() + 1.5, center.getZ(), 50, 3.5, 2.0, 3.5, 0.1);
        world.spawnParticles(ParticleTypes.HEART, center.getX(), center.getY() + 1.5, center.getZ(), 20, 2.5, 1.5, 2.5, 0.05);
        world.playSound(null, center, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.BLOCKS, 1.0F, 1.2F);

        // 8. Dialogue based on whether you answered "yes" or "no"
        if (saidYes) {
            player.sendMessage(
                    Text.literal("<Avia> ").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD)
                            .append(Text.literal("T-ta-da!! I-I practiced really hard with the world to make it super cozy for us! D-do you like it?! I put two beds together just in case...").formatted(Formatting.WHITE)),
                    false
            );
            player.sendMessage(
                    Text.literal("[The World] ").formatted(Formatting.DARK_RED, Formatting.BOLD)
                            .append(Text.literal("Nothing less than perfection for what belongs to me.").formatted(Formatting.RED, Formatting.ITALIC)),
                    false
            );
        } else {
            player.sendMessage(
                    Text.literal("<Avia> ").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD)
                            .append(Text.literal("O-oh... okay... w-well I'm doing it anyway! You deserve a much better, comfy house than that tiny box!").formatted(Formatting.WHITE)),
                    false
            );
            player.sendMessage(
                    Text.literal("[The World] ").formatted(Formatting.DARK_RED, Formatting.BOLD)
                            .append(Text.literal("You do not get to refuse comfort. Live here.").formatted(Formatting.RED, Formatting.ITALIC)),
                    false
            );
        }
    }

    private static void placeBed(ServerWorld world, BlockPos headPos, Direction facing) {
        BlockPos footPos = headPos.offset(facing.getOpposite());
        world.setBlockState(footPos, Blocks.PINK_BED.getDefaultState()
                .with(BedBlock.FACING, facing)
                .with(BedBlock.PART, BedPart.FOOT));
        world.setBlockState(headPos, Blocks.PINK_BED.getDefaultState()
                .with(BedBlock.FACING, facing)
                .with(BedBlock.PART, BedPart.HEAD));
    }
}
