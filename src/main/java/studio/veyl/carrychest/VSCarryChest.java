package studio.veyl.carrychest;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class VSCarryChest extends JavaPlugin {
    private CarryManager carryManager;

    @Override public void onEnable() {
        saveDefaultConfig();
        carryManager = new CarryManager(this);
        getServer().getPluginManager().registerEvents(new CarryListener(this, carryManager), this);
        getLogger().info("VSCarryChest 1.0.0 enabled.");
    }

    @Override public void onDisable() {
        if (carryManager != null) carryManager.shutdown();
    }

    public String message(String path) {
        String prefix = color(getConfig().getString("messages.prefix", "&8[&e&lVSCarryChest&8] &7"));
        return prefix + color(getConfig().getString("messages." + path, "&cMissing message: " + path));
    }

    public void send(CommandSender sender, String path) { sender.sendMessage(message(path)); }
    public static String color(String input) { return ChatColor.translateAlternateColorCodes('&', input.replaceAll("&#([A-Fa-f0-9]{6})", "§x§$1".replaceAll("(.)", "$1§"))); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reset")) {
            if (!(sender instanceof org.bukkit.entity.Player player)) { sender.sendMessage("This command is player-only."); return true; }
            if (!player.hasPermission("vscarrychest.use")) { send(player, "no-permission"); return true; }
            if (!carryManager.isCarrying(player)) { send(player, "nothing-carrying"); return true; }
            carryManager.recover(player, true);
            send(player, "reset");
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("vscarrychest.admin")) { send(sender, "no-permission"); return true; }
            reloadConfig();
            sender.sendMessage(message("prefix") + color("&aConfiguration reloaded."));
            return true;
        }
        if (sender instanceof org.bukkit.entity.Player player) {
            for (String line : getConfig().getStringList("messages.info")) {
                player.sendMessage(color(line.replace("%version%", getDescription().getVersion())));
            }
        } else sender.sendMessage("VSCarryChest " + getDescription().getVersion() + " by Veyl Studio");
        return true;
    }
}