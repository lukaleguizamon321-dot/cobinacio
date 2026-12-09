package com.mutantraisedead.crab;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Esqueleto del jefe de carbon: lee CoalBossRigData y arma las piezas moviles con sus padres, puntos de giro y caras.
 * No usa nada de Minecraft (solo Java), asi se puede probar aparte.
 */
final class CoalBossRig {
    /** Orden que espera CoalBossPose (si el modelo cambia de orden, el juego avisa al arrancar en vez de animar mal). */
    static final String[] EXPECTED = {
            "root", "body", "eyes",
            "leg0_0", "leg0_1", "leg0_2", "leg1_0", "leg1_1", "leg1_2",
            "leg2_0", "leg2_1", "leg2_2", "leg3_0", "leg3_1", "leg3_2",
            "clawP_arm", "clawP_hand", "clawN_arm", "clawN_hand"};

    static final class Quad {
        float nx;
        float ny;
        float nz;
        final float[] v = new float[20];
    }

    static final class Part {
        final String name;
        final int parent;
        final float px;
        final float py;
        final float pz;
        final List<Quad> quads = new ArrayList<>();
        final List<Integer> children = new ArrayList<>();

        Part(String name, int parent, float px, float py, float pz) {
            this.name = name;
            this.parent = parent;
            this.px = px;
            this.py = py;
            this.pz = pz;
        }
    }

    private CoalBossRig() {
    }

    static Part[] load(String[] chunks) {
        List<Part> parts = new ArrayList<>();
        Map<String, Integer> index = new HashMap<>();
        for (String chunk : chunks) {
            for (String raw : chunk.split("\n")) {
                String line = raw.trim();
                if (line.isEmpty()) {
                    continue;
                }
                String[] t = line.split("\\s+");
                if (t[0].equals("G")) {
                    int parent = t[2].equals("-") ? -1 : index.get(t[2]);
                    Part p = new Part(t[1], parent, Float.parseFloat(t[3]), Float.parseFloat(t[4]), Float.parseFloat(t[5]));
                    index.put(p.name, parts.size());
                    if (parent >= 0) {
                        parts.get(parent).children.add(parts.size());
                    }
                    parts.add(p);
                } else {
                    Quad q = new Quad();
                    q.nx = Float.parseFloat(t[2]);
                    q.ny = Float.parseFloat(t[3]);
                    q.nz = Float.parseFloat(t[4]);
                    for (int k = 0; k < 20; k++) {
                        q.v[k] = Float.parseFloat(t[5 + k]);
                    }
                    parts.get(index.get(t[1])).quads.add(q);
                }
            }
        }
        if (parts.size() != EXPECTED.length) {
            throw new IllegalStateException("El modelo del jefe de carbon tiene " + parts.size() + " piezas y se esperaban " + EXPECTED.length);
        }
        for (int i = 0; i < EXPECTED.length; i++) {
            if (!EXPECTED[i].equals(parts.get(i).name)) {
                throw new IllegalStateException("Pieza " + i + " del jefe de carbon: se esperaba " + EXPECTED[i] + " y es " + parts.get(i).name);
            }
        }
        return parts.toArray(new Part[0]);
    }
}
