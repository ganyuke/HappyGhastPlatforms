// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.listener;

import io.github.ganyuke.happyghastplatforms.GhastPlatformManager;
import io.github.ganyuke.happyghastplatforms.config.PluginConfig;
import io.github.ganyuke.happyghastplatforms.util.CardinalYaw;
import io.github.ganyuke.happyghastplatforms.util.GhastUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.craftbukkit.entity.CraftPlayer;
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
        if (!isSupportedPlacementItem(heldItem)) {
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
        GhastUtil.PlacementTarget target = GhastUtil.resolvePlacementTargetAtPoint(ghast, hitWorld);
        if (target == null) {
            restoreOriginalLocation(ghast, originalLocation);
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);

        InteractionResult result = useItemOnVirtualPlatform(player, event.getHand(), target);
        player.updateInventory();

        if (!result.consumesAction()) {
            restoreOriginalLocation(ghast, originalLocation);
            return;
        }

        manager.freezeGhast(ghast);
    }

    private boolean isSupportedPlacementItem(ItemStack item) {
        Material type = item.getType();
        if (type.isAir()) {
            return false;
        }
        if (type.isBlock()) {
            return true;
        }

        return switch (type) {
            case WATER_BUCKET,
                 LAVA_BUCKET,
                 POWDER_SNOW_BUCKET,
                 COD_BUCKET,
                 SALMON_BUCKET,
                 PUFFERFISH_BUCKET,
                 TROPICAL_FISH_BUCKET,
                 AXOLOTL_BUCKET,
                 TADPOLE_BUCKET -> true;
            default -> false;
        };
    }

    private InteractionResult useItemOnVirtualPlatform(Player player, EquipmentSlot hand, GhastUtil.PlacementTarget target) {
        ServerPlayer nmsPlayer = ((CraftPlayer) player).getHandle();
        InteractionHand nmsHand = hand == EquipmentSlot.OFF_HAND
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND;

        Block block = target.block();
        Vector hit = target.hitWorld();

        BlockHitResult hitResult = new BlockHitResult(
                new Vec3(hit.getX(), hit.getY(), hit.getZ()),
                toNmsDirection(target.clickedFace()),
                new BlockPos(block.getX(), block.getY(), block.getZ()),
                false
        );

        return nmsPlayer.gameMode.useItemOn(
                nmsPlayer,
                nmsPlayer.level(),
                nmsPlayer.getItemInHand(nmsHand),
                nmsHand,
                hitResult
        );
    }

    private Direction toNmsDirection(BlockFace face) {
        return switch (face) {
            case UP -> Direction.UP;
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case EAST -> Direction.EAST;
            default -> throw new IllegalArgumentException("Unsupported ghast placement face: " + face);
        };
    }

    private void restoreOriginalLocation(HappyGhast ghast, Location originalLocation) {
        if (originalLocation != null) {
            ghast.teleport(originalLocation);
        }
    }

    private void sendHint(Player player, String message) {
        if (!config.isActionBarHints()) {
            return;
        }
        player.sendActionBar(Component.text(message, NamedTextColor.GRAY));
    }
}
