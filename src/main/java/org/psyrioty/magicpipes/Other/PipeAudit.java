package org.psyrioty.magicpipes.Other;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.psyrioty.magicpipes.Objects.ItemTransfer;
import org.psyrioty.magicpipes.Objects.PipePosition;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Optional MineMagic integration. Resolve the API once, without a circular plugin dependency. */
final class PipeAudit implements Listener {
    private static final String MINE_MAGIC = "minemagic_2_0";
    private final Logger log;
    private final AtomicLong nextWarning = new AtomicLong();
    private volatile Hook hook;

    private record Hook(Plugin plugin, Object audit, Method transfer) {}

    PipeAudit(Plugin pipes) {
        log = pipes.getLogger();
        var manager = pipes.getServer().getPluginManager();
        manager.registerEvents(this, pipes);
        Plugin core = manager.getPlugin(MINE_MAGIC);
        if (core != null && core.isEnabled()) connect(core);
    }

    @EventHandler
    public void enable(PluginEnableEvent event) {
        if (MINE_MAGIC.equals(event.getPlugin().getName())) connect(event.getPlugin());
    }

    @EventHandler
    public void disable(PluginDisableEvent event) {
        if (MINE_MAGIC.equals(event.getPlugin().getName())) hook = null;
    }

    private void connect(Plugin plugin) {
        try {
            Object audit = plugin.getClass().getMethod("audit").invoke(plugin);
            Method transfer = audit.getClass().getMethod("pipeTransfer",
                    Inventory.class, int.class, ItemStack.class, Inventory.class, int.class, ItemStack.class,
                    int.class, Location.class, Location.class);
            hook = new Hook(plugin, audit, transfer);
            log.info("Перемещения труб подключены к журналу MineMagic (/co).");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            log.log(Level.WARNING, "Не удалось подключить журнал труб. Проверьте версию MineMagic.", failure);
        }
    }

    ItemTransfer.Observer observer(PipePosition collector, PipePosition receiver) {
        Hook current = hook;
        if (current == null) return null;
        Location inlet = new Location(collector.world(), collector.x(), collector.y(), collector.z());
        Location outlet = new Location(receiver.world(), receiver.x(), receiver.y(), receiver.z());
        return (source, slot, original, target, dest, previous, accepted) -> {
            if (hook != current || !current.plugin.isEnabled()) return;
            try {
                current.transfer.invoke(current.audit, source, slot, original, target, dest, previous, accepted, inlet, outlet);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
                long now = System.currentTimeMillis();
                long next = nextWarning.get();
                if (now >= next && nextWarning.compareAndSet(next, now + 30_000))
                    log.log(Level.WARNING, "Не удалось записать перенос трубой в журнал MineMagic.", failure);
            }
        };
    }
}
