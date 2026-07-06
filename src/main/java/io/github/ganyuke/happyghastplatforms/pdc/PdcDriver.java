// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.pdc;

import io.github.ganyuke.happyghastplatforms.HappyGhastPlatforms;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.HappyGhast;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

public final class PdcDriver {
    private final NamespacedKey frozenKey;

    public PdcDriver(HappyGhastPlatforms plugin) {
        this.frozenKey = new NamespacedKey(plugin, "frozen");
    }

    public boolean isFrozen(HappyGhast ghast) {
        return ghast.getPersistentDataContainer().has(frozenKey, PersistentDataType.BYTE);
    }

    public void markFrozen(HappyGhast ghast) {
        ghast.getPersistentDataContainer().set(frozenKey, PersistentDataType.BYTE, (byte) 1);
    }

    public void clearFrozen(HappyGhast ghast) {
        PersistentDataContainer container = ghast.getPersistentDataContainer();
        container.remove(frozenKey);
    }
}
