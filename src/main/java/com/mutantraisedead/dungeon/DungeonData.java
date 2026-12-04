package com.mutantraisedead.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Se acuerda de las arenas de jefe que hay en el mundo y de si el jefe ya cayo.
 * Mientras el jefe siga vivo, nadie (salvo en creativo) puede romper bloques de la zona de la arena.
 *
 * Las piezas de la dungeon se generan en hilos aparte, asi que cuando se genera una arena solo se anota en una cola
 * (ConcurrentLinkedQueue) y el servidor la pasa a esta lista en su hilo principal (ver DungeonEvents).
 */
public class DungeonData extends SavedData {
    public static final String NAME = "cobinatio_dungeons";

    public static final class Arena {
        public final String dim;
        public final int minX;
        public final int minY;
        public final int minZ;
        public final int maxX;
        public final int maxY;
        public final int maxZ;
        public boolean cleared;

        Arena(String dim, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean cleared) {
            this.dim = dim;
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.cleared = cleared;
        }

        boolean contains(BlockPos pos, int margin) {
            return pos.getX() >= minX - margin && pos.getX() <= maxX + margin
                    && pos.getY() >= minY - margin && pos.getY() <= maxY + margin
                    && pos.getZ() >= minZ - margin && pos.getZ() <= maxZ + margin;
        }

        boolean same(String d, int x, int y, int z) {
            return dim.equals(d) && minX == x && minY == y && minZ == z;
        }
    }

    private static final Queue<Arena> PENDING = new ConcurrentLinkedQueue<>();

    private final List<Arena> arenas = new ArrayList<>();

    public static DungeonData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(DungeonData::load, DungeonData::new, NAME);
    }

    /** Lo llama la generacion de la arena (puede ser desde cualquier hilo). */
    public static void queue(String dim, BoundingBox box) {
        PENDING.add(new Arena(dim, box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ(), false));
    }

    /** Pasa las arenas nuevas a la lista guardada (hilo principal). */
    public static void drain(ServerLevel level) {
        if (PENDING.isEmpty()) {
            return;
        }
        DungeonData data = get(level);
        Arena a;
        while ((a = PENDING.poll()) != null) {
            boolean known = false;
            for (Arena b : data.arenas) {
                if (b.same(a.dim, a.minX, a.minY, a.minZ)) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                data.arenas.add(a);
                data.setDirty();
            }
        }
    }

    private Arena find(ServerLevel level, BlockPos pos, int margin) {
        String dim = level.dimension().location().toString();
        for (Arena a : arenas) {
            if (a.dim.equals(dim) && a.contains(pos, margin)) {
                return a;
            }
        }
        return null;
    }

    /** Esta posicion es de una arena cuyo jefe sigue vivo? */
    public static boolean isLocked(ServerLevel level, BlockPos pos) {
        if (pos.getY() > 80) {
            return false;
        }
        drain(level);
        DungeonData data = get(level);
        Arena a = data.find(level, pos, 1);
        return a != null && !a.cleared;
    }

    /** Murio un jefe: si estaba en una arena, la arena queda abierta. Devuelve true si desbloqueo una. */
    public static boolean markCleared(ServerLevel level, BlockPos pos) {
        drain(level);
        DungeonData data = get(level);
        Arena a = data.find(level, pos, 6);
        if (a != null && !a.cleared) {
            a.cleared = true;
            data.setDirty();
            return true;
        }
        return false;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Arena a : arenas) {
            CompoundTag t = new CompoundTag();
            t.putString("Dim", a.dim);
            t.putInt("MinX", a.minX);
            t.putInt("MinY", a.minY);
            t.putInt("MinZ", a.minZ);
            t.putInt("MaxX", a.maxX);
            t.putInt("MaxY", a.maxY);
            t.putInt("MaxZ", a.maxZ);
            t.putBoolean("Cleared", a.cleared);
            list.add(t);
        }
        tag.put("Arenas", list);
        return tag;
    }

    public static DungeonData load(CompoundTag tag) {
        DungeonData data = new DungeonData();
        ListTag list = tag.getList("Arenas", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            data.arenas.add(new Arena(t.getString("Dim"), t.getInt("MinX"), t.getInt("MinY"), t.getInt("MinZ"),
                    t.getInt("MaxX"), t.getInt("MaxY"), t.getInt("MaxZ"), t.getBoolean("Cleared")));
        }
        return data;
    }
}
