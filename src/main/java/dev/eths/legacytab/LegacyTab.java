package dev.eths.legacytab;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.protocol.player.User;
import dev.eths.legacytab.player.WrappedTabPlayer;
import dev.eths.legacytab.tab.TabAdapter;
import dev.eths.legacytab.tab.TabImpl;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * Entry point of the API. Create one in your plugin's {@code onEnable}. It shuts itself down when your plugin is
 * disabled, or earlier if you call {@link #shutdown()}.
 */
public final class LegacyTab {

    private static final long TICK_INTERVAL_MILLIS = 50;

    @Getter(AccessLevel.PACKAGE)
    private final JavaPlugin plugin;
    private final boolean ownsPacketEvents;
    private final Map<UUID, WrappedTabPlayer> players = new ConcurrentHashMap<>();
    private final ConnectionListener listener = new ConnectionListener(this);
    private final AtomicBoolean shutdown = new AtomicBoolean();

    private final ScheduledExecutorService ticker = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "legacy-tab-thread");
        thread.setDaemon(true);
        return thread;
    });
    /** Adapters already ticked during the current tick. Only touched by the ticker thread. */
    private final Set<TabAdapter> tickedAdapters = Collections.newSetFromMap(new IdentityHashMap<>());

    public LegacyTab(JavaPlugin plugin) {
        this.plugin = plugin;

        // Reuse PacketEvents if the host plugin already runs it, and only manage its lifecycle if we started it
        PacketEventsAPI<?> packetEvents = PacketEvents.getAPI();
        this.ownsPacketEvents = packetEvents == null || packetEvents.isTerminated();
        if (ownsPacketEvents) {
            PacketEvents.setAPI(SpigotPacketEventsBuilder.build(plugin));
            PacketEvents.getAPI().getSettings().checkForUpdates(false);
            PacketEvents.getAPI().load();
            PacketEvents.getAPI().init();
        }

        Bukkit.getPluginManager().registerEvents(listener, plugin);
        Bukkit.getOnlinePlayers().forEach(this::track); // Players who were online before we started, e.g. after a reload

        ticker.scheduleAtFixedRate(this::tick, 0, TICK_INTERVAL_MILLIS, TimeUnit.MILLISECONDS);
    }

    /** Shows {@code adapter} to {@code player}, replacing their current one. Safe to call from any thread. */
    public void setAdapter(Player player, TabAdapter adapter) {
        Objects.requireNonNull(adapter, "adapter");

        WrappedTabPlayer tabPlayer = track(player);
        if (tabPlayer != null) {
            tabPlayer.setTabAdapter(adapter);
        }
    }

    /** Resets {@code player}'s tab list to the empty {@link TabAdapter#DEFAULT}. */
    public void removeAdapter(Player player) {
        WrappedTabPlayer tabPlayer = getTabPlayer(player);
        if (tabPlayer != null) {
            tabPlayer.setTabAdapter(TabAdapter.DEFAULT);
        }
    }

    /** @return the tab list state of {@code player}, or {@code null} if they are not online */
    public WrappedTabPlayer getTabPlayer(Player player) {
        return players.get(player.getUniqueId());
    }

    public Collection<WrappedTabPlayer> getTabPlayers() {
        return Collections.unmodifiableCollection(players.values());
    }

    /** Stops updating tab lists and removes the fake entries from every client. Calling it again does nothing. */
    public void shutdown() {
        if (!shutdown.compareAndSet(false, true)) {
            return;
        }

        HandlerList.unregisterAll(listener);
        stopTicker();

        // Clean up the clients, so a new instance (e.g. after a reload) starts from an empty tab list
        players.values().forEach(tabPlayer -> tabPlayer.getTabImpl().destroy());
        players.clear();

        if (ownsPacketEvents) {
            PacketEvents.getAPI().terminate();
        }
    }

    /**
     * Starts managing {@code player}'s tab list unless we already are.
     *
     * @return their tab list state, or {@code null} if they have no real connection (e.g. an NPC)
     */
    WrappedTabPlayer track(Player player) {
        if (shutdown.get()) {
            return null;
        }

        return players.computeIfAbsent(player.getUniqueId(), uuid -> {
            User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
            return user == null ? null : new WrappedTabPlayer(player, user);
        });
    }

    void untrack(Player player) {
        players.remove(player.getUniqueId());
    }

    private void tick() {
        if (players.isEmpty()) {
            return;
        }

        TabAdapter singleTickedAdapter = null;
        boolean multipleAdapters = false;
        TabImpl.beginTickBatch();
        try {
            for (WrappedTabPlayer tabPlayer : players.values()) {
                if (!tabPlayer.isConnected()) {
                    // Normally handled on quit, but setAdapter can race with a player leaving
                    players.remove(tabPlayer.getUuid(), tabPlayer);
                    continue;
                }

                // Read once, so a concurrent setAdapter can't swap it between ticking and rendering
                TabAdapter adapter = tabPlayer.getTabAdapter();
                try {
                    if (adapter != singleTickedAdapter) {
                        if (singleTickedAdapter == null) {
                            singleTickedAdapter = adapter;
                            adapter.tick();
                        } else {
                            if (!multipleAdapters) {
                                multipleAdapters = true;
                                tickedAdapters.add(singleTickedAdapter);
                            }
                            if (tickedAdapters.add(adapter)) {
                                adapter.tick();
                            }
                        }
                    }

                    tabPlayer.getTabImpl().tick(adapter);
                    tabPlayer.clearTickFailed();
                } catch (Exception exception) {
                    // Contain failures to this player, so everyone else keeps updating
                    if (tabPlayer.markTickFailed()) {
                        plugin.getLogger().log(Level.WARNING, "Failed to update the tab list of "
                                + tabPlayer.getUuid() + ". Further errors are hidden until an update succeeds.",
                                exception);
                    }
                }
            }
        } finally {
            if (multipleAdapters) {
                tickedAdapters.clear();
            }
            TabImpl.endTickBatch();
        }
    }

    private void stopTicker() {
        ticker.shutdown();
        try {
            if (!ticker.awaitTermination(1, TimeUnit.SECONDS)) {
                ticker.shutdownNow();
            }
        } catch (InterruptedException exception) {
            ticker.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
