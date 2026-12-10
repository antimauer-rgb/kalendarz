package pl.kalendarz.adwent;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Główne okno: 24 drzwiczki-prezenty. Czerwono-zielone mrugają, gdy prezent czeka na odebranie. */
public final class CalendarGui implements AdventGui {

    private static final int SLOT_INFO = 4;
    private static final int SLOT_DROP = 45;
    private static final int SLOT_ACTION = 49;
    private static final int SLOT_CLOSE = 53;

    private final KalendarzPlugin plugin;
    private final Player player;
    private final Inventory inv;
    private final int days;
    private final int[] doorSlots;
    private int tick;

    public CalendarGui(KalendarzPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.days = plugin.days();
        this.inv = Bukkit.createInventory(this, 54,
                Msg.mm(plugin.getConfig().getString("gui.calendar-title", "Kalendarz Adwentowy")));
        this.doorSlots = layout(days);
        renderStatic();
        renderDynamic();
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    /** Rozmieszcza drzwiczki w wierszach po 7, ostatni wiersz wyśrodkowany. */
    private static int[] layout(int n) {
        int rows = (n + 6) / 7;
        int startRow = 1 + (4 - rows) / 2;
        int[] slots = new int[n];
        int idx = 0;
        for (int r = 0; r < rows; r++) {
            int count = Math.min(7, n - r * 7);
            int startCol = 1 + (7 - count) / 2;
            for (int c = 0; c < count; c++) {
                slots[idx++] = (startRow + r) * 9 + startCol + c;
            }
        }
        return slots;
    }

    private void renderStatic() {
        Set<Integer> doors = new HashSet<>();
        for (int s : doorSlots) {
            doors.add(s);
        }
        for (int s = 0; s < 54; s++) {
            if (doors.contains(s)) {
                continue;
            }
            int row = s / 9;
            int col = s % 9;
            boolean border = row == 0 || row == 5 || col == 0 || col == 8;
            Material m;
            if (border) {
                m = ((row + col) % 2 == 0) ? Material.RED_STAINED_GLASS_PANE : Material.GREEN_STAINED_GLASS_PANE;
            } else {
                m = Material.GRAY_STAINED_GLASS_PANE;
            }
            inv.setItem(s, Msg.pane(m));
        }
        inv.setItem(SLOT_DROP, Msg.icon(Material.BOOK, "<aqua><bold>Co można wylosować?</bold>", false,
                "<gray>Zobacz wszystkie nagrody",
                "<gray>i szanse na ich wylosowanie.",
                "",
                "<yellow>▶ Kliknij, aby zobaczyć"));
        inv.setItem(SLOT_CLOSE, Msg.icon(Material.BARRIER, "<red><bold>Zamknij</bold>", false));
    }

    public void refresh() {
        tick++;
        renderDynamic();
    }

    private void renderDynamic() {
        PlayerData d = plugin.store().get(player.getUniqueId());
        long rem = plugin.remaining(d);
        boolean completed = plugin.completed(d);
        boolean can = !completed && rem == 0;
        boolean cycleDone = d.progress >= days;
        int progress = Math.min(d.progress, days);
        String finalRarity = finalRarityName();

        for (int i = 0; i < days; i++) {
            int slot = doorSlots[i];
            int dayNo = i + 1;
            boolean last = i == days - 1;
            List<Component> lore = new ArrayList<>();
            ItemStack item;

            if (i < progress) {
                // otwarte - szary prezent, w opisie co wypadło
                lore.add(Msg.item("<gray>Ten prezent został otwarty."));
                Roll roll = plugin.rewards().find(d.doors.get(i));
                if (roll != null) {
                    lore.add(Component.empty());
                    lore.add(Msg.item("<gray>Rzadkość: " + roll.rarity().bold()));
                    lore.add(Msg.item("<gray>Nagroda: ").append(roll.entry().name()));
                }
                item = Msg.icon(Material.GRAY_SHULKER_BOX,
                        Msg.item("<gray><strikethrough>Dzień " + dayNo + "</strikethrough> <green>✔"), lore, false);
            } else if (i == progress && !cycleDone) {
                if (last && finalRarity != null) {
                    lore.add(Msg.item("<gold>★ Dzień finałowy: <gray>gwarantowana rzadkość min. " + finalRarity));
                    lore.add(Component.empty());
                }
                if (can) {
                    lore.add(Msg.item("<green>Gotowy do otwarcia!"));
                    lore.add(Msg.item("<yellow>▶ Kliknij, aby otworzyć prezent"));
                    Material m = (tick % 2 == 0) ? Material.RED_SHULKER_BOX : Material.LIME_SHULKER_BOX;
                    item = Msg.icon(m, Msg.item("<green><bold>Dzień " + dayNo + " <yellow>✦ <white>OTWÓRZ!"), lore, true);
                } else {
                    lore.add(Msg.item("<gray>Odblokuje się za: <white>" + Msg.duration(rem)));
                    item = Msg.icon(Material.YELLOW_SHULKER_BOX, Msg.item("<yellow>Dzień " + dayNo + " <gray>(czeka)"), lore, false);
                }
            } else {
                if (last && finalRarity != null) {
                    lore.add(Msg.item("<gold>★ Dzień finałowy: <gray>gwarantowana rzadkość min. " + finalRarity));
                    lore.add(Component.empty());
                }
                lore.add(Msg.item("<dark_gray>Zamknięte"));
                item = Msg.icon(Material.WHITE_SHULKER_BOX, Msg.item("<gray>Dzień " + dayNo), lore, false);
            }
            inv.setItem(slot, item);
        }

        // nagłówek z postępem
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < days; i++) {
            bar.append(i < progress ? "<green>■" : "<dark_gray>■");
        }
        inv.setItem(SLOT_INFO, Msg.icon(Material.SPRUCE_SAPLING, "<gradient:#ff5555:#55ff55><bold>Kalendarz Adwentowy</bold></gradient>", true,
                "<gray>Postęp: <white>" + progress + "<dark_gray>/<white>" + days,
                bar.toString(),
                "",
                "<gray>Prezent odbierzesz co <white>" + Msg.num(plugin.getConfig().getDouble("calendar.cooldown-hours", 24)) + "h<gray>.",
                "<gray>Nieodebrany prezent nie przepada,",
                "<gray>ale nie kumuluje się - czeka tylko <white>1<gray>.",
                "",
                "<gray>Odebrane łącznie: <white>" + d.total));

        // przycisk akcji
        if (completed) {
            inv.setItem(SLOT_ACTION, Msg.icon(Material.NETHER_STAR, "<green><bold>Kalendarz ukończony!</bold>", true,
                    "<gray>Wesołych Świąt <yellow>✦"));
        } else if (can) {
            Material m = (tick % 2 == 0) ? Material.ENDER_CHEST : Material.CHEST;
            String line = cycleDone ? "<yellow>▶ Kliknij, aby zacząć kalendarz od nowa" : "<yellow>▶ Kliknij, aby otworzyć prezent";
            inv.setItem(SLOT_ACTION, Msg.icon(m, "<green><bold>Odbierz prezent!</bold>", true,
                    "<gray>Na Ciebie czeka <white>1 <gray>prezent.", "", line));
        } else {
            inv.setItem(SLOT_ACTION, Msg.icon(Material.CLOCK, "<yellow><bold>Następny prezent</bold>", false,
                    "<gray>Dostępny za: <white>" + Msg.duration(rem),
                    "",
                    "<dark_gray>Przypomnimy Ci na czacie."));
        }
    }

    private String finalRarityName() {
        Rarity r = plugin.rewards().get(plugin.getConfig().getString("calendar.final-day-min-rarity", ""));
        return r == null ? null : r.bold();
    }

    @Override
    public void click(InventoryClickEvent e) {
        int raw = e.getRawSlot();
        if (raw < 0 || raw >= inv.getSize()) {
            return;
        }
        PlayerData d = plugin.store().get(player.getUniqueId());
        boolean can = plugin.canClaim(d);

        if (raw == SLOT_CLOSE) {
            player.closeInventory();
            return;
        }
        if (raw == SLOT_DROP) {
            plugin.sound(player, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
            player.openInventory(new DropGui(plugin, player, false, true).getInventory());
            return;
        }
        if (raw == SLOT_ACTION) {
            if (can) {
                plugin.claim(player);
            } else if (plugin.completed(d)) {
                plugin.send(player, "completed");
            } else {
                plugin.send(player, "cooldown", "{time}", Msg.duration(plugin.remaining(d)));
                plugin.sound(player, Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            }
            return;
        }
        for (int i = 0; i < days; i++) {
            if (doorSlots[i] != raw) {
                continue;
            }
            if (d.progress >= days || i < d.progress) {
                plugin.send(player, "door-opened");
            } else if (i == d.progress) {
                if (can) {
                    plugin.claim(player);
                } else {
                    plugin.send(player, "door-wait", "{time}", Msg.duration(plugin.remaining(d)));
                    plugin.sound(player, Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
                }
            } else {
                plugin.send(player, "door-locked");
                plugin.sound(player, Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            }
            return;
        }
    }
}
