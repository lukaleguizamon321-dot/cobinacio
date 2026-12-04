package com.mutantraisedead.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * La escalera caracol que sube desde un fin de pasillo del piso de arriba hasta la superficie (la entrada a la dungeon).
 *
 * Nace en el pilar de basalto del centro de la sala sin salida (el pilar queda como eje de la escalera) y sube dando
 * vueltas alrededor: 8 escalones por vuelta, un bloque de altura por escalon. Arriba de la sala el hueco se rodea con
 * una pared de ladrillos de 5 x 5 hasta la superficie, y el ultimo escalon queda a ras del suelo.
 */
public class DungeonShaftPiece extends StructurePiece {
    /** Orden de los escalones alrededor del pilar (dx, dz), en el sentido de las agujas del reloj, empezando por el sur. */
    private static final int[][] RING = {{0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}};
    /** Hacia donde mira cada escalon (hacia el siguiente). */
    private static final Direction[] FACING = {
            Direction.WEST, Direction.NORTH, Direction.NORTH, Direction.EAST,
            Direction.EAST, Direction.SOUTH, Direction.SOUTH, Direction.WEST};
    /** La sala sin salida mide 6 de alto contando desde el piso; el techo esta en y0 + 6. */
    private static final int ROOM_ROOF = 6;

    /** Centro (el pilar). */
    private final int cx;
    private final int cz;
    /** Altura del primer escalon (a la altura del aire del piso de la sala). */
    private final int y0;
    /** Altura donde se para el jugador al salir (primer aire arriba del suelo). */
    private final int top;

    public DungeonShaftPiece(int cx, int cz, int y0, int top) {
        super(ModDungeon.SHAFT_PIECE.get(), 0, new BoundingBox(cx - 2, y0, cz - 2, cx + 2, top + 3, cz + 2));
        this.cx = cx;
        this.cz = cz;
        this.y0 = y0;
        this.top = top;
    }

    public DungeonShaftPiece(CompoundTag tag) {
        super(ModDungeon.SHAFT_PIECE.get(), tag);
        this.cx = tag.getInt("CX");
        this.cz = tag.getInt("CZ");
        this.y0 = tag.getInt("Y0");
        this.top = tag.getInt("Top");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", cx);
        tag.putInt("CZ", cz);
        tag.putInt("Y0", y0);
        tag.putInt("Top", top);
    }

    private static boolean deep(int y) {
        return y < 0;
    }

    private static Block brick(int y, RandomSource random) {
        int r = random.nextInt(10);
        if (deep(y)) {
            return r < 7 ? Blocks.DEEPSLATE_BRICKS : r < 9 ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_TILES;
        }
        return r < 6 ? Blocks.STONE_BRICKS : r < 8 ? Blocks.MOSSY_STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS;
    }

    private static void put(WorldGenLevel level, BoundingBox box, int x, int y, int z, BlockState state) {
        BlockPos p = new BlockPos(x, y, z);
        if (box.isInside(p)) {
            level.setBlock(p, state, 2);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pos) {
        int steps = top - y0;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState pillar = Blocks.POLISHED_BASALT.defaultBlockState();
        BlockState light = Blocks.GLOWSTONE.defaultBlockState();

        // 1) la pared de 5 x 5 que rodea el hueco, desde el techo de la sala hasta el suelo
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) != 2 && Math.abs(dz) != 2) {
                    continue;
                }
                for (int y = y0 + ROOM_ROOF; y <= top - 1; y++) {
                    put(level, box, cx + dx, y, cz + dz, brick(y, random).defaultBlockState());
                }
            }
        }

        // 2) el hueco de 3 x 3: aire, pilar en el medio y escalones en el anillo
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cell = -1;
                for (int i = 0; i < RING.length; i++) {
                    if (RING[i][0] == dx && RING[i][1] == dz) {
                        cell = i;
                    }
                }
                for (int y = y0; y <= top + 2; y++) {
                    BlockState state = air;
                    if (cell < 0) {
                        // el pilar: adentro de la sala ya esta (con su generador), lo de arriba lo agregamos
                        if (y < y0 + ROOM_ROOF + 1) {
                            continue;
                        }
                        state = (y - y0) % 4 == 3 ? light : pillar;
                        if (y > top - 1) {
                            state = air;
                        }
                    } else if (y - y0 >= 0 && y - y0 < steps && (y - y0) % 8 == cell) {
                        Block stair = deep(y) ? Blocks.DEEPSLATE_BRICK_STAIRS : Blocks.STONE_BRICK_STAIRS;
                        state = stair.defaultBlockState().setValue(StairBlock.FACING, FACING[cell]);
                    }
                    put(level, box, cx + dx, y, cz + dz, state);
                }
            }
        }
    }
}
