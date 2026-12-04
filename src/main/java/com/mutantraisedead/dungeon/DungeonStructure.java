package com.mutantraisedead.dungeon;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * La dungeon del jefe de carbon: dos pisos de pasillos y salas (tus modulos de Minecraft, copiados bloque por bloque)
 * alrededor de la arena del jefe, que queda en el centro. Se entra por una escalera caracol desde la superficie.
 *
 * El plano (que pieza va donde) lo arma DungeonPlan; aca solo se decide la altura y se pone todo en el mundo.
 */
public class DungeonStructure extends Structure {
    public static final Codec<DungeonStructure> CODEC = simpleCodec(DungeonStructure::new);

    /** El centro de la arena dentro de su plantilla (35 x 35). */
    private static final int ARENA_CENTER = 17;
    /** Cuanto queda enterrada la parte de arriba de la dungeon, como minimo, bajo el punto mas bajo de la superficie. */
    private static final int BURY = 26;

    public DungeonStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return ModDungeon.DUNGEON_STRUCTURE.get();
    }

    private static int height(Structure.GenerationContext context, int x, int z, Heightmap.Types type) {
        ChunkGenerator generator = context.chunkGenerator();
        LevelHeightAccessor accessor = context.heightAccessor();
        RandomState randomState = context.randomState();
        return generator.getBaseHeight(x, z, type, accessor, randomState);
    }

    @Override
    protected Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        int cx = chunkPos.getMiddleBlockX();
        int cz = chunkPos.getMiddleBlockZ();
        RandomSource random = context.random();

        List<DungeonPlan.Piece> plan = DungeonPlan.generate(random.nextLong());
        if (plan == null) {
            return Optional.empty();
        }
        int originX = cx - ARENA_CENTER;
        int originZ = cz - ARENA_CENTER;

        // el fin de pasillo del piso de arriba por donde se sale a la superficie
        List<DungeonPlan.Piece> ends = new ArrayList<>();
        for (DungeonPlan.Piece p : plan) {
            if (p.m.kind() == DungeonPlan.Kind.DEAD_END && p.floor == 1) {
                ends.add(p);
            }
        }
        if (ends.isEmpty()) {
            return Optional.empty();
        }
        DungeonPlan.Piece end = ends.get(random.nextInt(ends.size()));
        int shaftX = originX + end.wx(3, 3);
        int shaftZ = originZ + end.wz(3, 3);

        // si la salida cae en agua (mar, rio, lago) no se genera aca
        if (height(context, shaftX, shaftZ, Heightmap.Types.WORLD_SURFACE_WG) != height(context, shaftX, shaftZ, Heightmap.Types.OCEAN_FLOOR_WG)) {
            return Optional.empty();
        }

        // altura del suelo: el punto mas bajo de toda la zona decide cuanto se entierra la dungeon
        int minSurface = Integer.MAX_VALUE;
        for (int dx = -LIMITS; dx <= LIMITS; dx += LIMITS / 2) {
            for (int dz = -LIMITS; dz <= LIMITS; dz += LIMITS / 2) {
                minSurface = Math.min(minSurface, height(context, cx + dx, cz + dz, Heightmap.Types.OCEAN_FLOOR_WG));
            }
        }
        int minBuild = context.heightAccessor().getMinBuildHeight();
        int baseY = Mth.clamp(minSurface - BURY - random.nextInt(5), Math.max(-56, minBuild + 8), 10);

        // el suelo donde sale la escalera: el punto mas alto de alrededor (asi el ultimo escalon queda a ras o un poco arriba)
        int top = Integer.MIN_VALUE;
        for (int dx = -3; dx <= 3; dx += 3) {
            for (int dz = -3; dz <= 3; dz += 3) {
                top = Math.max(top, height(context, shaftX + dx, shaftZ + dz, Heightmap.Types.OCEAN_FLOOR_WG));
            }
        }
        int firstStepY = baseY + DungeonPlan.FLOOR_HEIGHT + 2;
        if (top < firstStepY + 8) {
            top = firstStepY + 8;
        }

        // a cual contenedor le toca la llave (uno solo en toda la dungeon)
        List<int[]> candidates = new ArrayList<>();
        for (int i = 0; i < plan.size(); i++) {
            String name = plan.get(i).m.name();
            int[][] containers = DungeonSpots.containers(name);
            for (int c = 0; c < containers.length; c++) {
                if (DungeonLoot.hasTable(name, containers[c][3])) {
                    candidates.add(new int[] {i, c});
                }
            }
        }
        int keyPiece = -1;
        int keyIndex = -1;
        if (!candidates.isEmpty()) {
            int[] pick = candidates.get(random.nextInt(candidates.size()));
            keyPiece = pick[0];
            keyIndex = pick[1];
        }

        // las puertas que no dan a otra puerta se tapan
        int[] seals = new int[plan.size()];
        for (int[] open : DungeonPlan.unmatchedDoors(plan)) {
            seals[open[0]] |= 1 << open[1];
        }

        StructureTemplateManager manager = context.structureTemplateManager();
        List<StructurePiece> pieces = new ArrayList<>();
        for (int i = 0; i < plan.size(); i++) {
            DungeonPlan.Piece p = plan.get(i);
            BlockPos pos = new BlockPos(originX + p.x, baseY + p.floor * DungeonPlan.FLOOR_HEIGHT, originZ + p.z);
            pieces.add(new DungeonPiece(manager, p.m.name(), pos, p.rot, i == keyPiece ? keyIndex : -1, seals[i]));
        }
        pieces.add(new DungeonShaftPiece(shaftX, shaftZ, firstStepY, top));

        return Optional.of(new Structure.GenerationStub(new BlockPos(cx, baseY, cz), builder -> {
            for (StructurePiece piece : pieces) {
                builder.addPiece(piece);
            }
        }));
    }

    /** Hasta donde se mira el suelo desde el centro (en bloques); la dungeon llega a 52. */
    private static final int LIMITS = 48;
}
