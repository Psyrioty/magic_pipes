package org.psyrioty.magicpipes;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import org.psyrioty.magicpipes.Commands.debug;
import org.psyrioty.magicpipes.Commands.migrate;
import org.psyrioty.magicpipes.Database.Requests;
import org.psyrioty.magicpipes.Listeners.ContainerEvents;
import org.psyrioty.magicpipes.Listeners.PipeBlockEvents;
import org.psyrioty.magicpipes.Listeners.PipeOtherEvents;
import org.psyrioty.magicpipes.Listeners.PipeItemEvents;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipePosition;
import org.psyrioty.magicpipes.Other.PipeController;

import java.net.URI;
import java.net.URL;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.psyrioty.magicpipes.Other.Recipes.createAdjustableWrench;
import static org.psyrioty.magicpipes.Other.Recipes.createCustomRecipe;

public final class magicpipes extends JavaPlugin {
    private static magicpipes plugin;
    private PipeController pipeController;
    private final Map<PipePosition, Pipe> pipes = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        plugin = this;
        saveDefaultConfig();
        Requests.connect();

        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new PipeBlockEvents(), this);
        pm.registerEvents(new PipeOtherEvents(), this);
        pm.registerEvents(new PipeItemEvents(), this);
        pm.registerEvents(new ContainerEvents(), this);

        getCommand("pipedebug").setExecutor(new debug());
        getCommand("pipemigrate").setExecutor(new migrate());
        try {
            createCustomRecipe();
            createAdjustableWrench();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        pipeController = new PipeController(this);
    }

    @Override
    public void onDisable() {
        if (pipeController != null) pipeController.stop();
        Requests.disconnect();
        pipes.clear();
    }

    public Map<PipePosition, Pipe> getPipes() {
        return pipes;
    }

    public ItemStack createCustomHead(String base64, String id, String name) throws Exception {
        // Декодируем Base64 и получаем URL
        String json = new String(Base64.getDecoder().decode(base64));
        int start = json.indexOf("http");
        int end = json.indexOf("\"", start);
        URL skinUrl = URI.create(json.substring(start, end)).toURL();
        // Создаём профиль и устанавливаем текстуру
        PlayerProfile profile = Bukkit.createPlayerProfile(UUID.fromString("604a0957-5df9-4a0f-9c89-33c41bb90342"));
        PlayerTextures textures = profile.getTextures();
        textures.setSkin(skinUrl);
        profile.setTextures(textures);
        // Создаём ItemStack головы и устанавливаем профиль
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setOwnerProfile(profile);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(
                new NamespacedKey(this, "id"),
                PersistentDataType.STRING,
                id
        );

        meta.setDisplayName(name);
        meta.setItemModel(new NamespacedKey("minemagic", "pipes/" + id));

        head.setItemMeta(meta);
        return head;
    }

    public static magicpipes getPlugin() {
        return plugin;
    }

}
