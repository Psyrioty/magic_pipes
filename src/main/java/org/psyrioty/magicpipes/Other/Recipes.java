package org.psyrioty.magicpipes.Other;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.psyrioty.magicpipes.magicpipes;

public class Recipes {
    private static final ItemStack[] pipeHeads = new ItemStack[3];

    public static NamespacedKey model(byte type) {
        return pipeHeads[type].getItemMeta().getItemModel();
    }

    public static ItemStack head(byte type) {
        return pipeHeads[type].clone();
    }

    public static void createCustomRecipe() throws Exception {
        // Создаём кастомный предмет

        String value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDRhMmViMmIxMDUzOWNlYzIwMmUxODY3ZjI2MWE2ODBkODcyOWFlNGFiYmE5NTdjZGZhMjQ1MzgxNTJmZGM3MSJ9fX0=";

        magicpipes plugin = magicpipes.getPlugin();
        ItemStack head = plugin.createCustomHead(value, "pipe_funnel", "Собирательная труба");
        pipeHeads[1] = head;

        // Уникальный ключ рецепта
        NamespacedKey key = new NamespacedKey(plugin, "pipe_funnel");

        // Рецепт (пример: в форме "X X X", где X - алмаз)
        ShapedRecipe recipe = new ShapedRecipe(key, head);
        recipe.shape(" G ", " D ", " G ");
        recipe.setIngredient('D', Material.NETHERITE_BLOCK);
        recipe.setIngredient('G', Material.GLASS);

        // Регистрируем рецепт
        Bukkit.addRecipe(recipe);

        // Создаём кастомный предмет

        value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY3NTVhYzZjMDc4ZDAwODJmNjg3MTUzOWY4YzhlMDM3M2IwMDgyMTRjYWNkYjRjZGZmZmM4ODY2ZGYxZDJlNiJ9fX0=";

        head = plugin.createCustomHead(value, "pipe", "Труба");
        pipeHeads[0] = head;

        // Уникальный ключ рецепта
        key = new NamespacedKey(plugin, "pipe");

        // Рецепт (пример: в форме "X X X", где X - алмаз)
        recipe = new ShapedRecipe(key, head);
        recipe.shape(" G ", " D ", " G ");
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('G', Material.GLASS);

        // Регистрируем рецепт
        Bukkit.addRecipe(recipe);


        // Создаём кастомный предмет

        value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTBlZjQzOWIxOTdjZmQ4ZThkMWJhZDNhODIwY2Q5NmViZjI0YTQ0MjY2YmUwOTJjOTkzMWE0NGZiMzE1OWQzOCJ9fX0=";

        head = plugin.createCustomHead(value, "pipe_receiver", "Труба приёмник");
        pipeHeads[2] = head;

        // Уникальный ключ рецепта
        key = new NamespacedKey(plugin, "pipe_receiver");

        // Рецепт (пример: в форме "X X X", где X - алмаз)
        recipe = new ShapedRecipe(key, head);
        recipe.shape(" G ", " D ", " G ");
        recipe.setIngredient('D', Material.EMERALD_BLOCK);
        recipe.setIngredient('G', Material.GLASS);

        // Регистрируем рецепт
        Bukkit.addRecipe(recipe);
    }

    public static void createAdjustableWrench(){
        magicpipes plugin = magicpipes.getPlugin();
        NamespacedKey key = new NamespacedKey(plugin, "adjustable_wrench");

        ItemStack adjustableWrench = new ItemStack(Material.STICK);
        ItemMeta meta = adjustableWrench.getItemMeta();
        meta.setDisplayName("Разводной ключ");
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BOOLEAN , true);
        meta.setCustomModelData(987654321);
        meta.setItemModel(new NamespacedKey("minemagic", "pipes/adjustable_wrench"));
        adjustableWrench.setItemMeta(meta);

        ShapedRecipe recipe = new ShapedRecipe(key, adjustableWrench);
        recipe.shape(" A " , " B ", " B ");
        recipe.setIngredient('A', Material.NETHERITE_INGOT);
        recipe.setIngredient('B', Material.COPPER_INGOT);

        Bukkit.addRecipe(recipe);
    }
}
