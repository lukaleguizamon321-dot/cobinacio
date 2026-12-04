package com.mutantraisedead.dungeon;

import com.mutantraisedead.MutantRaiseDead;
import com.mutantraisedead.TipItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * La dungeon del jefe de carbon (v1.23): registro de la estructura, de sus piezas, de la reja y de la llave.
 */
public final class ModDungeon {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MutantRaiseDead.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MutantRaiseDead.MODID);
    private static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MutantRaiseDead.MODID);
    private static final DeferredRegister<StructurePieceType> PIECE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MutantRaiseDead.MODID);

    /** La reja que tapa la entrada de la arena: no se rompe; se abre con la llave. */
    public static final RegistryObject<Block> GATE = BLOCKS.register("dungeon_gate", () -> new DungeonGateBlock(
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final RegistryObject<Item> GATE_ITEM =
            ITEMS.register("dungeon_gate", () -> new BlockItem(GATE.get(), new Item.Properties().rarity(Rarity.EPIC)));

    /** La llave que abre la reja. Aparece en un cofre o barril de alguna sala de la dungeon. */
    public static final RegistryObject<Item> DUNGEON_KEY = ITEMS.register("dungeon_key", () ->
            new TipItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "item.mutantraisedead.dungeon_key.tip"));

    public static final RegistryObject<StructureType<DungeonStructure>> DUNGEON_STRUCTURE =
            STRUCTURE_TYPES.register("coal_dungeon", () -> () -> DungeonStructure.CODEC);

    /** Una sala o pasillo (plantilla copiada de tu mundo). */
    public static final RegistryObject<StructurePieceType> DUNGEON_PIECE =
            PIECE_TYPES.register("dungeon_piece", () -> (StructurePieceType.StructureTemplateType) DungeonPiece::new);

    /** La escalera caracol que sube a la superficie. */
    public static final RegistryObject<StructurePieceType> SHAFT_PIECE =
            PIECE_TYPES.register("dungeon_shaft", () -> (StructurePieceType.ContextlessType) DungeonShaftPiece::new);

    private ModDungeon() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        STRUCTURE_TYPES.register(bus);
        PIECE_TYPES.register(bus);
    }
}
