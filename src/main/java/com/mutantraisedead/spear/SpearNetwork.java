package com.mutantraisedead.spear;

import com.mutantraisedead.MutantRaiseDead;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** El canal de mensajes de la Lanza de fuego (tecla de bolas de fuego -> servidor). */
public final class SpearNetwork {
    private static SimpleChannel channel;

    private SpearNetwork() {
    }

    public static void register() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.ChannelBuilder
                .named(ResourceLocation.fromNamespaceAndPath(MutantRaiseDead.MODID, "spear"))
                .networkProtocolVersion(() -> "1.0")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        channel.messageBuilder(SpearFirePacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .decoder(SpearFirePacket::decode)
                .encoder(SpearFirePacket::toBytes)
                .consumerMainThread(SpearFirePacket::handle)
                .add();
    }

    /** Lo llama el cliente al soltar la tecla (charge = cuantos ticks la mantuvo). */
    public static void sendFire(int charge) {
        channel.sendToServer(new SpearFirePacket(charge));
    }
}
