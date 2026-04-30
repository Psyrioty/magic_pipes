package org.psyrioty.magicpipes.Listeners;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.psyrioty.magicpipes.Database.Requests;
import org.psyrioty.magicpipes.Objects.PipeContainer;
import org.psyrioty.magicpipes.magicpipes;
import org.psyrioty.magicpipes.Objects.Pipe;

import java.util.ArrayList;
import java.util.List;

import static org.psyrioty.magicpipes.Other.Debug.debugPipe;

public class PipeBlockEvents implements Listener {
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void PipeBlockPlace(BlockPlaceEvent event){
        BlockData blockData = event.getBlock().getBlockData();
        BlockState blockState = event.getBlock().getState();
        ItemStack itemStack = event.getItemInHand();
        if(blockData.getMaterial() == Material.PLAYER_HEAD || blockData.getMaterial() == Material.PLAYER_WALL_HEAD) {
            if(
                    event.getPlayer().getInventory().getItemInOffHand().getType() == Material.PLAYER_HEAD
                    && event.getItemInHand().getType() != Material.PLAYER_HEAD
            ){
                itemStack = event.getPlayer().getInventory().getItemInOffHand();
            }
            if (!itemStack.getItemMeta().getPersistentDataContainer().isEmpty()) {
                PersistentDataContainer pdc = itemStack.getItemMeta().getPersistentDataContainer();
                for (NamespacedKey key : pdc.getKeys()) {
                    if (key.toString().equalsIgnoreCase("magicpipes:id")) {
                        byte type = 0;
                        switch (pdc.get(key, PersistentDataType.STRING)) {
                            case "pipe_funnel":
                                type = 1;
                                break;
                            case "pipe":
                                type = 0;
                                break;
                            case "pipe_receiver":
                                type = 2;
                                break;
                        }

                        BlockState replacedBlockState = event.getBlockReplacedState();
                        Material oldMaterial = replacedBlockState.getType();
                        if(oldMaterial == Material.WATER){
                            event.setCancelled(true);
                            return;
                        }

                        Pipe pipe = null;
                        try {
                            pipe = new Pipe(
                                    blockState.getX(),
                                    blockState.getY(),
                                    blockState.getZ(),
                                    blockState.getWorld(),
                                    type,
                                    -1,
                                    (byte) 0
                            );
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }

                        Pipe finalPipe = pipe;
                        Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
                            Requests.createPipe(finalPipe);
                        });
                        magicpipes.getPlugin().getActivePipe().add(pipe);
                        magicpipes.getPlugin().getPipes().add(pipe);
                        return;
                    }
                }
            }
        }
    }






    /*@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void blockBreak(BlockBreakEvent event){
        World world = event.getBlock().getWorld();
        int x = event.getBlock().getX();
        int y = event.getBlock().getY();
        int z = event.getBlock().getZ();
        Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
            List<Pipe> pipeList = magicpipes.getPlugin().getPipes();

            for(Pipe pipe: pipeList){
                int i = 0;
                List<Block> blocks = pipe.getCashContainersBlock();
                List<BlockState> blockStates = pipe.getCashBlockStateContainers();
                for(Block block: blocks){
                    if(
                            block.getWorld() == world &&
                            block.getX() == x &&
                            block.getY() == y &&
                            block.getZ() == z
                    ){
                        blocks.remove(i);
                        blockStates.remove(i);
                        break;
                    }
                    i++;
                }
            }
        });
    }*/

    /*@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        //Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
            List<Pipe> pipeList = magicpipes.getPlugin().getPipes();

            for(Pipe pipe: pipeList){
                int i = 0;
                List<Block> blocks = pipe.getCashContainersBlock();
                List<BlockState> blockStates = pipe.getCashBlockStateContainers();
                for(Block block: blocks){
                    for(Block blockEvent: event.getBlocks()){
                        if(blockEvent.equals(block)){
                            blocks.remove(i);
                            blockStates.remove(i);
                        }
                    }
                    i++;
                }
            }
        //});
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        //Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
            List<Pipe> pipeList = magicpipes.getPlugin().getPipes();

            for(Pipe pipe: pipeList){
                int i = 0;
                List<Block> blocks = pipe.getCashContainersBlock();
                List<BlockState> blockStates = pipe.getCashBlockStateContainers();
                for(Block block: blocks){
                    for(Block blockEvent: event.getBlocks()){
                        if(blockEvent.equals(block)){
                            blocks.remove(i);
                            blockStates.remove(i);
                        }
                    }
                    i++;
                }
            }
        //});
    }*/


    //ПКМ - прибавить приоритет
    //ЛКМ - убавить приоритет
    //Shift ПКМ - Откручивать трубу
    //Shift ЛКМ - дебаг
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    private void onHeadInteract(PlayerInteractEvent event){
        if (event.getHand() == EquipmentSlot.OFF_HAND) return;
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        Block block = event.getClickedBlock();
        if(block == null){
            return;
        }
        if(item.getType() == Material.STICK){
            for(NamespacedKey namespacedKey: item.getPersistentDataContainer().getKeys()){
                if(namespacedKey.toString().equalsIgnoreCase("magicpipes:adjustable_wrench")){
                    event.setCancelled(true);
                    switch (event.getAction()){
                        case RIGHT_CLICK_BLOCK:
                            if(player.isSneaking()){
                                Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
                                   Pipe pipe = findClickedPipe(event);
                                   if(pipe != null){
                                       Location location = new Location(
                                               pipe.getWorld(),
                                               pipe.getX(),
                                               pipe.getY(),
                                               pipe.getZ()
                                       );
                                       pipe.remove();
                                       Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                                           block.setType(Material.AIR);
                                           block.getWorld().dropItemNaturally(block.getLocation(), pipe.getPipeItemStackBlock());
                                           player.playSound(location, Sound.BLOCK_GRINDSTONE_USE, 1f, 2f);
                                           player.swingMainHand();
                                       });
                                   }
                                });
                            }else{
                                Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
                                    Pipe pipe = findClickedPipe(event);
                                    if(pipe != null){
                                        if(pipe.getWeight() >= 100){
                                            pipe.setWeight(0);
                                        }else{
                                            int weight = pipe.getWeight();
                                            weight++;
                                            pipe.setWeight(weight);
                                        }
                                        for(Pipe parent: pipe.getParentPipes()){
                                            parent.childPipeSort();
                                        }
                                        player.sendMessage("");

                                        player.sendMessage(MiniMessage.miniMessage().deserialize(
                                                "<bold><#66CDAA>Приоритет: </#66CDAA></bold><#E0FFFF>" + pipe.getWeight() + "</#E0FFFF>"
                                        ));
                                        player.sendMessage("");
                                    }
                                });
                            }
                            break;
                        case LEFT_CLICK_BLOCK:
                            if(player.isSneaking()){
                                debugPipe(player, event.getClickedBlock());
                            }else{
                                Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
                                    Pipe pipe = findClickedPipe(event);
                                    if(pipe != null){
                                        if(pipe.getWeight() <= 0){
                                            pipe.setWeight(100);
                                        }else{
                                            int weight = pipe.getWeight();
                                            weight--;
                                            pipe.setWeight(weight);
                                        }
                                        for(Pipe parent: pipe.getParentPipes()){
                                            parent.childPipeSort();
                                        }
                                        player.sendMessage("");
                                        player.sendMessage(MiniMessage.miniMessage().deserialize(
                                                "<bold><#66CDAA>Приоритет: </#66CDAA></bold><#E0FFFF>" + pipe.getWeight() + "</#E0FFFF>"
                                        ));
                                        player.sendMessage("");
                                    }
                                });
                            }
                            break;
                    }
                    return;
                }else{
                    Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
                       Pipe pipe = findClickedPipe(event);
                       if(pipe != null){
                           Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                              player.openInventory(pipe.getInventory());
                           });
                       }
                    });
                }
            }
        }else{
            Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {
                Pipe pipe = findClickedPipe(event);
                if(pipe != null){
                    if(pipe.getType() == 1 || pipe.getType() == 2) {
                        Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                            player.openInventory(pipe.getInventory());
                        });
                    }
                }
            });
        }
    }

    private Pipe findClickedPipe(PlayerInteractEvent event){
        Block block = event.getClickedBlock();
        for (Pipe pipe : magicpipes.getPlugin().getActivePipe()) {
            if (
                    block.getWorld() == pipe.getWorld()
                            && block.getX() == pipe.getX()
                            && block.getY() == pipe.getY()
                            && block.getZ() == pipe.getZ()
                            && !pipe.getIsRemove()
            ) {
                Player player = event.getPlayer();

                if (event.getClickedBlock() == null) return null;

                org.bukkit.Location bukkitLoc = block.getLocation();

                com.sk89q.worldedit.util.Location weLocation = BukkitAdapter.adapt(bukkitLoc);
                com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(bukkitLoc.getWorld());

                RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
                RegionQuery query = container.createQuery();

                ApplicableRegionSet regions = query.getApplicableRegions(weLocation);

                LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);

                for (ProtectedRegion region : regions) {
                    if (region.isOwner(localPlayer)) {
                        return pipe;
                    } else if (region.isMember(localPlayer)) {
                        return pipe;
                    }
                }

                if (regions.size() == 0) {
                    return pipe;
                }
            }
        }
        return null;
    }
}
