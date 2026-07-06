// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.listener;

import io.github.ganyuke.happyghastplatforms.GhastPlatformManager;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityMountEvent;

public final class GhastMountListener implements Listener {
    private final GhastPlatformManager manager;

    public GhastMountListener(GhastPlatformManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (!(event.getMount() instanceof HappyGhast ghast)) {
            return;
        }
        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        manager.releaseGhast(ghast);
    }
}
