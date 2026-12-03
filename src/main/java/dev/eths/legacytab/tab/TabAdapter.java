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
 */
public abstract class TabAdapter {

    private static final Pair<List<String>, List<String>> NO_HEADER_FOOTER =
            new Pair<>(Collections.emptyList(), Collections.emptyList());

    /** Shows an empty tab list. */
    public static final TabAdapter DEFAULT = new TabAdapter() {
        @Override
        public Map<Integer, TabItem> getItems(WrappedTabPlayer tabPlayer) {
            return Collections.emptyMap();
        }
    };

    /**
     * Called every tick (50 ms) for each player using this adapter.
     *
     * @return the items to show, keyed by slot: {@code column * 20 + row}, so 0-19 is the left column. Slots without
     * an item are left blank. 1.7 clients only have three columns (slots 0-59).
     */
    public abstract Map<Integer, TabItem> getItems(WrappedTabPlayer tabPlayer);

    /** @return the header and footer lines, with {@code &} color codes. Not shown on 1.7 clients. */
    public Pair<List<String>, List<String>> getHeaderFooter(WrappedTabPlayer tabPlayer) {
        return NO_HEADER_FOOTER;
    }

    /** Called once every tick (50 ms), before any player using this adapter is updated. */
    public void tick() {
    }
}
