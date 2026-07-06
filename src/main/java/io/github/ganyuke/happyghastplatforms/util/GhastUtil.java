// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.util;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.bukkit.util.VoxelShape;

public final class GhastUtil {
    public static boolean isEligibleGhast(HappyGhast ghast) {
        return ghast.isAdult() && isHarnessed(ghast);
    }

    private static boolean isHarnessed(HappyGhast ghast) {
        ItemStack bodyItem = ghast.getEquipment().getItem(EquipmentSlot.BODY);
        if (bodyItem.getType().isAir()) {
            return false;
        }
        return bodyItem.getType().name().endsWith("_HARNESS");
    }

    public static boolean isStandingOnTop(Player player, HappyGhast ghast, double horizontalMargin, double topTolerance) {
        if (player.getVehicle() == ghast) {
            return false;
        }

        BoundingBox ghastBox = ghast.getBoundingBox();
        boolean horizontalOverlap = isHorizontalOverlap(player, horizontalMargin, ghastBox);

        if (!horizontalOverlap) {
            return false;
        }

        double playerFeetY = player.getLocation().getY();
        double ghastTopY = ghastBox.getMaxY();
        return Math.abs(playerFeetY - ghastTopY) <= topTolerance;
    }

    private static boolean isHorizontalOverlap(Player player, double horizontalMargin, BoundingBox ghastBox) {
        BoundingBox playerBox = player.getBoundingBox();

        double expandedMinX = ghastBox.getMinX() - horizontalMargin;
        double expandedMaxX = ghastBox.getMaxX() + horizontalMargin;
        double expandedMinZ = ghastBox.getMinZ() - horizontalMargin;
        double expandedMaxZ = ghastBox.getMaxZ() + horizontalMargin;

        return playerBox.getMinX() < expandedMaxX && playerBox.getMaxX() > expandedMinX && playerBox.getMinZ() < expandedMaxZ && playerBox.getMaxZ() > expandedMinZ;
    }

    public static boolean isAnyPlayerStandingOnTop(HappyGhast ghast, double horizontalMargin, double topTolerance) {
        BoundingBox searchBox = ghast.getBoundingBox().expand(horizontalMargin, topTolerance + 1.0, horizontalMargin);
        for (Player player : ghast.getWorld().getPlayers()) {
            if (!player.getBoundingBox().overlaps(searchBox)) {
                continue;
            }
            if (isStandingOnTop(player, ghast, horizontalMargin, topTolerance)) {
                return true;
            }
        }
        return false;
    }

    public static GridSnap computeGridSnap(HappyGhast ghast) {
        BoundingBox box = ghast.getBoundingBox();
        SnapDeltas deltas = snapDeltasForBox(box);

        Location snapped = ghast.getLocation().clone().add(deltas.deltaX(), deltas.deltaY(), deltas.deltaZ());
        snapped.setYaw(ghast.getBodyYaw());
        BoundingBox snappedBox = box.clone().shift(deltas.deltaX(), deltas.deltaY(), deltas.deltaZ());
        return new GridSnap(snapped, footprintCollides(ghast.getWorld(), snappedBox));
    }

    private static SnapDeltas snapDeltasForBox(BoundingBox box) {
        return new SnapDeltas(Math.round(box.getMinX()) - box.getMinX(), floor(box.getMaxY()) - box.getMaxY(), Math.round(box.getMinZ()) - box.getMinZ());
    }

    public static Block resolvePlacementBlockAtPoint(HappyGhast ghast, Vector hitWorld) {
        return resolvePlacementBlockForBox(ghast.getWorld(), ghast.getBoundingBox(), hitWorld);
    }

    private static Block resolvePlacementBlockForBox(World world, BoundingBox box, Vector hitWorld) {
        BlockFace face = nearestExteriorFace(box, hitWorld);
        if (isSupportedPlacementFace(face)) return exteriorBlockForFace(world, box, face, hitWorld);
        return null;
    }

    private static boolean footprintCollides(World world, BoundingBox box) {
        for (int x = floor(box.getMinX()); x < Math.ceil(box.getMaxX()); x++) {
            for (int z = floor(box.getMinZ()); z < Math.ceil(box.getMaxZ()); z++) {
                for (int y = floor(box.getMinY()); y < Math.ceil(box.getMaxY()); y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (!block.getType().isAir() && !block.isReplaceable()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static BlockFace nearestExteriorFace(BoundingBox box, Vector hit) {
        double minDistance = Double.MAX_VALUE;
        BlockFace nearest = BlockFace.UP;

        double upDistance = Math.abs(hit.getY() - box.getMaxY());
        if (upDistance < minDistance) {
            minDistance = upDistance;
            // assumed to be UP
        }

        double downDistance = Math.abs(hit.getY() - box.getMinY());
        if (downDistance < minDistance) {
            minDistance = downDistance;
            nearest = BlockFace.DOWN;
        }

        double northDistance = Math.abs(hit.getZ() - box.getMinZ());
        if (northDistance < minDistance) {
            minDistance = northDistance;
            nearest = BlockFace.NORTH;
        }

        double southDistance = Math.abs(hit.getZ() - box.getMaxZ());
        if (southDistance < minDistance) {
            minDistance = southDistance;
            nearest = BlockFace.SOUTH;
        }

        double westDistance = Math.abs(hit.getX() - box.getMinX());
        if (westDistance < minDistance) {
            minDistance = westDistance;
            nearest = BlockFace.WEST;
        }

        double eastDistance = Math.abs(hit.getX() - box.getMaxX());
        if (eastDistance < minDistance) {
            nearest = BlockFace.EAST;
        }

        return nearest;
    }

    private static boolean isSupportedPlacementFace(BlockFace face) {
        return face == BlockFace.UP || face == BlockFace.NORTH || face == BlockFace.SOUTH || face == BlockFace.WEST || face == BlockFace.EAST;
    }

    private static Block exteriorBlockForFace(World world, BoundingBox box, BlockFace face, Vector hit) {
        int hitX = Math.clamp(floor(hit.getX()), minBlockX(box), maxBlockX(box));
        int hitZ = Math.clamp(floor(hit.getZ()), minBlockZ(box), maxBlockZ(box));
        int hitY = floor(hit.getY());
        int topBlockY = floor(box.getMaxY());

        return switch (face) {
            case UP -> world.getBlockAt(hitX, topBlockY, hitZ);
            case NORTH -> world.getBlockAt(hitX, hitY, minBlockZ(box) - 1);
            case SOUTH -> world.getBlockAt(hitX, hitY, maxBlockZ(box) + 1);
            case WEST -> world.getBlockAt(minBlockX(box) - 1, hitY, hitZ);
            case EAST -> world.getBlockAt(maxBlockX(box) + 1, hitY, hitZ);
            default -> throw new IllegalArgumentException("Unsupported ghast placement face: " + face);
        };
    }

    private static int minBlockX(BoundingBox box) {
        return floor(box.getMinX());
    }

    private static int maxBlockX(BoundingBox box) {
        return (int) Math.ceil(box.getMaxX()) - 1;
    }

    private static int minBlockZ(BoundingBox box) {
        return floor(box.getMinZ());
    }

    private static int maxBlockZ(BoundingBox box) {
        return (int) Math.ceil(box.getMaxZ()) - 1;
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }

    public static boolean canPlaceBlock(Block block, BlockData placementData, HappyGhast platformGhast) {
        if (!block.canPlace(placementData)) {
            return false;
        }

        VoxelShape collisionShape = placementData.getCollisionShape(block.getLocation());
        if (collisionShape.getBoundingBoxes().isEmpty()) {
            return true;
        }

        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        for (Entity entity : block.getWorld().getNearbyEntities(center, 1.0, 1.0, 1.0)) {
            if (!entity.isValid()) {
                continue;
            }
            if (platformGhast != null && entity.getUniqueId().equals(platformGhast.getUniqueId())) {
                continue;
            }
            if (entity instanceof Player player && player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            BoundingBox entityBox = entity.getBoundingBox().clone().shift(-block.getX(), -block.getY(), -block.getZ());
            if (collisionShape.overlaps(entityBox)) {
                return false;
            }
        }
        return true;
    }

    public record GridSnap(Location snappedLocation, boolean blocked) {
    }

    private record SnapDeltas(double deltaX, double deltaY, double deltaZ) {
    }
}
