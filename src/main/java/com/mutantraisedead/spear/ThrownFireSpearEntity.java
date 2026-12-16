package com.mutantraisedead.spear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * La Lanza de fuego mientras vuela. Sale hacia donde mira el jugador en linea recta, hasta RANGE bloques.
 *  - Si choca con una criatura: le hace DAMAGE de dano, la prende fuego y vuelve.
 *  - Si choca con un bloque o llega al final del recorrido: vuelve.
 * Al volver, la lanza entra sola al inventario (a la ranura de donde salio), con su desgaste y sus encantamientos.
 * Si algo sale mal (el jugador murio, se desconecto, la entidad se borra) se suelta como objeto en el suelo.
 * Cada golpe o choque gasta 1 de durabilidad de la lanza.
 */
public class ThrownFireSpearEntity extends Projectile {
    private static final EntityDataAccessor<ItemStack> DATA_STACK =
            SynchedEntityData.defineId(ThrownFireSpearEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_RETURNING =
            SynchedEntityData.defineId(ThrownFireSpearEntity.class, EntityDataSerializers.BOOLEAN);

    /** Bloques por tick (20 ticks = 1 segundo) de ida y de vuelta. */
    private static final double OUT_SPEED = 2.0D;
    private static final double BACK_SPEED = 1.6D;
    /** Hasta donde llega antes de volver (bloques). */
    private static final double RANGE = 28.0D;
    private static final float DAMAGE = 10.0F;
    private static final int FIRE_SECONDS = 6;
    private static final double CATCH_DISTANCE = 1.5D;
    private static final int MAX_RETURN_TICKS = 100;
    private static final int MAX_LIFE_TICKS = 400;

    /** Ranura del inventario de donde salio (0 a 8 = barra, 40 = mano izquierda). */
    private int slot = -1;
    private double travelled;
    private int returnTicks;
    /** true cuando la lanza ya volvio al inventario, se rompio o se solto en el suelo. */
    private boolean finished;

    public ThrownFireSpearEntity(EntityType<? extends ThrownFireSpearEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Lanza la lanza (la copia que se saco de la mano) hacia donde mira el jugador. */
    public void launch(net.minecraft.world.entity.LivingEntity owner, ItemStack stack, int slot) {
        setOwner(owner);
        this.entityData.set(DATA_STACK, stack);
        this.slot = slot;
        Vec3 look = owner.getLookAngle();
        Vec3 eye = owner.getEyePosition();
        setPos(eye.x + look.x * 0.7D, eye.y - 0.25D + look.y * 0.7D, eye.z + look.z * 0.7D);
        setDeltaMovement(look.scale(OUT_SPEED));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STACK, ItemStack.EMPTY);
        this.entityData.define(DATA_RETURNING, Boolean.FALSE);
    }

    public ItemStack getStack() {
        return this.entityData.get(DATA_STACK);
    }

    public boolean isReturning() {
        return this.entityData.get(DATA_RETURNING);
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && SpearTargets.canHit(getOwner(), target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            // el cliente solo sigue la velocidad que le manda el servidor
            Vec3 v = getDeltaMovement();
            setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0.0D, 0.0D, 0.0D);
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0.0D, 0.02D, 0.0D);
            }
            return;
        }
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (tickCount > MAX_LIFE_TICKS) {
            discard();
            return;
        }
        if (isReturning()) {
            tickReturn(serverLevel);
        } else {
            tickOut(serverLevel);
        }
    }

    private void tickOut(ServerLevel level) {
        Entity owner = getOwner();
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() == HitResult.Type.BLOCK) {
            onBlockHit(level, (BlockHitResult) hit);
            return;
        }
        if (hit.getType() == HitResult.Type.ENTITY) {
            onEntityHit(level, (EntityHitResult) hit);
            return;
        }
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        travelled += v.length();
        if (tickCount % 4 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 1.2F);
        }
        if (travelled >= RANGE) {
            startReturn();
        }
    }

    private void onBlockHit(ServerLevel level, BlockHitResult hit) {
        setPos(hit.getLocation());
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.0F, 0.9F);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 14, 0.3D, 0.3D, 0.3D, 0.05D);
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 6, 0.2D, 0.2D, 0.2D, 0.02D);
        if (wear(level, 1)) {
            startReturn();
        }
    }

    private void onEntityHit(ServerLevel level, EntityHitResult hit) {
        Entity target = hit.getEntity();
        Entity owner = getOwner();
        setPos(hit.getLocation());
        DamageSource source = level.damageSources().thrown(this, owner == null ? this : owner);
        if (target.hurt(source, DAMAGE)) {
            target.setSecondsOnFire(FIRE_SECONDS);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 0.9F);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 16, 0.3D, 0.3D, 0.3D, 0.06D);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 8, 0.25D, 0.25D, 0.25D, 0.3D);
        if (wear(level, 1)) {
            startReturn();
        }
    }

    /** Gasta durabilidad. Devuelve false si la lanza se rompio (y la entidad ya se borro). */
    private boolean wear(ServerLevel level, int amount) {
        ItemStack stack = getStack().copy();
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            return true;
        }
        int damage = stack.getDamageValue() + amount;
        if (damage >= stack.getMaxDamage()) {
            finished = true;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F);
            this.entityData.set(DATA_STACK, ItemStack.EMPTY);
            discard();
            return false;
        }
        stack.setDamageValue(damage);
        this.entityData.set(DATA_STACK, stack);
        return true;
    }

    private void startReturn() {
        this.entityData.set(DATA_RETURNING, Boolean.TRUE);
        this.returnTicks = 0;
    }

    private void tickReturn(ServerLevel level) {
        Entity owner = getOwner();
        if (owner == null || !owner.isAlive() || owner.level() != level) {
            discard();
            return;
        }
        returnTicks++;
        Vec3 goal = owner.position().add(0.0D, owner.getBbHeight() * 0.6D, 0.0D);
        Vec3 delta = goal.subtract(position());
        double distance = delta.length();
        if (distance <= CATCH_DISTANCE || returnTicks > MAX_RETURN_TICKS) {
            catchBy(level, owner);
            return;
        }
        Vec3 step = delta.scale(Math.min(BACK_SPEED, distance) / distance);
        setDeltaMovement(step);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
        if (tickCount % 4 == 0) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 1.5F);
        }
    }

    /** La lanza llega al jugador: vuelve a la ranura de donde salio (o a cualquier ranura libre; si esta lleno, al suelo). */
    private void catchBy(ServerLevel level, Entity owner) {
        ItemStack stack = getStack();
        finished = true;
        if (!stack.isEmpty()) {
            if (owner instanceof Player player) {
                Inventory inventory = player.getInventory();
                if (slot >= 0 && slot < inventory.getContainerSize() && inventory.getItem(slot).isEmpty()) {
                    inventory.setItem(slot, stack);
                } else if (!inventory.add(stack)) {
                    player.drop(stack, false);
                }
            } else {
                spawnAtLocation(stack);
            }
            level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        discard();
    }

    /** Pase lo que pase (jugador muerto o desconectado, /kill, etc.), la lanza no se pierde: queda tirada donde esta. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !finished && reason.shouldDestroy()) {
            finished = true;
            ItemStack stack = getStack();
            if (!stack.isEmpty()) {
                spawnAtLocation(stack);
            }
        }
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Spear", getStack().save(new CompoundTag()));
        tag.putInt("Slot", slot);
        tag.putBoolean("Returning", isReturning());
        tag.putDouble("Travelled", travelled);
        tag.putInt("ReturnTicks", returnTicks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_STACK, ItemStack.of(tag.getCompound("Spear")));
        this.slot = tag.getInt("Slot");
        this.entityData.set(DATA_RETURNING, tag.getBoolean("Returning"));
        this.travelled = tag.getDouble("Travelled");
        this.returnTicks = tag.getInt("ReturnTicks");
    }
}
