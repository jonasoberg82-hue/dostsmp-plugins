package de.dostsmp.teams;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class DostTeams extends JavaPlugin implements CommandExecutor {
    private final Map<UUID, String> membership = new HashMap<>();
    private final Map<UUID, String> invites = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("team") != null) {
            getCommand("team").setExecutor(this);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p) || args.length < 1) {
            if (sender instanceof Player pl) {
                pl.sendMessage(SmallCaps.solid("/team create|invite|join|leave|info", "#ff595e"));
            }
            return true;
        }
        int maxLen = getConfig().getInt("max-name-length", 12);
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "create" -> {
                if (args.length < 2) {
                    p.sendMessage(SmallCaps.solid("/team create <name>", "#ff595e"));
                    return true;
                }
                String name = args[1].substring(0, Math.min(maxLen, args[1].length()));
                membership.put(p.getUniqueId(), name);
                p.sendMessage(SmallCaps.gradient("team " + name + " erstellt", "#ffd166", "#06d6a0"));
            }
            case "invite" -> {
                String my = membership.get(p.getUniqueId());
                Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : null;
                if (my == null || target == null) {
                    p.sendMessage(SmallCaps.solid("/team invite <spieler>", "#ff595e"));
                    return true;
                }
                invites.put(target.getUniqueId(), my);
                target.sendMessage(SmallCaps.gradient("einladung in team " + my + " (/team join)", "#ff4fd8", "#7df9ff"));
            }
            case "join" -> {
                String inv = invites.remove(p.getUniqueId());
                if (inv == null) {
                    p.sendMessage(SmallCaps.solid("keine einladung", "#ff595e"));
                    return true;
                }
                membership.put(p.getUniqueId(), inv);
                p.sendMessage(SmallCaps.gradient("team " + inv + " beigetreten", "#ffd166", "#06d6a0"));
            }
            case "leave" -> {
                membership.remove(p.getUniqueId());
                p.sendMessage(SmallCaps.solid("team verlassen", "#ff595e"));
            }
            case "info" -> p.sendMessage(SmallCaps.gradient("team: " + membership.getOrDefault(p.getUniqueId(), "n/a"), "#ff4fd8", "#7df9ff"));
            default -> p.sendMessage(SmallCaps.solid("/team create|invite|join|leave|info", "#ff595e"));
        }
        return true;
    }
}
