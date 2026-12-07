package com.mutantraisedead.dungeon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Arma el plano de la dungeon: que pieza va donde. No usa nada de Minecraft (solo numeros),
 * asi se puede probar aparte. Las piezas son tus modulos de Minecraft copiados tal cual.
 *
 * Reglas: la arena del jefe va en el centro; todo se une puerta con puerta (5 de ancho);
 * ninguna sala toca a otra sala ni a la arena (solo se llega a ellas por un pasillo);
 * hay una sola escalera que une el piso de arriba con el de abajo; la puerta de la arena
 * esta en el piso de abajo. Direcciones: 0 = norte (-z), 1 = este (+x), 2 = sur (+z), 3 = oeste (-x).
 */
public final class DungeonPlan {
    public enum Kind { CORRIDOR, DEAD_END, ROOM, STAIRS, ARENA }

    /** Una puerta de 5 de ancho en la cara face, desde lo hasta hi (contando a lo largo de esa cara), level 0 = piso de la pieza, 1 = piso de arriba. */
    public record Port(int face, int lo, int hi, int level) {
        int center() {
            return (lo + hi) / 2;
        }
    }

    public record Module(String name, Kind kind, int sx, int sy, int sz, int max, List<Port> ports) {
        public boolean roomLike() {
            return kind == Kind.ROOM || kind == Kind.ARENA;
        }

        public boolean bothFloors() {
            return kind == Kind.STAIRS || kind == Kind.ARENA;
        }
    }

    /** Una pieza puesta: x,z es la esquina de la plantilla (la que usa Minecraft), rot = giros de 90 grados a la derecha. */
    public static final class Piece {
        public final Module m;
        public final int rot;
        public final int x;
        public final int z;
        public final int floor;
        public final int minX;
        public final int maxX;
        public final int minZ;
        public final int maxZ;

        Piece(Module m, int rot, int x, int z, int floor) {
            this.m = m;
            this.rot = rot & 3;
            this.x = x;
            this.z = z;
            this.floor = floor;
            int ax = x + rotX(0, 0, this.rot);
            int az = z + rotZ(0, 0, this.rot);
            int bx = x + rotX(m.sx() - 1, m.sz() - 1, this.rot);
            int bz = z + rotZ(m.sx() - 1, m.sz() - 1, this.rot);
            this.minX = Math.min(ax, bx);
            this.maxX = Math.max(ax, bx);
            this.minZ = Math.min(az, bz);
            this.maxZ = Math.max(az, bz);
        }

        public int wx(int lx, int lz) {
            return x + rotX(lx, lz, rot);
        }

        public int wz(int lx, int lz) {
            return z + rotZ(lx, lz, rot);
        }

        /** La celda de la puerta (en el borde de la pieza) y para donde mira: {x, z, direccion}. */
        public int[] doorCell(Port q) {
            int a = q.center();
            int lx;
            int lz;
            switch (q.face()) {
                case 0: lx = a; lz = 0; break;
                case 1: lx = m.sx() - 1; lz = a; break;
                case 2: lx = a; lz = m.sz() - 1; break;
                default: lx = 0; lz = a; break;
            }
            return new int[] {wx(lx, lz), wz(lx, lz), (q.face() + rot) & 3};
        }
    }

    /** Una puerta que quedo abierta y espera una pieza: cx,cz es la celda donde debe quedar el centro de la puerta de la pieza nueva. */
    public record Open(int cx, int cz, int dir, int level) {
    }

    public static final int[] DX = {0, 1, 0, -1};
    public static final int[] DZ = {-1, 0, 1, 0};
    /** Cuanto sube el segundo piso: es el alto de una pieza (10), asi el techo de abajo y el piso de arriba nunca se pisan. */
    public static final int FLOOR_HEIGHT = 10;
    /** Hasta donde puede llegar la dungeon desde el centro de la arena. */
    public static final int LIMIT = 52;

    private static final Map<String, Module> MODULES = new HashMap<>();
    private static final List<Module> ALL = new ArrayList<>();

    private static void reg(String name, Kind kind, int sx, int sy, int sz, int max, Port... ports) {
        Module m = new Module(name, kind, sx, sy, sz, max, List.of(ports));
        MODULES.put(name, m);
        ALL.add(m);
    }

    static {
        reg("arena", Kind.ARENA, 35, 18, 35, 99, new Port(0, 15, 19, 0));
        reg("stairs", Kind.STAIRS, 16, 19, 7, 99, new Port(3, 1, 5, 0), new Port(1, 1, 5, 1));
        reg("cross", Kind.CORRIDOR, 11, 10, 11, 99, new Port(0, 3, 7, 0), new Port(2, 3, 7, 0), new Port(3, 3, 7, 0), new Port(1, 3, 7, 0));
        reg("tee", Kind.CORRIDOR, 11, 10, 9, 99, new Port(0, 3, 7, 0), new Port(3, 3, 7, 0), new Port(1, 3, 7, 0));
        reg("corner", Kind.CORRIDOR, 9, 10, 9, 99, new Port(0, 3, 7, 0), new Port(3, 3, 7, 0));
        reg("straight", Kind.CORRIDOR, 11, 10, 7, 99, new Port(3, 1, 5, 0), new Port(1, 1, 5, 0));
        reg("var2", Kind.CORRIDOR, 9, 10, 11, 99, new Port(0, 3, 7, 0), new Port(2, 3, 7, 0), new Port(3, 3, 7, 0));
        reg("esquina", Kind.CORRIDOR, 9, 10, 9, 99, new Port(2, 1, 5, 0), new Port(1, 1, 5, 0));
        reg("sinsalida", Kind.DEAD_END, 7, 10, 11, 99, new Port(2, 1, 5, 0));
        reg("masen", Kind.ROOM, 11, 10, 13, 2, new Port(2, 3, 7, 0));
        reg("moldeo", Kind.ROOM, 11, 10, 13, 1, new Port(2, 3, 7, 0));
        reg("jaula", Kind.ROOM, 11, 10, 13, 2, new Port(2, 3, 7, 0));
        reg("forja_if", Kind.ROOM, 11, 10, 11, 1, new Port(2, 3, 7, 0));
        reg("forja_t", Kind.ROOM, 11, 10, 11, 3, new Port(2, 3, 7, 0));
        reg("cofres", Kind.ROOM, 11, 10, 10, 2, new Port(2, 3, 7, 0));
        reg("hornos", Kind.ROOM, 11, 10, 11, 2, new Port(2, 3, 7, 0));
        reg("almacen", Kind.ROOM, 11, 10, 10, 2, new Port(2, 3, 7, 0));
    }

    public static Module module(String name) {
        return MODULES.get(name);
    }

    public static int rotX(int x, int z, int r) {
        switch (r & 3) {
            case 0: return x;
            case 1: return -z;
            case 2: return -x;
            default: return z;
        }
    }

    public static int rotZ(int x, int z, int r) {
        switch (r & 3) {
            case 0: return z;
            case 1: return x;
            case 2: return -z;
            default: return -x;
        }
    }

    // ------------------------------------------------------------------

    private final Random random;
    private final List<Piece> pieces = new ArrayList<>();
    private final List<Open> frontier = new ArrayList<>();
    private final Map<String, Integer> counts = new HashMap<>();
    private boolean stairsPlaced;
    private int lowerCorridors;
    private int upperCorridors;
    private int targetLower;
    private int targetUpper;
    private boolean requireAll = true;

    private DungeonPlan(Random random) {
        this.random = random;
    }

    /** Arma un plano con esa semilla. Si una vez no sale, prueba con otras; siempre devuelve uno valido. */
    public static List<Piece> generate(long seed) {
        for (int attempt = 0; attempt < 3000; attempt++) {
            DungeonPlan plan = new DungeonPlan(new Random(seed * 7919L + attempt * 104729L));
            plan.requireAll = attempt < 1200;
            List<Piece> result = plan.tryGenerate();
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    private List<Piece> tryGenerate() {
        targetLower = 7 + random.nextInt(4);
        targetUpper = 11 + random.nextInt(5);
        Module arena = MODULES.get("arena");
        // la arena queda con su esquina en 0,0 (centro en 17,17)
        Piece a = new Piece(arena, 0, 0, 0, 0);
        pieces.add(a);
        addOpenPorts(a);
        int guard = 0;
        while (!frontier.isEmpty()) {
            if (guard++ > 400) {
                return null;
            }
            Open o = frontier.remove(random.nextInt(frontier.size()));
            if (!stairsPlaced && o.level() == 0 && lowerCorridors >= targetLower && tryStairs(o)) {
                continue;
            }
            int done = o.level() == 0 ? lowerCorridors : upperCorridors;
            int target = o.level() == 0 ? targetLower : targetUpper;
            boolean wantCorridor = done < target && random.nextInt(100) < 85;
            if (wantCorridor && tryCorridor(o)) {
                continue;
            }
            // si no entra nada, la puerta queda mirando a la roca (sin sala): no pasa nada
            tryLeaf(o);
        }
        if (!stairsPlaced) {
            return null;
        }
        if (lowerCorridors < 4 || upperCorridors < 6) {
            return null;
        }
        // hace falta un fin de pasillo en el piso de arriba: ahi va la escalera que sube a la superficie
        boolean upperDead = false;
        for (Piece p : pieces) {
            if (p.m.kind() == Kind.DEAD_END && p.floor == 1) {
                upperDead = true;
            }
        }
        if (!upperDead) {
            return null;
        }
        // que aparezcan todas las salas por lo menos una vez (incluida la forja de Hielo y Fuego)
        if (requireAll) {
            for (Module m : ALL) {
                if (m.kind() == Kind.ROOM && count(m.name()) == 0) {
                    return null;
                }
            }
        }
        return pieces;
    }

    private int count(String name) {
        return counts.getOrDefault(name, 0);
    }

    // --- colocacion ---

    private Piece placement(Module m, Port q, Open o) {
        int rot = ((o.dir() + 2) - q.face()) & 3;
        int qx;
        int qz;
        int a = q.center();
        switch (q.face()) {
            case 0: qx = a; qz = 0; break;
            case 1: qx = m.sx() - 1; qz = a; break;
            case 2: qx = a; qz = m.sz() - 1; break;
            default: qx = 0; qz = a; break;
        }
        int px = o.cx() - rotX(qx, qz, rot);
        int pz = o.cz() - rotZ(qx, qz, rot);
        return new Piece(m, rot, px, pz, o.level() - q.level());
    }

    private boolean fits(Piece p) {
        Piece arena = pieces.get(0);
        int cx = (arena.minX + arena.maxX) / 2;
        int cz = (arena.minZ + arena.maxZ) / 2;
        if (p.minX < cx - LIMIT || p.maxX > cx + LIMIT || p.minZ < cz - LIMIT || p.maxZ > cz + LIMIT) {
            return false;
        }
        if (p.floor < 0 || p.floor > 1) {
            return false;
        }
        for (Piece q : pieces) {
            boolean sameLevel = p.floor == q.floor || p.m.bothFloors() || q.m.bothFloors();
            if (!sameLevel) {
                continue;
            }
            int pad = p.m.roomLike() && q.m.roomLike() ? 1 : 0;
            if (p.minX - pad <= q.maxX && q.minX - pad <= p.maxX && p.minZ - pad <= q.maxZ && q.minZ - pad <= p.maxZ) {
                return false;
            }
        }
        return true;
    }

    private void addOpenPorts(Piece p) {
        for (Port q : p.m.ports()) {
            if (p.m.kind() == Kind.ARENA || p.m.kind() == Kind.STAIRS || !isConnectedPort(p, q)) {
                Open o = openOf(p, q);
                if (p.m.kind() == Kind.ARENA || p.m.kind() == Kind.STAIRS) {
                    frontier.add(o);
                }
            }
        }
    }

    private boolean isConnectedPort(Piece p, Port q) {
        return false;
    }

    private Open openOf(Piece p, Port q) {
        int a = q.center();
        int lx;
        int lz;
        switch (q.face()) {
            case 0: lx = a; lz = 0; break;
            case 1: lx = p.m.sx() - 1; lz = a; break;
            case 2: lx = a; lz = p.m.sz() - 1; break;
            default: lx = 0; lz = a; break;
        }
        int d = (q.face() + p.rot) & 3;
        return new Open(p.wx(lx, lz) + DX[d], p.wz(lx, lz) + DZ[d], d, p.floor + q.level());
    }

    /** Pone la pieza p unida por la puerta usada (usedFace/usedLevel) y agrega sus otras puertas como abiertas. */
    private void commit(Piece p, Port used) {
        pieces.add(p);
        counts.merge(p.m.name(), 1, Integer::sum);
        for (Port q : p.m.ports()) {
            if (q != used) {
                frontier.add(openOf(p, q));
            }
        }
        if (p.m.kind() == Kind.CORRIDOR) {
            if (p.floor == 0) {
                lowerCorridors++;
            } else {
                upperCorridors++;
            }
        }
        if (p.m.kind() == Kind.STAIRS) {
            stairsPlaced = true;
        }
    }

    private static final String[] CORRIDORS = {"straight", "straight", "straight", "cross", "cross", "tee", "tee", "tee", "corner", "corner", "corner", "var2", "var2", "esquina", "esquina"};

    private boolean tryCorridor(Open o) {
        List<String> order = new ArrayList<>(List.of(CORRIDORS));
        java.util.Collections.shuffle(order, random);
        List<String> seen = new ArrayList<>();
        for (String name : order) {
            if (seen.contains(name)) {
                continue;
            }
            seen.add(name);
            Module m = MODULES.get(name);
            List<Port> ports = new ArrayList<>(m.ports());
            java.util.Collections.shuffle(ports, random);
            for (Port q : ports) {
                Piece p = placement(m, q, o);
                if (!fits(p)) {
                    continue;
                }
                // que cada puerta que queda abierta todavia se pueda cerrar con algo
                pieces.add(p);
                boolean ok = true;
                for (Port q2 : m.ports()) {
                    if (q2 != q && !canClose(openOf(p, q2))) {
                        ok = false;
                        break;
                    }
                }
                pieces.remove(pieces.size() - 1);
                if (ok) {
                    commit(p, q);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean tryStairs(Open o) {
        Module m = MODULES.get("stairs");
        Port lower = m.ports().get(0);
        Piece p = placement(m, lower, o);
        if (!fits(p)) {
            return false;
        }
        pieces.add(p);
        Open up = openOf(p, m.ports().get(1));
        boolean ok = canExtend(up);
        pieces.remove(pieces.size() - 1);
        if (!ok) {
            return false;
        }
        commit(p, lower);
        return true;
    }

    /** Hay lugar para seguir con un pasillo recto o algun cierre desde esa puerta? */
    private boolean canExtend(Open o) {
        Module st = MODULES.get("straight");
        for (Port q : st.ports()) {
            Piece p = placement(st, q, o);
            if (fits(p)) {
                return true;
            }
        }
        return false;
    }

    private static final String[] LEAVES = {"masen", "moldeo", "jaula", "forja_if", "forja_t", "cofres", "hornos", "almacen", "sinsalida"};

    private boolean canClose(Open o) {
        Module m = MODULES.get("sinsalida");
        if (fits(placement(m, m.ports().get(0), o))) {
            return true;
        }
        return false;
    }

    private boolean tryLeaf(Open o) {
        List<String> order = new ArrayList<>();
        for (String s : LEAVES) {
            order.add(s);
        }
        java.util.Collections.shuffle(order, random);
        // primero lo que todavia no salio (salas), con prioridad
        order.sort((x, y) -> Integer.compare(priority(x), priority(y)));
        for (String name : order) {
            Module m = MODULES.get(name);
            if (count(name) >= m.max()) {
                continue;
            }
            if (name.equals("forja_if") && random.nextInt(100) < 35) {
                continue;
            }
            Port q = m.ports().get(0);
            Piece p = placement(m, q, o);
            if (fits(p)) {
                commit(p, q);
                return true;
            }
        }
        return false;
    }

    private int priority(String name) {
        if (name.equals("sinsalida")) {
            return 1;
        }
        return count(name) == 0 ? 0 : 1;
    }

    /**
     * Las puertas que no dan a otra puerta (quedaron mirando a la roca o a la pared de otra pieza).
     * Devuelve pares {indice de la pieza, indice de la puerta dentro de la pieza}; esas puertas se tapan al construir.
     */
    public static List<int[]> unmatchedDoors(List<Piece> plan) {
        List<int[]> result = new ArrayList<>();
        for (int i = 0; i < plan.size(); i++) {
            Piece p = plan.get(i);
            for (int j = 0; j < p.m.ports().size(); j++) {
                Port q = p.m.ports().get(j);
                int[] e = p.doorCell(q);
                int ox = e[0] + DX[e[2]];
                int oz = e[1] + DZ[e[2]];
                int level = p.floor + q.level();
                boolean matched = false;
                for (int k = 0; k < plan.size() && !matched; k++) {
                    if (k == i) {
                        continue;
                    }
                    Piece o = plan.get(k);
                    for (Port q2 : o.m.ports()) {
                        int[] e2 = o.doorCell(q2);
                        if (e2[0] == ox && e2[1] == oz && o.floor + q2.level() == level
                                && e2[0] + DX[e2[2]] == e[0] && e2[1] + DZ[e2[2]] == e[1]) {
                            matched = true;
                            break;
                        }
                    }
                }
                if (!matched) {
                    result.add(new int[] {i, j});
                }
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Ayudas para probar y para dibujar

    public static int[] bounds(List<Piece> plan) {
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (Piece p : plan) {
            minX = Math.min(minX, p.minX);
            minZ = Math.min(minZ, p.minZ);
            maxX = Math.max(maxX, p.maxX);
            maxZ = Math.max(maxZ, p.maxZ);
        }
        return new int[] {minX, minZ, maxX, maxZ};
    }
}
