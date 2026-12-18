package com.justthecraft.hexcore;

import com.justthecraft.hexcore.farming.HexcoreActivity;

/**
 * Shared visual data for Farming / Storage Hexcore block entity renderers.
 */
public interface HexcoreVisuals {
    HexcoreActivity activity();

    /** RGB 0–1 crop/activity tint for runes. */
    float tintR();

    float tintG();

    float tintB();

    boolean glowing();
}
