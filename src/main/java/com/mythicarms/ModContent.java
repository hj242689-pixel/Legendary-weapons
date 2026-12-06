package com.mythicarms;

import com.mythicarms.block.MythicCrafterBlock;
import com.mythicarms.block.TreasureChestBlock;
import com.mythicarms.block.TreasureChestBlockEntity;
import com.mythicarms.entity.AncientGuardian;
import com.mythicarms.entity.KeeperBoss;
import com.mythicarms.entity.PrototypeDefender;
import com.mythicarms.menu.CrafterMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** Materials, blocks, bosses and the creative tab. */
public final class ModContent {
    private static final String ID = MythicArms.MODID;
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    // Materials
    public static final RegistryObject<Item> CRISMINIUM = material("crisminium");
    public static final RegistryObject<Item> METALLINIUM = material("metallinium");
    public static final RegistryObject<Item> METALLINIUM_ROD = material("metallinium_rod");
    public static final RegistryObject<Item> STEEL_INGOT = material("steel_ingot");
    public static final RegistryObject<Item> NIGHT_WATCHER_ROD = material("night_watcher_rod");

    // Blocks
    public static final RegistryObject<Block> MYTHIC_CRAFTER = block("mythic_weapon_crafter",
            () -> new MythicCrafterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(3.5F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> CHEST_IRON = chest("treasure_chest_iron");
    public static final RegistryObject<Block> CHEST_SILVER = chest("treasure_chest_silver");
    public static final RegistryObject<Block> CHEST_GOLD = chest("treasure_chest_gold");

    public static final RegistryObject<BlockEntityType<TreasureChestBlockEntity>> CHEST_ENTITY =
            BLOCK_ENTITIES.register("treasure_chest", () -> BlockEntityType.Builder.of(TreasureChestBlockEntity::new,
                    CHEST_IRON.get(), CHEST_SILVER.get(), CHEST_GOLD.get()).build(null));

    public static final RegistryObject<MenuType<CrafterMenu>> CRAFTER_MENU = MENUS.register("mythic_crafter",
            () -> new MenuType<>(CrafterMenu::new, FeatureFlags.DEFAULT_FLAGS));

    // Bosses
    public static final RegistryObject<EntityType<AncientGuardian>> ANCIENT_GUARDIAN =
            MythicArms.ENTITIES.register("ancient_guardian",
                    () -> EntityType.Builder.<AncientGuardian>of(AncientGuardian::new, MobCategory.MONSTER)
                            .sized(1.9F, 2.9F).fireImmune().clientTrackingRange(10).build("ancient_guardian"));
    public static final RegistryObject<EntityType<PrototypeDefender>> PROTOTYPE_DEFENDER =
            MythicArms.ENTITIES.register("prototype_defender",
                    () -> EntityType.Builder.<PrototypeDefender>of(PrototypeDefender::new, MobCategory.MONSTER)
                            .sized(2.0F, 3.8F).fireImmune().clientTrackingRange(10).build("prototype_defender"));
    public static final RegistryObject<EntityType<KeeperBoss>> KEEPER =
            MythicArms.ENTITIES.register("keeper",
                    () -> EntityType.Builder.<KeeperBoss>of(KeeperBoss::new, MobCategory.MONSTER)
                            .sized(1.4F, 2.9F).fireImmune().clientTrackingRange(10).build("keeper"));

    static {
        egg("ancient_guardian_spawn_egg", ANCIENT_GUARDIAN, 0x0A1418, 0x2BE0E0);
        egg("prototype_defender_spawn_egg", PROTOTYPE_DEFENDER, 0xC26B4C, 0x4E7F72);
        egg("keeper_spawn_egg", KEEPER, 0x2B2626, 0xF4D77A);

        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.mythicarms"))
                .icon(() -> new ItemStack(MythicArms.SURTR_FORGE.get()))
                .displayItems((params, output) ->
                        MythicArms.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                .build());
    }

    private static RegistryObject<Item> material(String name) {
        return MythicArms.ITEMS.register(name, () -> new Item(new Item.Properties()));
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        MythicArms.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<Block> chest(String name) {
        return block(name, () -> new TreasureChestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                .strength(2.5F).sound(SoundType.WOOD).noOcclusion()));
    }

    private static <T extends Mob> void egg(String name, Supplier<EntityType<T>> type, int base, int spots) {
        MythicArms.ITEMS.register(name, () -> new ForgeSpawnEggItem(type, base, spots, new Item.Properties()));
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }
}
