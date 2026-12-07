package com.mutantraisedead.dungeon;

import java.util.HashMap;
import java.util.Map;

/** GENERADO a partir de las plantillas de la dungeon (no editar a mano): donde estan los cofres, barriles y adornos de cada sala. */
final class DungeonSpots {
    /** Cada contenedor: {x, y, z, tipo} en coordenadas de la plantilla (tipo 0 = cofre, 1 = barril). */
    private static final Map<String, int[][]> CONTAINERS = new HashMap<>();
    /** Marcos de la sala Masen: {x, y, z, direccion} (0 norte, 1 este, 2 sur, 3 oeste). */
    static final int[][] MASEN_FRAMES = {
        {9, 2, 3, 3}, {9, 2, 4, 3}, {9, 3, 4, 3}, {9, 3, 3, 3}, {9, 4, 3, 3}, {9, 4, 4, 3}
    };
    /** El maniqui del medio de la sala Masen (posicion exacta en la plantilla). */
    static final double[] MASEN_STAND = {5.5, 3.0, 5.5, 0.0};

    static {
        CONTAINERS.put("cofres", new int[][] {{1, 2, 3, 0}, {1, 3, 3, 0}, {1, 4, 3, 0}, {9, 2, 3, 0}, {9, 3, 3, 0}, {9, 4, 3, 0}, {1, 2, 4, 0}, {1, 3, 4, 0}, {1, 4, 4, 0}, {9, 2, 4, 0}, {9, 3, 4, 0}, {9, 4, 4, 0}});
        CONTAINERS.put("forja_if", new int[][] {{1, 2, 3, 0}, {9, 2, 3, 0}});
        CONTAINERS.put("hornos", new int[][] {{7, 2, 1, 0}, {1, 2, 7, 0}, {9, 2, 7, 0}});
        CONTAINERS.put("jaula", new int[][] {{1, 2, 1, 1}, {9, 2, 5, 1}, {2, 4, 7, 1}});
        CONTAINERS.put("masen", new int[][] {{1, 2, 1, 1}, {2, 2, 1, 1}, {2, 3, 1, 1}, {3, 2, 1, 1}, {1, 2, 2, 1}, {1, 2, 3, 1}, {1, 2, 6, 0}, {1, 3, 6, 0}, {1, 4, 6, 0}, {1, 2, 7, 0}, {1, 3, 7, 0}, {1, 4, 7, 0}, {9, 2, 8, 1}, {8, 2, 9, 1}, {9, 2, 9, 1}});
        CONTAINERS.put("var2", new int[][] {{3, 2, 2, 1}, {2, 2, 3, 1}, {3, 2, 3, 1}, {7, 2, 4, 1}, {7, 2, 5, 1}, {7, 3, 5, 1}, {7, 2, 6, 1}, {7, 3, 6, 1}, {7, 2, 7, 1}});
    }


    /** Puertas de cada pieza, en el mismo orden que DungeonPlan: {cara, desde, hasta, fila de abajo, fila de arriba}. */
    private static final Map<String, int[][]> DOORS = new HashMap<>();
    /** Con que bloque se tapa cada puerta (sale de la pared de al lado). */
    private static final Map<String, String[]> SEALS = new HashMap<>();
    static {
        DOORS.put("almacen", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("almacen", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("arena", new int[][] {{0, 15, 19, 2, 7}});
        SEALS.put("arena", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("cofres", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("cofres", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("corner", new int[][] {{0, 3, 7, 2, 7}, {3, 3, 7, 2, 7}});
        SEALS.put("corner", new String[] {"minecraft:deepslate_bricks", "minecraft:deepslate_bricks"});
        DOORS.put("cross", new int[][] {{0, 3, 7, 2, 7}, {2, 3, 7, 2, 7}, {3, 3, 7, 2, 7}, {1, 3, 7, 2, 7}});
        SEALS.put("cross", new String[] {"minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:deepslate_bricks"});
        DOORS.put("esquina", new int[][] {{2, 1, 5, 2, 7}, {1, 1, 5, 2, 7}});
        SEALS.put("esquina", new String[] {"minecraft:deepslate_bricks", "minecraft:deepslate_bricks"});
        DOORS.put("forja_if", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("forja_if", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("forja_t", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("forja_t", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("hornos", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("hornos", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("jaula", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("jaula", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("masen", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("masen", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("moldeo", new int[][] {{2, 3, 7, 2, 7}});
        SEALS.put("moldeo", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("sinsalida", new int[][] {{2, 1, 5, 2, 7}});
        SEALS.put("sinsalida", new String[] {"minecraft:deepslate_bricks"});
        DOORS.put("stairs", new int[][] {{3, 1, 5, 2, 7}, {1, 1, 5, 12, 17}});
        SEALS.put("stairs", new String[] {"minecraft:deepslate_bricks", "minecraft:deepslate_bricks"});
        DOORS.put("straight", new int[][] {{3, 1, 5, 2, 7}, {1, 1, 5, 2, 7}});
        SEALS.put("straight", new String[] {"minecraft:deepslate_bricks", "minecraft:deepslate_bricks"});
        DOORS.put("tee", new int[][] {{0, 3, 7, 2, 7}, {3, 3, 7, 2, 7}, {1, 3, 7, 2, 7}});
        SEALS.put("tee", new String[] {"minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:deepslate_bricks"});
        DOORS.put("var2", new int[][] {{0, 3, 7, 2, 7}, {2, 3, 7, 2, 7}, {3, 3, 7, 2, 7}});
        SEALS.put("var2", new String[] {"minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:deepslate_bricks"});
    }
    private DungeonSpots() {
    }

    static int[][] doors(String module) {
        int[][] c = DOORS.get(module);
        return c == null ? new int[0][] : c;
    }

    static String[] seals(String module) {
        String[] c = SEALS.get(module);
        return c == null ? new String[0] : c;
    }

    static int[][] containers(String module) {
        int[][] c = CONTAINERS.get(module);
        return c == null ? new int[0][] : c;
    }
}
