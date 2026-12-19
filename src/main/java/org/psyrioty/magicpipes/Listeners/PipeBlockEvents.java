package org.psyrioty.magicpipes.Listeners;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.psyrioty.magicpipes.Database.Requests;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipePosition;
import org.psyrioty.magicpipes.Other.Debug;
import org.psyrioty.magicpipes.Other.Recipes;
import org.psyrioty.magicpipes.magicpipes;

public class PipeBlockEvents implements Listener {
    private final magicpipes plugin = magicpipes.getPlugin();
    private final NamespacedKey id = new NamespacedKey(plugin, "id");
    private final NamespacedKey wrench = new NamespacedKey(plugin, "adjustable_wrench");

    private byte pipeType(BlockPlaceEvent event) {
        if (event.getBlock().getType() != Material.PLAYER_HEAD
                && event.getBlock().getType() != Material.PLAYER_WALL_HEAD) return -1;
        String key = event.getItemInHand().getPersistentDataContainer().get(id, PersistentDataType.STRING);
        return switch (key) {
            case "pipe" -> Pipe.NORMAL;
            case "pipe_funnel" -> Pipe.COLLECTOR;
            case "pipe_receiver" -> Pipe.RECEIVER;
            case null, default -> -1;
        };
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void preventWaterPlacement(BlockPlaceEvent event) {
        if (event.getBlockReplacedState().getType() == Material.WATER && pipeType(event) >= 0) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!event.canBuild()) return;
        PipePosition pos = PipePosition.of(event.getBlock());
        Pipe previous = plugin.getPipes().get(pos);
        if (previous != null) previous.remove();

        byte type = pipeType(event);
        if (type < 0) return;
        Pipe pipe = new Pipe(pos, type, -1, 0);
        Requests.createPipe(pipe);
        plugin.getPipes().put(pos, pipe);

        // Only normalize the original wall head. Never overwrite a replacement container.
        Bukkit.getRegionScheduler().run(plugin, event.getBlock().getLocation(), task -> {
            if (plugin.getPipes().get(pos) != pipe || !pos.hasHead()) return;
            Block block = pos.world().getBlockAt(pos.x(), pos.y(), pos.z());
            if (block.getType() == Material.PLAYER_WALL_HEAD) {
                block.setType(Material.PLAYER_HEAD, false);
                if (block.getState() instanceof Skull skull) {
                    skull.setOwnerProfile(((SkullMeta) Recipes.head(type).getItemMeta()).getOwnerProfile());
                    skull.update(false, false);
                }
            }
            pipe.updateModel();
            pipe.updateNeighborModels();
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.PLAYER_HEAD && block.getType() != Material.PLAYER_WALL_HEAD) return;
        if (!plugin.getPipes().containsKey(PipePosition.of(block))) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(MiniMessage.miniMessage().deserialize(
                "<bold><#66CDAA>Чтобы сломать трубу, используйте разводной ключ</#66CDAA></bold>"));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHeadInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getHand() != EquipmentSlot.HAND || block == null) return;
        PipePosition pos = PipePosition.of(block);
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        boolean right = event.getAction() == Action.RIGHT_CLICK_BLOCK;
        boolean tool = item.getType() == Material.STICK && item.getPersistentDataContainer().has(wrench);
        if (tool && player.isSneaking() && event.getAction() == Action.LEFT_CLICK_BLOCK) {
            event.setCancelled(true);
            Debug.debugPipe(player, pos);
            return;
        }
        Pipe pipe = plugin.getPipes().get(pos);
        if (pipe == null || !pos.hasHead() || !canUse(player, block)) return;

        if (tool) {
            event.setCancelled(true);
            if (player.isSneaking()) {
                if (right && pipe.remove()) {
                    block.setType(Material.AIR);
                    block.getWorld().dropItemNaturally(block.getLocation(), Recipes.head(pipe.getType()));
                    player.playSound(block.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 1f, 2f);
                    player.swingMainHand();
                }
            } else {
                pipe.setWeight(Math.floorMod(pipe.getWeight() + (right ? 1 : -1), 101));
                player.sendMessage(MiniMessage.miniMessage().deserialize(
                        "<bold><#66CDAA>Приоритет: </#66CDAA></bold><#E0FFFF>" + pipe.getWeight() + "</#E0FFFF>"));
            }
        } else if (right && pipe.getInventory() != null && !(player.isSneaking() && item.getType().isBlock())) {
            event.setCancelled(true);
            player.openInventory(pipe.getInventory());
        }
    }

    private boolean canUse(Player player, Block block) {
        ApplicableRegionSet regions = WorldGuard.getInstance().getPlatform().getRegionContainer()
                .createQuery().getApplicableRegions(BukkitAdapter.adapt(block.getLocation()));
        if (regions.size() == 0) return true;
        LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
        for (ProtectedRegion region : regions) {
            if (region.isOwner(localPlayer) || region.isMember(localPlayer)) return true;
        }
        return false;
    }
}
