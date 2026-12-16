package com.mutantraisedead.spear;

import com.mutantraisedead.MutantRaiseDead;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Las bolas de fuego de la Lanza de fuego (lado del servidor).
 * El jugador mantiene la tecla (X por defecto) con la lanza en la mano: 1 bola si solo la toca, una mas cada 25 ticks (1,25 s)
 * mantenida, hasta 5 bolas a los 100 ticks (5 s). Al soltar, las bolas salen de a una, cada 3 ticks, hacia donde mira el jugador.
 * Despues hay que esperar un rato (2 s + 0,5 s por cada bola) para volver a tirar. Cada bola gasta 1 de durabilidad.
 */
@Mod.EventBusSubscriber(modid = MutantRaiseDead.MODID)
public final class SpearFire {
    /** Cuanto hay que mantener la tecla para el maximo (5 segundos). */
    public static final int MAX_CHARGE = 100;
    public static final int MAX_BALLS = 5;
    private static final int TICKS_PER_BALL = 25;
    private static final int SHOT_INTERVAL = 3;

    private static final class Volley {
        int left;
        int wait;

        Volley(int left) {
            this.left = left;
        }
    }

    private static final Map<UUID, Volley> VOLLEYS = new HashMap<>();
    private static final Map<UUID, Long> READY_AT = new HashMap<>();

    private SpearFire() {
    }

    /** Cuantas bolas salen si se mantuvo la tecla este tiempo. */
    public static int ballsFor(int chargeTicks) {
        return Mth.clamp(1 + chargeTicks / TICKS_PER_BALL, 1, MAX_BALLS);
    }

    /** El jugador solto la tecla: si tiene la lanza en la mano y no esta recargando, empieza la rafaga. */
    static void request(ServerPlayer player, int chargeTicks) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        InteractionHand hand = null;
        if (player.getMainHandItem().is(ModSpear.FIRE_SPEAR.get())) {
            hand = InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem().is(ModSpear.FIRE_SPEAR.get())) {
            hand = InteractionHand.OFF_HAND;
        }
        if (hand == null) {
            return;
        }
        UUID id = player.getUUID();
        long now = player.serverLevel().getGameTime();
        Long ready = READY_AT.get(id);
        if (VOLLEYS.containsKey(id) || (ready != null && now < ready)) {
            long left = ready == null ? 1L : Math.max(1L, ready - now);
            player.displayClientMessage(Component.translatable("message.mutantraisedead.spear_cooldown", (left + 19L) / 20L), true);
            return;
        }
        int balls = ballsFor(Mth.clamp(chargeTicks, 0, MAX_CHARGE));
        VOLLEYS.put(id, new Volley(balls));
        READY_AT.put(id, now + 40L + 10L * balls);
        ItemStack held = player.getItemInHand(hand);
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        held.hurtAndBreak(balls, player, p -> p.broadcastBreakEvent(slot));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        Volley volley = VOLLEYS.get(id);
        if (volley == null) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            VOLLEYS.remove(id);
            return;
        }
        if (volley.wait > 0) {
            volley.wait--;
            return;
        }
        shoot(player);
        volley.left--;
        volley.wait = SHOT_INTERVAL - 1;
        if (volley.left <= 0) {
            VOLLEYS.remove(id);
        }
    }

    private static void shoot(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(look.scale(1.2D)).add(0.0D, -0.25D, 0.0D);
        SpearFireball ball = new SpearFireball(level, player, look.x, look.y, look.z);
        ball.setPos(origin.x, origin.y, origin.z);
        level.addFreshEntity(ball);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        VOLLEYS.remove(event.getEntity().getUUID());
        READY_AT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        VOLLEYS.clear();
        READY_AT.clear();
    }
}
