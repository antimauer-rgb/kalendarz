package pl.kalendarz.adwent;

import org.bukkit.Color;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.Map;

/** Rzadkość nagrody (np. Zwykły, Rzadki, Epicki...). Kolejność w rewards.yml = od najpospolitszej. */
public final class Rarity {

    public final String id;
    public String name;
    public String color = "#ffffff";
    public double weight = 1;
    public Material glass = Material.WHITE_STAINED_GLASS_PANE;
    public boolean broadcast;
    public boolean firework;
    public final Map<String, RewardEntry> entries = new LinkedHashMap<>();

    public Rarity(String id) {
        this.id = id;
        this.name = id;
    }

    public double sumWeights() {
        double s = 0;
        for (RewardEntry e : entries.values()) {
            if (e.weight > 0) {
                s += e.weight;
            }
        }
        return s;
    }

    /** Czy rzadkość może w ogóle wypaść. */
    public boolean eligible() {
        return weight > 0 && sumWeights() > 0;
    }

    public String tag() {
        return "<color:" + color + ">";
    }

    /** Pogrubiona nazwa w kolorze rzadkości (MiniMessage). */
    public String bold() {
        return tag() + "<bold>" + name + "</bold></color>";
    }

    public String colored(String text) {
        return tag() + text + "</color>";
    }

    public Color rgb() {
        try {
            return Color.fromRGB(Integer.parseInt(color.replace("#", ""), 16));
        } catch (Exception ex) {
            return Color.WHITE;
        }
    }
}
