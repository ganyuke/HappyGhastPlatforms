// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms;

import io.github.ganyuke.happyghastplatforms.config.PluginConfig;
import io.github.ganyuke.happyghastplatforms.pdc.PdcDriver;
import io.github.ganyuke.happyghastplatforms.util.GhastUtil;
import org.bukkit.entity.HappyGhast;
import org.bukkit.util.Vector;

public final class GhastPlatformManager {
    private final PdcDriver marker;
    private final PluginConfig config;

    public GhastPlatformManager(PluginConfig config, PdcDriver marker) {
        this.marker = marker;
        this.config = config;
    }

    public boolean isFrozen(HappyGhast ghast) {
        return marker.isFrozen(ghast);
    }

    public boolean canBuildOnGhast(HappyGhast ghast) {
        return isFrozen(ghast) ||
                GhastUtil.isAnyPlayerStandingOnTop(
                        ghast,
                        config.getHorizontalMargin(),
                        config.getTopSurfaceTolerance()
                );
    }

    public void freezeGhast(HappyGhast ghast) {
        marker.markFrozen(ghast);

        // want to stop ghast from moving anymore
        // so if a player steps off to build their platform
        // the ghast doesn't leave them behind
        ghast.setVelocity(new Vector(0, 0, 0));
        ghast.setAI(false);
    }

    public void releaseGhast(HappyGhast ghast) {
        if (!isFrozen(ghast)) {
            return;
        }

        // PDC flag means AI was disabled so reenable it
        ghast.setAI(true);
        marker.clearFrozen(ghast);
    }
}
