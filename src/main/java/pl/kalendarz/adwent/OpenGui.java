package pl.kalendarz.adwent;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Animacja losowania w stylu "ruletki": pasek przedmiotów przewija się i zwalnia,
 * a ramka zmienia kolor na barwę rzadkości aktualnie wskazanego przedmiotu.
 * Wynik jest zapisany już w chwili startu - zamknięcie okna tylko skraca animację.
 */
public final class OpenGui implements AdventGui {

    private static final int STEPS = 40;

    private final KalendarzPlugin plugin;
    private final Player player;
    private final Roll roll;
    private final int door;
    private final Inventory inv;
    private final List<Roll> strip = new ArrayList<>();
    private int step;
    private boolean finished;
    private BukkitTask task;

    public OpenGui(KalendarzPlugin plugin, Player player, Roll roll, int door) {
        this.plugin = plugin;
        this.player = player;
        this.roll = roll;
        this.door = door;
        this.inv = Bukkit.createInventory(this, 27,
                Msg.mm(plugin.getConfig().getString("gui.open-title", "Losowanie prezentu")));

        int total = STEPS + 9;
        for (int i = 0; i < total; i++) {
            Roll r = plugin.rewards().cosmetic();
            strip.add(r == null ? roll : r);
        }
        // w środku okna po ostatnim kroku ląduje prawdziwa nagroda
        strip.set(STEPS + 4, roll);
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    public void start() {
        player.openInventory(inv);
        plugin.sound(player, Sound.BLOCK_CHEST_OPEN, 0.8f, 1.1f);
        tickStep();
    }

    private static int delay(int s) {
        double t = s / (double) STEPS;
        return 1 + (int) Math.round(9 * t * t * t);
    }

    private void tickStep() {
        if (finished) {
            return;
        }
        frame(step);
        float pitch = 0.7f + 1.3f * step / STEPS;
        plugin.sound(player, Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, pitch);
        if (step >= STEPS) {
            reveal();
            return;
        }
        step++;
        task = Bukkit.getScheduler().runTaskLater(plugin, this::tickStep, delay(step));
    }

    private void frame(int offset) {
        Roll center = strip.get(offset + 4);
        ItemStack pane = Msg.pane(center.rarity().glass);
        for (int i = 0; i < 9; i++) {
            if (i == 4) {
                continue;
            }
            inv.setItem(i, pane);
            inv.setItem(18 + i, pane);
        }
        inv.setItem(4, Msg.icon(Material.END_ROD, "<white><bold>▼</bold>", false));
        inv.setItem(22, Msg.icon(Material.END_ROD, "<white><bold>▲</bold>", false));
        for (int k = 0; k < 9; k++) {
            inv.setItem(9 + k, stripIcon(strip.get(offset + k), k == 4));
        }
    }

    private ItemStack stripIcon(Roll r, boolean focus) {
        List<Component> extra = new ArrayList<>();
        extra.add(Component.empty());
        extra.add(Msg.item("<gray>Rzadkość: " + r.rarity().bold()));
        return Msg.withLore(r.entry().iconStack(), extra, focus);
    }

    private void reveal() {
        finish();
        final Rarity r = roll.rarity();
        final int[] n = {0};
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            n[0]++;
            if (!player.isOnline() || n[0] > 16) {
                cancelTask();
                if (player.isOnline() && player.getOpenInventory().getTopInventory().getHolder() == this) {
                    player.closeInventory();
                }
                return;
            }
            Material m = (n[0] % 2 == 0) ? r.glass : Material.WHITE_STAINED_GLASS_PANE;
            ItemStack pane = Msg.pane(m);
            for (int i = 0; i < 9; i++) {
                if (i == 4) {
                    continue;
                }
                inv.setItem(i, pane);
                inv.setItem(18 + i, pane);
            }
        }, 4L, 4L);
    }

    /** Wręcza nagrodę (raz). Wywoływane po animacji, przy zamknięciu okna, wyjściu gracza i wyłączeniu pluginu. */
    public void finish() {
        if (finished) {
            return;
        }
        finished = true;
        cancelTask();
        plugin.sessions().remove(player.getUniqueId());
        plugin.deliver(player, roll, door);
    }

    private void cancelTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    @Override
    public void click(InventoryClickEvent e) {
        // wszystko anulowane w GuiListener
    }

    @Override
    public void close(InventoryCloseEvent e) {
        cancelTask();
        if (!finished) {
            finish();
        }
    }
}
