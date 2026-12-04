package com.mutantraisedead.dungeon;

import com.mutantraisedead.MutantRaiseDead;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Una pieza de la dungeon: uno de tus modulos (plantilla .nbt copiada de tu mundo) puesto en un lugar y girado.
 * Ademas de poner los bloques, le pone botin a los cofres y barriles, y en la sala Masen el maniqui con armadura y los marcos.
 */
public class DungeonPiece extends TemplateStructurePiece {
    private static final Direction[] DIRS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private final String module;
    private final int turns;
    /** Cual de los contenedores de esta sala trae la llave (-1 = ninguno). */
    private final int keyIndex;
    /** Que puertas de esta pieza no dan a ningun lado y hay que taparlas (un bit por puerta). */
    private final int sealMask;

    public DungeonPiece(StructureTemplateManager manager, String module, BlockPos pos, int turns, int keyIndex, int sealMask) {
        super(ModDungeon.DUNGEON_PIECE.get(), 0, manager, location(module), location(module).toString(), settings(turns), pos);
        this.module = module;
        this.turns = turns & 3;
        this.keyIndex = keyIndex;
        this.sealMask = sealMask;
    }

    public DungeonPiece(StructureTemplateManager manager, CompoundTag tag) {
        super(ModDungeon.DUNGEON_PIECE.get(), tag, manager, loc -> settings(tag.getInt("Turns")));
        this.module = tag.getString("Module");
        this.turns = tag.getInt("Turns") & 3;
        this.keyIndex = tag.contains("KeyIndex") ? tag.getInt("KeyIndex") : -1;
        this.sealMask = tag.getInt("Seal");
    }

    private static ResourceLocation location(String module) {
        return new ResourceLocation(MutantRaiseDead.MODID, "dungeon/" + module);
    }

    private static StructurePlaceSettings settings(int turns) {
        return new StructurePlaceSettings()
                .setRotation(Rotation.values()[turns & 3])
                .setMirror(Mirror.NONE)
                .setKeepLiquids(false)
                .setRotationPivot(BlockPos.ZERO);
    }

    public String module() {
        return module;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Module", module);
        tag.putInt("Turns", turns);
        tag.putInt("KeyIndex", keyIndex);
        tag.putInt("Seal", sealMask);
    }

    @Override
    protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
    }

    /** Donde cae en el mundo una posicion de la plantilla (ya girada). */
    private BlockPos worldOf(int lx, int ly, int lz) {
        return new BlockPos(templatePosition.getX() + DungeonPlan.rotX(lx, lz, turns),
                templatePosition.getY() + ly,
                templatePosition.getZ() + DungeonPlan.rotZ(lx, lz, turns));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pos) {
        super.postProcess(level, structureManager, generator, random, box, chunkPos, pos);

        sealDoors(level, box);

        if (module.equals("arena")) {
            // se anota la zona del jefe: mientras el jefe viva, nadie rompe nada ahi (ver DungeonData)
            DungeonData.queue(level.getLevel().dimension().location().toString(), this.boundingBox);
        }

        // botin de los cofres y barriles (la llave va en uno solo de toda la dungeon)
        int[][] containers = DungeonSpots.containers(module);
        for (int i = 0; i < containers.length; i++) {
            int[] c = containers[i];
            if (!DungeonLoot.hasTable(module, c[3])) {
                continue;
            }
            BlockPos p = worldOf(c[0], c[1], c[2]);
            if (box.isInside(p)) {
                RandomizableContainerBlockEntity.setLootTable(level, random, p, DungeonLoot.table(module, c[3], i == keyIndex));
            }
        }

        if (module.equals("masen")) {
            decorateMasen(level, random, box);
        }
    }

    /** Tapa con pared las puertas que no dan a otra pieza (asi no quedan huecos que se abren a la roca o a una cueva). */
    private void sealDoors(WorldGenLevel level, BoundingBox box) {
        if (sealMask == 0) {
            return;
        }
        DungeonPlan.Module m = DungeonPlan.module(module);
        int[][] doors = DungeonSpots.doors(module);
        String[] seals = DungeonSpots.seals(module);
        for (int i = 0; i < doors.length && i < seals.length; i++) {
            if ((sealMask & (1 << i)) == 0) {
                continue;
            }
            int[] d = doors[i];
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(seals[i]));
            BlockState wall = (block == null || block == Blocks.AIR ? Blocks.DEEPSLATE_BRICKS : block).defaultBlockState();
            for (int k = d[1]; k <= d[2]; k++) {
                int lx;
                int lz;
                switch (d[0]) {
                    case 0 -> { lx = k; lz = 0; }
                    case 1 -> { lx = m.sx() - 1; lz = k; }
                    case 2 -> { lx = k; lz = m.sz() - 1; }
                    default -> { lx = 0; lz = k; }
                }
                for (int y = d[3]; y <= d[4]; y++) {
                    BlockPos p = worldOf(lx, y, lz);
                    if (box.isInside(p)) {
                        level.setBlock(p, wall, 2);
                    }
                }
            }
        }
    }

    /** El maniqui con armadura encantada en el medio y las herramientas en los marcos de la pared. */
    private void decorateMasen(WorldGenLevel level, RandomSource random, BoundingBox box) {
        for (int[] f : DungeonSpots.MASEN_FRAMES) {
            BlockPos p = worldOf(f[0], f[1], f[2]);
            if (!box.isInside(p)) {
                continue;
            }
            Direction dir = DIRS[(f[3] + turns) & 3];
            ItemStack tool = DungeonLoot.frameItem(random);
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:glow_item_frame");
            tag.put("Pos", doubles(p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D));
            tag.putInt("TileX", p.getX());
            tag.putInt("TileY", p.getY());
            tag.putInt("TileZ", p.getZ());
            tag.putByte("Facing", (byte) dir.get3DDataValue());
            tag.put("Item", tool.save(new CompoundTag()));
            tag.putFloat("ItemDropChance", 1.0F);
            EntityType.create(tag, level.getLevel()).ifPresent(level::addFreshEntity);
        }

        double[] s = DungeonSpots.MASEN_STAND;
        BlockPos base = worldOf((int) Math.floor(s[0]), 0, (int) Math.floor(s[2]));
        if (box.isInside(new BlockPos(base.getX(), templatePosition.getY() + (int) Math.floor(s[1]), base.getZ()))) {
            ListTag armor = new ListTag();
            boolean any = false;
            for (int slot = 0; slot < 4; slot++) {
                // la pechera siempre esta; el resto, la mayoria de las veces
                if (slot == 2 || random.nextInt(100) < 70) {
                    armor.add(DungeonLoot.armorPiece(random, slot).save(new CompoundTag()));
                    any = true;
                } else {
                    armor.add(new CompoundTag());
                }
            }
            if (any) {
                ListTag hands = new ListTag();
                hands.add(new CompoundTag());
                hands.add(new CompoundTag());
                ListTag rotation = new ListTag();
                rotation.add(FloatTag.valueOf((float) s[3] + 90.0F * turns));
                rotation.add(FloatTag.valueOf(0.0F));
                CompoundTag tag = new CompoundTag();
                tag.putString("id", "minecraft:armor_stand");
                tag.put("Pos", doubles(base.getX() + 0.5D, templatePosition.getY() + s[1], base.getZ() + 0.5D));
                tag.put("Rotation", rotation);
                tag.put("ArmorItems", armor);
                tag.put("HandItems", hands);
                tag.putBoolean("ShowArms", true);
                EntityType.create(tag, level.getLevel()).ifPresent(level::addFreshEntity);
            }
        }
    }

    private static ListTag doubles(double x, double y, double z) {
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(x));
        list.add(DoubleTag.valueOf(y));
        list.add(DoubleTag.valueOf(z));
        return list;
    }
}
