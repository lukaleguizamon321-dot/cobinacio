package com.mutantraisedead.spear;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * La Lanza de fuego.
 *  - Clic izquierdo: golpea con mas alcance que una espada (+2 bloques) y prende fuego a lo que toca.
 *  - Mantener el clic derecho y soltar: la lanza sale volando y vuelve sola (ver ThrownFireSpearEntity).
 *  - La tecla de bolas de fuego (X por defecto): ver SpearFire y SpearClientEvents.
 */
public class FireSpearItem extends Item {
    private static final UUID REACH_UUID = UUID.fromString("5c0d6f0e-8b1a-4c53-9a43-1f2a7d3b9e61");
    /** Cuanto hay que mantener el clic derecho (en ticks) para que salga volando. */
    private static final int MIN_CHARGE = 10;
    /** Cuanto mas lejos llega que la mano (en bloques). */
    private static final double REACH_BONUS = 2.0D;
    private static final double ATTACK_DAMAGE = 7.0D;
    private static final double ATTACK_SPEED = -2.8D;

    private Multimap<Attribute, AttributeModifier> modifiers;

    public FireSpearItem() {
        super(new Item.Properties().durability(900).rarity(Rarity.EPIC).fireResistant());
    }

    /** Se arma la primera vez que se pide: los atributos de Forge todavia no existen cuando se crea el objeto. */
    private Multimap<Attribute, AttributeModifier> attributes() {
        if (modifiers == null) {
            ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
            builder.put(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION));
            builder.put(Attributes.ATTACK_SPEED,
                    new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", ATTACK_SPEED, AttributeModifier.Operation.ADDITION));
            builder.put(ForgeMod.ENTITY_REACH.get(),
                    new AttributeModifier(REACH_UUID, "Weapon modifier", REACH_BONUS, AttributeModifier.Operation.ADDITION));
            modifiers = builder.build();
        }
        return modifiers;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? attributes() : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        target.setSecondsOnFire(5);
        return true;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (state.getDestroySpeed(level, pos) != 0.0F) {
            stack.hurtAndBreak(2, miner, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        return true;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /** Al soltar el clic derecho (despues de mantenerlo un ratito) la lanza sale volando hacia donde mira el jugador. */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
        if (!(living instanceof Player player) || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        int used = getUseDuration(stack) - timeLeft;
        if (used < MIN_CHARGE) {
            return;
        }
        InteractionHand hand = player.getUsedItemHand();
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;
        ItemStack thrown = stack.copy();
        player.setItemInHand(hand, ItemStack.EMPTY);
        ThrownFireSpearEntity spear = new ThrownFireSpearEntity(ModSpear.THROWN_SPEAR.get(), serverLevel);
        spear.launch(player, thrown, slot);
        serverLevel.addFreshEntity(spear);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 0.9F);
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mutantraisedead.fire_spear.1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.mutantraisedead.fire_spear.2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.mutantraisedead.fire_spear.3",
                Component.keybind("key.mutantraisedead.spear_fire")).withStyle(ChatFormatting.GRAY));
    }
}
