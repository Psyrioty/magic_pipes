package org.psyrioty.magicpipes.Objects;

import org.bukkit.Material;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Both endpoints must be owned by the executing region for the entire operation. */
public final class ItemTransfer {
    private ItemTransfer() {}

    /** Runs on the owning region, after both writes are verified. Both stacks are pre-write copies. */
    @FunctionalInterface
    public interface Observer {
        void moved(Inventory source, int slot, ItemStack original,
                   Inventory target, int dest, ItemStack previous, int accepted);
    }

    public static final class Filter {
        private final ItemStack[] slots;
        private final List<ItemStack> allowed = new ArrayList<>();

        public Filter(Inventory inventory) {
            slots = inventory.getContents();
            for (ItemStack item : slots) {
                if (!empty(item) && item.getType() != Material.BARRIER) allowed.add(item);
            }
        }

        // Storage uses a global whitelist. Machines use a separate rule per slot.
        private boolean allowsItem(Inventory inventory, ItemStack item) {
            if (inventory.getSize() < 27 || allowed.isEmpty()) return true;
            for (ItemStack pattern : allowed) {
                if (pattern.isSimilar(item)) return true;
            }
            return false;
        }

        private boolean allowsSlot(Inventory inventory, int slot, ItemStack item) {
            ItemStack pattern = slots[slot];
            if (empty(pattern)) return true;
            return pattern.getType() != Material.BARRIER
                    && (inventory.getSize() >= 27 || pattern.isSimilar(item));
        }
    }

    public static void move(PipeContainer from, Filter input, PipeContainer to, Filter output) {
        move(from, input, to, output, null);
    }

    public static void move(PipeContainer from, Filter input, PipeContainer to, Filter output, Observer observer) {
        Inventory source = from.inventory();
        Inventory target = to.inventory();
        if (from.key().equals(to.key()) || source.equals(target)) return;

        for (int slot = 0; slot < source.getSize(); slot++) {
            ItemStack item = source.getItem(slot);
            if (empty(item) || !input.allowsItem(source, item) || !input.allowsSlot(source, slot, item)
                    || !output.allowsItem(target, item)) continue;

            for (int dest = 0; dest < target.getSize(); dest++) {
                if (!output.allowsSlot(target, dest, item)) continue;
                ItemStack previous = target.getItem(dest);
                if (!empty(previous) && !item.isSimilar(previous)) continue;
                int limit = Math.min(target.getMaxStackSize(), item.getMaxStackSize());
                if (target instanceof BrewerInventory && dest < 3) limit = 1;
                int space = limit - amount(previous);
                if (space <= 0 || !to.accepts(dest, item, !empty(output.slots[dest]))) continue;

                writeSlots(from, slot, to, dest, item, previous, Math.min(space, item.getAmount()), observer);
                item = source.getItem(slot);
                if (empty(item)) break;
            }
        }
    }

    private static void writeSlots(PipeContainer from, int slot, PipeContainer to, int dest,
                                   ItemStack item, ItemStack previous, int count, Observer observer) {
        Inventory source = from.inventory();
        Inventory target = to.inventory();
        // Bukkit can return live stacks. Keep independent copies for verification and rollback.
        ItemStack original = item.clone();
        ItemStack before = empty(previous) ? null : previous.clone();
        int oldCount = amount(before);
        int sourceLimit = Math.min(source.getMaxStackSize(), original.getMaxStackSize());
        if (original.getAmount() - count > sourceLimit) return; // setItem would truncate the remainder
        int accepted;
        boolean sourceWrite = false;
        try {
            target.setItem(dest, original.asQuantity(oldCount + count));
            ItemStack stored = target.getItem(dest);
            if (same(stored, before)) return; // insertion refused
            accepted = amount(stored) - oldCount;
            if (accepted <= 0 || accepted > count || !original.isSimilar(stored)
                    || !same(source.getItem(slot), original)) {
                throw new IllegalStateException("Unexpected inventory change during pipe insertion");
            }

            int left = original.getAmount() - accepted;
            if (left > sourceLimit) throw new IllegalStateException("Pipe remainder exceeds source limit");
            ItemStack remainder = left == 0 ? null : original.asQuantity(left);
            sourceWrite = true;
            source.setItem(slot, remainder == null ? null : remainder.clone());
            if (!same(source.getItem(slot), remainder)) {
                throw new IllegalStateException("Pipe source did not retain the expected remainder");
            }
            to.markChanged();
            from.markChanged();
            ItemStack confirmed = target.getItem(dest);
            if (amount(confirmed) != oldCount + accepted || !original.isSimilar(confirmed)) {
                throw new IllegalStateException("Pipe destination changed during transfer");
            }
        } catch (RuntimeException failure) {
            if (sourceWrite) restore(source, slot, original, failure);
            restore(target, dest, before, failure);
            throw failure;
        }
        // An audit failure must never trigger inventory rollback.
        if (observer != null) observer.moved(source, slot, original, target, dest, before, accepted);
    }

    private static void restore(Inventory inventory, int slot, ItemStack original, RuntimeException failure) {
        try {
            if (!same(inventory.getItem(slot), original)) {
                inventory.setItem(slot, original == null ? null : original.clone());
                if (!same(inventory.getItem(slot), original)) {
                    failure.addSuppressed(new IllegalStateException("Cannot restore pipe inventory slot " + slot));
                }
            }
        } catch (RuntimeException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }

    private static boolean empty(ItemStack item) {
        return item == null || item.isEmpty();
    }

    private static int amount(ItemStack item) {
        return empty(item) ? 0 : item.getAmount();
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return empty(a) ? empty(b) : !empty(b) && a.getAmount() == b.getAmount() && a.isSimilar(b);
    }
}
