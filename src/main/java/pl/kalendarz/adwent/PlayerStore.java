package pl.kalendarz.adwent;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Dane graczy w players.yml. */
public final class PlayerStore {

    private final KalendarzPlugin plugin;
    private final File file;
    private final Map<UUID, PlayerData> data = new HashMap<>();

    public PlayerStore(KalendarzPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");
    }

    public void load() {
        data.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = y.getConfigurationSection("players");
        if (root == null) {
            return;
        }
        for (String key : root.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            PlayerData d = new PlayerData();
            d.lastClaim = s.getLong("last-claim", 0);
            d.progress = s.getInt("progress", 0);
            d.total = s.getInt("total", 0);
            ConfigurationSection doors = s.getConfigurationSection("doors");
            if (doors != null) {
                for (String k : doors.getKeys(false)) {
                    try {
                        d.doors.put(Integer.parseInt(k), doors.getString(k, ""));
                    } catch (NumberFormatException ignored) {
                        // pomijamy uszkodzony wpis
                    }
                }
            }
            data.put(id, d);
        }
    }

    public PlayerData get(UUID id) {
        return data.computeIfAbsent(id, k -> new PlayerData());
    }

    public void reset(UUID id) {
        data.remove(id);
        save();
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerData> en : data.entrySet()) {
            PlayerData d = en.getValue();
            if (d.isEmpty()) {
                continue;
            }
            String base = "players." + en.getKey() + ".";
            y.set(base + "last-claim", d.lastClaim);
            y.set(base + "progress", d.progress);
            y.set(base + "total", d.total);
            for (Map.Entry<Integer, String> door : d.doors.entrySet()) {
                y.set(base + "doors." + door.getKey(), door.getValue());
            }
        }
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Nie udało się zapisać players.yml: " + ex.getMessage());
        }
    }
}
