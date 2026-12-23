package de.dostsmp.tpa;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class DostTPA extends JavaPlugin implements Listener, CommandExecutor {
    private final Map<UUID, Request> requests = new HashMap<>();
    private final Set<UUID> autoAccept = new HashSet<>();
    private final Map<UUID, Set<UUID>> ignored = new HashMap<>();
    private final Map<UUID, BukkitTask> pending = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        for (String c : new String[]{"tpa", "tpahere", "tpaccept", "tpdeny", "tpcancel", "tpauto", "tpignore"}) {
            if (getCommand(c) != null) {
                getCommand(c).setExecutor(this);
            }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        BukkitTask task = pending.get(e.getPlayer().getUniqueId());
        if (task == null || e.getTo() == null) {
            return;
        }
        if (e.getFrom().getBlockX() != e.getTo().getBlockX()
                || e.getFrom().getBlockY() != e.getTo().getBlockY()
                || e.getFrom().getBlockZ() != e.getTo().getBlockZ()) {
            task.cancel();
            pending.remove(e.getPlayer().getUniqueId());
            e.getPlayer().sendActionBar(SmallCaps.solid("teleport abgebrochen", "#ff595e"));
        }
    }

    private void startTeleport(Player mover, Player target) {
        BukkitTask old = pending.remove(mover.getUniqueId());
        if (old != null) {
            old.cancel();
        }
        int[] left = {getConfig().getInt("countdown-seconds", 5)};
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!mover.isOnline() || !target.isOnline()) {
                BukkitTask t = pending.remove(mover.getUniqueId());
                if (t != null) {
                    t.cancel();
                }
                return;
            }
            if (left[0] <= 0) {
                BukkitTask t = pending.remove(mover.getUniqueId());
                if (t != null) {
                    t.cancel();
                }
                mover.teleport(target.getLocation());
                mover.sendActionBar(SmallCaps.gradient("teleportiert", "#ffd166", "#06d6a0"));
                return;
            }
            mover.sendActionBar(SmallCaps.gradient("teleport in " + left[0] + "s", "#ff4fd8", "#7df9ff"));
            left[0]--;
        }, 0L, 20L);
        pending.put(mover.getUniqueId(), task);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            return true;
        }
        long exp = getConfig().getLong("expire-seconds", 60L) * 1000L;
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "tpauto" -> {
                if (autoAccept.remove(p.getUniqueId())) {
                    p.sendMessage(SmallCaps.solid("tpauto deaktiviert", "#ff595e"));
                } else {
                    autoAccept.add(p.getUniqueId());
                    p.sendMessage(SmallCaps.gradient("tpauto aktiviert", "#ffd166", "#06d6a0"));
                }
            }
            case "tpignore" -> {
                if (args.length < 1 || Bukkit.getPlayerExact(args[0]) == null) {
                    p.sendMessage(SmallCaps.solid("/tpignore <spieler>", "#ff595e"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                Set<UUID> set = ignored.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
                if (set.remove(target.getUniqueId())) {
                    p.sendMessage(SmallCaps.gradient(target.getName() + " entblockt", "#ffd166", "#06d6a0"));
                } else {
                    set.add(target.getUniqueId());
                    p.sendMessage(SmallCaps.solid(target.getName() + " ignoriert", "#ff595e"));
                }
            }
            case "tpa", "tpahere" -> {
                if (args.length < 1) {
                    p.sendMessage(SmallCaps.solid("/" + cmd.getName() + " <spieler>", "#ff595e"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null || target.equals(p)) {
                    p.sendMessage(SmallCaps.solid("ungueltiger spieler", "#ff595e"));
                    return true;
                }
                if (ignored.getOrDefault(target.getUniqueId(), Set.of()).contains(p.getUniqueId())) {
                    p.sendMessage(SmallCaps.solid("anfrage ignoriert", "#ff595e"));
                    return true;
                }
                boolean here = cmd.getName().equalsIgnoreCase("tpahere");
                if (autoAccept.contains(target.getUniqueId())) {
                    startTeleport(here ? target : p, here ? p : target);
                    return true;
                }
                requests.put(target.getUniqueId(), new Request(p.getUniqueId(), here, System.currentTimeMillis() + exp));
                p.sendMessage(SmallCaps.gradient("anfrage an " + target.getName() + " gesendet", "#ff4fd8", "#7df9ff"));
                Component btn = SmallCaps.gradient("[annehmen]", "#ffd166", "#06d6a0")
                        .clickEvent(ClickEvent.runCommand("/tpaccept"))
                        .append(Component.text(" "))
                        .append(SmallCaps.solid("[ablehnen]", "#ff595e").clickEvent(ClickEvent.runCommand("/tpdeny")));
                target.sendMessage(SmallCaps.gradient(p.getName() + (here ? " laedt dich ein " : " moechte zu dir "), "#ff4fd8", "#7df9ff").append(btn));
            }
            case "tpaccept" -> {
                Request r = requests.remove(p.getUniqueId());
                if (r == null || r.expiresAt() < System.currentTimeMillis()) {
                    p.sendMessage(SmallCaps.solid("keine offene anfrage", "#ff595e"));
                    return true;
                }
                Player other = Bukkit.getPlayer(r.sender());
                if (other == null) {
                    p.sendMessage(SmallCaps.solid("spieler offline", "#ff595e"));
                    return true;
                }
                startTeleport(r.here() ? p : other, r.here() ? other : p);
            }
            case "tpdeny" -> {
                requests.remove(p.getUniqueId());
                p.sendMessage(SmallCaps.solid("anfrage abgelehnt", "#ff595e"));
            }
            case "tpcancel" -> {
                requests.entrySet().removeIf(e -> e.getValue().sender().equals(p.getUniqueId()));
                p.sendMessage(SmallCaps.solid("anfrage abgebrochen", "#ff595e"));
            }
            default -> {
            }
        }
        return true;
    }

    private record Request(UUID sender, boolean here, long expiresAt) {
    }
}
