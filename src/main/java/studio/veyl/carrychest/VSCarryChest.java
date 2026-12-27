package studio.veyl.carrychest;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VSCarryChest extends JavaPlugin {
    private static final Pattern HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");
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
        String prefix = color(getConfig().getString("messages.prefix", "&#71F521&lVSCarryChest &8» &7"));
        return prefix + color(getConfig().getString("messages." + path, "&cMissing message: " + path));
    }

    public void send(CommandSender sender, String path) { sender.sendMessage(message(path)); }
    public void sendType(CommandSender sender, String path, String type) {
        String prefix = color(getConfig().getString("messages.prefix", "&#71F521&lVSCarryChest &8» &7"));
        String body = getConfig().getString("messages." + path, "&cMissing message: " + path);
        sender.sendMessage(prefix + color(body.replace("%type%", type)));
    }

    public static String color(String input) {
        Matcher matcher = HEX.matcher(input);
        StringBuffer output = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char digit : hex.toCharArray()) replacement.append('§').append(digit);
            matcher.appendReplacement(output, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(output);
        return ChatColor.translateAlternateColorCodes('&', output.toString());
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reset")) {
            if (!(sender instanceof org.bukkit.entity.Player player)) { sender.sendMessage("This command is player-only."); return true; }
            if (!player.hasPermission("vscarrychest.use")) { send(player, "no-permission"); return true; }
            if (!carryManager.isCarrying(player)) { send(player, "nothing-carrying"); return true; }
            carryManager.recover(player, true);
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("vscarrychest.admin")) { send(sender, "no-permission"); return true; }
            reloadConfig();
            sender.sendMessage(message("prefix") + color("&aConfiguration reloaded."));
            return true;
        }
        if (sender instanceof org.bukkit.entity.Player player) {
            for (String line : getConfig().getStringList("messages.info"))
                player.sendMessage(color(line.replace("%version%", getDescription().getVersion())));
        } else sender.sendMessage("VSCarryChest " + getDescription().getVersion() + " by Veyl Studio");
        return true;
    }
}