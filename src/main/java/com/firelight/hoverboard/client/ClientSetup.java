package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = FirelightHoverboard.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping DESCEND = new KeyMapping(
            "key.firelight_hoverboard.descend", InputConstants.KEY_C, "key.categories.firelight_hoverboard");

    public static final KeyMapping RELOAD = new KeyMapping(
            "key.firelight_hoverboard.reload", InputConstants.KEY_R, "key.categories.firelight_hoverboard");

    private static HoverboardItemRenderer itemRenderer;

    private static BlockEntityWithoutLevelRenderer itemRenderer() {
        if (itemRenderer == null) {
            Minecraft mc = Minecraft.getInstance();
            itemRenderer = new HoverboardItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }
        return itemRenderer;
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HoverboardModel.LAYER, HoverboardModel::createBodyLayer);
        event.registerLayerDefinition(MaskModel.LAYER, MaskModel::createLayer);
        event.registerLayerDefinition(BatswordModel.LAYER, BatswordModel::createLayer);
        event.registerLayerDefinition(ZapperModel.LAYER, ZapperModel::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FirelightHoverboard.HOVERBOARD.get(), HoverboardRenderer::new);
        event.registerEntityRenderer(FirelightHoverboard.ZAPPER_BOLT.get(), NoopRenderer::new); // the bolt is just particles
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(BoostHud.ID, new BoostHud());
        event.registerAboveAll(AmmoHud.ID, new AmmoHud());
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(DESCEND);
        event.register(RELOAD);
    }

    @SubscribeEvent
    public static void registerItemExtensions(RegisterClientExtensionsEvent event) {
        // Hoverboard and batsword are drawn from their 3D models.
        IClientItemExtensions modelItem = new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return itemRenderer();
            }
        };
        event.registerItem(modelItem, FirelightHoverboard.HOVERBOARD_ITEM.get(), FirelightHoverboard.EKKO_BATSWORD.get());

        // The zapper: its 3D model, drawn held out in front like a crossbow (an aiming pose for the arms)
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return itemRenderer();
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        }, FirelightHoverboard.ZAPPER.get());

        // Ekko's mask is worn with its own head model.
        event.registerItem(new IClientItemExtensions() {
            private MaskModel mask;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                if (mask == null) {
                    mask = new MaskModel(Minecraft.getInstance().getEntityModels().bakeLayer(MaskModel.LAYER));
                }
                return mask;
            }
        }, FirelightHoverboard.EKKO_MASK.get());
    }
}
