package dev.eths.legacytab.tab.types;

import dev.eths.legacytab.util.Skin;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import lombok.experimental.Accessors;

/** What an adapter wants shown in one tab slot. */
@Getter
@Setter
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
public class TabItem {

    /** The text of an empty slot. */
    public static final String BLANK_TEXT = "                     ";

    /** Supports {@code &} color codes. 1.7 clients show at most 32 characters, color codes included. */
    @NonNull
    private String text = BLANK_TEXT;

    /** Not shown on 1.7 clients. */
    @NonNull
    private Skin skin = Skin.LIGHT_GRAY;

    /** Latency in milliseconds, shown as signal bars. Negative values show "no connection". Not shown on 1.7. */
    private int ping;
}
