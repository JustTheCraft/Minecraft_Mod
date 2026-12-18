package com.justthecraft.hexcore.client;

import com.justthecraft.hexcore.entity.BoundWorkerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Placeholder Allay-like translucent orb with a soft wing flash.
 * Not Arcane-perfect — see gaps in the plan/brief.
 */
@OnlyIn(Dist.CLIENT)
public class BoundWorkerRenderer extends EntityRenderer<BoundWorkerEntity, BoundWorkerRenderer.State> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/experience/experience_orb.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucentCullItemTarget(TEXTURE);

    public BoundWorkerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.2f;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.15f, 0.0f);
        poseStack.mulPose(camera.orientation);
        float pulse = 0.55f + 0.1f * Mth.sin(state.ageInTicks * 0.4f);
        poseStack.scale(pulse, pulse, pulse);

        int r = 140;
        int g = 210;
        int b = 255;
        float u0 = 0.0f;
        float u1 = 0.25f;
        float v0 = 0.0f;
        float v1 = 0.25f;

        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            vertex(buffer, pose, -0.5f, -0.25f, r, g, b, u0, v1, state.lightCoords);
            vertex(buffer, pose, 0.5f, -0.25f, r, g, b, u1, v1, state.lightCoords);
            vertex(buffer, pose, 0.5f, 0.75f, r, g, b, u1, v0, state.lightCoords);
            vertex(buffer, pose, -0.5f, 0.75f, r, g, b, u0, v0, state.lightCoords);
        });
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private static void vertex(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            float x,
            float y,
            int r,
            int g,
            int b,
            float u,
            float v,
            int light
    ) {
        buffer.addVertex(pose, x, y, 0.0f)
                .setColor(r, g, b, 160)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0f, 1.0f, 0.0f);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BoundWorkerEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
    }

    @OnlyIn(Dist.CLIENT)
    public static class State extends EntityRenderState {}
}
