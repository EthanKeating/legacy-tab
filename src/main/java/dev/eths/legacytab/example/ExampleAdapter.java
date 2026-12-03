package dev.eths.legacytab.example;

import dev.eths.legacytab.player.WrappedTabPlayer;
import dev.eths.legacytab.tab.TabAdapter;
import dev.eths.legacytab.tab.TabImpl;
import dev.eths.legacytab.tab.types.TabItem;
import dev.eths.legacytab.util.Pair;
import dev.eths.legacytab.util.Skin;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Fills every slot with a random skin and a counter that goes up every second. */
public final class ExampleAdapter extends TabAdapter {

    private static final Skin[] SKINS = {
            Skin.DEAD, Skin.RED, Skin.GREEN_ICON, Skin.YELLOW_ICON, Skin.HUAHWI, Skin.PRIVATE, Skin.WARRIOR
    };

    private static final Pair<List<String>, List<String>> HEADER_FOOTER = new Pair<>(
            Arrays.asList("&aThis is the header", "&eThis is another line of the header"),
            Arrays.asList("&cThis is the footer", "&6This is another line of the footer")
    );

    private final Skin[] slotSkins = new Skin[TabImpl.SLOTS];
    private int ticks;

    public ExampleAdapter() {
        Random random = new Random();
        for (int slot = 0; slot < slotSkins.length; slot++) {
            slotSkins[slot] = SKINS[random.nextInt(SKINS.length)];
        }
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public Map<Integer, TabItem> getItems(WrappedTabPlayer tabPlayer) {
        Map<Integer, TabItem> items = new HashMap<>();
        for (int slot = 0; slot < slotSkins.length; slot++) {
            String text = "&" + (slot % 10) + "Slot " + slot + " &7" + (ticks / 20) + "s";
            items.put(slot, new TabItem(text, slotSkins[slot], 0));
        }
        return items;
    }

    @Override
    public Pair<List<String>, List<String>> getHeaderFooter(WrappedTabPlayer tabPlayer) {
        return HEADER_FOOTER;
    }
}
