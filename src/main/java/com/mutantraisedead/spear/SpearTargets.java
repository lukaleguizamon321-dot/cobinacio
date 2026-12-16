package com.mutantraisedead.spear;

import com.mutantraisedead.GuardHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.jetbrains.annotations.Nullable;

/** A quien puede lastimar la lanza (volando) y sus bolas de fuego: no al jugador, ni a sus mascotas y aliados, ni a los soportes de armadura. */
final class SpearTargets {
    private SpearTargets() {
    }

    static boolean canHit(@Nullable Entity owner, Entity target) {
        if (!(target instanceof LivingEntity living) || target == owner || !living.isAlive() || living.isSpectator()) {
            return false;
        }
        if (target instanceof ArmorStand || GuardHandler.isAllied(target)) {
            return false;
        }
        if (owner != null) {
            if (GuardHandler.isPet(target) && owner.getUUID().equals(GuardHandler.ownerIdOf(target))) {
                return false;
            }
            if (target instanceof TamableAnimal pet && owner instanceof LivingEntity ownerLiving && pet.isOwnedBy(ownerLiving)) {
                return false;
            }
        }
        return true;
    }
}
