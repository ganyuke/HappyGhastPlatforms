// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms;

import io.github.ganyuke.happyghastplatforms.config.PluginConfig;
import io.github.ganyuke.happyghastplatforms.listener.GhastInteractListener;
import io.github.ganyuke.happyghastplatforms.listener.GhastMountListener;
import io.github.ganyuke.happyghastplatforms.pdc.PdcDriver;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class HappyGhastPlatforms extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        FileConfiguration fileConfig = getConfig();
        PluginConfig config = new PluginConfig();
        config.load(fileConfig);

        PdcDriver pdcDriver = new PdcDriver(this);
        GhastPlatformManager platformManager = new GhastPlatformManager(config, pdcDriver);

        getServer().getPluginManager().registerEvents(new GhastInteractListener(config, platformManager), this);
        getServer().getPluginManager().registerEvents(new GhastMountListener(platformManager), this);
    }
}
