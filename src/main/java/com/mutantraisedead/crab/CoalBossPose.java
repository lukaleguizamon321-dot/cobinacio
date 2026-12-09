package com.mutantraisedead.crab;

/**
 * Poses del jefe de carbon: calcula cuanto gira cada pieza articulada segun lo que esta haciendo.
 * No usa nada de Minecraft (solo matematica), asi se puede probar aparte.
 *
 * Las rotaciones estan en radianes y en los mismos ejes que en Blockbench (Y arriba, el frente es -Z):
 *  - rx > 0 levanta lo que apunta hacia adelante (por ejemplo las pinzas),
 *  - ry > 0 gira hacia la izquierda (visto desde arriba),
 *  - rz > 0 levanta lo que apunta hacia +X (las patas del lado derecho del modelo).
 * Piezas (mismo orden que CoalBossRigData): 0 root, 1 body, 2 eyes, patas 3 + 3*pata + tramo
 * (pata 0/1 = lado +X delante/atras, pata 2/3 = lado -X atras/delante; tramo 0 muslo, 1 antepierna, 2 pie),
 * 15 clawP_arm, 16 clawP_hand, 17 clawN_arm, 18 clawN_hand.
 */
final class CoalBossPose {
    static final int COUNT = 19;
    static final int ROOT = 0;
    static final int BODY = 1;
    static final int CLAW_P_ARM = 15;
    static final int CLAW_P_HAND = 16;
    static final int CLAW_N_ARM = 17;
    static final int CLAW_N_HAND = 18;

    static final int ACTION_IDLE = 0;
    static final int ACTION_AWAKEN = 1;
    static final int ACTION_FIREBALL = 2;
    static final int ACTION_CHARGE_WINDUP = 3;
    static final int ACTION_CHARGING = 4;
    static final int ACTION_FLAME_WINDUP = 5;
    static final int ACTION_FLAMING = 6;
    static final int ACTION_STUNNED = 7;

    static final int AWAKEN_TICKS = 60;
    /** Cuanto dura la muerte (3 segundos). */
    static final int DEATH_TICKS = 60;
    /** Cuanto se hunde (en bloques del modelo) mientras sale del suelo. */
    static final float AWAKEN_DEPTH = 5.4F;

    final float[] rx = new float[COUNT];
    final float[] ry = new float[COUNT];
    final float[] rz = new float[COUNT];
    /** Desplazamiento vertical de todo el cuerpo, en bloques del modelo (positivo = sube). */
    float dy;

    static int leg(int pata, int tramo) {
        return 3 + 3 * pata + tramo;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    /** Sube de 0 a 1 de forma suave entre a y b. */
    private static float smooth(float a, float b, float v) {
        float x = clamp((v - a) / (b - a), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static float lerp(float a, float b, float f) {
        return a + (b - a) * f;
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float cos(float v) {
        return (float) Math.cos(v);
    }

    /**
     * @param action      accion actual (ACTION_*)
     * @param t           ticks que lleva la accion (con decimales)
     * @param limbSwing   fase de caminata del juego
     * @param walk        cuanto camina, de 0 a 1
     * @param age         edad en ticks (con decimales)
     * @param hurt        true un momento despues de recibir un golpe
     * @param death       ticks que lleva muriendo (con decimales), o -1 si esta vivo
     */
    void compute(int action, float t, float limbSwing, float walk, float age, boolean hurt, float death) {
        java.util.Arrays.fill(rx, 0.0F);
        java.util.Arrays.fill(ry, 0.0F);
        java.util.Arrays.fill(rz, 0.0F);
        dy = 0.0F;

        // ---- valores de cada accion (de 0 a 1 cuanto esta metida en la pose) ----
        float clawsUp = 0.0F;      // pinzas en alto
        float spread = 0.0F;       // pinzas abiertas hacia los costados (negativo: juntas)
        float crouch = 0.0F;       // cuerpo agachado, patas flexionadas
        float lean = 0.0F;         // inclinacion del cuerpo (positivo: hacia atras)
        float shake = 0.0F;        // temblor
        float legLift = 0.0F;      // patas levantadas (negativo: abiertas hacia abajo)
        float walkSpeed = 1.1F;
        float walkAmp = walk;
        float armN = 0.0F;         // extra para la pinza izquierda (-X)
        float armP = 0.0F;         // extra para la pinza derecha (+X)

        switch (action) {
            case ACTION_AWAKEN -> {
                float u = clamp(t / AWAKEN_TICKS, 0.0F, 1.0F);
                float rise = smooth(0.0F, 0.6F, u);
                // sale del suelo; mientras sube las patas estan abiertas y las pinzas bajas
                dy = -AWAKEN_DEPTH * (1.0F - rise);
                crouch = 0.5F * (1.0F - rise);
                legLift = -0.5F * (1.0F - rise);
                spread = 0.6F * (1.0F - rise);
                // al final: pinza izquierda bien alta, la derecha baja, y un rugido con temblor
                float roar = smooth(0.55F, 0.8F, u);
                armN = 1.4F * roar;
                armP = 0.15F * roar;
                lean = 0.14F * roar;
                shake = roar * 0.6F;
                // dos pisotones
                float stomp = roar * Math.max(0.0F, sin(u * 40.0F));
                legLift += stomp * 0.25F;
            }
            case ACTION_FIREBALL -> {
                clawsUp = 0.9F;
                spread = 0.2F;
                crouch = 0.15F;
                lean = 0.06F;
            }
            case ACTION_CHARGE_WINDUP -> {
                float e = smooth(0.0F, 10.0F, t);
                crouch = 0.8F * e;
                clawsUp = 1.1F * e;
                spread = 0.55F * e;
                lean = -0.1F * e;
                shake = e;
                walkAmp = 0.0F;
            }
            case ACTION_CHARGING -> {
                walkSpeed = 1.9F;
                walkAmp = Math.max(walk, 0.9F);
                clawsUp = 0.35F;
                spread = -0.35F;
                lean = -0.12F;
                crouch = 0.25F;
            }
            case ACTION_FLAME_WINDUP -> {
                float e = smooth(0.0F, 14.0F, t);
                clawsUp = 0.75F * e;
                spread = 0.6F * e;
                lean = 0.14F * e;
                crouch = 0.3F * e;
                shake = 0.4F * e;
                walkAmp = 0.0F;
            }
            case ACTION_FLAMING -> {
                clawsUp = 0.75F;
                spread = 0.6F + 0.35F * sin(age * 0.25F);
                lean = 0.14F;
                crouch = 0.3F;
                shake = 0.5F;
                walkAmp = 0.0F;
            }
            case ACTION_STUNNED -> {
                float e = smooth(0.0F, 6.0F, t);
                crouch = 0.7F * e;
                legLift = -0.35F * e;
                clawsUp = -0.35F * e;
                spread = 0.5F * e;
                shake = 0.5F;
                walkAmp = 0.0F;
            }
            default -> {
                if (hurt) {
                    clawsUp = 0.7F;
                    spread = 0.25F + 0.2F * sin(age * 1.6F);
                    shake = 0.3F;
                }
            }
        }

        // ---- patas: marcha de cangrejo, de a pares en diagonal ----
        for (int i = 0; i < 4; i++) {
            float side = i < 2 ? 1.0F : -1.0F;
            float phase = (i == 0 || i == 2) ? 0.0F : (float) Math.PI;
            float s = limbSwing * walkSpeed + phase;
            float sweep = cos(s) * 0.22F * walkAmp;
            float lift = Math.max(0.0F, sin(s)) * walkAmp;
            float idle = sin(age * 0.1F + i * 1.7F) * 0.015F;
            float tremble = sin(age * 2.3F + i * 2.1F) * 0.03F * shake;
            ry[leg(i, 0)] = side * sweep;
            rz[leg(i, 0)] = side * (lift * 0.22F + idle + legLift * 0.4F + tremble - crouch * 0.25F);
            rz[leg(i, 1)] = side * (lift * 0.5F + crouch * 0.45F + legLift * 0.3F);
            rz[leg(i, 2)] = side * (-lift * 0.35F - crouch * 0.2F);
        }

        // ---- pinzas: brazo desde el hombro, mano desde el codo ----
        float wob = sin(age * 0.12F);
        for (int i = 0; i < 2; i++) {
            int arm = i == 0 ? CLAW_P_ARM : CLAW_N_ARM;
            int hand = arm + 1;
            float sideC = i == 0 ? 1.0F : -1.0F;
            float extra = i == 0 ? armP : armN;
            float flap = sin(age * 1.4F + i * 3.14F);
            rx[arm] = 0.42F + wob * 0.03F + clawsUp * (1.1F + 0.3F * flap * (action == ACTION_FIREBALL ? 1.0F : 0.0F)) + extra
                    + sin(age * 2.2F + i) * 0.05F * shake;
            ry[arm] = -sideC * (0.06F + spread * 0.7F + sin(age * 0.09F + i * 1.3F) * 0.05F);
            // la mano sigue al brazo un poco mas, asi la pinza apunta hacia arriba cuando se levanta
            rx[hand] = 0.5F * (rx[arm] - 0.42F) + sin(age * 0.15F + i) * 0.03F;
        }

        // ---- cuerpo ----
        rx[BODY] += sin(age * 0.07F) * 0.015F - lean;
        rz[BODY] += sin(limbSwing * 1.1F) * 0.015F * walk + sin(age * 2.4F) * 0.03F * shake;
        dy += -crouch * 0.28F - Math.abs(cos(limbSwing * walkSpeed)) * (-0.06F) * walkAmp;

        if (death >= 0.0F) {
            applyDeath(death);
        }
    }

    /**
     * Muerte: tambalea con las pinzas arriba, pega un salto, se da vuelta panza arriba mientras encoge las patas,
     * cae, apoya las pinzas y queda con las patas temblando. Los tiempos se ajustaron para que nada se meta en el piso.
     */
    private void applyDeath(float d) {
        float u = clamp(d / DEATH_TICKS, 0.0F, 1.0F);
        float p1 = smooth(0.0F, 0.3F, u);       // pinzas arriba y tambaleo
        float flip = smooth(0.5F, 0.69F, u);    // vuelta
        float fold = smooth(0.45F, 0.65F, u);   // patas encogidas hacia la panza
        float claws = smooth(0.54F, 0.77F, u);  // las pinzas caen hacia un costado y se apoyan
        float land = smooth(0.58F, 0.7F, u);    // baja hasta quedar apoyado en el piso
        float settle = smooth(0.8F, 1.0F, u);   // ya esta panza arriba: las patas tiemblan
        float jump = clamp((u - 0.3F) / 0.53F, 0.0F, 1.0F);

        for (int i = 0; i < 2; i++) {
            int arm = i == 0 ? CLAW_P_ARM : CLAW_N_ARM;
            float sideC = i == 0 ? 1.0F : -1.0F;
            rx[arm] = lerp(rx[arm], 1.9F, p1);
            rx[arm] = lerp(rx[arm], 0.8F, claws) + sin(d * 1.3F + i) * 0.08F * p1 * (1.0F - claws);
            ry[arm] = lerp(ry[arm], -sideC * 0.5F, claws);
            rx[arm + 1] = lerp(rx[arm + 1], 0.6F, claws);
        }
        for (int i = 0; i < 4; i++) {
            float side = i < 2 ? 1.0F : -1.0F;
            rz[leg(i, 0)] -= side * 0.45F * fold;
            rz[leg(i, 1)] -= side * 0.9F * fold;
            rz[leg(i, 2)] -= side * 0.7F * fold;
            float twitch = sin(d * 1.1F + i * 1.7F) * settle * (1.0F - 0.5F * settle);
            rz[leg(i, 0)] += side * twitch * 0.12F;
            rz[leg(i, 1)] += side * twitch * 0.10F;
        }
        rz[ROOT] = (float) Math.PI * flip + sin(d * 0.9F) * 0.04F * p1 * (1.0F - flip);
        dy += 0.1F * p1 * (1.0F - flip) + sin((float) Math.PI * jump) * 1.9F - 2.6F * land;
    }
}
