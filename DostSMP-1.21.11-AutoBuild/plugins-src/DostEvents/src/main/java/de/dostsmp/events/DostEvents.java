package de.dostsmp.events;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DostEvents extends JavaPlugin implements Listener, CommandExecutor {
    private final Map<UUID, Integer> delivered = new HashMap<>();
    private final Map<UUID, Integer> questKills = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("event") != null) {
            getCommand("event").setExecutor(this);
        }
        if (getCommand("quests") != null) {
            getCommand("quests").setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        long period = Math.max(30L, getConfig().getLong("clearlag-seconds", 300L)) * 20L;
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            int removed = 0;
            for (World w : Bukkit.getWorlds()) {
                for (Entity ent : w.getEntitiesByClass(Item.class)) {
                    ent.remove();
                    removed++;
                }
            }
            Bukkit.broadcast(SmallCaps.gradient("clearlag: " + removed + " items entfernt", "#ffd166", "#06d6a0"));
        }, period, period);
    }

    private void openEvent(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, SmallCaps.gradient("event | startseite", "#ff4fd8", "#7df9ff"));
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta im = info.getItemMeta();
        im.displayName(SmallCaps.gradient("event info", "#ffd166", "#06d6a0"));
        im.lore(List.of(
                SmallCaps.solid("items geliefert: " + delivered.getOrDefault(p.getUniqueId(), 0), "#ffffff"),
                SmallCaps.solid("klicke: 1x eisenbarren abgeben", "#7df9ff")
        ));
        info.setItemMeta(im);
        inv.setItem(11, info);

        List<Map.Entry<UUID, Integer>> top = delivered.entrySet().stream()
                .sorted(Map.Entry.<UUID, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(10)
                .toList();
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            if (i < top.size()) {
                String n = Bukkit.getOfflinePlayer(top.get(i).getKey()).getName();
                lore.add(SmallCaps.solid("#" + (i + 1) + " " + (n == null ? "?" : n) + ": " + top.get(i).getValue(), "#ffffff"));
            } else {
                lore.add(SmallCaps.solid("#" + (i + 1) + " ---", "#888888"));
            }
        }
        ItemStack lb = new ItemStack(Material.NETHER_STAR);
        ItemMeta lm = lb.getItemMeta();
        lm.displayName(SmallCaps.gradient("leaderboard", "#ff4fd8", "#7df9ff"));
        lm.lore(lore);
        lb.setItemMeta(lm);
        inv.setItem(15, lb);
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }
        String t = MiniMessage.miniMessage().serialize(e.getView().title()).replaceAll("<[^>]+>", "");
        if (t.equals(SmallCaps.convert("event | startseite"))) {
            e.setCancelled(true);
            if (e.getSlot() == 11 && p.getInventory().containsAtLeast(new ItemStack(Material.IRON_INGOT), 1)) {
                p.getInventory().removeItem(new ItemStack(Material.IRON_INGOT, 1));
                delivered.merge(p.getUniqueId(), 1, Integer::sum);
                openEvent(p);
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer != null) {
            int val = questKills.merge(killer.getUniqueId(), 1, Integer::sum);
            if (val == 5) {
                Bukkit.broadcast(SmallCaps.gradient("quests: " + killer.getName() + " hat kille 5 spieler fertig", "#ffd166", "#06d6a0"));
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            return true;
        }
        if (cmd.getName().equalsIgnoreCase("event")) {
            openEvent(p);
        } else {
            p.sendMessage(SmallCaps.gradient("quest kille 5 spieler: " + questKills.getOrDefault(p.getUniqueId(), 0) + "/5", "#ffd166", "#06d6a0"));
        }
        return true;
    }
}
