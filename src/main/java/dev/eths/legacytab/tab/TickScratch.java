package dev.eths.legacytab.tab;

import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.util.adventure.AdventureSerializer;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.Action;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.PlayerData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.CollisionRule;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.NameTagVisibility;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.OptionData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams.ScoreBoardTeamInfo;
import dev.eths.legacytab.tab.types.TabItem;
import dev.eths.legacytab.util.ColorUtil;
import dev.eths.legacytab.util.Pair;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reusable single-threaded scratch buffers shared across all players processed in one tick.
 * Eliminates per-player queue allocations, per-flush list copies, and duplicate component parsing
 * when multiple players share the same adapter text.
 */
final class TickScratch {

    private static final int MAX_CACHED_TEXTS = 512;

    final TabLayout layout = new TabLayout();

    final List<PlayerData> removeBatch = new ArrayList<>(16);
    final List<PlayerData> addBatch = new ArrayList<>(16);
    final List<PlayerData> pingBatch = new ArrayList<>(16);
    final List<PlayerData> nameBatch = new ArrayList<>(16);

    private final Map<String, Component> componentCache = new HashMap<>(64);
    private final Map<String, ScoreBoardTeamInfo> teamInfoCache = new HashMap<>(64);
    boolean batchActive;

    boolean writeBatch(User user, Action action, List<PlayerData> batch) {
        if (batch.isEmpty()) {
            return false;
        }
        try {
            // PacketEvents serializes synchronously into a Netty ByteBuf before writePacket returns
            user.writePacket(new WrapperPlayServerPlayerInfo(action, batch));
        } finally {
            batch.clear();
        }
        return true;
    }

    void clearBatches() {
        if (!removeBatch.isEmpty()) {
            removeBatch.clear();
        }
        if (!addBatch.isEmpty()) {
            addBatch.clear();
        }
        if (!pingBatch.isEmpty()) {
            pingBatch.clear();
        }
        if (!nameBatch.isEmpty()) {
            nameBatch.clear();
        }
    }

    Component parseComponent(String text) {
        if (text.isEmpty()) {
            return Component.empty();
        }
        if (text == TabItem.BLANK_TEXT || text.equals(TabItem.BLANK_TEXT)) {
            return TabImpl.BLANK_COMPONENT;
        }

        Component cached = componentCache.get(text);
        if (cached != null) {
            return cached;
        }

        Component parsed = parseUncachedComponent(text);
        if (componentCache.size() < MAX_CACHED_TEXTS) {
            componentCache.put(text, parsed);
        }
        return parsed;
    }

    static Component parseUncachedComponent(String text) {
        if (text.isEmpty()) {
            return Component.empty();
        }
        if (text == TabItem.BLANK_TEXT || text.equals(TabItem.BLANK_TEXT)) {
            return TabImpl.BLANK_COMPONENT;
        }
        String translated = ColorUtil.translate(text);
        return translated.indexOf(ChatColor.COLOR_CHAR) == -1
                ? Component.text(translated)
                : AdventureSerializer.fromLegacyFormat(translated);
    }

    ScoreBoardTeamInfo parseTeamInfo(String text) {
        if (text == TabItem.BLANK_TEXT || text.equals(TabItem.BLANK_TEXT)) {
            return TabImpl.INITIAL_LEGACY_TEAM_INFO;
        }

        ScoreBoardTeamInfo cached = teamInfoCache.get(text);
        if (cached != null) {
            return cached;
        }

        Pair<String, String> line = ColorUtil.splitLine(text);
        ScoreBoardTeamInfo info = new ScoreBoardTeamInfo(
                Component.empty(),
                Component.text(line.getKey()),
                Component.text(line.getValue()),
                NameTagVisibility.ALWAYS,
                CollisionRule.ALWAYS,
                NamedTextColor.WHITE,
                OptionData.NONE
        );

        if (teamInfoCache.size() < MAX_CACHED_TEXTS) {
            teamInfoCache.put(text, info);
        }
        return info;
    }

    void clearCaches() {
        if (!componentCache.isEmpty()) {
            componentCache.clear();
        }
        if (!teamInfoCache.isEmpty()) {
            teamInfoCache.clear();
        }
    }
}
