package com.radiance.extra.render;

import com.radiance.api.render.RenderPlatform;

/** Source eligibility follows the active backend even when the pack changes at runtime. */
public final class WorldSourceCapabilities {
    private WorldSourceCapabilities() {}

    public static boolean waterVolumes() {
        return RenderPlatform.supportsWaterVolumes();
    }
}
