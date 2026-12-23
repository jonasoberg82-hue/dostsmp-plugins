package de.dostsmp.economy;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class DostEconomy extends JavaPlugin implements Listener, CommandExecutor {
    private static final DecimalFormat FMT = new DecimalFormat("#,##0.##");
    private final Map<UUID, Double> balances = new HashMap<>();
    private final List<Listing> listings = new ArrayList<>();
    private File dataFile;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "economy.yml");
        loadData();
        for (String c : new String[]{"bal", "pay", "shop", "ah"}) {
            if (getCommand(c) != null) {
                getCommand(c).setExecutor(this);
            }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        saveData();
    }

    private void loadData() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection sec = y.getConfigurationSection("balances");
        if (sec != null) {
            for (String k : sec.getKeys(false)) {
                balances.put(UUID.fromString(k), sec.getDouble(k));
            }
        }
    }

    private void saveData() {
        YamlConfiguration y = new YamlConfiguration();
        balances.forEach((k, v) -> y.set("balances." + k, v));
        try {
            y.save(dataFile);
        } catch (IOException ignored) {
        }
    }

    private double bal(UUID id) {
        return balances.computeIfAbsent(id, k -> getConfig().getDouble("start-balance", 1000.0));
    }

    private void add(UUID id, double delta) {
        balances.put(id, Math.max(0.0, bal(id) + delta));
    }

    private ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack is = new ItemStack(m);
        ItemMeta meta = is.getItemMeta();
        meta.displayName(SmallCaps.gradient(name, "#ffd166", "#06d6a0"));
        meta.lore(lore.stream().map(s -> SmallCaps.solid(s, "#ffffff")).toList());
        is.setItemMeta(meta);
        return is;
    }

    private void openShop(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, SmallCaps.gradient("server shop", "#ff4fd8", "#7df9ff"));
        inv.setItem(10, icon(Material.COOKED_BEEF, "essen", List.of("16x steak - 100$")));
        inv.setItem(12, icon(Material.STONE_BRICKS, "bloecke", List.of("64x steinziegel - 150$")));
        inv.setItem(14, icon(Material.DIAMOND, "erze", List.of("4x diamant - 500$")));
        inv.setItem(16, icon(Material.TOTEM_OF_UNDYING, "afkhop", List.of("1x totem - 1200$")));
        p.openInventory(inv);
    }

    private void openAh(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, SmallCaps.gradient("auktionshaus", "#ff4fd8", "#7df9ff"));
        for (int i = 0; i < Math.min(27, listings.size()); i++) {
            Listing l = listings.get(i);
            ItemStack copy = l.item().clone();
            ItemMeta meta = copy.getItemMeta();
            meta.lore(List.of(
                    SmallCaps.solid("verkaeufer: " + l.sellerName(), "#7df9ff"),
                    SmallCaps.gradient("preis: $ " + FMT.format(l.price()), "#ffd166", "#06d6a0")
            ));
            copy.setItemMeta(meta);
            inv.setItem(i, copy);
        }
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }
        String title = MiniMessage.miniMessage().serialize(e.getView().title()).replaceAll("<[^>]+>", "");
        if (title.equals(SmallCaps.convert("server shop"))) {
            e.setCancelled(true);
            switch (e.getSlot()) {
                case 10 -> buy(p, 100, new ItemStack(Material.COOKED_BEEF, 16), "16x steak");
                case 12 -> buy(p, 150, new ItemStack(Material.STONE_BRICKS, 64), "64x steinziegel");
                case 14 -> buy(p, 500, new ItemStack(Material.DIAMOND, 4), "4x diamant");
                case 16 -> buy(p, 1200, new ItemStack(Material.TOTEM_OF_UNDYING, 1), "1x totem");
                default -> {
                }
            }
        } else if (title.equals(SmallCaps.convert("auktionshaus"))) {
            e.setCancelled(true);
            int idx = e.getSlot();
            if (idx >= 0 && idx < listings.size()) {
                Listing l = listings.get(idx);
                if (bal(p.getUniqueId()) < l.price()) {
                    p.sendMessage(SmallCaps.solid("nicht genug geld", "#ff595e"));
                    return;
                }
                listings.remove(idx);
                add(p.getUniqueId(), -l.price());
                add(l.seller(), l.price());
                p.getInventory().addItem(l.item());
                p.sendMessage(SmallCaps.gradient("gekauft fuer $ " + FMT.format(l.price()), "#ffd166", "#06d6a0"));
                openAh(p);
            }
        }
    }

    private void buy(Player p, double price, ItemStack stack, String label) {
        if (bal(p.getUniqueId()) < price) {
            p.sendMessage(SmallCaps.solid("nicht genug geld", "#ff595e"));
            return;
        }
        add(p.getUniqueId(), -price);
        p.getInventory().addItem(stack);
        p.sendMessage(SmallCaps.gradient(label + " gekauft", "#ffd166", "#06d6a0"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            return true;
        }
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "bal" -> p.sendMessage(SmallCaps.gradient("guthaben: $ " + FMT.format(bal(p.getUniqueId())), "#ffd166", "#06d6a0"));
            case "shop" -> openShop(p);
            case "ah" -> {
                if (args.length >= 2 && args[0].equalsIgnoreCase("sell")) {
                    ItemStack hand = p.getInventory().getItemInMainHand();
                    if (hand.getType().isAir()) {
                        p.sendMessage(SmallCaps.solid("halte ein item in der hand", "#ff595e"));
                        return true;
                    }
                    try {
                        double price = Double.parseDouble(args[1]);
                        if (price <= 0) {
                            throw new NumberFormatException();
                        }
                        listings.add(new Listing(p.getUniqueId(), p.getName(), hand.clone(), price));
                        p.getInventory().setItemInMainHand(null);
                        p.sendMessage(SmallCaps.gradient("eingestellt fuer $ " + FMT.format(price), "#ffd166", "#06d6a0"));
                    } catch (NumberFormatException ex) {
                        p.sendMessage(SmallCaps.solid("/ah sell <preis>", "#ff595e"));
                    }
                } else {
                    openAh(p);
                }
            }
            case "pay" -> {
                if (args.length < 2 || Bukkit.getPlayerExact(args[0]) == null) {
                    p.sendMessage(SmallCaps.solid("/pay <spieler> <betrag>", "#ff595e"));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                try {
                    double amt = Double.parseDouble(args[1]);
                    if (amt <= 0 || bal(p.getUniqueId()) < amt) {
                        p.sendMessage(SmallCaps.solid("ungueltiger betrag", "#ff595e"));
                        return true;
                    }
                    add(p.getUniqueId(), -amt);
                    add(target.getUniqueId(), amt);
                    p.sendMessage(SmallCaps.gradient("$ " + FMT.format(amt) + " gesendet", "#ffd166", "#06d6a0"));
                } catch (NumberFormatException ex) {
                    p.sendMessage(SmallCaps.solid("/pay <spieler> <betrag>", "#ff595e"));
                }
            }
            default -> {
            }
        }
        return true;
    }

    private record Listing(UUID seller, String sellerName, ItemStack item, double price) {
    }
}
