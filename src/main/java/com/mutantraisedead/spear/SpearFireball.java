package com.mutantraisedead.spear;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * La bola de fuego de la lanza: igual a la del blaze (5 de dano y prende fuego), pero no prende fuego a los bloques
 * (para no quemarte la casa) y no le pega a tus mascotas ni a tus aliados.
 */
public class SpearFireball extends SmallFireball {
    public SpearFireball(Level level, LivingEntity owner, double x, double y, double z) {
        super(level, owner, x, y, z);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && SpearTargets.canHit(getOwner(), target);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        // sin fuego en los bloques; la bola desaparece igual al chocar (lo hace onHit)
    }
}
