package com.mutantraisedead.spear;

import com.mojang.blaze3d.platform.InputConstants;
import com.mutantraisedead.MutantRaiseDead;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** La tecla de las bolas de fuego de la Lanza de fuego (por defecto X; se cambia en Opciones > Controles > Cobinatio). Solo existe en el cliente. */
@Mod.EventBusSubscriber(modid = MutantRaiseDead.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SpearKeys {
    public static final KeyMapping FIRE = new KeyMapping("key.mutantraisedead.spear_fire", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, InputConstants.KEY_X, "key.categories.mutantraisedead");

    private SpearKeys() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(FIRE);
    }
}
