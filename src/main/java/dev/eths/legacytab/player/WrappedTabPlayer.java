package dev.eths.legacytab.player;

import com.github.retrooper.packetevents.netty.channel.ChannelHelper;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import dev.eths.legacytab.tab.TabAdapter;
import dev.eths.legacytab.tab.TabImpl;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

@Getter
public final class WrappedTabPlayer {

    private final UUID uuid;
    private final User user;
    /** 1.7 clients lay the tab list out row by row and have no skins, latency or header/footer. */
    private final boolean legacy;
    private final TabImpl tabImpl;

    /** Set from any thread, read by the tab thread. */
    @Setter
    private volatile TabAdapter tabAdapter = TabAdapter.DEFAULT;

    public WrappedTabPlayer(Player player, User user) {
        this.uuid = player.getUniqueId();
        this.user = user;
        this.legacy = user.getClientVersion().isOlderThanOrEquals(ClientVersion.V_1_7_10);
        this.tabImpl = new TabImpl(this);
    }

    public boolean isConnected() {
        return ChannelHelper.isOpen(user.getChannel());
    }

    public Player toBukkit() {
        return Bukkit.getPlayer(uuid);
    }
}
