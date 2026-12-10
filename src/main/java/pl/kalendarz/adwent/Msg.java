package pl.kalendarz.adwent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pomocnicze funkcje: MiniMessage, formatowanie liczb i czasu, budowanie ikon do GUI. */
public final class Msg {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private Msg() {
    }

    public static Component mm(String s) {
        return MM.deserialize(s);
    }

    /** Tekst do nazw/opisów przedmiotów (bez domyślnej kursywy). */
    public static Component item(String s) {
        return MM.deserialize(s).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String num(double v) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(v);
    }

    public static String pct(double v) {
        return num(v) + "%";
    }

    public static String duration(long ms) {
        long s = Math.max(0, (ms + 999) / 1000);
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", h, m, sec);
    }

    public static ItemStack pane(Material m) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Component.text(" "));
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack icon(Material m, Component name, List<Component> lore, boolean glow) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(name);
        if (lore != null && !lore.isEmpty()) {
            meta.lore(lore);
        }
        if (glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack icon(Material m, String name, boolean glow, String... lore) {
        List<Component> l = new ArrayList<>();
        for (String line : lore) {
            l.add(item(line));
        }
        return icon(m, item(name), l, glow);
    }

    /** Kopia przedmiotu z dopisanymi liniami opisu (oryginalna nazwa i opis zostają). */
    public static ItemStack withLore(ItemStack base, List<Component> extra, boolean glow) {
        ItemStack it = base.clone();
        ItemMeta meta = it.getItemMeta();
        if (meta == null) {
            return it;
        }
        List<Component> lore = new ArrayList<>();
        List<Component> existing = meta.lore();
        if (existing != null) {
            lore.addAll(existing);
        }
        lore.addAll(extra);
        meta.lore(lore);
        if (glow) {
            meta.setEnchantmentGlintOverride(true);
        }
        it.setItemMeta(meta);
        return it;
    }

    public static List<Component> lines(String... lines) {
        List<Component> out = new ArrayList<>();
        for (String l : lines) {
            out.add(item(l));
        }
        return out;
    }
}
