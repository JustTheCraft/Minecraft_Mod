package com.justthecraft.hexcore.client;

import org.joml.Quaternionf;

import com.justthecraft.hexcore.HexcoreVisuals;
import com.justthecraft.hexcore.farming.HexcoreActivity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jspecify.annotations.Nullable;

/**
 * Floating Arcane-style Hexcore: dark crystalline sphere, translucent shell,
 * and slowly reforming rune rings. Shared by Farming and Storage.
 */
@OnlyIn(Dist.CLIENT)
public class HexcoreBlockEntityRenderer<T extends BlockEntity & HexcoreVisuals>
        implements BlockEntityRenderer<T, HexcoreRenderState> {
    private static final Identifier CORE_TEX = Identifier.withDefaultNamespace("textures/block/obsidian.png");
    private static final Identifier RUNE_TEX = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_entity.png");
    private static final Identifier SHELL_TEX = Identifier.withDefaultNamespace("textures/block/amethyst_block.png");
    private static final Identifier GLOW_TEX = Identifier.withDefaultNamespace("textures/block/crying_obsidian.png");

    private static final RenderType CORE_TYPE = RenderTypes.entitySolid(CORE_TEX);
    private static final RenderType SHELL_TYPE = RenderTypes.entityTranslucent(SHELL_TEX);
    private static final RenderType RUNE_TYPE = RenderTypes.entityTranslucentEmissive(RUNE_TEX);
    private static final RenderType GLOW_TYPE = RenderTypes.entityTranslucentEmissive(GLOW_TEX);

    public HexcoreBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public HexcoreRenderState createRenderState() {
        return new HexcoreRenderState();
    }

    @Override
    public void extractRenderState(
            T blockEntity,
            HexcoreRenderState state,
            float partialTicks,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        long time = blockEntity.getLevel() != null ? blockEntity.getLevel().getGameTime() : 0L;
        state.animTime = time + partialTicks;
        HexcoreActivity activity = blockEntity.activity();
        state.animSpeed = switch (activity) {
            case IDLE -> 1.0f;
            case TILLING, WORKING -> 2.2f;
            case TRANSFERRING -> 2.8f;
        };
        state.tintR = blockEntity.tintR();
        state.tintG = blockEntity.tintG();
        state.tintB = blockEntity.tintB();
        state.glowing = blockEntity.glowing();
        state.transferring = activity == HexcoreActivity.TRANSFERRING;
    }

    @Override
    public void submit(HexcoreRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float bob = Mth.sin(state.animTime * 0.07f * state.animSpeed) * 0.035f;
        float spin = state.animTime * 0.038f * state.animSpeed;
        float scale = 0.62f;
        float brightness = state.glowing ? 1.05f : 0.78f;
        if (state.transferring || state.animSpeed > 1.5f) {
            brightness = 1.2f;
        }

        poseStack.pushPose();
        // Float ~0.25 above surface (core center around y=0.55–0.6)
        poseStack.translate(0.5f, 0.58f + bob, 0.5f);
        poseStack.scale(scale, scale, scale);

        // Soft ambient glow halo
        if (state.glowing) {
            poseStack.pushPose();
            float pulse = 0.55f + 0.08f * Mth.sin(state.animTime * 0.12f);
            poseStack.scale(pulse, pulse, pulse);
            int gr = (int) Mth.clamp(state.tintR * 90, 20, 120);
            int gg = (int) Mth.clamp(state.tintG * 110, 30, 140);
            int gb = (int) Mth.clamp(state.tintB * 160, 80, 200);
            submitSphere(collector, poseStack, GLOW_TYPE, 0.55f, gr, gg, gb, 55, state.lightCoords, 8);
            poseStack.popPose();
        }

        // Dark metallic-crystalline core (faceted sphere)
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationY(spin * 0.28f));
        poseStack.mulPose(new Quaternionf().rotationX(spin * 0.12f));
        int cr = (int) (28 * brightness);
        int cg = (int) (14 * brightness);
        int cb = (int) (48 * brightness);
        submitSphere(collector, poseStack, CORE_TYPE, 0.34f, cr, cg, cb, 255, state.lightCoords, 10);
        poseStack.popPose();

        // Inner bright nucleus
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationY(-spin * 0.6f));
        int nr = (int) Mth.clamp(40 + state.tintR * 180 * brightness, 0, 255);
        int ng = (int) Mth.clamp(60 + state.tintG * 160 * brightness, 0, 255);
        int nb = (int) Mth.clamp(120 + state.tintB * 120 * brightness, 0, 255);
        submitSphere(collector, poseStack, SHELL_TYPE, 0.16f, nr, ng, nb, 200, state.lightCoords, 8);
        poseStack.popPose();

        // Translucent amethyst shell
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationY(-spin * 0.4f));
        poseStack.mulPose(new Quaternionf().rotationZ(spin * 0.08f));
        int sr = (int) Mth.clamp(50 * brightness + state.tintR * 50, 0, 255);
        int sg = (int) Mth.clamp(28 * brightness + state.tintG * 45, 0, 255);
        int sb = (int) Mth.clamp(100 * brightness + state.tintB * 55, 0, 255);
        submitSphere(collector, poseStack, SHELL_TYPE, 0.42f, sr, sg, sb, 95, state.lightCoords, 12);
        poseStack.popPose();

        // Shifting rune rings
        int rr = (int) Mth.clamp(state.tintR * 255 * brightness, 50, 255);
        int rg = (int) Mth.clamp(state.tintG * 255 * brightness, 50, 255);
        int rb = (int) Mth.clamp(state.tintB * 255 * brightness, 50, 255);
        float flash = Mth.sin(state.animTime * 0.55f * state.animSpeed);
        if (flash > 0.9f) {
            // Soft gold flash
            rr = Math.min(255, rr + 50);
            rg = Math.min(255, rg + 55);
            rb = Math.min(255, rb + 10);
        } else if (flash < -0.9f) {
            // Violet flash
            rr = Math.min(255, rr + 45);
            rb = Math.min(255, rb + 40);
        }

        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            float phase = spin * (1.05f + i * 0.32f) + i * 1.85f;
            float reform = Mth.sin(state.animTime * 0.15f + i * 2.1f) * 0.03f;
            poseStack.mulPose(new Quaternionf().rotationXYZ(
                    phase * (i == 0 ? 1 : 0.15f),
                    phase * (i == 1 ? 1 : 0.25f),
                    phase * (i == 2 ? 1 : 0.1f)
            ));
            float ring = 0.46f + i * 0.055f + reform;
            submitRing(collector, poseStack, RUNE_TYPE, ring, rr, rg, rb, 165, state.lightCoords);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void submitSphere(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType type,
            float radius,
            int r, int g, int b, int a,
            int light,
            int segments
    ) {
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            // Latitude/longitude approximation — reads as a crystalline sphere
            for (int lat = 0; lat < segments / 2; lat++) {
                float theta0 = (float) (Math.PI * lat / (segments / 2.0));
                float theta1 = (float) (Math.PI * (lat + 1) / (segments / 2.0));
                for (int lon = 0; lon < segments; lon++) {
                    float phi0 = (float) (2 * Math.PI * lon / segments);
                    float phi1 = (float) (2 * Math.PI * (lon + 1) / segments);
                    float x00 = radius * Mth.sin(theta0) * Mth.cos(phi0);
                    float y00 = radius * Mth.cos(theta0);
                    float z00 = radius * Mth.sin(theta0) * Mth.sin(phi0);
                    float x01 = radius * Mth.sin(theta0) * Mth.cos(phi1);
                    float y01 = radius * Mth.cos(theta0);
                    float z01 = radius * Mth.sin(theta0) * Mth.sin(phi1);
                    float x10 = radius * Mth.sin(theta1) * Mth.cos(phi0);
                    float y10 = radius * Mth.cos(theta1);
                    float z10 = radius * Mth.sin(theta1) * Mth.sin(phi0);
                    float x11 = radius * Mth.sin(theta1) * Mth.cos(phi1);
                    float y11 = radius * Mth.cos(theta1);
                    float z11 = radius * Mth.sin(theta1) * Mth.sin(phi1);
                    // Facet shading: darken by latitude for crystalline look
                    float shade = 0.7f + 0.3f * Mth.sin(theta0);
                    int fr = (int) Mth.clamp(r * shade, 0, 255);
                    int fg = (int) Mth.clamp(g * shade, 0, 255);
                    int fb = (int) Mth.clamp(b * shade, 0, 255);
                    quad(buffer, pose, x00, y00, z00, x01, y01, z01, x11, y11, z11, x10, y10, z10, fr, fg, fb, a, light);
                }
            }
        });
    }

    private static void submitRing(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType type,
            float radius,
            int r, int g, int b, int a,
            int light
    ) {
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            int segments = 20;
            float thickness = 0.028f;
            for (int i = 0; i < segments; i++) {
                // Broken-rune look: skip every 5th segment so rings feel like reforming glyphs
                if (i % 5 == 0) {
                    continue;
                }
                float a0 = (float) (i * Math.PI * 2 / segments);
                float a1 = (float) ((i + 1) * Math.PI * 2 / segments);
                float x0 = Mth.cos(a0) * radius;
                float z0 = Mth.sin(a0) * radius;
                float x1 = Mth.cos(a1) * radius;
                float z1 = Mth.sin(a1) * radius;
                quad(buffer, pose,
                        x0, -thickness, z0,
                        x1, -thickness, z1,
                        x1, thickness, z1,
                        x0, thickness, z0,
                        r, g, b, a, light);
            }
        });
    }

    private static void quad(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            int r, int g, int b, int a,
            int light
    ) {
        vert(buffer, pose, x0, y0, z0, 0, 1, r, g, b, a, light);
        vert(buffer, pose, x1, y1, z1, 1, 1, r, g, b, a, light);
        vert(buffer, pose, x2, y2, z2, 1, 0, r, g, b, a, light);
        vert(buffer, pose, x3, y3, z3, 0, 0, r, g, b, a, light);
    }

    private static void vert(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            float x, float y, float z,
            float u, float v,
            int r, int g, int b, int a,
            int light
    ) {
        buffer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 1, 0);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        var pos = blockEntity.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1.35, pos.getZ() + 1);
    }
}
