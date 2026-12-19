package org.psyrioty.magicpipes.Objects;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import java.util.List;

public record PipePosition(World world, int x, int y, int z) {
    public static final List<BlockFace> FACES = List.of(BlockFace.EAST, BlockFace.WEST,
            BlockFace.UP, BlockFace.DOWN, BlockFace.SOUTH, BlockFace.NORTH);

    public static PipePosition of(Block block) {
        return new PipePosition(block.getWorld(), block.getX(), block.getY(), block.getZ());
    }

    public PipePosition relative(BlockFace face) {
        return new PipePosition(world, x + face.getModX(), y + face.getModY(), z + face.getModZ());
    }

    public boolean available() {
        return Bukkit.isOwnedByCurrentRegion(world, x >> 4, z >> 4)
                && world.isChunkLoaded(x >> 4, z >> 4)
                && y >= world.getMinHeight() && y < world.getMaxHeight();
    }

    public boolean hasHead() {
        if (!available()) return false;
        Material type = world.getBlockAt(x, y, z).getType();
        return type == Material.PLAYER_HEAD || type == Material.PLAYER_WALL_HEAD;
    }

    @Override
    public String toString() {
        return world.getName() + " " + x + " " + y + " " + z;
    }
}
