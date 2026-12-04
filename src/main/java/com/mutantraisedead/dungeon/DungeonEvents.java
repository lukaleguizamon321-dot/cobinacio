package com.mutantraisedead.dungeon;

import com.mutantraisedead.MutantRaiseDead;
import com.mutantraisedead.crab.AmethystCrabBossEntity;
import com.mutantraisedead.crab.CoalCrabBossEntity;
import com.mutantraisedead.crab.CopperCrabBossEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Reglas de la arena: mientras el jefe siga vivo, la zona de la arena es indestructible (en supervivencia).
 * Cuando el jefe muere, la zona se abre.
 */
@Mod.EventBusSubscriber(modid = MutantRaiseDead.MODID)
public final class DungeonEvents {
    private DungeonEvents() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameTime() % 40L == 0L) {
            DungeonData.drain(level);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player player = event.getPlayer();
        if (player != null && player.isCreative()) {
            return;
        }
        if (DungeonData.isLocked(level, event.getPos())) {
            event.setCanceled(true);
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.mutantraisedead.arena_locked"), true);
            }
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        event.getAffectedBlocks().removeIf(pos -> DungeonData.isLocked(level, pos));
    }

    @SubscribeEvent
    public static void onBossDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(dead instanceof CoalCrabBossEntity || dead instanceof CopperCrabBossEntity || dead instanceof AmethystCrabBossEntity)) {
            return;
        }
        if (DungeonData.markCleared(level, dead.blockPosition())) {
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(dead) <= 64.0D * 64.0D) {
                    player.displayClientMessage(Component.translatable("message.mutantraisedead.arena_unlocked"), false);
                }
            }
        }
    }
}
