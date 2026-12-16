package com.mutantraisedead.spear;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: "solte la tecla de bolas de fuego despues de mantenerla este tiempo (en ticks)". El servidor decide cuantas salen. */
public class SpearFirePacket {
    private final int charge;

    public SpearFirePacket(int charge) {
        this.charge = charge;
    }

    public static SpearFirePacket decode(FriendlyByteBuf buf) {
        return new SpearFirePacket(buf.readVarInt());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(charge);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                SpearFire.request(player, charge);
            }
        });
        return true;
    }
}
