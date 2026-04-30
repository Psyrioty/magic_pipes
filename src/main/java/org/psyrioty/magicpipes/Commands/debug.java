package org.psyrioty.magicpipes.Commands;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipeContainer;
import org.psyrioty.magicpipes.magicpipes;

import static org.psyrioty.magicpipes.Other.Debug.debugPipe;

public class debug implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        if(!(commandSender instanceof Player player)){
            return true;
        }
        World world = Bukkit.getWorld(strings[0]);
        int x = Integer.parseInt(strings[1]);
        int y = Integer.parseInt(strings[2]);
        int z = Integer.parseInt(strings[3]);
        Location location = new Location(world, x, y, z);
        debugPipe(player, location);
        return true;
    }
}
