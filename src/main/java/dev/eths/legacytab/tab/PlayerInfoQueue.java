package dev.eths.legacytab.tab;

import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.Action;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfo.PlayerData;

import java.util.ArrayList;
import java.util.List;

/** Batches player info changes of one kind into a single packet. */
final class PlayerInfoQueue {

    private final User user;
    private final Action action;
    private List<PlayerData> pending = new ArrayList<>();

    PlayerInfoQueue(User user, Action action) {
        this.user = user;
        this.action = action;
    }

    void push(PlayerData data) {
        pending.add(data);
    }

    void flush() {
        if (pending.isEmpty()) {
            return;
        }

        // Hand the list to the packet and start a fresh one, rather than copying it
        List<PlayerData> batch = pending;
        pending = new ArrayList<>();
        user.sendPacket(new WrapperPlayServerPlayerInfo(action, batch));
    }
}
