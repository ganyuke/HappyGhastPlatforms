// SPDX-FileCopyrightText: 2026 ganyuke
// SPDX-License-Identifier: LGPL-3.0
package io.github.ganyuke.happyghastplatforms.util;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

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

    public static PlacementTarget resolvePlacementTargetAtPoint(HappyGhast ghast, Vector hitWorld) {
        return resolvePlacementTargetForBox(ghast.getWorld(), ghast.getBoundingBox(), hitWorld);
    }

    private static PlacementTarget resolvePlacementTargetForBox(World world, BoundingBox box, Vector hitWorld) {
        BlockFace face = nearestExteriorFace(box, hitWorld);
        if (!isSupportedPlacementFace(face)) {
            return null;
        }

        Block block = exteriorBlockForFace(world, box, face, hitWorld);
        return new PlacementTarget(block, face, clampHitToBlock(block, hitWorld));
    }

    private static Vector clampHitToBlock(Block block, Vector hitWorld) {
        return new Vector(
                Math.clamp(hitWorld.getX(), block.getX(), block.getX() + 1.0),
                Math.clamp(hitWorld.getY(), block.getY(), block.getY() + 1.0),
                Math.clamp(hitWorld.getZ(), block.getZ(), block.getZ() + 1.0)
        );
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

    public record GridSnap(Location snappedLocation, boolean blocked) {
    }

    public record PlacementTarget(Block block, BlockFace clickedFace, Vector hitWorld) {
    }

    private record SnapDeltas(double deltaX, double deltaY, double deltaZ) {
    }
}
