package pl.kalendarz.adwent;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

/** Ustawienia kalendarza dla admina: czas oczekiwania, przypomnienia, przeładowanie. */
public final class SettingsGui implements AdventGui {

    private final KalendarzPlugin plugin;
    private final Inventory inv;

    public SettingsGui(KalendarzPlugin plugin, Player player) {
        this.plugin = plugin;
        this.inv = Bukkit.createInventory(this, 27,
                Msg.mm(plugin.getConfig().getString("gui.settings-title", "Ustawienia")));
        render();
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    private void render() {
        inv.clear();
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, Msg.pane(((i / 9 + i % 9) % 2 == 0)
                    ? Material.ORANGE_STAINED_GLASS_PANE : Material.YELLOW_STAINED_GLASS_PANE));
        }
        double cd = plugin.getConfig().getDouble("calendar.cooldown-hours", 24);
        double rm = plugin.getConfig().getDouble("reminder.interval-minutes", 20);
        boolean rem = plugin.getConfig().getBoolean("reminder.enabled", true);

        inv.setItem(10, Msg.icon(Material.RED_CONCRETE, "<red><bold>- Oczekiwanie</bold>", false,
                "<yellow>LPM <gray>-1h   <yellow>PPM <gray>-0,25h", "<yellow>Shift+LPM <gray>-6h"));
        inv.setItem(11, Msg.icon(Material.CLOCK, "<gold><bold>Oczekiwanie na prezent</bold>", false,
                "<gray>Aktualnie: <white>" + Msg.num(cd) + " h",
                "<gray>Liczone od chwili odebrania."));
        inv.setItem(12, Msg.icon(Material.LIME_CONCRETE, "<green><bold>+ Oczekiwanie</bold>", false,
                "<yellow>LPM <gray>+1h   <yellow>PPM <gray>+0,25h", "<yellow>Shift+LPM <gray>+6h"));

        inv.setItem(14, Msg.icon(Material.RED_CONCRETE, "<red><bold>- Przypomnienia</bold>", false,
                "<yellow>LPM <gray>-5 min   <yellow>PPM <gray>-1 min", "<yellow>Shift+LPM <gray>-15 min"));
        inv.setItem(15, Msg.icon(Material.BELL, "<gold><bold>Przypomnienia na czacie</bold>", false,
                "<gray>Co: <white>" + Msg.num(rm) + " min",
                "<gray>Włączone: " + (rem ? "<green>TAK" : "<red>NIE"),
                "",
                "<yellow>Kliknij <gray>aby włączyć/wyłączyć"));
        inv.setItem(16, Msg.icon(Material.LIME_CONCRETE, "<green><bold>+ Przypomnienia</bold>", false,
                "<yellow>LPM <gray>+5 min   <yellow>PPM <gray>+1 min", "<yellow>Shift+LPM <gray>+15 min"));

        inv.setItem(18, Msg.icon(Material.ARROW, "<yellow>« Wróć do dropu", false));
        inv.setItem(22, Msg.icon(Material.REPEATING_COMMAND_BLOCK, "<aqua><bold>Przeładuj konfigurację</bold>", false,
                "<gray>Wczytuje ponownie <white>config.yml",
                "<gray>oraz <white>rewards.yml<gray>."));
        inv.setItem(26, Msg.icon(Material.BARRIER, "<red><bold>Zamknij</bold>", false));
    }

    @Override
    public void click(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || !p.hasPermission("kalendarz.admin")) {
            return;
        }
        int raw = e.getRawSlot();
        ClickType t = e.getClick();
        double cd = plugin.getConfig().getDouble("calendar.cooldown-hours", 24);
        double rm = plugin.getConfig().getDouble("reminder.interval-minutes", 20);

        switch (raw) {
            case 10, 12 -> {
                double step = switch (t) {
                    case SHIFT_LEFT -> 6;
                    case RIGHT -> 0.25;
                    default -> 1;
                };
                double v = Math.max(0, Math.round((cd + (raw == 12 ? step : -step)) * 100.0) / 100.0);
                plugin.getConfig().set("calendar.cooldown-hours", v);
                saved(p);
            }
            case 14, 16 -> {
                double step = switch (t) {
                    case SHIFT_LEFT -> 15;
                    case RIGHT -> 1;
                    default -> 5;
                };
                double v = Math.max(1, rm + (raw == 16 ? step : -step));
                plugin.getConfig().set("reminder.interval-minutes", v);
                saved(p);
            }
            case 15 -> {
                plugin.getConfig().set("reminder.enabled", !plugin.getConfig().getBoolean("reminder.enabled", true));
                saved(p);
            }
            case 18 -> p.openInventory(new DropGui(plugin, p, true, false).getInventory());
            case 22 -> {
                plugin.reloadAll();
                plugin.send(p, "reloaded");
            }
            case 26 -> p.closeInventory();
            default -> {
            }
        }
    }

    private void saved(Player p) {
        plugin.saveConfig();
        plugin.sound(p, Sound.UI_BUTTON_CLICK, 0.6f, 1.5f);
        render();
    }
}
