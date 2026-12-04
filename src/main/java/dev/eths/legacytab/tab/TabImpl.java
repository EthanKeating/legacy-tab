package dev.eths.legacytab.tab;

import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo;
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
import dev.eths.legacytab.util.Skin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.ChatColor;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;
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

    static final Component BLANK_COMPONENT = Component.text(TabItem.BLANK_TEXT);
    static final ScoreBoardTeamInfo INITIAL_LEGACY_TEAM_INFO;

    private static final UUID[] ENTRY_UUIDS = new UUID[SLOTS];
    private static final String[] ENTRY_NAMES = new String[SLOTS];
    private static final UserProfile[] MINIMAL_PROFILES = new UserProfile[SLOTS];
    private static final UserProfile[] DEFAULT_PROFILES = new UserProfile[SLOTS];
    private static final PlayerData[] REMOVE_DATA = new PlayerData[SLOTS];

    private static final String[] LEGACY_NAMES = new String[LEGACY_SLOTS];
    private static final Component[] LEGACY_NAME_COMPONENTS = new Component[LEGACY_SLOTS];
    @SuppressWarnings("unchecked")
    private static final List<String>[] LEGACY_MEMBER_LISTS = new List[LEGACY_SLOTS];
    private static final int[] LEGACY_SLOT_TO_INDEX = new int[LEGACY_SLOTS];

    private static final List<PlayerData> INITIAL_ADD_DATA;
    private static final List<PlayerData> INITIAL_LEGACY_ADD_DATA;
    private static final List<PlayerData> REMOVE_ALL_DATA;
    private static final List<PlayerData> LEGACY_REMOVE_ALL_DATA;

    private static final ThreadLocal<TickScratch> SCRATCH = ThreadLocal.withInitial(TickScratch::new);

    static {
        Pair<String, String> blankSplit = ColorUtil.splitLine(TabItem.BLANK_TEXT);
        INITIAL_LEGACY_TEAM_INFO = new ScoreBoardTeamInfo(
                Component.empty(),
                Component.text(blankSplit.getKey()),
                Component.text(blankSplit.getValue()),
                NameTagVisibility.ALWAYS,
                CollisionRule.ALWAYS,
                NamedTextColor.WHITE,
                OptionData.NONE
        );

        List<PlayerData> initialAdd = new ArrayList<>(SLOTS);
        List<PlayerData> removeAll = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            // Deterministic v3 UUID with a unique namespace so it never collides with real players or calls SecureRandom
            UUID uuid = UUID.nameUUIDFromBytes(("legacy-tab:" + i).getBytes(StandardCharsets.UTF_8));
            // '!' sorts before every character allowed in real names, so fake entries stay on top in index order
            String name = "!0000000000000" + (i < 10 ? "0" : "") + i;

            ENTRY_UUIDS[i] = uuid;
            ENTRY_NAMES[i] = name;
            MINIMAL_PROFILES[i] = new UserProfile(uuid, name, Collections.emptyList());
            DEFAULT_PROFILES[i] = new UserProfile(uuid, name, Skin.LIGHT_GRAY.toTexture());

            PlayerData remove = new PlayerData(null, MINIMAL_PROFILES[i], GameMode.SURVIVAL, 0);
            REMOVE_DATA[i] = remove;
            removeAll.add(remove);
            initialAdd.add(new PlayerData(BLANK_COMPONENT, DEFAULT_PROFILES[i], GameMode.SURVIVAL, 0));
        }
        INITIAL_ADD_DATA = Collections.unmodifiableList(initialAdd);
        REMOVE_ALL_DATA = Collections.unmodifiableList(removeAll);

        List<PlayerData> initialLegacyAdd = new ArrayList<>(LEGACY_SLOTS);
        for (int i = 0; i < LEGACY_SLOTS; i++) {
            // Unique 1.7 entry name made only of color codes, so the team prefix and suffix are all that shows
            String legacyName = "" + ChatColor.COLOR_CHAR + Character.forDigit(i / 16, 16)
                    + ChatColor.COLOR_CHAR + Character.forDigit(i % 16, 16)
                    + ChatColor.RESET;
            Component legacyComp = Component.text(legacyName);

            LEGACY_NAMES[i] = legacyName;
            LEGACY_NAME_COMPONENTS[i] = legacyComp;
            LEGACY_MEMBER_LISTS[i] = Collections.singletonList(legacyName);
            LEGACY_SLOT_TO_INDEX[i] = (i % ROWS) * LEGACY_COLUMNS + (i / ROWS);

            initialLegacyAdd.add(new PlayerData(legacyComp, MINIMAL_PROFILES[i], GameMode.SURVIVAL, 0));
        }
        INITIAL_LEGACY_ADD_DATA = Collections.unmodifiableList(initialLegacyAdd);
        LEGACY_REMOVE_ALL_DATA = INITIAL_LEGACY_ADD_DATA;
    }

    private final WrappedTabPlayer tabPlayer;
    private final User user;
    private final boolean legacy;
    private final TabElement[] elements;

    /** Bitmask of adapter slots (0-79) currently holding non-default state, so blank slots are skipped in O(1). */
    private long occupiedLow;
    private long occupiedHigh;

    private List<String> header = Collections.emptyList();
    private List<String> footer = Collections.emptyList();
    private Component headerComponent = Component.empty();
    private Component footerComponent = Component.empty();

    public TabImpl(WrappedTabPlayer tabPlayer) {
        this.tabPlayer = tabPlayer;
        this.user = tabPlayer.getUser();
        this.legacy = tabPlayer.isLegacy();

        int count = legacy ? LEGACY_SLOTS : SLOTS;
        this.elements = new TabElement[count];
        for (int i = 0; i < count; i++) {
            elements[i] = new TabElement(i, ENTRY_UUIDS[i], ENTRY_NAMES[i],
                    legacy ? MINIMAL_PROFILES[i] : DEFAULT_PROFILES[i]);
        }

        user.writePacket(new WrapperPlayServerPlayerInfo(
                Action.ADD_PLAYER,
                legacy ? INITIAL_LEGACY_ADD_DATA : INITIAL_ADD_DATA
        ));
        if (legacy) {
            for (int i = 0; i < LEGACY_SLOTS; i++) {
                user.writePacket(new WrapperPlayServerTeams(
                        ENTRY_NAMES[i],
                        TeamMode.CREATE,
                        INITIAL_LEGACY_TEAM_INFO,
                        LEGACY_MEMBER_LISTS[i]
                ));
            }
        }
        user.flushPackets();
    }

    /** Marks the start of a multi-player tick batch on the current thread so parsed components can be shared. */
    public static void beginTickBatch() {
        SCRATCH.get().batchActive = true;
    }

    /** Clears shared per-tick caches at the end of a multi-player tick batch on the current thread. */
    public static void endTickBatch() {
        TickScratch scratch = SCRATCH.get();
        scratch.batchActive = false;
        scratch.clearCaches();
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
        TickScratch scratch = SCRATCH.get();
        TabLayout layout = scratch.layout;
        layout.begin(legacy);

        boolean wrote = false;
        try {
            adapter.populate(tabPlayer, layout);

            long setLow = layout.setLow;
            long setHigh = layout.setHigh;
            long clearLow = occupiedLow & ~setLow;
            long clearHigh = occupiedHigh & ~setHigh;

            long mask = setLow;
            while (mask != 0L) {
                int slot = Long.numberOfTrailingZeros(mask);
                String text = layout.texts[slot];
                Skin skin = layout.skins[slot];
                int ping = layout.pings[slot];
                layout.texts[slot] = null;
                layout.skins[slot] = null;

                TabElement element = elements[legacy ? LEGACY_SLOT_TO_INDEX[slot] : slot];
                if (update(element, text, skin, ping, scratch)) {
                    wrote = true;
                }
                if (isDefault(text, skin, ping)) {
                    occupiedLow &= ~(1L << slot);
                } else {
                    occupiedLow |= (1L << slot);
                }
                mask &= mask - 1L;
            }

            mask = setHigh;
            while (mask != 0L) {
                int bit = Long.numberOfTrailingZeros(mask);
                int slot = 64 + bit;
                String text = layout.texts[slot];
                Skin skin = layout.skins[slot];
                int ping = layout.pings[slot];
                layout.texts[slot] = null;
                layout.skins[slot] = null;

                TabElement element = elements[slot];
                if (update(element, text, skin, ping, scratch)) {
                    wrote = true;
                }
                if (isDefault(text, skin, ping)) {
                    occupiedHigh &= ~(1L << bit);
                } else {
                    occupiedHigh |= (1L << bit);
                }
                mask &= mask - 1L;
            }
            layout.setLow = 0L;
            layout.setHigh = 0L;

            mask = clearLow;
            while (mask != 0L) {
                int slot = Long.numberOfTrailingZeros(mask);
                TabElement element = elements[legacy ? LEGACY_SLOT_TO_INDEX[slot] : slot];
                if (update(element, TabItem.BLANK_TEXT, Skin.LIGHT_GRAY, 0, scratch)) {
                    wrote = true;
                }
                mask &= mask - 1L;
            }
            occupiedLow &= ~clearLow;

            mask = clearHigh;
            while (mask != 0L) {
                int bit = Long.numberOfTrailingZeros(mask);
                TabElement element = elements[64 + bit];
                if (update(element, TabItem.BLANK_TEXT, Skin.LIGHT_GRAY, 0, scratch)) {
                    wrote = true;
                }
                mask &= mask - 1L;
            }
            occupiedHigh &= ~clearHigh;

            if (!legacy) {
                wrote |= scratch.writeBatch(user, Action.REMOVE_PLAYER, scratch.removeBatch);
                wrote |= scratch.writeBatch(user, Action.ADD_PLAYER, scratch.addBatch);
                wrote |= scratch.writeBatch(user, Action.UPDATE_LATENCY, scratch.pingBatch);
                wrote |= scratch.writeBatch(user, Action.UPDATE_DISPLAY_NAME, scratch.nameBatch);

                List<String> newHeader;
                List<String> newFooter;
                if (layout.headerFooterSet) {
                    newHeader = layout.header;
                    newFooter = layout.footer;
                } else {
                    Pair<List<String>, List<String>> hf = adapter.getHeaderFooter(tabPlayer);
                    if (hf == null || hf == TabAdapter.NO_HEADER_FOOTER) {
                        newHeader = Collections.emptyList();
                        newFooter = Collections.emptyList();
                    } else {
                        newHeader = hf.getKey() != null ? hf.getKey() : Collections.emptyList();
                        newFooter = hf.getValue() != null ? hf.getValue() : Collections.emptyList();
                    }
                }
                wrote |= updateHeaderFooter(newHeader, newFooter, scratch);
            }

            if (wrote) {
                user.flushPackets();
            }
        } finally {
            layout.clearReferences();
            scratch.clearBatches();
            if (!scratch.batchActive) {
                scratch.clearCaches();
            }
        }
    }

    /** Removes every fake entry, team and header/footer from the client. */
    public void destroy() {
        user.writePacket(new WrapperPlayServerPlayerInfo(
                Action.REMOVE_PLAYER,
                legacy ? LEGACY_REMOVE_ALL_DATA : REMOVE_ALL_DATA
        ));
        if (legacy) {
            for (int i = 0; i < LEGACY_SLOTS; i++) {
                user.writePacket(new WrapperPlayServerTeams(
                        ENTRY_NAMES[i],
                        TeamMode.REMOVE,
                        (ScoreBoardTeamInfo) null,
                        Collections.emptyList()
                ));
            }
        } else if (!header.isEmpty() || !footer.isEmpty()) {
            header = Collections.emptyList();
            footer = Collections.emptyList();
            headerComponent = Component.empty();
            footerComponent = Component.empty();
            user.writePacket(new WrapperPlayServerPlayerListHeaderAndFooter(Component.empty(), Component.empty()));
        }
        occupiedLow = 0L;
        occupiedHigh = 0L;
        user.flushPackets();
    }

    private boolean isDefault(String text, Skin skin, int ping) {
        if (text != TabItem.BLANK_TEXT && !text.equals(TabItem.BLANK_TEXT)) {
            return false;
        }
        if (legacy) {
            return true;
        }
        return ping == 0 && (skin == Skin.LIGHT_GRAY || skin.equals(Skin.LIGHT_GRAY));
    }

    private boolean update(TabElement element, String newText, Skin newSkin, int newPing, TickScratch scratch) {
        String oldText = element.getText();
        boolean textChanged = oldText != newText && !oldText.equals(newText);

        if (legacy) {
            if (!textChanged) {
                return false;
            }
            element.setText(newText);
            ScoreBoardTeamInfo info = scratch.parseTeamInfo(newText);
            user.writePacket(new WrapperPlayServerTeams(
                    element.getName(),
                    TeamMode.UPDATE,
                    info,
                    Collections.emptyList()
            ));
            return true;
        }

        Skin oldSkin = element.getSkin();
        boolean skinChanged = oldSkin != newSkin && !oldSkin.equals(newSkin);
        boolean pingChanged = element.getPing() != newPing;

        if (!textChanged && !skinChanged && !pingChanged) {
            return false;
        }

        if (textChanged) {
            element.setText(newText);
        }
        if (skinChanged) {
            element.setSkin(newSkin);
        }
        if (pingChanged) {
            element.setPing(newPing);
        }

        int index = element.getIndex();
        if (skinChanged) {
            // A skin only changes by re-adding the entry, which also carries the new text and latency
            scratch.removeBatch.add(REMOVE_DATA[index]);
            UserProfile profile = newSkin == Skin.LIGHT_GRAY
                    ? DEFAULT_PROFILES[index]
                    : element.getOrCreateProfile();
            scratch.addBatch.add(new PlayerData(
                    scratch.parseComponent(newText),
                    profile,
                    GameMode.SURVIVAL,
                    newPing
            ));
            return false;
        }

        if (pingChanged) {
            // UPDATE_LATENCY only serializes UUID + ping, so skip component parsing and profile allocation
            scratch.pingBatch.add(new PlayerData(null, MINIMAL_PROFILES[index], GameMode.SURVIVAL, newPing));
        }
        if (textChanged) {
            // UPDATE_DISPLAY_NAME only serializes UUID + displayName
            scratch.nameBatch.add(new PlayerData(
                    scratch.parseComponent(newText),
                    MINIMAL_PROFILES[index],
                    GameMode.SURVIVAL,
                    newPing
            ));
        }
        return false;
    }

    private boolean updateHeaderFooter(List<String> newHeader, List<String> newFooter, TickScratch scratch) {
        boolean headerChanged = !listsEqual(newHeader, header);
        boolean footerChanged = !listsEqual(newFooter, footer);
        if (!headerChanged && !footerChanged) {
            return false;
        }

        // Keep copies, so we notice when an adapter mutates and returns the same list instance
        if (headerChanged) {
            header = newHeader.isEmpty() ? Collections.emptyList() : new ArrayList<>(newHeader);
            headerComponent = toComponent(header, scratch);
        }
        if (footerChanged) {
            footer = newFooter.isEmpty() ? Collections.emptyList() : new ArrayList<>(newFooter);
            footerComponent = toComponent(footer, scratch);
        }

        user.writePacket(new WrapperPlayServerPlayerListHeaderAndFooter(headerComponent, footerComponent));
        return true;
    }

    private static boolean listsEqual(List<String> a, List<String> b) {
        if (a == b) {
            return true;
        }
        int size = a.size();
        if (size != b.size()) {
            return false;
        }
        if (size == 0) {
            return true;
        }
        if (a instanceof RandomAccess && b instanceof RandomAccess) {
            for (int i = 0; i < size; i++) {
                String s1 = a.get(i);
                String s2 = b.get(i);
                if (s1 != s2 && !Objects.equals(s1, s2)) {
                    return false;
                }
            }
            return true;
        }
        return a.equals(b);
    }

    private static Component toComponent(List<String> lines, TickScratch scratch) {
        int size = lines.size();
        if (size == 0) {
            return Component.empty();
        }
        if (size == 1) {
            return scratch.parseComponent(lines.get(0));
        }

        int totalLen = size - 1;
        for (int i = 0; i < size; i++) {
            totalLen += lines.get(i).length();
        }
        StringBuilder sb = new StringBuilder(totalLen);
        sb.append(lines.get(0));
        for (int i = 1; i < size; i++) {
            sb.append('\n').append(lines.get(i));
        }
        return scratch.parseComponent(sb.toString());
    }
}
