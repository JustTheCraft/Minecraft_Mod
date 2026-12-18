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
 * Floating crystalline core (~0.65) with shifting translucent rune rings.
 * Procedural stand-in for Arcane Hexcore — not pixel-perfect art.
 */
@OnlyIn(Dist.CLIENT)
public class HexcoreBlockEntityRenderer<T extends BlockEntity & HexcoreVisuals>
        implements BlockEntityRenderer<T, HexcoreRenderState> {
    private static final Identifier CORE_TEX = Identifier.withDefaultNamespace("textures/block/obsidian.png");
    private static final Identifier RUNE_TEX = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_entity.png");
    private static final Identifier SHELL_TEX = Identifier.withDefaultNamespace("textures/block/amethyst_block.png");

    private static final RenderType CORE_TYPE = RenderTypes.entitySolid(CORE_TEX);
    private static final RenderType SHELL_TYPE = RenderTypes.entityTranslucent(SHELL_TEX);
    private static final RenderType RUNE_TYPE = RenderTypes.entityTranslucentEmissive(RUNE_TEX);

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
            case TILLING, WORKING -> 2.4f;
            case TRANSFERRING -> 3.2f;
        };
        state.tintR = blockEntity.tintR();
        state.tintG = blockEntity.tintG();
        state.tintB = blockEntity.tintB();
        state.glowing = blockEntity.glowing();
        state.transferring = activity == HexcoreActivity.TRANSFERRING;
    }

    @Override
    public void submit(HexcoreRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float bob = Mth.sin(state.animTime * 0.08f * state.animSpeed) * 0.04f;
        float spin = state.animTime * 0.045f * state.animSpeed;
        float scale = 0.65f;
        float brightness = state.glowing ? 1.0f : 0.75f;
        if (state.transferring || state.animSpeed > 1.5f) {
            brightness = 1.15f;
        }

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.55f + bob, 0.5f);
        poseStack.scale(scale, scale, scale);

        // Dark crystalline core (rotated octahedron-ish cube)
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationY(spin * 0.35f));
        poseStack.mulPose(new Quaternionf().rotationX(spin * 0.15f));
        float coreShade = 0.25f * brightness;
        submitBox(collector, poseStack, CORE_TYPE, -0.35f, -0.35f, -0.35f, 0.35f, 0.35f, 0.35f,
                (int) (40 * coreShade), (int) (20 * coreShade), (int) (70 * brightness), 255, state.lightCoords);
        poseStack.popPose();

        // Amethyst shell
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationY(-spin * 0.5f));
        int sr = (int) Mth.clamp(60 * brightness + state.tintR * 40, 0, 255);
        int sg = (int) Mth.clamp(30 * brightness + state.tintG * 40, 0, 255);
        int sb = (int) Mth.clamp(110 * brightness + state.tintB * 50, 0, 255);
        submitBox(collector, poseStack, SHELL_TYPE, -0.42f, -0.42f, -0.42f, 0.42f, 0.42f, 0.42f,
                sr, sg, sb, 120, state.lightCoords);
        poseStack.popPose();

        // Shifting rune rings (crop-tinted)
        int rr = (int) Mth.clamp(state.tintR * 255 * brightness, 40, 255);
        int rg = (int) Mth.clamp(state.tintG * 255 * brightness, 40, 255);
        int rb = (int) Mth.clamp(state.tintB * 255 * brightness, 40, 255);
        // Occasional violet / gold flashes
        float flash = Mth.sin(state.animTime * 0.7f * state.animSpeed);
        if (flash > 0.92f) {
            rr = Math.min(255, rr + 60);
            rg = Math.min(255, rg + 40);
        } else if (flash < -0.92f) {
            rr = Math.min(255, rr + 40);
            rb = Math.min(255, rb + 50);
        }

        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            float phase = spin * (1.1f + i * 0.35f) + i * 1.7f;
            poseStack.mulPose(new Quaternionf().rotationXYZ(
                    phase * (i == 0 ? 1 : 0),
                    phase * (i == 1 ? 1 : 0.3f),
                    phase * (i == 2 ? 1 : 0)
            ));
            float ring = 0.48f + i * 0.05f + Mth.sin(state.animTime * 0.2f + i) * 0.02f;
            submitRing(collector, poseStack, RUNE_TYPE, ring, rr, rg, rb, 180, state.lightCoords);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void submitBox(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType type,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int r, int g, int b, int a,
            int light
    ) {
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            // 6 faces
            quad(buffer, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, light); // south
            quad(buffer, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, light); // north
            quad(buffer, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, light); // west
            quad(buffer, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, light); // east
            quad(buffer, pose, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a, light); // up
            quad(buffer, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, light); // down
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
            int segments = 16;
            float thickness = 0.04f;
            for (int i = 0; i < segments; i++) {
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
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1.25, pos.getZ() + 1);
    }
}
