package com.mutantraisedead.spear;

import com.mutantraisedead.MutantRaiseDead;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lado del cliente de la Lanza de fuego: cuenta cuanto se mantiene la tecla de bolas de fuego (con la lanza en la mano),
 * muestra cuantas bolas van a salir y, al soltar, se lo avisa al servidor.
 */
@Mod.EventBusSubscriber(modid = MutantRaiseDead.MODID, value = Dist.CLIENT)
public final class SpearClientEvents {
    private static int charge;

    private SpearClientEvents() {
    }

    private static boolean holdsSpear(Player player) {
        return player.getMainHandItem().is(ModSpear.FIRE_SPEAR.get()) || player.getOffhandItem().is(ModSpear.FIRE_SPEAR.get());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        // se vacian los "clics" acumulados de la tecla para que no se junten
        while (SpearKeys.FIRE.consumeClick()) {
            // nada: lo que importa es si esta apretada ahora
        }
        boolean charging = player != null && mc.screen == null && SpearKeys.FIRE.isDown() && holdsSpear(player);
        if (charging) {
            charge = Math.min(charge + 1, SpearFire.MAX_CHARGE);
            int balls = SpearFire.ballsFor(charge);
            if (charge == 1 || charge % 5 == 0) {
                String key = balls >= SpearFire.MAX_BALLS ? "message.mutantraisedead.spear_charge_max" : "message.mutantraisedead.spear_charge";
                player.displayClientMessage(Component.translatable(key, balls), true);
            }
            if (charge % 3 == 0) {
                double angle = player.getYRot() * Mth.DEG_TO_RAD;
                double x = player.getX() - Mth.sin(angle) * 0.8D;
                double z = player.getZ() + Mth.cos(angle) * 0.8D;
                player.level().addParticle(ParticleTypes.FLAME, x, player.getY() + 1.2D, z, 0.0D, 0.03D, 0.0D);
            }
        } else if (charge > 0) {
            if (player != null && holdsSpear(player)) {
                SpearNetwork.sendFire(charge);
            }
            charge = 0;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        charge = 0;
    }
}
