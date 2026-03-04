package dev.damageevents;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class DamageEventsCommand implements CommandExecutor {

    private final DamageEventPlugin plugin;

    public DamageEventsCommand(DamageEventPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("damageevents.admin")) {
            sender.sendMessage("§cKeine Berechtigung.");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§6/damageevents <on|off|status>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "on" -> {
                plugin.getEventManager().setEnabled(true);
                sender.sendMessage("§aDamageEvents §aaktiviert!");
            }
            case "off" -> {
                plugin.getEventManager().setEnabled(false);
                sender.sendMessage("§cDamageEvents §cdeaktiviert!");
            }
            case "status" -> sender.sendMessage("§7Status: " +
                    (plugin.getEventManager().isEnabled() ? "§aAN" : "§cAUS"));
            default -> sender.sendMessage("§6/damageevents <on|off|status>");
        }
        return true;
    }
}