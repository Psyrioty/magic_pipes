package org.psyrioty.magicpipes.Listeners;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.psyrioty.magicpipes.magicpipes;

/** Migrate old heads and wrenches without replacing their name, profile, stack size or PDC. */
public class PipeItemEvents implements Listener {
    private final NamespacedKey id = new NamespacedKey(magicpipes.getPlugin(), "id");
    private final NamespacedKey wrench = new NamespacedKey(magicpipes.getPlugin(), "adjustable_wrench");

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Inventory inventory = event.getPlayer().getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) upgrade(inventory, slot);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        upgrade(event.getPlayer().getInventory(), event.getNewSlot());
    }

    private void upgrade(Inventory inventory, int slot) {
        ItemStack item = inventory.getItem(slot);
        if (item == null) return;
        String model;
        if (item.getType() == Material.STICK && item.getPersistentDataContainer().has(wrench)) {
            model = "adjustable_wrench";
        } else if (item.getType() == Material.PLAYER_HEAD) {
            model = item.getPersistentDataContainer().get(id, PersistentDataType.STRING);
            if (!"pipe".equals(model) && !"pipe_funnel".equals(model) && !"pipe_receiver".equals(model)) return;
        } else {
            return;
        }
        if (item.getItemMeta().hasItemModel()) return;
        ItemStack updated = item.clone();
        updated.editMeta(meta -> meta.setItemModel(new NamespacedKey("minemagic", "pipes/" + model)));
        inventory.setItem(slot, updated);
    }
}
