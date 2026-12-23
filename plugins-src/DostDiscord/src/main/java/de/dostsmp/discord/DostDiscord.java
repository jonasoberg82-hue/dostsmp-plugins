package de.dostsmp.discord;

import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class DostDiscord extends JavaPlugin implements Listener, CommandExecutor {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("discord") != null) {
            getCommand("discord").setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        post("DostSMP Server (1.21.11) gestartet.");
    }

    private void post(String msg) {
        String url = getConfig().getString("webhook-url", "").trim();
        if (url.isEmpty()) {
            return;
        }
        String escaped = msg.replace("\\", "\\\\").replace("\"", "\\\"");
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(5))
                .POST(HttpRequest.BodyPublishers.ofString("{\"content\":\"" + escaped + "\"}"))
                .build();
        client.sendAsync(req, HttpResponse.BodyHandlers.discarding());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (e.getEntity().getKiller() != null) {
            post(e.getEntity().getKiller().getName() + " hat " + e.getEntity().getName() + " besiegt.");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player p) {
            String url = getConfig().getString("invite-url", "https://discord.gg/dein-link");
            p.sendMessage(SmallCaps.gradient("discord: " + url, "#ff4fd8", "#7df9ff")
                    .clickEvent(ClickEvent.openUrl(url)));
        }
        return true;
    }
}
