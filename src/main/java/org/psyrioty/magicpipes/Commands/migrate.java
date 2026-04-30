package org.psyrioty.magicpipes.Commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.psyrioty.magicpipes.Database.Requests;

public class migrate implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("magicpipes.admin")) {
            sender.sendMessage("§cУ вас нет прав.");
            return true;
        }

        sender.sendMessage("§eЗапуск миграции... Проверьте консоль.");

        // Запускаем асинхронно, чтобы не лагал сервер во время миграции
        org.bukkit.Bukkit.getScheduler().runTaskAsynchronously(
                org.psyrioty.magicpipes.magicpipes.getPlugin(),
                () -> {
                    //Requests.migrateFromMySQL();
                    sender.sendMessage("§aМиграция завершена!");
                }
        );

        return true;
    }
}
