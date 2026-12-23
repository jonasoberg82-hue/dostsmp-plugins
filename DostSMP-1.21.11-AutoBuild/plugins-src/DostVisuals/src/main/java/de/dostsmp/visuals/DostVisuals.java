package de.dostsmp.visuals;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.List;

public final class DostVisuals extends JavaPlugin implements Listener {
    private LuckPerms luckPerms;
    private BossBar bossBar;
    private int index = 0;
    private int ticks = 0;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RegisteredServiceProvider<LuckPerms> reg = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (reg != null) {
            luckPerms = reg.getProvider();
        }
        bossBar = Bukkit.createBossBar(SmallCaps.convert("dostsmp | season xi"), BarColor.PINK, BarStyle.SOLID);
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::updateAll, 20L, 20L);
    }

    @Override
    public void onDisable() {
        if (bossBar != null) {
            bossBar.removeAll();
        }
    }

    private String prefixOf(Player p) {
        if (luckPerms == null) {
            return "spieler";
        }
        User u = luckPerms.getUserManager().getUser(p.getUniqueId());
        if (u == null) {
            return "spieler";
        }
        String pre = u.getCachedData().getMetaData().getPrefix();
        return (pre == null || pre.isBlank()) ? u.getPrimaryGroup() : pre;
    }

    private void updateAll() {
        ticks++;
        if (ticks % 8 == 0) {
            List<String> msgs = getConfig().getStringList("bossbar-messages");
            if (!msgs.isEmpty()) {
                bossBar.setTitle(SmallCaps.convert(msgs.get(index++ % msgs.size())));
            }
        }

        String name = getConfig().getString("server-name", "DostSMP");
        String season = getConfig().getString("season", "Season XI");
        String addr = getConfig().getString("address", "play.dostsmp.de");
        int lvl = getConfig().getInt("server-level", 1);
        int online = Bukkit.getOnlinePlayers().size();

        Component header = SmallCaps.gradient(name + " - " + season + " charter", "#ff4fd8", "#7df9ff")
                .append(Component.newline())
                .append(SmallCaps.solid("online: " + online, "#7df9ff"));
        Component footer = SmallCaps.gradient(addr, "#ffd166", "#06d6a0");

        for (Player p : Bukkit.getOnlinePlayers()) {
            String pre = prefixOf(p);
            p.sendPlayerListHeaderAndFooter(header, footer);
            p.playerListName(SmallCaps.gradient(pre, "#ff4fd8", "#7df9ff")
                    .append(Component.text(" " + p.getName())));

            Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
            Objective obj = sb.registerNewObjective("dost", Criteria.DUMMY, SmallCaps.gradient(season, "#ff4fd8", "#7df9ff"));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            List<String> lines = List.of(
                    "§d§l" + SmallCaps.convert("rang: ") + "§b§l" + SmallCaps.convert(pre),
                    "§d§l" + SmallCaps.convert("kills: ") + "§f§l" + p.getStatistic(Statistic.PLAYER_KILLS),
                    "§d§l" + SmallCaps.convert("tode: ") + "§f§l" + p.getStatistic(Statistic.DEATHS),
                    "§d§l" + SmallCaps.convert("online: ") + "§b§l" + online,
                    "§d§l" + SmallCaps.convert("serverlevel: ") + "§e§l" + lvl,
                    "§8" + addr
            );
            int score = lines.size();
            for (String line : lines) {
                obj.getScore(line).setScore(score--);
            }
            for (Player other : Bukkit.getOnlinePlayers()) {
                String tName = "nt_" + other.getName().substring(0, Math.min(12, other.getName().length()));
                Team t = sb.getTeam(tName) == null ? sb.registerNewTeam(tName) : sb.getTeam(tName);
                t.prefix(SmallCaps.gradient(prefixOf(other) + " ", "#ff4fd8", "#7df9ff"));
                t.addEntry(other.getName());
            }
            p.setScoreboard(sb);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        bossBar.addPlayer(e.getPlayer());
        e.joinMessage(SmallCaps.gradient("+ " + prefixOf(e.getPlayer()) + " " + e.getPlayer().getName(), "#ffd166", "#06d6a0"));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        bossBar.removePlayer(e.getPlayer());
    }

    @EventHandler
    public void onChat(AsyncChatEvent e) {
        String pre = prefixOf(e.getPlayer());
        e.renderer((source, displayName, message, viewer) ->
                SmallCaps.gradient(pre, "#ff4fd8", "#7df9ff")
                        .append(Component.text(" " + source.getName() + " » "))
                        .append(message));
    }
}
