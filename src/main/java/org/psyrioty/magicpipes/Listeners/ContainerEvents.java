package org.psyrioty.magicpipes.Listeners;

import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.magicpipes;

/** The upper inventory only contains filter samples, never player-owned items. */
public class ContainerEvents implements Listener {
    private boolean current(Pipe pipe) {
        return magicpipes.getPlugin().getPipes().get(pipe.position()) == pipe && pipe.position().hasHead();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof Pipe pipe && current(pipe)) pipe.saveFilter();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getInventory();
        if (!(top.getHolder(false) instanceof Pipe pipe)) return;
        // Actions starting in the bottom inventory can still move items into or out of the samples.
        if (event.isShiftClick() || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) return;
        event.setCancelled(true);
        if (!current(pipe) || !(event.isLeftClick() || event.isRightClick())) return;
        ItemStack cursor = event.getCursor();
        if (!cursor.isEmpty()) {
            top.setItem(slot, cursor.asOne());
        } else if (top.getItem(slot) != null) {
            top.setItem(slot, null);
        } else {
            ItemStack barrier = new ItemStack(Material.BARRIER);
            barrier.editMeta(meta -> meta.setDisplayName("ЗАБЛОКИРОВАНО"));
            top.setItem(slot, barrier);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        Inventory top = event.getInventory();
        if (top.getHolder(false) instanceof Pipe && event.getRawSlots().stream().anyMatch(slot -> slot < top.getSize())) {
            event.setCancelled(true);
        }
    }
}
