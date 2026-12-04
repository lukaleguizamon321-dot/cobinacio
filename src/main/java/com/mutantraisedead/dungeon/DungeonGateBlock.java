package com.mutantraisedead.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * La reja de la entrada de la arena del jefe. Es como una reja de hierro, pero no se rompe (ni con picos ni con explosiones):
 * se abre con la llave (boton derecho con la llave en la mano), y desaparece toda junta.
 */
public class DungeonGateBlock extends IronBarsBlock {
    public DungeonGateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(ModDungeon.DUNGEON_KEY.get())) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.mutantraisedead.gate_locked"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            open(level, pos);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.5F, 0.6F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Saca todos los bloques de reja que estan pegados entre si. */
    private void open(Level level, BlockPos start) {
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty() && seen.size() < 400) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (!seen.contains(n) && level.getBlockState(n).is(this)) {
                    seen.add(n);
                    queue.add(n);
                }
            }
        }
        for (BlockPos p : seen) {
            level.destroyBlock(p, false);
        }
    }
}
