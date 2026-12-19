package org.psyrioty.magicpipes.Commands;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.psyrioty.magicpipes.Objects.PipePosition;

import static org.psyrioty.magicpipes.Other.Debug.debugPipe;

public class debug implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;
        if (args.length != 4) return false;
        World world = Bukkit.getWorld(args[0]);
        if (world == null) return false;
        try {
            debugPipe(player, new PipePosition(world, Integer.parseInt(args[1]), Integer.parseInt(args[2]),
                    Integer.parseInt(args[3])));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
