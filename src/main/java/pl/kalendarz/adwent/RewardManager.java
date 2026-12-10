package pl.kalendarz.adwent;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Wczytywanie, zapis i losowanie nagród (rewards.yml). */
public final class RewardManager {

    private final KalendarzPlugin plugin;
    private final File file;
    private final List<Rarity> rarities = new ArrayList<>();

    public RewardManager(KalendarzPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "rewards.yml");
    }

    public List<Rarity> list() {
        return rarities;
    }

    public Rarity get(String id) {
        for (Rarity r : rarities) {
            if (r.id.equalsIgnoreCase(id)) {
                return r;
            }
        }
        return null;
    }

    public int indexOf(Rarity r) {
        return rarities.indexOf(r);
    }

    /** Odnośnik "RZADKOSC:nagroda" -> wynik losowania (null, jeśli nagrody już nie ma). */
    public Roll find(String ref) {
        if (ref == null) {
            return null;
        }
        int i = ref.indexOf(':');
        if (i <= 0) {
            return null;
        }
        Rarity r = get(ref.substring(0, i));
        if (r == null) {
            return null;
        }
        RewardEntry e = r.entries.get(ref.substring(i + 1));
        return e == null ? null : new Roll(r, e);
    }

    // ------------------------------------------------------------------ wczytywanie

    public void load() {
        rarities.clear();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection rs = y.getConfigurationSection("rarities");
        if (rs == null) {
            plugin.getLogger().warning("rewards.yml nie zawiera sekcji 'rarities'.");
            return;
        }
        for (String id : rs.getKeys(false)) {
            ConfigurationSection s = rs.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            Rarity r = new Rarity(id);
            r.name = s.getString("name", id);
            r.color = s.getString("color", "#ffffff");
            r.weight = s.getDouble("weight", 1);
            Material glass = Material.matchMaterial(s.getString("glass", "WHITE_STAINED_GLASS_PANE"));
            r.glass = glass == null ? Material.WHITE_STAINED_GLASS_PANE : glass;
            r.broadcast = s.getBoolean("broadcast", false);
            r.firework = s.getBoolean("firework", false);
            ConfigurationSection es = s.getConfigurationSection("entries");
            if (es != null) {
                for (String eid : es.getKeys(false)) {
                    RewardEntry e = readEntry(id, eid, es.getConfigurationSection(eid));
                    if (e != null) {
                        r.entries.put(eid, e);
                    }
                }
            }
            rarities.add(r);
        }
    }

    private RewardEntry readEntry(String rarity, String id, ConfigurationSection s) {
        if (s == null) {
            return null;
        }
        double weight = s.getDouble("weight", 1);
        String command = s.getString("command");
        if (command != null && !command.isBlank()) {
            Material m = Material.matchMaterial(s.getString("icon", "PAPER"));
            if (m == null || !m.isItem()) {
                m = Material.PAPER;
            }
            String display = s.getString("display", "<white>Nagroda specjalna");
            ItemStack icon = Msg.icon(m, Msg.item(display), List.of(), false);
            return RewardEntry.ofCommand(id, weight, command, icon, display);
        }
        ItemStack item = s.getItemStack("item");
        if (item == null) {
            Material m = Material.matchMaterial(s.getString("material", ""));
            if (m == null || !m.isItem() || m.isAir()) {
                plugin.getLogger().warning("rewards.yml: nieznany przedmiot w " + rarity + "." + id);
                return null;
            }
            item = new ItemStack(m, Math.max(1, Math.min(64, s.getInt("amount", 1))));
            String name = s.getString("name");
            if (name != null) {
                ItemMeta meta = item.getItemMeta();
                meta.displayName(Msg.item(name));
                List<String> lore = s.getStringList("lore");
                if (!lore.isEmpty()) {
                    List<net.kyori.adventure.text.Component> l = new ArrayList<>();
                    for (String line : lore) {
                        l.add(Msg.item(line));
                    }
                    meta.lore(l);
                }
                item.setItemMeta(meta);
            }
        }
        if (item.getType().isAir()) {
            return null;
        }
        return RewardEntry.ofItem(id, weight, item);
    }

    // ------------------------------------------------------------------ zapis

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Rarity r : rarities) {
            String base = "rarities." + r.id + ".";
            y.set(base + "name", r.name);
            y.set(base + "color", r.color);
            y.set(base + "weight", r.weight);
            y.set(base + "glass", r.glass.name());
            y.set(base + "broadcast", r.broadcast);
            y.set(base + "firework", r.firework);
            for (RewardEntry e : r.entries.values()) {
                String eb = base + "entries." + e.id + ".";
                y.set(eb + "weight", e.weight);
                if (e.isCommand()) {
                    y.set(eb + "command", e.command);
                    y.set(eb + "icon", e.icon.getType().name());
                    y.set(eb + "display", e.display);
                } else if (!e.item.hasItemMeta()) {
                    y.set(eb + "material", e.item.getType().name());
                    y.set(eb + "amount", e.item.getAmount());
                } else {
                    y.set(eb + "item", e.item);
                }
            }
        }
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Nie udało się zapisać rewards.yml: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ szanse

    private double totalWeight() {
        double t = 0;
        for (Rarity r : rarities) {
            if (r.eligible()) {
                t += r.weight;
            }
        }
        return t;
    }

    /** Szansa rzadkości w procentach. */
    public double rarityChance(Rarity r) {
        double t = totalWeight();
        return (!r.eligible() || t <= 0) ? 0 : r.weight / t * 100.0;
    }

    /** Szansa nagrody w obrębie jej rzadkości, w procentach. */
    public double entryChance(Rarity r, RewardEntry e) {
        double s = r.sumWeights();
        return (e.weight <= 0 || s <= 0) ? 0 : e.weight / s * 100.0;
    }

    // ------------------------------------------------------------------ losowanie

    /** Losuje nagrodę; minIndex = najniższa dopuszczalna rzadkość (indeks). Null, gdy brak nagród. */
    public Roll roll(int minIndex) {
        List<Rarity> pool = new ArrayList<>();
        double total = 0;
        for (int i = Math.max(0, minIndex); i < rarities.size(); i++) {
            Rarity r = rarities.get(i);
            if (r.eligible()) {
                pool.add(r);
                total += r.weight;
            }
        }
        if (pool.isEmpty()) {
            return minIndex > 0 ? roll(0) : null;
        }
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        double x = rnd.nextDouble() * total;
        Rarity chosen = pool.get(pool.size() - 1);
        for (Rarity r : pool) {
            x -= r.weight;
            if (x < 0) {
                chosen = r;
                break;
            }
        }
        double sum = chosen.sumWeights();
        double y = rnd.nextDouble() * sum;
        RewardEntry pick = null;
        for (RewardEntry e : chosen.entries.values()) {
            if (e.weight <= 0) {
                continue;
            }
            pick = e;
            y -= e.weight;
            if (y < 0) {
                break;
            }
        }
        return pick == null ? null : new Roll(chosen, pick);
    }

    /** Losowy element do "paska" animacji (bez ograniczeń rzadkości). */
    public Roll cosmetic() {
        return roll(0);
    }
}
