package com.justthecraft.hexcore.client;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class HexcoreRenderState extends BlockEntityRenderState {
    public float animTime;
    public float animSpeed = 1.0f;
    public float tintR = 0.45f;
    public float tintG = 0.7f;
    public float tintB = 1.0f;
    public boolean glowing;
    public boolean transferring;
}
