package dev.eths.legacytab;

import dev.eths.legacytab.example.ExampleAdapter;
import dev.eths.legacytab.tab.TabAdapter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

/** Standalone demo plugin: shows {@link ExampleAdapter} to every player. */
public final class LegacyTabPlugin extends JavaPlugin implements Listener {

    private final TabAdapter exampleAdapter = new ExampleAdapter();
    private LegacyTab legacyTab;

    @Override
    public void onEnable() {
        legacyTab = new LegacyTab(this);

        getServer().getPluginManager().registerEvents(this, this);
        getServer().getOnlinePlayers().forEach(player -> legacyTab.setAdapter(player, exampleAdapter));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        legacyTab.setAdapter(event.getPlayer(), exampleAdapter);
    }
}
