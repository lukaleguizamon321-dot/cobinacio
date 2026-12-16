package com.mutantraisedead.spear;

import com.mutantraisedead.MutantRaiseDead;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Lanza de fuego (v1.25): se fabrica con el corazon del Cangrejo Titan de Carbon, un lingote de dicriti y una vara de blaze.
 * Tiene mas alcance que una espada, se lanza manteniendo el clic derecho (y vuelve sola, como el pico de dicriti) y con una tecla
 * (X por defecto) tira bolas de fuego: una si la tocas, hasta cinco si la mantenes unos cinco segundos.
 */
public final class ModSpear {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MutantRaiseDead.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MutantRaiseDead.MODID);

    public static final RegistryObject<Item> FIRE_SPEAR = ITEMS.register("fire_spear", FireSpearItem::new);

    /** La lanza mientras vuela (no se puede invocar con comandos: solo la crea el clic derecho). */
    public static final RegistryObject<EntityType<ThrownFireSpearEntity>> THROWN_SPEAR = ENTITIES.register("thrown_fire_spear", () ->
            EntityType.Builder.<ThrownFireSpearEntity>of(ThrownFireSpearEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(MutantRaiseDead.MODID + ":thrown_fire_spear"));

    private ModSpear() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        SpearNetwork.register();
    }
}
