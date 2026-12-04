package dev.eths.legacytab.example;

import dev.eths.legacytab.player.WrappedTabPlayer;
import dev.eths.legacytab.tab.TabAdapter;
import dev.eths.legacytab.tab.TabImpl;
import dev.eths.legacytab.tab.TabLayout;
import dev.eths.legacytab.util.Skin;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Fills every slot with a random skin and a counter that goes up every second. */
public final class ExampleAdapter extends TabAdapter {

    private static final Skin[] SKINS = {
            Skin.DEAD, Skin.RED, Skin.GREEN_ICON, Skin.YELLOW_ICON, Skin.HUAHWI, Skin.PRIVATE, Skin.WARRIOR
    };

    private static final List<String> HEADER = Collections.unmodifiableList(Arrays.asList(
            "&aThis is the header", "&eThis is another line of the header"));
    private static final List<String> FOOTER = Collections.unmodifiableList(Arrays.asList(
            "&cThis is the footer", "&6This is another line of the footer"));

    private final Skin[] slotSkins = new Skin[TabImpl.SLOTS];
    private final String[] slotPrefixes = new String[TabImpl.SLOTS];
    private final String[] slotTexts = new String[TabImpl.SLOTS];
    private int ticks;
    private int lastSecond = -1;

    public ExampleAdapter() {
        Random random = new Random();
        for (int slot = 0; slot < TabImpl.SLOTS; slot++) {
            slotSkins[slot] = SKINS[random.nextInt(SKINS.length)];
            slotPrefixes[slot] = "&" + (slot % 10) + "Slot " + slot + " &7";
        }
        rebuildTexts(0);
    }

    @Override
    public void tick() {
        ticks++;
        int second = ticks / 20;
        if (second != lastSecond) {
            rebuildTexts(second);
        }
    }

    @Override
    public void populate(WrappedTabPlayer tabPlayer, TabLayout layout) {
        for (int slot = 0; slot < TabImpl.SLOTS; slot++) {
            layout.set(slot, slotTexts[slot], slotSkins[slot], 0);
        }
        layout.setHeaderFooter(HEADER, FOOTER);
    }

    private void rebuildTexts(int second) {
        lastSecond = second;
        String suffix = second + "s";
        for (int slot = 0; slot < TabImpl.SLOTS; slot++) {
            slotTexts[slot] = slotPrefixes[slot] + suffix;
        }
    }
}
