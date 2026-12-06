package com.mythicarms;

import com.mythicarms.entity.RisingBlockEntity;
import com.mythicarms.entity.ShadowWarden;
import com.mythicarms.item.DreadScytheItem;
import com.mythicarms.item.QueenStaffItem;
import com.mythicarms.item.SurtrForgeItem;
import com.mythicarms.net.Network;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(MythicArms.MODID)
public class MythicArms {
    public static final String MODID = "mythicarms";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    public static final RegistryObject<Item> SURTR_FORGE = ITEMS.register("surtr_forge",
            () -> new SurtrForgeItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> DREAD_SCYTHE = ITEMS.register("dread_scythe",
            () -> new DreadScytheItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> QUEEN_STAFF = ITEMS.register("queen_staff",
            () -> new QueenStaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<EntityType<RisingBlockEntity>> RISING_BLOCK = ENTITIES.register("rising_block",
            () -> EntityType.Builder.<RisingBlockEntity>of(RisingBlockEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F).clientTrackingRange(6).updateInterval(20).noSave()
                    .build("rising_block"));
    public static final RegistryObject<EntityType<ShadowWarden>> SHADOW_WARDEN = ENTITIES.register("shadow_warden",
            () -> EntityType.Builder.<ShadowWarden>of(ShadowWarden::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.9F).clientTrackingRange(16).fireImmune()
                    .build("shadow_warden"));

    public MythicArms() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModContent.register(bus);
        com.mythicarms.world.ModFeatures.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(this::attributes);
        Network.register();
        MinecraftForge.EVENT_BUS.register(new com.mythicarms.power.PowerEvents());
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(SHADOW_WARDEN.get(), Warden.createAttributes().build());
        event.put(ModContent.ANCIENT_GUARDIAN.get(), com.mythicarms.entity.AncientGuardian.attributes().build());
        event.put(ModContent.PROTOTYPE_DEFENDER.get(), com.mythicarms.entity.PrototypeDefender.attributes().build());
        event.put(ModContent.KEEPER.get(), com.mythicarms.entity.KeeperBoss.attributes().build());
    }
}
