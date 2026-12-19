package org.psyrioty.magicpipes.Objects;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.psyrioty.magicpipes.Database.Requests;
import org.psyrioty.magicpipes.magicpipes;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public final class Pipe implements InventoryHolder {
    public static final byte NORMAL = 0;
    public static final byte COLLECTOR = 1;
    public static final byte RECEIVER = 2;

    private final PipePosition position;
    private final byte type;
    private final Inventory filter;
    private final PipeModel model = new PipeModel();
    private volatile int dbId;
    private int weight;

    public Pipe(PipePosition position, byte type, int dbId, int weight) {
        this.position = position;
        this.type = type;
        this.dbId = dbId;
        this.weight = weight;
        this.filter = type == NORMAL ? null : Bukkit.createInventory(this, 54, Component.text("WHITE LIST"));
    }

    public PipePosition position() {
        return position;
    }

    public byte getType() {
        return type;
    }

    public int getDbId() {
        return dbId;
    }

    public void setDbId(int id) {
        dbId = id;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
        Requests.updatePipeWeight(this, weight);
    }

    public void updateModel() {
        model.refresh(this);
    }

    public void updateNeighborModels() {
        for (BlockFace face : PipePosition.FACES) {
            Pipe neighbor = magicpipes.getPlugin().getPipes().get(position.relative(face));
            if (neighbor != null) neighbor.updateModel();
        }
    }

    public boolean remove() {
        if (!magicpipes.getPlugin().getPipes().remove(position, this)) return false;
        Requests.removePipe(this);
        // A failed display refresh must not prevent the wrench from returning the pipe.
        try {
            model.remove();
            updateNeighborModels();
        } catch (RuntimeException e) {
            magicpipes.getPlugin().getLogger().log(Level.WARNING, "Ошибка обновления модели " + position, e);
        }
        return true;
    }

    @Override
    public Inventory getInventory() {
        return filter;
    }

    public void saveFilter() {
        // Never read a live inventory from the database thread.
        Map<Integer, String> items = new HashMap<>();
        for (int slot = 0; slot < filter.getSize(); slot++) {
            ItemStack item = filter.getItem(slot);
            if (item != null && !item.isEmpty()) {
                items.put(slot, "nbt:" + Base64.getEncoder().encodeToString(item.serializeAsBytes()));
            }
        }
        Requests.saveItems(this, items);
    }

    public void loadFilter(int slot, String data) throws IOException, ClassNotFoundException {
        if (data.startsWith("nbt:")) {
            filter.setItem(slot, ItemStack.deserializeBytes(Base64.getDecoder().decode(data.substring(4))));
            return;
        }
        // Existing databases use BukkitObjectOutputStream with line-wrapped Base64.
        byte[] bytes = Base64.getMimeDecoder().decode(data);
        try (var stream = new BukkitObjectInputStream(new ByteArrayInputStream(bytes))) {
            filter.setItem(slot, (ItemStack) stream.readObject());
        }
    }
}
