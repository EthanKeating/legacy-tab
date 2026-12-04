# LegacyTab

LegacyTab is a powerful 1.8 Tablist API designed to manipulate the tablist in Minecraft clients by sending fake player packets, Legacy-Tab allows developers to dynamically display custom information, such as statistics, player roles, or game state data, directly in the player's tab list.

---

## Features
- **Broad Compatibility**: Built for Spigot 1.8.8, Works seamlessly with Minecraft clients from 1.7 through 1.21.4.
- **Custom Display**: Populate the tab list with any information by utilizing fake player packets.
- **Lightweight**: Uses its own dedicated thread for minimal performance impact on the server.
- **Developer-Friendly**: Easy-to-use API for integrating with existing plugins or projects.
---

![2025-05-27_14 02 50](https://github.com/user-attachments/assets/813f1a9b-a493-409a-a30e-af58b4323645)
![image](https://github.com/user-attachments/assets/6ebbf5dd-81e7-48b0-a2ac-b31ec2daf217)

## Installation
1. Download the latest version of the Legacy-Tab jar from the [Releases](#).
2. Add the jar to your project's dependencies.
3. Import the API into your codebase and start customizing your tab list.

---

## Usage
To start using Legacy-Tab, you simply need to initialize the API and send your desired tab adapter. Here's a basic example:

Initialize with your plugin's instance:
```java
// Initialize LegacyTab in your onEnable
LegacyTab legacyTab = new LegacyTab(plugin);
```

LegacyTab starts PacketEvents for you, unless your plugin already set it up. It shuts itself down when your plugin is disabled, and you can also stop it earlier with `legacyTab.shutdown()`.

Create a Tab Adapter (Also supports anonymous classes)
```java
public class ExampleAdapter extends TabAdapter {

    @Override
    public Map<Integer, TabItem> getItems(WrappedTabPlayer tabPlayer) {
        Map<Integer, TabItem> items = new HashMap<>();

        items.put(0, new TabItem() // Slot 0: the top of the left column
                .setPing(0) // Set 0 ping to hide it on most pvp clients
                .setSkin(Skin.DEAD) // One of the built-in skins, or one from Skin.fetch(uuid)
                .setText("&cHello World!")); // Supports & color codes

        return items;
    }

    @Override
    public Pair<List<String>, List<String>> getHeaderFooter(WrappedTabPlayer tabPlayer) { // Optional
        return new Pair<>(Arrays.asList("&aMy Server"), Arrays.asList("&7play.example.com"));
    }

    @Override
    public void tick() { } // Optional. Called every tick (50ms), useful for time handling
}
```

Slots are numbered column by column: `slot = column * 20 + row`, so slots 0-19 are the left column. 1.7 clients only have three columns (slots 0-59), and don't show skins, ping, or the header and footer.

For minimal GC overhead on high-player-count servers, override `populate(WrappedTabPlayer, TabLayout)` instead of allocating a `Map` and `TabItem`s every tick:
```java
public class FastAdapter extends TabAdapter {

    @Override
    public void populate(WrappedTabPlayer tabPlayer, TabLayout layout) {
        layout.set(0, "&cHello World!", Skin.DEAD, 0);
        layout.setHeaderFooter(Arrays.asList("&aMy Server"), Arrays.asList("&7play.example.com"));
    }
}
```

Set a player's TabAdapter (from any thread)
```java
Player player = event.getPlayer();
TabAdapter tabAdapter = new ExampleAdapter();

legacyTab.setAdapter(player, tabAdapter);
```

### Threading
Adapters are called from LegacyTab's own thread, not the server thread. Most of the Bukkit API isn't thread-safe, so gather what you need (scores, online players, ...) on the server thread and only read it from your adapter.

### Player skins
`Skin.fetch(uuid)` downloads a player's skin from Mojang in the background and caches it:
```java
Skin.fetch(uuid).thenAccept(skin -> this.skin = skin);
```

---
