// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.listener;

import io.github.ganyuke.happyghastplatforms.GhastPlatformManager;
import io.github.ganyuke.happyghastplatforms.HappyGhastPlatforms;
import io.github.ganyuke.happyghastplatforms.config.PluginConfig;
import io.github.ganyuke.happyghastplatforms.util.CardinalYaw;
import io.github.ganyuke.happyghastplatforms.util.GhastUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.SoundGroup;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public final class GhastInteractListener implements Listener {
    private final PluginConfig config;
    private final GhastPlatformManager manager;

    public GhastInteractListener(PluginConfig config, GhastPlatformManager manager) {
        this.config = config;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteractAtGhast(PlayerInteractAtEntityEvent event) {
        if (!(event.getRightClicked() instanceof HappyGhast ghast)) {
            return;
        }

        if (!GhastUtil.isEligibleGhast(ghast)) {
            return;
        }

        Player player = event.getPlayer();
        if (!player.hasPermission("happyghastplatforms.build")) {
            return;
        }

        ItemStack heldItem = event.getHand() == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();
        if (heldItem.getType().isAir() || !heldItem.getType().isBlock()) {
            return;
        }

        if (!player.isSneaking()) {
            return;
        }

        if (!manager.canBuildOnGhast(ghast)) {
            sendHint(player, "Stand on the ghast, then sneak-right-click to build.");
            return;
        }

        float cardinalTolerance = (float) config.getCardinalToleranceDegrees();
        if (!CardinalYaw.isAligned(ghast.getBodyYaw(), cardinalTolerance)) {
            sendHint(player, "Ghast must face a cardinal direction before you can build.");
            event.setCancelled(true);
            return;
        }

        BlockData placementData = heldItem.getType().createBlockData();
        boolean wasFrozen = manager.isFrozen(ghast);
        Location originalLocation = null;

        if (!wasFrozen) {
            GhastUtil.GridSnap snap = GhastUtil.computeGridSnap(ghast);
            if (snap.blocked()) {
                sendHint(player, "Not enough space to align the ghast for building.");
                event.setCancelled(true);
                return;
            }
            originalLocation = ghast.getLocation().clone();
            ghast.teleport(snap.snappedLocation());
        }

        Vector hitWorld = ghast.getLocation().toVector().add(event.getClickedPosition());
        Block block = GhastUtil.resolvePlacementBlockAtPoint(ghast, hitWorld);
        if (block == null) {
            restoreOriginalLocation(ghast, originalLocation);
            event.setCancelled(true);
            return;
        }

        if (!GhastUtil.canPlaceBlock(block, placementData, ghast)) {
            restoreOriginalLocation(ghast, originalLocation);
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);
        block.setType(heldItem.getType(), false);
        playPlacementEffects(player, block, event.getHand());

        if (player.getGameMode() != GameMode.CREATIVE) {
            heldItem.subtract(1);
        }

        manager.freezeGhast(ghast);
    }

    private void restoreOriginalLocation(HappyGhast ghast, Location originalLocation) {
        if (originalLocation != null) {
            ghast.teleport(originalLocation);
        }
    }

    private void playPlacementEffects(Player player, Block block, EquipmentSlot hand) {
        player.swingHand(hand);

        SoundGroup soundGroup = block.getBlockData().getSoundGroup();
        Location soundLocation = block.getLocation().add(0.5, 0.5, 0.5);
        block.getWorld().playSound(
                soundLocation,
                soundGroup.getPlaceSound(),
                SoundCategory.BLOCKS,
                (soundGroup.getVolume() + 1.0F) / 2.0F,
                soundGroup.getPitch() * 0.8F
        );
    }

    private void sendHint(Player player, String message) {
        if (!config.isActionBarHints()) {
            return;
        }
        player.sendActionBar(Component.text(message, NamedTextColor.GRAY));
    }
}
