package org.psyrioty.magicpipes.Other;

import org.bukkit.Bukkit;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipeContainer;
import org.psyrioty.magicpipes.Objects.PipePosition;
import org.psyrioty.magicpipes.magicpipes;

import java.util.ArrayList;
import java.util.List;

public class Debug {
    public static void debugPipe(Player player, PipePosition pos) {
        magicpipes plugin = magicpipes.getPlugin();
        if (!pos.world().isChunkLoaded(pos.x() >> 4, pos.z() >> 4)) {
            player.sendMessage("§cЧанк не загружен.");
            return;
        }
        Bukkit.getRegionScheduler().execute(plugin, pos.world(), pos.x() >> 4, pos.z() >> 4, () -> {
            List<String> lines = describe(pos);
            player.getScheduler().run(plugin, task -> lines.forEach(player::sendMessage), null);
        });
    }

    private static List<String> describe(PipePosition pos) {
        var pipes = magicpipes.getPlugin().getPipes();
        Pipe pipe = pipes.get(pos);
        List<String> lines = new ArrayList<>();
        if (pipe != null) {
            lines.add("§bАктивный: " + (pos.hasHead() ? "§aВключён" : "§cВыключен"));
            lines.add("§bПриоритет: §f" + pipe.getWeight());
            lines.add("§bРодительские:");
            for (Pipe parent : PipeController.neighbors(pipe, true)) lines.add("  " + parent.position());
            lines.add("§bДочерние:");
            for (Pipe child : PipeController.neighbors(pipe, false)) lines.add("  " + child.position());
            if (pipe.getType() != Pipe.NORMAL) {
                lines.add(pipe.getType() == Pipe.COLLECTOR ? "§bКонтейнер взять:" : "§bКонтейнер положить:");
                for (PipeContainer container : PipeContainer.adjacent(pos)) lines.add("  " + container.key());
            }
        } else if (PipeContainer.find(pos) != null) {
            lines.add("§bРодители трубы:");
            for (BlockFace face : PipePosition.FACES) {
                Pipe parent = pipes.get(pos.relative(face));
                if (parent != null && parent.getType() != Pipe.NORMAL && parent.position().hasHead()) {
                    lines.add("  " + parent.position());
                }
            }
        } else {
            lines.add("§cТруба или контейнер не найдены.");
        }
        return lines;
    }
}
