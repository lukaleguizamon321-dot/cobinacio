package com.mutantraisedead.spear;

import com.mutantraisedead.MutantRaiseDead;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registra el dibujo de la lanza lanzada (solo en el cliente). */
@Mod.EventBusSubscriber(modid = MutantRaiseDead.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SpearClientSetup {
    private SpearClientSetup() {
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModSpear.THROWN_SPEAR.get(), ThrownFireSpearRenderer::new);
    }
}
