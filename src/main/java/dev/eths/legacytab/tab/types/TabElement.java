package dev.eths.legacytab.tab.types;

import com.github.retrooper.packetevents.protocol.player.UserProfile;
import dev.eths.legacytab.util.Skin;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.util.UUID;

/** One fake entry in a player's tab list, holding what the client was last sent. */
@Getter
@Setter
@Accessors(chain = true)
@RequiredArgsConstructor
public class TabElement {

    private final int index;
    private final UUID uuid;
    private final String name;

    private String text = TabItem.BLANK_TEXT;
    private Skin skin = Skin.LIGHT_GRAY;
    private int ping;

    /** @return a fresh game profile with the current skin */
    public UserProfile toProfile() {
        return new UserProfile(uuid, name, skin.toTexture());
    }
}
