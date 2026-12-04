package dev.eths.legacytab.tab.types;

import com.github.retrooper.packetevents.protocol.player.UserProfile;
import dev.eths.legacytab.util.Skin;
import lombok.AccessLevel;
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

    /** Cached profile reused across packets until {@link #skin} changes. */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private UserProfile cachedProfile;

    public TabElement(int index, UUID uuid, String name, UserProfile initialProfile) {
        this.index = index;
        this.uuid = uuid;
        this.name = name;
        this.cachedProfile = initialProfile;
    }

    /** Updates the cached skin and invalidates the cached {@link UserProfile} if the skin reference changed. */
    public TabElement setSkin(Skin skin) {
        if (this.skin != skin) {
            this.skin = skin;
            this.cachedProfile = null;
        }
        return this;
    }

    /** @return a fresh game profile with the current skin */
    public UserProfile toProfile() {
        return new UserProfile(uuid, name, skin.toTexture());
    }

    /**
     * @return a reusable profile with the current skin; callers must not mutate it
     */
    public UserProfile getOrCreateProfile() {
        UserProfile profile = this.cachedProfile;
        if (profile == null) {
            profile = new UserProfile(uuid, name, skin.toTexture());
            this.cachedProfile = profile;
        }
        return profile;
    }
}
