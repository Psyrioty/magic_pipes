package org.psyrioty.magicpipes.Objects;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.psyrioty.magicpipes.Other.Recipes;
import org.psyrioty.magicpipes.magicpipes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One transient display for the whole junction, including its six optional arms. */
final class PipeModel {
    private UUID displayId;
    private int connections;

    void refresh(Pipe pipe) {
        PipePosition pos = pipe.position();
        if (!pos.available()) return;
        if (!pos.hasHead()) {
            remove();
            return;
        }
        ItemDisplay display = lookup();
        int mask = 0;
        for (int i = 0; i < PipePosition.FACES.size(); i++) {
            BlockFace face = PipePosition.FACES.get(i);
            PipePosition next = pos.relative(face);
            Pipe neighbor = magicpipes.getPlugin().getPipes().get(next);
            boolean connected = neighbor != null
                    ? (neighbor.getType() != pipe.getType() || pipe.getType() == Pipe.NORMAL) && next.hasHead()
                    : pipe.getType() != Pipe.NORMAL && PipeContainer.find(next) != null;
            if (connected) mask |= 1 << i;
        }
        if (display != null && mask == connections) return;

        ItemStack model = modelItem(pipe.getType(), mask);
        if (display == null) {
            // Counter the item's half-turn so +X and +Z in the model match world axes.
            Location center = new Location(pos.world(), pos.x() + .5, pos.y() + .5, pos.z() + .5, 180f, 0f);
            display = pos.world().spawn(center, ItemDisplay.class, entity -> {
                entity.setPersistent(false);
                entity.setGravity(false);
                entity.setInvulnerable(true);
                entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                entity.setItemStack(model);
            });
            displayId = display.getUniqueId();
        } else {
            display.setItemStack(model);
        }
        connections = mask;
    }

    private static ItemStack modelItem(byte type, int mask) {
        List<Boolean> flags = new ArrayList<>(6);
        for (int i = 0; i < PipePosition.FACES.size(); i++) flags.add((mask & (1 << i)) != 0);
        ItemStack item = new ItemStack(Material.PAPER);
        item.editMeta(meta -> {
            meta.setItemModel(Recipes.model(type));
            var data = meta.getCustomModelDataComponent();
            data.setFlags(flags);
            meta.setCustomModelDataComponent(data);
        });
        return item;
    }

    private ItemDisplay lookup() {
        if (displayId == null || !(Bukkit.getEntity(displayId) instanceof ItemDisplay display)) return null;
        return Bukkit.isOwnedByCurrentRegion(display) && display.isValid() ? display : null;
    }

    void remove() {
        ItemDisplay display = lookup();
        if (display != null) display.remove();
        displayId = null;
    }
}
