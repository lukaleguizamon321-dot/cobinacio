package com.mutantraisedead.dungeon;

import com.mutantraisedead.MutantRaiseDead;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.Set;

/**
 * Premios de la dungeon que se arman con codigo (el maniqui con armadura y los marcos con herramientas de la sala Masen)
 * y nombres de las tablas de botin de los cofres y barriles (los archivos estan en data/.../loot_tables/chests/dungeon).
 *
 * Todo usa el mismo sistema de rareza: comun 58 %, poco comun 28 %, raro 10 %, epico 3,5 %, legendario 0,5 % (por cada tirada).
 */
public final class DungeonLoot {
    public static final int COMMON = 0;
    public static final int UNCOMMON = 1;
    public static final int RARE = 2;
    public static final int EPIC = 3;
    public static final int LEGENDARY = 4;

    /** Pesos de cada rareza (suman 200). */
    private static final int[] TIER_WEIGHTS = {116, 56, 20, 7, 1};

    /** Los contenedores que tienen tabla de botin (sala + tipo). */
    private static final Set<String> TABLES = Set.of("masen_chest", "masen_barrel", "var2_barrel", "jaula_barrel",
            "cofres_chest", "hornos_chest", "forja_if_chest");

    private static final Item[][] ARMOR = {
            {Items.LEATHER_BOOTS, Items.LEATHER_LEGGINGS, Items.LEATHER_CHESTPLATE, Items.LEATHER_HELMET},
            {Items.CHAINMAIL_BOOTS, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_HELMET},
            {Items.IRON_BOOTS, Items.IRON_LEGGINGS, Items.IRON_CHESTPLATE, Items.IRON_HELMET},
            {Items.GOLDEN_BOOTS, Items.GOLDEN_LEGGINGS, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_HELMET},
            {Items.DIAMOND_BOOTS, Items.DIAMOND_LEGGINGS, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_HELMET},
    };

    /** Madera, piedra, hierro, oro, diamante: pico, hacha, pala, espada, azada. */
    private static final Item[][] TOOLS = {
            {Items.WOODEN_PICKAXE, Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_SWORD, Items.WOODEN_HOE},
            {Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_SWORD, Items.STONE_HOE},
            {Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_SWORD, Items.IRON_HOE},
            {Items.GOLDEN_PICKAXE, Items.GOLDEN_AXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_SWORD, Items.GOLDEN_HOE},
            {Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_SWORD, Items.DIAMOND_HOE},
    };

    private static final Item[] EXTRAS = {Items.SHIELD, Items.BOW, Items.SHEARS, Items.FISHING_ROD, Items.FLINT_AND_STEEL, Items.CROSSBOW};

    private DungeonLoot() {
    }

    /** Elige una rareza con los pesos de arriba. */
    public static int rollTier(RandomSource random) {
        int roll = random.nextInt(200);
        int acc = 0;
        for (int i = 0; i < TIER_WEIGHTS.length; i++) {
            acc += TIER_WEIGHTS[i];
            if (roll < acc) {
                return i;
            }
        }
        return COMMON;
    }

    public static boolean hasTable(String module, int type) {
        return TABLES.contains(module + (type == 0 ? "_chest" : "_barrel"));
    }

    /** La tabla de botin de un cofre (type 0) o barril (type 1). Con key = true es la version que ademas trae la llave. */
    public static ResourceLocation table(String module, int type, boolean key) {
        return new ResourceLocation(MutantRaiseDead.MODID,
                "chests/dungeon/" + module + (type == 0 ? "_chest" : "_barrel") + (key ? "_key" : ""));
    }

    /**
     * Una pieza de armadura encantada para el maniqui. slot: 0 botas, 1 pantalones, 2 pechera, 3 casco.
     * Cuanto mas rara la rareza, mejor el material y mas alto el encantamiento.
     */
    public static ItemStack armorPiece(RandomSource random, int slot) {
        int tier = rollTier(random);
        int material;
        int minLevel;
        int maxLevel;
        boolean treasure = false;
        switch (tier) {
            case UNCOMMON -> {
                material = random.nextBoolean() ? 2 : 3;
                minLevel = 9;
                maxLevel = 15;
            }
            case RARE -> {
                material = random.nextInt(4) == 0 ? 4 : (random.nextBoolean() ? 2 : 1);
                minLevel = 14;
                maxLevel = 22;
            }
            case EPIC -> {
                material = 4;
                minLevel = 20;
                maxLevel = 28;
            }
            case LEGENDARY -> {
                material = 4;
                minLevel = 30;
                maxLevel = 34;
                treasure = true;
            }
            default -> {
                material = random.nextBoolean() ? 0 : 1;
                minLevel = 5;
                maxLevel = 9;
            }
        }
        ItemStack stack = new ItemStack(ARMOR[material][slot]);
        int level = minLevel + random.nextInt(maxLevel - minLevel + 1);
        stack = EnchantmentHelper.enchantItem(random, stack, level, treasure);
        wear(random, stack, 0.15D, 0.6D);
        return stack;
    }

    /** Una herramienta (o escudo, arco...) gastada para un marco de la sala Masen. */
    public static ItemStack frameItem(RandomSource random) {
        ItemStack stack;
        if (random.nextInt(100) < 14) {
            stack = new ItemStack(EXTRAS[random.nextInt(EXTRAS.length)]);
        } else {
            int roll = random.nextInt(100);
            int material = roll < 22 ? 0 : roll < 56 ? 1 : roll < 84 ? 2 : roll < 94 ? 3 : 4;
            stack = new ItemStack(TOOLS[material][random.nextInt(5)]);
        }
        wear(random, stack, 0.4D, 0.85D);
        return stack;
    }

    /** Le gasta entre min y max (en fraccion) de la durabilidad, sin dejarla rota. */
    private static void wear(RandomSource random, ItemStack stack, double min, double max) {
        int maxDamage = stack.getMaxDamage();
        if (maxDamage > 1) {
            double fraction = min + random.nextDouble() * (max - min);
            stack.setDamageValue(Math.min(maxDamage - 1, (int) (maxDamage * fraction)));
        }
    }
}
