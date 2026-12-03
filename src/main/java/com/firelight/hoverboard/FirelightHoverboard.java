package com.firelight.hoverboard;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(FirelightHoverboard.MODID)
public class FirelightHoverboard {
    public static final String MODID = "firelight_hoverboard";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, MODID);
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    /** mB of air essence in the board's tanks (lift). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> AIR =
            COMPONENTS.registerComponentType("air", b -> b
                    .persistent(Codec.intRange(0, 100000)).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** mB of life essence in the board's tanks (thrust). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LIFE =
            COMPONENTS.registerComponentType("life", b -> b
                    .persistent(Codec.intRange(0, 100000)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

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
                            .sized(1.8f, 0.25f)
                            .clientTrackingRange(8)
                            .updateInterval(1)
                            .build("hoverboard"));

    public static final DeferredHolder<Item, HoverboardItem> HOVERBOARD_ITEM =
            ITEMS.register("hoverboard", () -> new HoverboardItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MODID))
                    .icon(() -> HOVERBOARD_ITEM.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(HOVERBOARD_ITEM.get());   // empty tanks, as crafted
                        output.accept(HoverboardItem.full());   // full tanks
                    })
                    .build());

    public FirelightHoverboard(IEventBus modEventBus, ModContainer container) {
        COMPONENTS.register(modEventBus);
        ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        SOUNDS.register(modEventBus);
        TABS.register(modEventBus);
    }
}
