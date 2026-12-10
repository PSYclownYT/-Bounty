package io.github.psyclownyt.bounties;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = WildWestBounties.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientRenderers {
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(WildWestBounties.OUTLAW.get(), OutlawRenderer::new);
        event.registerEntityRenderer(WildWestBounties.HUNTER.get(), HunterRenderer::new);
    }

    private static final class OutlawRenderer extends HumanoidMobRenderer<Outlaw, HumanoidModel<Outlaw>> {
        OutlawRenderer(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
            addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                    new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)),
                    context.getModelManager()));
        }

        @Override
        public void render(Outlaw outlaw, float yaw, float partialTick,
                           com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers,
                           int light) {
            HumanoidModel.ArmPose armPose = HumanoidModel.ArmPose.EMPTY;
            if (outlaw.isUsingItem() && outlaw.getUseItem().is(Items.BOW)) {
                armPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
            } else if (outlaw.isUsingItem() && outlaw.getUseItem().is(Items.CROSSBOW)) {
                armPose = HumanoidModel.ArmPose.CROSSBOW_CHARGE;
            } else if (outlaw.isAggressive() && outlaw.getMainHandItem().is(Items.CROSSBOW)) {
                armPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
            } else if (!outlaw.getMainHandItem().isEmpty()) {
                armPose = HumanoidModel.ArmPose.ITEM;
            }
            getModel().rightArmPose = outlaw.isLeftHanded() ? HumanoidModel.ArmPose.EMPTY : armPose;
            getModel().leftArmPose = outlaw.isLeftHanded() ? armPose : HumanoidModel.ArmPose.EMPTY;
            super.render(outlaw, yaw, partialTick, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(Outlaw entity) {
            return WildWestBounties.id("textures/entity/outlaw.png");
        }
    }

    private static final class HunterRenderer extends MobRenderer<BountyHunter, VillagerModel<BountyHunter>> {
        HunterRenderer(EntityRendererProvider.Context context) {
            super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(BountyHunter entity) {
            return WildWestBounties.id("textures/entity/bounty_hunter.png");
        }
    }
}
