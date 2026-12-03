package dev.eths.legacytab.tab;

import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.util.adventure.AdventureSerializer;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.Action;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.PlayerData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerListHeaderAndFooter;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.CollisionRule;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.NameTagVisibility;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.OptionData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.ScoreBoardTeamInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.TeamMode;
import dev.eths.legacytab.player.WrappedTabPlayer;
import dev.eths.legacytab.tab.types.TabColumn;
import dev.eths.legacytab.tab.types.TabElement;
import dev.eths.legacytab.tab.types.TabItem;
import dev.eths.legacytab.util.ColorUtil;
import dev.eths.legacytab.util.Pair;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The fake tab list of one player, made of fake player entries: 80 on 1.8+ clients, 60 on 1.7 clients.
 * <p>
 * Adapters address slots column by column ({@code slot = column * 20 + row}). 1.8+ clients sort entries by name, so
 * entry {@code i} shows in slot {@code i}. 1.7 clients show entries in the order they were added, row by row, and
 * need a scoreboard team per entry to display text.
 */
public final class TabImpl {

    public static final int ROWS = 20;
    public static final int SLOTS = 80;
    public static final int LEGACY_SLOTS = 60;

    private static final int LEGACY_COLUMNS = 3;
    private static final TabColumn[] COLUMNS = TabColumn.values();
    private static final TabItem EMPTY_ITEM = new TabItem();

    private final WrappedTabPlayer tabPlayer;
    private final User user;
    private final boolean legacy;
    private final TabElement[] elements;

    private final PlayerInfoQueue addQueue;
    private final PlayerInfoQueue removeQueue;
    private final PlayerInfoQueue nameQueue;
    private final PlayerInfoQueue pingQueue;

    private List<String> header = Collections.emptyList();
    private List<String> footer = Collections.emptyList();

    public TabImpl(WrappedTabPlayer tabPlayer) {
        this.tabPlayer = tabPlayer;
        this.user = tabPlayer.getUser();
        this.legacy = tabPlayer.isLegacy();

        this.addQueue = new PlayerInfoQueue(user, Action.ADD_PLAYER);
        this.removeQueue = new PlayerInfoQueue(user, Action.REMOVE_PLAYER);
        this.nameQueue = new PlayerInfoQueue(user, Action.UPDATE_DISPLAY_NAME);
        this.pingQueue = new PlayerInfoQueue(user, Action.UPDATE_LATENCY);

        this.elements = new TabElement[legacy ? LEGACY_SLOTS : SLOTS];
        for (int index = 0; index < elements.length; index++) {
            elements[index] = spawn(index);
        }
        addQueue.flush();
    }

    /**
     * @return the entry shown at {@code row} (0-19) of {@code column}
     * @throws IllegalArgumentException if this client has no such slot
     */
    public TabElement getElement(int row, TabColumn column) {
        return elements[getIndex(row, column)];
    }

    /**
     * @return the index of the entry shown at {@code row} (0-19) of {@code column}
     * @throws IllegalArgumentException if this client has no such slot
     */
    public int getIndex(int row, TabColumn column) {
        if (row < 0 || row >= ROWS) {
            throw new IllegalArgumentException("Row must be between 0 and " + (ROWS - 1) + ": " + row);
        }

        if (!legacy) {
            return column.getSlot() + row;
        }
        if (column == TabColumn.FAR_RIGHT) {
            throw new IllegalArgumentException("1.7 clients have no far right column");
        }
        return row * LEGACY_COLUMNS + column.getIndex();
    }

    /** @return the row and column of adapter slot {@code slot} (0-79) */
    public Pair<Integer, TabColumn> getRowColumn(int slot) {
        if (slot < 0 || slot >= SLOTS) {
            throw new IllegalArgumentException("Slot must be between 0 and " + (SLOTS - 1) + ": " + slot);
        }
        return new Pair<>(slot % ROWS, COLUMNS[slot / ROWS]);
    }

    /** Brings the client up to date with {@code adapter}, sending only what changed since the last tick. */
    public void tick(TabAdapter adapter) {
        Map<Integer, TabItem> items = adapter.getItems(tabPlayer);
        for (int slot = 0; slot < elements.length; slot++) {
            TabItem item = items.get(slot);
            update(elements[getIndex(slot % ROWS, COLUMNS[slot / ROWS])], item != null ? item : EMPTY_ITEM);
        }

        removeQueue.flush();
        addQueue.flush();
        pingQueue.flush();
        nameQueue.flush();

        if (!legacy) {
            updateHeaderFooter(adapter.getHeaderFooter(tabPlayer));
        }
    }

    /** Removes every fake entry, team and header/footer from the client. */
    public void destroy() {
        for (TabElement element : elements) {
            removeQueue.push(playerData(element));
            if (legacy) {
                user.sendPacket(new WrapperPlayServerTeams(element.getName(), TeamMode.REMOVE, (ScoreBoardTeamInfo) null));
            }
        }
        removeQueue.flush();

        if (!legacy) {
            updateHeaderFooter(new Pair<>(Collections.emptyList(), Collections.emptyList()));
        }
    }

    private TabElement spawn(int index) {
        // '!' sorts before every character allowed in real names, so fake entries stay on top in index order
        TabElement element = new TabElement(index, UUID.randomUUID(), String.format("!%015d", index));

        addQueue.push(playerData(element));
        if (legacy) {
            user.sendPacket(teamPacket(element, TeamMode.CREATE));
        }
        return element;
    }

    private void update(TabElement element, TabItem item) {
        boolean textChanged = !element.getText().equals(item.getText());
        boolean skinChanged = !legacy && !element.getSkin().matches(item.getSkin());
        boolean pingChanged = !legacy && element.getPing() != item.getPing();

        element.setText(item.getText())
                .setSkin(item.getSkin())
                .setPing(item.getPing());

        if (skinChanged) {
            // A skin only changes by re-adding the entry, which also carries the new text and latency
            removeQueue.push(playerData(element));
            addQueue.push(playerData(element));
            return;
        }

        if (pingChanged) {
            pingQueue.push(playerData(element));
        }
        if (textChanged) {
            if (legacy) {
                user.sendPacket(teamPacket(element, TeamMode.UPDATE));
            } else {
                nameQueue.push(playerData(element));
            }
        }
    }

    private void updateHeaderFooter(Pair<List<String>, List<String>> headerFooter) {
        if (headerFooter.getKey().equals(header) && headerFooter.getValue().equals(footer)) {
            return;
        }

        // Keep copies, so we notice when an adapter changes and returns the same list instances
        header = new ArrayList<>(headerFooter.getKey());
        footer = new ArrayList<>(headerFooter.getValue());

        user.sendPacket(new WrapperPlayServerPlayerListHeaderAndFooter(toComponent(header), toComponent(footer)));
    }

    private PlayerData playerData(TabElement element) {
        // 1.7 clients identify entries by display name, so it has to match the team member name exactly
        Component displayName = legacy
                ? Component.text(legacyName(element.getIndex()))
                : AdventureSerializer.fromLegacyFormat(ColorUtil.translate(element.getText()));

        return new PlayerData(displayName, element.toProfile(), GameMode.SURVIVAL, element.getPing());
    }

    private static WrapperPlayServerTeams teamPacket(TabElement element, TeamMode mode) {
        Pair<String, String> line = ColorUtil.splitLine(element.getText());
        ScoreBoardTeamInfo info = new ScoreBoardTeamInfo(
                Component.empty(),
                Component.text(line.getKey()),
                Component.text(line.getValue()),
                NameTagVisibility.ALWAYS,
                CollisionRule.ALWAYS,
                NamedTextColor.WHITE,
                OptionData.NONE
        );

        // The member list is only sent when the team is created
        return new WrapperPlayServerTeams(element.getName(), mode, info, legacyName(element.getIndex()));
    }

    /** A unique 1.7 entry name made only of color codes, so the team prefix and suffix are all that shows. */
    private static String legacyName(int index) {
        return "" + ChatColor.COLOR_CHAR + Character.forDigit(index / 16, 16)
                + ChatColor.COLOR_CHAR + Character.forDigit(index % 16, 16)
                + ChatColor.RESET;
    }

    private static Component toComponent(List<String> lines) {
        return AdventureSerializer.fromLegacyFormat(ColorUtil.translate(String.join("\n", lines)));
    }
}
