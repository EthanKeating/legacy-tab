package dev.eths.legacytab.tab;

import dev.eths.legacytab.player.WrappedTabPlayer;
import dev.eths.legacytab.tab.types.TabItem;
import dev.eths.legacytab.util.Pair;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Decides what a player's tab list shows. One adapter can be shared by many players.
 * <p>
 * Every method runs on LegacyTab's own thread, not the server thread. Most of the Bukkit API is not thread-safe, so
 * gather that data on the server thread and only read it here.
 * <p>
 * For minimum GC overhead on busy servers, override {@link #populate(WrappedTabPlayer, TabLayout)} directly instead of
 * allocating a new {@link Map} and {@link TabItem}s every tick in {@link #getItems(WrappedTabPlayer)}.
 */
public abstract class TabAdapter {

    static final Pair<List<String>, List<String>> NO_HEADER_FOOTER =
            new Pair<>(Collections.emptyList(), Collections.emptyList());

    /** Shows an empty tab list. */
    public static final TabAdapter DEFAULT = new TabAdapter() {
        @Override
        public void populate(WrappedTabPlayer tabPlayer, TabLayout layout) {
            layout.setHeaderFooter(Collections.emptyList(), Collections.emptyList());
        }
    };

    /**
     * Populates {@code layout} for {@code tabPlayer} on each tick (50 ms) without allocating a {@link Map} or
     * {@link TabItem} objects.
     * <p>
     * The default implementation bridges {@link #getItems(WrappedTabPlayer)} and
     * {@link #getHeaderFooter(WrappedTabPlayer)}.
     */
    public void populate(WrappedTabPlayer tabPlayer, TabLayout layout) {
        Map<Integer, TabItem> items = getItems(tabPlayer);
        if (items != null && !items.isEmpty()) {
            int limit = layout.slotLimit;
            for (Map.Entry<Integer, TabItem> entry : items.entrySet()) {
                Integer key = entry.getKey();
                TabItem item = entry.getValue();
                if (key == null || item == null) {
                    continue;
                }
                int slot = key;
                if (slot >= 0 && slot < limit) {
                    layout.setUnchecked(slot, item);
                }
            }
        }

        if (!tabPlayer.isLegacy()) {
            Pair<List<String>, List<String>> headerFooter = getHeaderFooter(tabPlayer);
            if (headerFooter == null || headerFooter == NO_HEADER_FOOTER) {
                layout.setHeaderFooter(Collections.emptyList(), Collections.emptyList());
            } else {
                layout.setHeaderFooter(headerFooter.getKey(), headerFooter.getValue());
            }
        }
    }

    /**
     * Called every tick (50 ms) for each player using this adapter (unless {@link #populate} is overridden).
     *
     * @return the items to show, keyed by slot: {@code column * 20 + row}, so 0-19 is the left column. Slots without
     * an item are left blank. 1.7 clients only have three columns (slots 0-59).
     */
    public Map<Integer, TabItem> getItems(WrappedTabPlayer tabPlayer) {
        return Collections.emptyMap();
    }

    /** @return the header and footer lines, with {@code &} color codes. Not shown on 1.7 clients. */
    public Pair<List<String>, List<String>> getHeaderFooter(WrappedTabPlayer tabPlayer) {
        return NO_HEADER_FOOTER;
    }

    /** Called once every tick (50 ms), before any player using this adapter is updated. */
    public void tick() {
    }
}
