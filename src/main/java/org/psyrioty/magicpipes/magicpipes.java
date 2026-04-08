package org.psyrioty.magicpipes;

import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;
import org.psyrioty.magicpipes.Commands.debug;
import org.psyrioty.magicpipes.Database.Requests;
import org.psyrioty.magicpipes.Listeners.ContainerEvents;
import org.psyrioty.magicpipes.Listeners.PipeBlockEvents;
import org.psyrioty.magicpipes.Listeners.PipeItemEvents;
import org.psyrioty.magicpipes.Listeners.PipeOtherEvents;
import org.psyrioty.magicpipes.Objects.Pipe;
import org.psyrioty.magicpipes.Objects.PipeContainer;
import org.psyrioty.magicpipes.Other.PipeController;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class magicpipes extends JavaPlugin {
    static magicpipes plugin;
    PluginManager pm;
    PipeController pipeController;

    FileConfiguration config;
    static File configFile;

    File dataFile;
    public FileConfiguration dataConfig;

    Set<Location> pipesBroken = ConcurrentHashMap.newKeySet();

    Set<Pipe> pipes = ConcurrentHashMap.newKeySet();
    Set<Pipe> activePipe = ConcurrentHashMap.newKeySet();
    Set<PipeContainer> pipeContainers = ConcurrentHashMap.newKeySet();
    Set<PipeContainer> activePipeContainers = ConcurrentHashMap.newKeySet();

    boolean startPipes = false;

    @Override
    public void onEnable() {
        dataFile = new File(getDataFolder(), "hash.yml");
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        if (!dataFile.exists()) {
            saveResource("hash.yml", false); // Копирует из resources плагина
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        plugin = this;
        createDataFile();

        Requests.connect();


        pm = Bukkit.getPluginManager();
        pm.registerEvents(new PipeBlockEvents(), this);
        pm.registerEvents(new PipeItemEvents(), this);
        pm.registerEvents(new PipeOtherEvents(), this);
        pm.registerEvents(new ContainerEvents(), this);

        this.getCommand("pipedebug").setExecutor(new debug());

        Bukkit.getScheduler().runTaskAsynchronously(this, this::setAllPipes);
        try {
            createCustomRecipe();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        pipeController = new PipeController();
    }

    @Override
    public void onDisable() {
        hashSave();
        // Plugin shutdown logic
        Requests.disconnect();
        pipeController.stop();
    }

    private void asyncHashSave(){
        Bukkit.getScheduler().runTaskAsynchronously(this, this::hashSave);
    }

    private void hashSave(){
        try {
            dataConfig.save(dataFile);
        } catch (Exception e) {
        }
    }

    public FileConfiguration getDataConfig() {
        return dataConfig;
    }

    private void setAllPipes(){
        Requests.getAllPipes();
    }

    public void createDataFile() {
        configFile = new File(getDataFolder(), "config.yml");

        if (!configFile.exists()) {
            getDataFolder().mkdirs();

            try {
                saveResource("config.yml", false);
            } catch (IllegalArgumentException e) {
                try {
                    configFile.createNewFile();
                    getLogger().info("Создан новый config.yml.");
                } catch (IOException ioException) {
                    ioException.printStackTrace();
                }
            }
        }

        config = YamlConfiguration.loadConfiguration(configFile);
    }

    public void setStartPipes(boolean startPipes) {
        this.startPipes = startPipes;
    }

    public boolean isStartPipes() {
        return startPipes;
    }

    public Set<Location> getPipesBroken() {
        return pipesBroken;
    }

    @Override
    public FileConfiguration getConfig() {
        return config;
    }

    private void createCustomRecipe() throws Exception {
        // Создаём кастомный предмет

        String value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDRhMmViMmIxMDUzOWNlYzIwMmUxODY3ZjI2MWE2ODBkODcyOWFlNGFiYmE5NTdjZGZhMjQ1MzgxNTJmZGM3MSJ9fX0=";

        ItemStack head = createCustomHead(value, "pipe_funnel", "Собирательная труба");

        // Уникальный ключ рецепта
        NamespacedKey key = new NamespacedKey(this, "pipe_funnel");

        // Рецепт (пример: в форме "X X X", где X - алмаз)
        ShapedRecipe recipe = new ShapedRecipe(key, head);
        recipe.shape(" G ", " D ", " G ");
        recipe.setIngredient('D', Material.NETHERITE_BLOCK);
        recipe.setIngredient('G', Material.GLASS);

        // Регистрируем рецепт
        Bukkit.addRecipe(recipe);

        // Создаём кастомный предмет

        value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY3NTVhYzZjMDc4ZDAwODJmNjg3MTUzOWY4YzhlMDM3M2IwMDgyMTRjYWNkYjRjZGZmZmM4ODY2ZGYxZDJlNiJ9fX0=";

        head = createCustomHead(value, "pipe", "Труба");

        // Уникальный ключ рецепта
        key = new NamespacedKey(this, "pipe");

        // Рецепт (пример: в форме "X X X", где X - алмаз)
        recipe = new ShapedRecipe(key, head);
        recipe.shape(" G ", " D ", " G ");
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('G', Material.GLASS);

        // Регистрируем рецепт
        Bukkit.addRecipe(recipe);


        // Создаём кастомный предмет

        value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTBlZjQzOWIxOTdjZmQ4ZThkMWJhZDNhODIwY2Q5NmViZjI0YTQ0MjY2YmUwOTJjOTkzMWE0NGZiMzE1OWQzOCJ9fX0=";

        head = createCustomHead(value, "pipe_receiver", "Труба приёмник");

        // Уникальный ключ рецепта
        key = new NamespacedKey(this, "pipe_receiver");

        // Рецепт (пример: в форме "X X X", где X - алмаз)
        recipe = new ShapedRecipe(key, head);
        recipe.shape(" G ", " D ", " G ");
        recipe.setIngredient('D', Material.EMERALD_BLOCK);
        recipe.setIngredient('G', Material.GLASS);

        // Регистрируем рецепт
        Bukkit.addRecipe(recipe);
    }

    public Set<Pipe> getActivePipe() {
        return activePipe;
    }

    public ItemStack createCustomHead(String base64, String id, String name) throws Exception {
        // Декодируем Base64 и получаем URL
        String json = new String(Base64.getDecoder().decode(base64));
        int start = json.indexOf("http");
        int end = json.indexOf("\"", start);
        URL skinUrl = new URL(json.substring(start, end));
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

        head.setItemMeta(meta);
        return head;
    }

    public static magicpipes getPlugin() {
        return plugin;
    }

    public Set<Pipe> getPipes() {
        return pipes;
    }

    public PluginManager getPm() {
        return pm;
    }

    public Set<PipeContainer> getActivePipeContainers() {
        return activePipeContainers;
    }

    public Set<PipeContainer> getPipeContainers() {
        return pipeContainers;
    }

    public Pipe findPipeForXYZWorld(int x, int y, int z, World world){
        if(!pipes.isEmpty()){
            for(Pipe pipe: activePipe){
                if(
                        x == pipe.getX()
                        && y == pipe.getY()
                        && z == pipe.getZ()
                        && world == pipe.getWorld()
                ){
                    return pipe;
                }
            }
        }
        return null;
    }

    public Inventory getPipeInventoryForInventory(Inventory inventory){
        for(Pipe pipe: activePipe){
            if(pipe.getInventory() == inventory){
                return pipe.getInventory();
            }
        }
        return null;
    }
}
