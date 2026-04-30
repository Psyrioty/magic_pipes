package org.psyrioty.magicpipes.Other;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipeContainer;
import org.psyrioty.magicpipes.magicpipes;

public class Debug {
    public static void debugPipe(Player player, Location location){
        debugPipeCheck(player, location.getBlock());
    }

    public static void debugPipe(Player player, Block block){
        debugPipeCheck(player, block);
    }

    private static void debugPipeCheck(Player player, Block block){
        Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
            for(Pipe pipe: magicpipes.getPlugin().getPipes()){
                if(
                        pipe.getWorld() == block.getWorld()
                        && pipe.getX() == block.getX()
                        && pipe.getY() == block.getY()
                        && pipe.getZ() == block.getZ()
                ){
                    player.sendMessage("Активный: " + pipe.getIsActive());
                    player.sendMessage("Вес: " + pipe.getWeight());
                    player.sendMessage("Родительские:");
                    for(Pipe includePipe: pipe.getParentPipes()){
                        player.sendMessage(includePipe.getDbId() + " X: " + includePipe.getX() + " Y: " + includePipe.getY() + " Z: " + includePipe.getZ());
                    }
                    player.sendMessage("Дочерние:");
                    for(Pipe includePipe: pipe.getPipes()){
                        player.sendMessage(includePipe.getDbId() + " X: " + includePipe.getX() + " Y: " + includePipe.getY() + " Z: " + includePipe.getZ());
                    }
                    player.sendMessage("Контейнер взять:");
                    for(PipeContainer includePipe: pipe.getTakePipeContainers()){
                        player.sendMessage(" X: " + includePipe.getX() + " Y: " + includePipe.getY() + " Z: " + includePipe.getZ());
                    }

                    player.sendMessage("Контейнер положить:");
                    for(PipeContainer includePipe: pipe.getPipeContainers()){
                        player.sendMessage(" X: " + includePipe.getX() + " Y: " + includePipe.getY() + " Z: " + includePipe.getZ());
                    }
                }
            }
            for(PipeContainer pipeContainer: magicpipes.getPlugin().getPipeContainers()){
                if(
                        pipeContainer.getWorld() == block.getWorld()
                        && pipeContainer.getX() == block.getX()
                        && pipeContainer.getY() == block.getY()
                        && pipeContainer.getZ() == block.getZ()
                ){
                    player.sendMessage("Родители трубы:");
                    for(Pipe includePipe: pipeContainer.getPipeParents()){
                        player.sendMessage(" X: " + includePipe.getX() + " Y: " + includePipe.getY() + " Z: " + includePipe.getZ());
                    }
                }
            }
        });
    }
}
