package org.psyrioty.magicpipes.Other;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.psyrioty.magicpipes.Objects.ItemTransfer;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipeContainer;
import org.psyrioty.magicpipes.Objects.PipePosition;
import org.psyrioty.magicpipes.magicpipes;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class PipeController {
    private static final Comparator<Pipe> PRIORITY =
            Comparator.comparingInt(Pipe::getWeight).thenComparingInt(Pipe::getDbId);
    private final magicpipes plugin;
    private final ScheduledTask updateTask;
    private final PipeAudit audit;

    public PipeController(magicpipes plugin) {
        this.plugin = plugin;
        audit = new PipeAudit(plugin);
        updateTask = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> tick(), 100L, 100L);
    }

    private void tick() {
        List<Pipe> pipes = List.copyOf(plugin.getPipes().values());
        if (pipes.isEmpty()) return;

        // A player task runs on the owning region. Never read positions of remote players.
        Set<Pipe> processed = ConcurrentHashMap.newKeySet();
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.getScheduler().run(plugin, task -> {
                Location location = player.getLocation();
                for (Pipe pipe : pipes) {
                    PipePosition pos = pipe.position();
                    if (pos.world() != location.getWorld()) continue;
                    double dx = pos.x() - location.getBlockX();
                    double dz = pos.z() - location.getBlockZ();
                    if (dx * dx + dz * dz >= 100 * 100 || !pos.available() || !processed.add(pipe)) continue;
                    try {
                        if (plugin.getPipes().get(pos) != pipe) continue;
                        if (pipe.getType() == Pipe.COLLECTOR && pos.hasHead()) transfer(pipe);
                        pipe.updateModel();
                    } catch (RuntimeException e) {
                        plugin.getLogger().log(Level.SEVERE, "Ошибка обработки трубы " + pos, e);
                    }
                }
            }, null);
        }
    }

    private void transfer(Pipe collector) {
        List<PipeContainer> sources = PipeContainer.adjacent(collector.position());
        if (sources.stream().allMatch(source -> source.inventory().isEmpty())) return;
        var input = new ItemTransfer.Filter(collector.getInventory());

        // Iterative depth-first traversal preserves branch priority and visits cycles only once.
        Set<Pipe> visited = new HashSet<>();
        Deque<Pipe> pending = new ArrayDeque<>();
        pending.push(collector);
        while (!pending.isEmpty()) {
            Pipe pipe = pending.pop();
            if (!visited.add(pipe)) continue;
            if (pipe.getType() != Pipe.RECEIVER) {
                for (Pipe child : neighbors(pipe, false).reversed()) pending.push(child);
                continue;
            }
            var output = new ItemTransfer.Filter(pipe.getInventory());
            var observer = audit.observer(collector.position(), pipe.position());
            for (PipeContainer target : PipeContainer.adjacent(pipe.position())) {
                for (PipeContainer source : sources) ItemTransfer.move(source, input, target, output, observer);
            }
            if (sources.stream().allMatch(source -> source.inventory().isEmpty())) return;
        }
    }

    public static List<Pipe> neighbors(Pipe pipe, boolean parents) {
        List<Pipe> result = new ArrayList<>();
        if (pipe.getType() == (parents ? Pipe.COLLECTOR : Pipe.RECEIVER)) return result;
        for (BlockFace face : PipePosition.FACES) {
            PipePosition next = pipe.position().relative(face);
            Pipe other = magicpipes.getPlugin().getPipes().get(next);
            if (other != null && other.getType() != (parents ? Pipe.RECEIVER : Pipe.COLLECTOR)
                    && next.hasHead()) {
                result.add(other);
            }
        }
        result.sort(PRIORITY);
        return result;
    }

    public void stop() {
        updateTask.cancel();
    }
}
