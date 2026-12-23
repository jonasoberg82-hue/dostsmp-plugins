package de.dostsmp.ranked;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;

public final class DostRanked extends JavaPlugin implements Listener, CommandExecutor {
    private final Queue<UUID> queue = new LinkedList<>();
    private final Map<UUID, UUID> activeMatch = new HashMap<>();
    private final Map<UUID, Integer> elo = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("1v1queue") != null) {
            getCommand("1v1queue").setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            return true;
        }
        if (queue.remove(p.getUniqueId())) {
            p.sendMessage(SmallCaps.solid("warteschlange verlassen", "#ff595e"));
            return true;
        }
        UUID waiting = queue.poll();
        if (waiting != null && !waiting.equals(p.getUniqueId())) {
            Player opponent = Bukkit.getPlayer(waiting);
            if (opponent != null && opponent.isOnline()) {
                activeMatch.put(p.getUniqueId(), opponent.getUniqueId());
                activeMatch.put(opponent.getUniqueId(), p.getUniqueId());
                opponent.teleport(p.getLocation().clone().add(4, 0, 0));
                p.sendMessage(SmallCaps.gradient("1v1 gestartet gegen " + opponent.getName(), "#ffd166", "#06d6a0"));
                opponent.sendMessage(SmallCaps.gradient("1v1 gestartet gegen " + p.getName(), "#ffd166", "#06d6a0"));
                return true;
            }
        }
        queue.add(p.getUniqueId());
        p.sendMessage(SmallCaps.gradient("in 1v1 warteschlange eingereiht", "#ff4fd8", "#7df9ff"));
        return true;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        UUID victim = e.getEntity().getUniqueId();
        UUID opp = activeMatch.remove(victim);
        if (opp != null) {
            activeMatch.remove(opp);
            int base = getConfig().getInt("start-elo", 1000);
            int gain = getConfig().getInt("elo-win", 25);
            int newElo = elo.getOrDefault(opp, base) + gain;
            elo.put(opp, newElo);
            Player winner = Bukkit.getPlayer(opp);
            if (winner != null) {
                winner.sendMessage(SmallCaps.gradient("1v1 sieg! +" + gain + " elo (" + newElo + ")", "#ffd166", "#06d6a0"));
            }
        }
    }
}
