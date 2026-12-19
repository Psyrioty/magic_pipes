package org.psyrioty.magicpipes.Listeners;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipePosition;
import org.psyrioty.magicpipes.Other.Recipes;
import org.psyrioty.magicpipes.magicpipes;

import java.util.List;

public class PipeOtherEvents implements Listener {
    private Pipe find(Block block) {
        if (block.getType() != Material.PLAYER_HEAD && block.getType() != Material.PLAYER_WALL_HEAD) return null;
        return magicpipes.getPlugin().getPipes().get(PipePosition.of(block));
    }

    private void drop(Block block, Pipe pipe) {
        if (pipe.remove()) {
            block.setType(Material.AIR);
            block.getWorld().dropItemNaturally(block.getLocation(), Recipes.head(pipe.getType()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPhysics(BlockPhysicsEvent event) {
        Block block;
        if (event.getBlock().getType() == Material.WATER) block = event.getSourceBlock();
        else if (event.getSourceBlock().getType() == Material.WATER) block = event.getBlock();
        else return;
        Pipe pipe = find(block);
        if (pipe != null) {
            event.setCancelled(true);
            drop(block, pipe);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        onPiston(event, event.getBlocks());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        onPiston(event, event.getBlocks());
    }

    private void onPiston(BlockPistonEvent event, List<Block> blocks) {
        for (Block block : blocks) {
            Pipe pipe = find(block);
            if (pipe != null) {
                event.setCancelled(true);
                drop(block, pipe);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent event) {
        forgetPipes(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplosion(BlockExplodeEvent event) {
        forgetPipes(event.blockList());
    }

    private void forgetPipes(List<Block> blocks) {
        for (Block block : blocks) {
            Pipe pipe = find(block);
            if (pipe != null) pipe.remove();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemDrop(BlockDropItemEvent event) {
        Pipe pipe = magicpipes.getPlugin().getPipes().get(PipePosition.of(event.getBlock()));
        if (pipe != null && pipe.remove() && !event.getItems().isEmpty()) {
            event.getItems().getFirst().setItemStack(Recipes.head(pipe.getType()));
        }
    }
}
