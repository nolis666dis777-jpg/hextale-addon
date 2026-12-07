package com.firelight.hoverboard;

import com.mojang.serialization.Codec;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

@Mod(FirelightHoverboard.MODID)
public class FirelightHoverboard {
    public static final String MODID = "firelight_hoverboard";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, MODID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MODID);
    /** Shots loaded in the zapper. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> AMMO =
            COMPONENTS.register("ammo", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ZAPPER_SHOT = registerSound("zapper.shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOVER_START = registerSound("hoverboard.start");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOVER_LOOP = registerSound("hoverboard.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOVER_STOP = registerSound("hoverboard.stop");

    private static DeferredHolder<SoundEvent, SoundEvent> registerSound(String name) {
        return SOUNDS.register(name, () ->
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MODID, name)));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<HoverboardEntity>> HOVERBOARD =
            ENTITIES.register("hoverboard", () ->
                    EntityType.Builder.<HoverboardEntity>of(HoverboardEntity::new, MobCategory.MISC)
                            .sized(2.0f, 0.25f)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("hoverboard"));

    /** The bolt the zapper fires. */
    public static final DeferredHolder<EntityType<?>, EntityType<ZapperBolt>> ZAPPER_BOLT =
            ENTITIES.register("zapper_bolt", () ->
                    EntityType.Builder.<ZapperBolt>of(ZapperBolt::new, MobCategory.MISC)
                            .sized(0.25f, 0.25f)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("zapper_bolt"));

    public static final DeferredHolder<Item, ZapperItem> ZAPPER =
            ITEMS.register("zapper", () -> new ZapperItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> ZAPPER_CELL =
            ITEMS.register("zapper_cell", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, HoverboardItem> HOVERBOARD_ITEM =
            ITEMS.register("hoverboard", () -> new HoverboardItem(new Item.Properties().stacksTo(1)));

    /** Ekko's mask: a helmet. The texture for its worn model is textures/models/armor/ekko_mask_layer_1.png. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> EKKO_MATERIAL =
            ARMOR_MATERIALS.register("ekko_mask", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        for (ArmorItem.Type type : ArmorItem.Type.values()) {
                            map.put(type, type == ArmorItem.Type.HELMET ? 2 : 0);
                        }
                    }),
                    15,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.of(Items.GOLD_INGOT),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, "ekko_mask"))),
                    0.0F, 0.0F));

    public static final DeferredHolder<Item, ArmorItem> EKKO_MASK =
            ITEMS.register("ekko_mask", () -> new ArmorItem(EKKO_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(15))));

    /** Ekko's batsword: a heavy iron-tier sword. */
    public static final DeferredHolder<Item, SwordItem> EKKO_BATSWORD =
            ITEMS.register("ekko_batsword", () -> new SwordItem(Tiers.IRON,
                    new Item.Properties().attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.6f))));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MODID))
                    .icon(() -> HOVERBOARD_ITEM.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(HOVERBOARD_ITEM.get());
                        output.accept(EKKO_MASK.get());
                        output.accept(EKKO_BATSWORD.get());
                        output.accept(ZAPPER.get());
                        output.accept(ZapperItem.full());
                        output.accept(ZAPPER_CELL.get());
                    })
                    .build());

    public FirelightHoverboard(IEventBus modEventBus, ModContainer container) {
        COMPONENTS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        SOUNDS.register(modEventBus);
        TABS.register(modEventBus);
    }
}
