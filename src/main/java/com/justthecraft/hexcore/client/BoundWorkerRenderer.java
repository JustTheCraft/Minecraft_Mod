package com.justthecraft.hexcore.client;

import com.justthecraft.hexcore.entity.BoundWorkerEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.animal.allay.AllayModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Bound worker using the vanilla Allay model/texture (Minecraft asset),
 * tinted translucent blue-white with a soft emissive flash for rune markings.
 */
@OnlyIn(Dist.CLIENT)
public class BoundWorkerRenderer extends EntityRenderer<BoundWorkerEntity, AllayRenderState> {
    private static final Identifier ALLAY_TEXTURE = Identifier.withDefaultNamespace("textures/entity/allay/allay.png");
    private final AllayModel model;

    public BoundWorkerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.25f;
        this.model = new AllayModel(context.bakeLayer(ModelLayers.ALLAY));
    }

    @Override
    public void submit(AllayRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        poseStack.translate(0.0f, -1.501f, 0.0f);

        // Soft cyan-white tint (magical Allay)
        int tint = ARGB.colorFromFloat(0.85f, 0.75f, 0.9f, 1.0f);
        // Rune flash
        float flash = 0.5f + 0.5f * Mth.sin(state.ageInTicks * 0.35f);
        if (flash > 0.85f) {
            tint = ARGB.colorFromFloat(0.95f, 0.55f, 0.45f, 1.0f); // violet flash
        }

        collector.submitModel(
                this.model,
                state,
                poseStack,
                RenderTypes.entityTranslucent(ALLAY_TEXTURE),
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                tint,
                null,
                state.outlineColor,
                null
        );
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    public AllayRenderState createRenderState() {
        return new AllayRenderState();
    }

    @Override
    public void extractRenderState(BoundWorkerEntity entity, AllayRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.ageInTicks = entity.tickCount + partialTicks;
        // Flying wing pose
        state.walkAnimationSpeed = 0.55f;
        state.walkAnimationPos = state.ageInTicks * 0.4f;
        state.isDancing = false;
        state.isSpinning = false;
        state.holdingAnimationProgress = 0.0f;
        state.bodyRot = entity.getYRot();
        state.yRot = entity.getYRot();
        state.xRot = entity.getXRot();
    }

    @Override
    protected int getBlockLightLevel(BoundWorkerEntity entity, net.minecraft.core.BlockPos blockPos) {
        return 15;
    }
}
