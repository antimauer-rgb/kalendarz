package pl.kalendarz.adwent;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * /drop  - podgląd nagród i szans (tylko do odczytu).
 * /dropadmin - to samo okno z edycją: wagi, ilości, usuwanie, dodawanie przedmiotów z ekwipunku.
 */
public final class DropGui implements AdventGui {

    private static final int PER_PAGE = 36;

    private final KalendarzPlugin plugin;
    private final Player player;
    private final boolean admin;
    private final boolean fromCalendar;
    private final Inventory inv;
    private int rarity;
    private int page;

    public DropGui(KalendarzPlugin plugin, Player player, boolean admin, boolean fromCalendar) {
        this.plugin = plugin;
        this.player = player;
        this.admin = admin;
        this.fromCalendar = fromCalendar;
        this.inv = Bukkit.createInventory(this, 54,
                Msg.mm(plugin.getConfig().getString(admin ? "gui.admin-title" : "gui.drop-title", "Nagrody")));
        render();
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    private List<RewardEntry> entries(Rarity r) {
        return new ArrayList<>(r.entries.values());
    }

    private void render() {
        inv.clear();
        List<Rarity> rs = plugin.rewards().list();
        Material bar = admin ? Material.ORANGE_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
        for (int i = 0; i < 9; i++) {
            inv.setItem(i, Msg.pane(bar));
            inv.setItem(45 + i, Msg.pane(bar));
        }
        if (rs.isEmpty()) {
            inv.setItem(22, Msg.icon(Material.BARRIER, "<red>Brak skonfigurowanych rzadkości", false));
            return;
        }
        if (rarity >= rs.size()) {
            rarity = 0;
        }
        for (int i = 0; i < Math.min(7, rs.size()); i++) {
            inv.setItem(1 + i, tab(rs.get(i), i == rarity));
        }

        Rarity sel = rs.get(rarity);
        List<RewardEntry> es = entries(sel);
        int pages = Math.max(1, (es.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) {
            page = pages - 1;
        }
        for (int k = 0; k < PER_PAGE; k++) {
            int idx = page * PER_PAGE + k;
            if (idx >= es.size()) {
                break;
            }
            inv.setItem(9 + k, entryIcon(sel, es.get(idx)));
        }
        if (es.isEmpty()) {
            inv.setItem(22, Msg.icon(Material.STRUCTURE_VOID, "<gray>Brak nagród w tej rzadkości", false,
                    admin ? "<yellow>Kliknij przedmiot w swoim ekwipunku, aby go dodać." : ""));
        }

        // dolny pasek
        boolean back = fromCalendar && !admin;
        inv.setItem(45, back
                ? Msg.icon(Material.ARROW, "<yellow>« Wróć do kalendarza", false)
                : Msg.icon(Material.BARRIER, "<red><bold>Zamknij</bold>", false));
        String pageText = "<gray>Strona <white>" + (page + 1) + "<dark_gray>/<white>" + pages;
        if (admin) {
            inv.setItem(46, Msg.icon(Material.RED_CONCRETE, "<red><bold>- Waga rzadkości</bold>", false,
                    "<yellow>LPM <gray>-1   <yellow>PPM <gray>-0,1",
                    "<yellow>Shift+LPM <gray>-10   <yellow>Shift+PPM <gray>-0,01"));
            inv.setItem(47, Msg.icon(Material.GOLD_NUGGET, sel.bold() + " <gray>- waga: <white>" + Msg.num(sel.weight), false,
                    "<gray>Szansa wylosowania: <white>" + Msg.pct(plugin.rewards().rarityChance(sel)),
                    "<gray>Waga 0 = ta rzadkość nie wypada."));
            inv.setItem(48, Msg.icon(Material.LIME_CONCRETE, "<green><bold>+ Waga rzadkości</bold>", false,
                    "<yellow>LPM <gray>+1   <yellow>PPM <gray>+0,1",
                    "<yellow>Shift+LPM <gray>+10   <yellow>Shift+PPM <gray>+0,01"));
            inv.setItem(49, Msg.icon(Material.HOPPER, "<gold><bold>Dodawanie nagród</bold>", false,
                    "<gray>Kliknij przedmiot w <white>swoim ekwipunku<gray>,",
                    "<gray>aby dodać go do rzadkości " + sel.bold() + "<gray>.",
                    "",
                    "<gray>Komendy jako nagrody: plik <white>rewards.yml<gray>.",
                    pageText));
            inv.setItem(50, Msg.icon(Material.SPECTRAL_ARROW, "<yellow>« Poprzednia strona", false));
            inv.setItem(51, Msg.icon(Material.SPECTRAL_ARROW, "<yellow>Następna strona »", false));
            inv.setItem(52, Msg.icon(Material.BELL, "<gold><bold>Efekty rzadkości</bold>", false,
                    "<gray>Ogłoszenie dla wszystkich: " + (sel.broadcast ? "<green>TAK" : "<red>NIE"),
                    "<gray>Fajerwerki: " + (sel.firework ? "<green>TAK" : "<red>NIE"),
                    "",
                    "<yellow>LPM <gray>przełącz ogłoszenie",
                    "<yellow>PPM <gray>przełącz fajerwerki"));
            inv.setItem(53, Msg.icon(Material.COMPARATOR, "<aqua><bold>Ustawienia</bold>", false,
                    "<gray>Czas oczekiwania, przypomnienia,",
                    "<gray>przeładowanie konfiguracji."));
        } else {
            inv.setItem(48, Msg.icon(Material.SPECTRAL_ARROW, "<yellow>« Poprzednia strona", false));
            inv.setItem(49, Msg.icon(Material.PAPER, sel.bold(), false,
                    "<gray>Szansa wylosowania: <white>" + Msg.pct(plugin.rewards().rarityChance(sel)),
                    "<gray>Nagród w tej rzadkości: <white>" + es.size(),
                    pageText));
            inv.setItem(50, Msg.icon(Material.SPECTRAL_ARROW, "<yellow>Następna strona »", false));
            inv.setItem(53, Msg.icon(Material.BARRIER, "<red><bold>Zamknij</bold>", false));
        }
    }

    private ItemStack tab(Rarity r, boolean selected) {
        List<Component> lore = new ArrayList<>();
        lore.add(Msg.item("<gray>Szansa wylosowania: <white>" + Msg.pct(plugin.rewards().rarityChance(r))));
        lore.add(Msg.item("<gray>Nagród: <white>" + r.entries.size()));
        if (admin) {
            lore.add(Msg.item("<gray>Waga: <white>" + Msg.num(r.weight)));
        }
        lore.add(Msg.item("<gray>Ogłaszana wszystkim: " + (r.broadcast ? "<green>tak" : "<red>nie")));
        lore.add(Component.empty());
        lore.add(Msg.item(selected ? "<green>▶ Wybrana" : "<yellow>Kliknij, aby wybrać"));
        return Msg.icon(r.glass, Msg.item(r.bold()), lore, selected);
    }

    private ItemStack entryIcon(Rarity r, RewardEntry e) {
        List<Component> extra = new ArrayList<>();
        extra.add(Component.empty());
        extra.add(Msg.item("<gray>Rzadkość: " + r.bold()));
        extra.add(Msg.item("<gray>Szansa w rzadkości: <white>" + Msg.pct(plugin.rewards().entryChance(r, e))));
        double total = plugin.rewards().rarityChance(r) * plugin.rewards().entryChance(r, e) / 100.0;
        extra.add(Msg.item("<gray>Łączna szansa: " + r.colored(Msg.pct(total))));
        if (admin) {
            extra.add(Component.empty());
            extra.add(Msg.item("<gray>Waga: <white>" + Msg.num(e.weight)));
            if (e.isCommand()) {
                extra.add(Msg.item("<gray>Komenda: <white>" + e.command));
            } else {
                extra.add(Msg.item("<gray>Ilość: <white>" + e.item.getAmount()));
            }
            extra.add(Msg.item("<yellow>LPM <gray>waga +1   <yellow>PPM <gray>waga -1"));
            if (!e.isCommand()) {
                extra.add(Msg.item("<yellow>Shift+LPM <gray>ilość +1   <yellow>Shift+PPM <gray>ilość -1"));
            }
            extra.add(Msg.item("<yellow>Q <gray>usuń nagrodę"));
        }
        return Msg.withLore(e.iconStack(), extra, false);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    @Override
    public void click(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) {
            return;
        }
        int raw = e.getRawSlot();
        if (raw < 0) {
            return;
        }
        if (admin && !p.hasPermission("kalendarz.admin")) {
            p.closeInventory();
            return;
        }
        List<Rarity> rs = plugin.rewards().list();

        // klik w ekwipunek gracza = dodanie przedmiotu (admin)
        if (raw >= inv.getSize()) {
            if (admin && !rs.isEmpty()) {
                addFromInventory(p, e.getCurrentItem(), rs.get(Math.min(rarity, rs.size() - 1)));
            }
            return;
        }
        if (rs.isEmpty()) {
            if (raw == 45) {
                p.closeInventory();
            }
            return;
        }
        Rarity sel = rs.get(Math.min(rarity, rs.size() - 1));
        ClickType t = e.getClick();

        // zakładki rzadkości
        if (raw >= 1 && raw <= 7) {
            int i = raw - 1;
            if (i < rs.size() && i != rarity) {
                rarity = i;
                page = 0;
                plugin.sound(p, Sound.UI_BUTTON_CLICK, 0.6f, 1.3f);
                render();
            }
            return;
        }
        if (raw == 45) {
            if (fromCalendar && !admin) {
                p.openInventory(new CalendarGui(plugin, p).getInventory());
            } else {
                p.closeInventory();
            }
            return;
        }
        // strony
        int prev = admin ? 50 : 48;
        int next = admin ? 51 : 50;
        if (raw == prev || raw == next) {
            int pages = Math.max(1, (sel.entries.size() + PER_PAGE - 1) / PER_PAGE);
            page = raw == next ? Math.min(pages - 1, page + 1) : Math.max(0, page - 1);
            plugin.sound(p, Sound.UI_BUTTON_CLICK, 0.6f, 1.1f);
            render();
            return;
        }
        if (!admin) {
            if (raw == 53) {
                p.closeInventory();
            }
            return;
        }

        // ----------------------------------------------------- tylko admin
        if (raw == 46 || raw == 48) {
            double step = switch (t) {
                case SHIFT_LEFT -> 10;
                case RIGHT -> 0.1;
                case SHIFT_RIGHT -> 0.01;
                default -> 1;
            };
            sel.weight = Math.max(0, round2(sel.weight + (raw == 48 ? step : -step)));
            changed(p);
            return;
        }
        if (raw == 52) {
            if (t == ClickType.RIGHT || t == ClickType.SHIFT_RIGHT) {
                sel.firework = !sel.firework;
            } else {
                sel.broadcast = !sel.broadcast;
            }
            changed(p);
            return;
        }
        if (raw == 53) {
            p.openInventory(new SettingsGui(plugin, p).getInventory());
            return;
        }
        if (raw >= 9 && raw <= 44) {
            List<RewardEntry> es = entries(sel);
            int idx = page * PER_PAGE + (raw - 9);
            if (idx >= es.size()) {
                return;
            }
            RewardEntry en = es.get(idx);
            switch (t) {
                case LEFT -> en.weight = round2(en.weight + 1);
                case RIGHT -> en.weight = Math.max(0, round2(en.weight - 1));
                case SHIFT_LEFT -> {
                    if (!en.isCommand()) {
                        en.item.setAmount(Math.min(64, en.item.getAmount() + 1));
                    }
                }
                case SHIFT_RIGHT -> {
                    if (!en.isCommand()) {
                        en.item.setAmount(Math.max(1, en.item.getAmount() - 1));
                    }
                }
                case DROP, CONTROL_DROP -> sel.entries.remove(en.id);
                default -> {
                    return;
                }
            }
            changed(p);
        }
    }

    private void changed(Player p) {
        plugin.rewards().save();
        plugin.sound(p, Sound.UI_BUTTON_CLICK, 0.6f, 1.5f);
        render();
    }

    private void addFromInventory(Player p, ItemStack clicked, Rarity sel) {
        if (clicked == null || clicked.getType().isAir()) {
            return;
        }
        String id;
        do {
            id = "e" + Long.toString(System.nanoTime(), 36);
        } while (sel.entries.containsKey(id));
        sel.entries.put(id, RewardEntry.ofItem(id, 1, clicked.clone()));
        plugin.rewards().save();
        plugin.sound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
        p.sendActionBar(Msg.mm("<green>✔ Dodano do rzadkości " + sel.bold() + "<green>!"));
        // przejdź na ostatnią stronę, żeby nowy wpis był widoczny
        page = Math.max(0, (sel.entries.size() - 1) / PER_PAGE);
        render();
    }
}
