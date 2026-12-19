package org.psyrioty.magicpipes.Objects;

import io.papermc.paper.block.TileStateInventoryHolder;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.*;
import org.bukkit.block.data.type.Chest;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.DoubleChestInventory;
import org.bukkit.inventory.FurnaceInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Only valid during this region task. Both halves of a double chest share one key. */
public record PipeContainer(PipePosition key, Inventory inventory, TileStateInventoryHolder holder) {
    public static List<PipeContainer> adjacent(PipePosition pipe) {
        List<PipeContainer> containers = new ArrayList<>();
        for (BlockFace face : PipePosition.FACES) {
            PipeContainer container = find(pipe.relative(face));
            if (container != null) containers.add(container);
        }
        return containers;
    }

    public static PipeContainer find(PipePosition pos) {
        if (!pos.available()) return null;
        Block block = pos.world().getBlockAt(pos.x(), pos.y(), pos.z());
        if (block.isEmpty()) return null;
        var state = block.getState(false);
        if (!(state instanceof Container || state instanceof Shelf)) return null;
        TileStateInventoryHolder holder = (TileStateInventoryHolder) state;
        if (!holder.isPlaced() || holder.isSnapshot()) return null;
        if (state.getBlockData() instanceof Chest chest && chest.getType() != Chest.Type.SINGLE) {
            // Chest#getInventory may read the other half, check ownership before calling it.
            boolean left = chest.getType() == Chest.Type.LEFT;
            BlockFace facing = chest.getFacing();
            int sign = left ? 1 : -1;
            PipePosition other = new PipePosition(pos.world(), pos.x() - sign * facing.getModZ(),
                    pos.y(), pos.z() + sign * facing.getModX());
            if (!other.available()) return null;
            Inventory inventory = holder.getInventory();
            if (!(inventory instanceof DoubleChestInventory)) return null;
            return new PipeContainer(left ? pos : other, inventory, holder);
        }
        return new PipeContainer(pos, holder.getInventory(), holder);
    }

    boolean accepts(int slot, ItemStack item, boolean explicitlyFiltered) {
        if (holder instanceof Crafter crafter && crafter.isSlotDisabled(slot)) return false;
        if (holder instanceof ShulkerBox && Tag.ITEMS_SHULKER_BOXES.isTagged(item.getType())) return false;
        if (inventory instanceof FurnaceInventory furnace) {
            return switch (slot) {
                case 0 -> furnace.canSmelt(item);
                case 1 -> furnace.isFuel(item);
                default -> false; // result slot, including smokers and blast furnaces
            };
        }
        if (inventory instanceof BrewerInventory) {
            if (slot == 4) return item.getType() == Material.BLAZE_POWDER;
            if (slot == 3 && item.getType() == Material.BLAZE_POWDER) return explicitlyFiltered;
            boolean bottle = Tag.ITEMS_BREWING_POTION_INPUTS.isTagged(item.getType());
            return slot == 3 ? !bottle : bottle;
        }
        return true;
    }

    void markChanged() {
        // Some hopper/furnace slot writes do not mark the chunk dirty. Only update live states.
        if ((holder instanceof Hopper || holder instanceof Furnace) && !holder.update(false, false)) {
            throw new IllegalStateException("Container changed at " + key);
        }
    }
}
