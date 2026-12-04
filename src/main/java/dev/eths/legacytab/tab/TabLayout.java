package dev.eths.legacytab.tab;

import dev.eths.legacytab.tab.types.TabColumn;
import dev.eths.legacytab.tab.types.TabItem;
import dev.eths.legacytab.util.Pair;
import dev.eths.legacytab.util.Skin;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Reusable zero-allocation frame buffer passed to {@link TabAdapter#populate}.
 * <p>
 * Slots not written during a tick default to blank ({@link TabItem#BLANK_TEXT}, {@link Skin#LIGHT_GRAY}, ping 0).
 * Do not keep references to this object past the return of {@code populate}.
 */
public final class TabLayout {

    final String[] texts = new String[TabImpl.SLOTS];
    final Skin[] skins = new Skin[TabImpl.SLOTS];
    final int[] pings = new int[TabImpl.SLOTS];

    long setLow;
    long setHigh;
    int slotLimit = TabImpl.SLOTS;

    boolean headerFooterSet;
    List<String> header = Collections.emptyList();
    List<String> footer = Collections.emptyList();

    TabLayout() {
    }

    void begin(boolean legacy) {
        this.slotLimit = legacy ? TabImpl.LEGACY_SLOTS : TabImpl.SLOTS;
        this.setLow = 0L;
        this.setHigh = 0L;
        this.headerFooterSet = false;
        this.header = Collections.emptyList();
        this.footer = Collections.emptyList();
    }

    /** Clears any remaining object references (used on exception paths). */
    void clearReferences() {
        long mask = setLow;
        while (mask != 0L) {
            int slot = Long.numberOfTrailingZeros(mask);
            texts[slot] = null;
            skins[slot] = null;
            mask &= mask - 1L;
        }
        mask = setHigh;
        while (mask != 0L) {
            int slot = 64 + Long.numberOfTrailingZeros(mask);
            texts[slot] = null;
            skins[slot] = null;
            mask &= mask - 1L;
        }
        setLow = 0L;
        setHigh = 0L;
        header = Collections.emptyList();
        footer = Collections.emptyList();
        headerFooterSet = false;
    }

    /** Sets slot {@code slot} (0-79; slots 60-79 are ignored on 1.7 clients). */
    public TabLayout set(int slot, String text, Skin skin, int ping) {
        if (slot < 0 || slot >= TabImpl.SLOTS) {
            throw new IllegalArgumentException("Slot must be between 0 and " + (TabImpl.SLOTS - 1) + ": " + slot);
        }
        if (slot >= slotLimit) {
            return this;
        }
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(skin, "skin");

        texts[slot] = text;
        skins[slot] = skin;
        pings[slot] = ping;
        markSet(slot);
        return this;
    }

    public TabLayout set(int slot, String text, Skin skin) {
        return set(slot, text, skin, 0);
    }

    public TabLayout set(int slot, String text) {
        return set(slot, text, Skin.LIGHT_GRAY, 0);
    }

    public TabLayout set(int slot, TabItem item) {
        Objects.requireNonNull(item, "item");
        return set(slot, item.getText(), item.getSkin(), item.getPing());
    }

    public TabLayout set(int row, TabColumn column, String text, Skin skin, int ping) {
        if (row < 0 || row >= TabImpl.ROWS) {
            throw new IllegalArgumentException("Row must be between 0 and " + (TabImpl.ROWS - 1) + ": " + row);
        }
        Objects.requireNonNull(column, "column");
        return set(column.getSlot() + row, text, skin, ping);
    }

    public TabLayout set(int row, TabColumn column, String text, Skin skin) {
        return set(row, column, text, skin, 0);
    }

    public TabLayout set(int row, TabColumn column, String text) {
        return set(row, column, text, Skin.LIGHT_GRAY, 0);
    }

    public TabLayout set(int row, TabColumn column, TabItem item) {
        Objects.requireNonNull(item, "item");
        return set(row, column, item.getText(), item.getSkin(), item.getPing());
    }

    /** Sets the tab header and footer lines (ignored on 1.7 clients). */
    public TabLayout setHeaderFooter(List<String> header, List<String> footer) {
        this.header = header != null ? header : Collections.emptyList();
        this.footer = footer != null ? footer : Collections.emptyList();
        this.headerFooterSet = true;
        return this;
    }

    public TabLayout setHeaderFooter(Pair<List<String>, List<String>> headerFooter) {
        if (headerFooter == null) {
            return setHeaderFooter(Collections.emptyList(), Collections.emptyList());
        }
        return setHeaderFooter(headerFooter.getKey(), headerFooter.getValue());
    }

    /** Internal fast setter used by the {@code Map<Integer, TabItem>} compatibility bridge. */
    void setUnchecked(int slot, TabItem item) {
        texts[slot] = item.getText();
        skins[slot] = item.getSkin();
        pings[slot] = item.getPing();
        markSet(slot);
    }

    private void markSet(int slot) {
        if (slot < 64) {
            setLow |= (1L << slot);
        } else {
            setHigh |= (1L << (slot - 64));
        }
    }
}
