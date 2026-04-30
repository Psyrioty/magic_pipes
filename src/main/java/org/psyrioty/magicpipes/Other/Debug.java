package org.psyrioty.magicpipes.Other;

import net.kyori.adventure.text.minimessage.MiniMessage;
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
                    player.sendMessage("");

                    String activeText = "";
                    if(pipe.getIsActive()){
                        activeText = "<#9ACD32>Включён</#9ACD32>";
                    }else {
                        activeText = "<#8B0000>Выключен</#8B0000>";
                    }
                    player.sendMessage(MiniMessage.miniMessage().deserialize(
                            "<hover:show_text:'<#66CDAA>Если видите, что он <bold><#8B0000>Выключен</#8B0000></bold>, обратитесь к администрации\nЕсли сервер только запустился, то отгрузите и загрузите чанк заново</#66CDAA>'><bold><#66CDAA>Активный: </#66CDAA></bold>" + activeText + "</hover>"
                    ));
                    player.sendMessage(MiniMessage.miniMessage().deserialize(
                            "<bold><#66CDAA>Приоритет: </#66CDAA></bold><#E0FFFF>" + pipe.getWeight() + "</#E0FFFF>"
                    ));
                    player.sendMessage(MiniMessage.miniMessage().deserialize(
                            "<bold><#66CDAA>Родительские: </#66CDAA></bold>"
                    ));
                    for(Pipe includePipe: pipe.getParentPipes()){
                        player.sendMessage(MiniMessage.miniMessage().deserialize(
                                "<bold><#66CDAA>  X: </#66CDAA></bold><#E0FFFF>" + includePipe.getX() + "</#E0FFFF><bold><#66CDAA> Y: </#66CDAA></bold><#E0FFFF>" + includePipe.getY() + "</#E0FFFF><bold><#66CDAA> Z: </#66CDAA></bold><#E0FFFF>" + includePipe.getZ() + "</#E0FFFF>"
                        ));
                    }
                    player.sendMessage(MiniMessage.miniMessage().deserialize(
                            "<bold><#66CDAA>Дочерние: </#66CDAA></bold>"
                    ));
                    for(Pipe includePipe: pipe.getPipes()){
                        player.sendMessage(MiniMessage.miniMessage().deserialize(
                                "<bold><#66CDAA>  X: </#66CDAA></bold><#E0FFFF>" + includePipe.getX() + "</#E0FFFF><bold><#66CDAA> Y: </#66CDAA></bold><#E0FFFF>" + includePipe.getY() + "</#E0FFFF><bold><#66CDAA> Z: </#66CDAA></bold><#E0FFFF>" + includePipe.getZ() + "</#E0FFFF>"
                        ));
                    }
                    player.sendMessage(MiniMessage.miniMessage().deserialize(
                            "<bold><#66CDAA>Контейнер взять: </#66CDAA></bold>"
                    ));
                    for(PipeContainer includePipe: pipe.getTakePipeContainers()){
                        player.sendMessage(MiniMessage.miniMessage().deserialize(
                                "<bold><#66CDAA>  X: </#66CDAA></bold><#E0FFFF>" + includePipe.getX() + "</#E0FFFF><bold><#66CDAA> Y: </#66CDAA></bold><#E0FFFF>" + includePipe.getY() + "</#E0FFFF><bold><#66CDAA> Z: </#66CDAA></bold><#E0FFFF>" + includePipe.getZ() + "</#E0FFFF>"
                        ));
                    }

                    player.sendMessage(MiniMessage.miniMessage().deserialize(
                            "<bold><#66CDAA>Контейнер положить: </#66CDAA></bold>"
                    ));
                    for(PipeContainer includePipe: pipe.getPipeContainers()){
                        player.sendMessage(MiniMessage.miniMessage().deserialize(
                                "<bold><#66CDAA>  X: </#66CDAA></bold><#E0FFFF>" + includePipe.getX() + "</#E0FFFF><bold><#66CDAA> Y: </#66CDAA></bold><#E0FFFF>" + includePipe.getY() + "</#E0FFFF><bold><#66CDAA> Z: </#66CDAA></bold><#E0FFFF>" + includePipe.getZ() + "</#E0FFFF>"
                        ));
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
                    player.sendMessage("");
                    player.sendMessage(MiniMessage.miniMessage().deserialize(
                            "<bold><#66CDAA>Родители трубы: </#66CDAA></bold>"
                    ));
                    for(Pipe includePipe: pipeContainer.getPipeParents()){
                        player.sendMessage(MiniMessage.miniMessage().deserialize(
                                "<bold><#66CDAA>  X: </#66CDAA></bold><#E0FFFF>" + includePipe.getX() + "</#E0FFFF><bold><#66CDAA> Y: </#66CDAA></bold><#E0FFFF>" + includePipe.getY() + "</#E0FFFF><bold><#66CDAA> Z: </#66CDAA></bold><#E0FFFF>" + includePipe.getZ() + "</#E0FFFF>"
                        ));
                    }
                    player.sendMessage("");
                }
            }
        });
    }
}
