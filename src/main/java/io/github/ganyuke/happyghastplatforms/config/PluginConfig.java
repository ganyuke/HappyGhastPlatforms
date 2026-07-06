// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.config;

import org.bukkit.configuration.file.FileConfiguration;

public final class PluginConfig {
    private double cardinalToleranceDegrees;
    private boolean actionBarHints;
    private double horizontalMargin;
    private double topSurfaceTolerance;

    public void load(FileConfiguration config) {
        cardinalToleranceDegrees = config.getDouble("build-restrictions.ghast-direction-tolerance", 0.0);
        actionBarHints = config.getBoolean("action-bar-hints", true);
        horizontalMargin = config.getDouble("build-restrictions.player-horizontal-tolerance", 0.3);
        topSurfaceTolerance = config.getDouble("build-restrictions.player-vertical-tolerance", 0.5);
    }

    public double getCardinalToleranceDegrees() {
        return cardinalToleranceDegrees;
    }

    public boolean isActionBarHints() {
        return actionBarHints;
    }

    public double getHorizontalMargin() {
        return horizontalMargin;
    }

    public double getTopSurfaceTolerance() {
        return topSurfaceTolerance;
    }
}
