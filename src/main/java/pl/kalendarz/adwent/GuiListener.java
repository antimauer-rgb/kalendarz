package pl.kalendarz.adwent;

import org.bukkit.Bukkit;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;

public final class GuiListener implements Listener {

    private final KalendarzPlugin plugin;

    public GuiListener(KalendarzPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (e.getInventory().getHolder() instanceof AdventGui gui) {
            e.setCancelled(true);
            gui.click(e);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof AdventGui) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof AdventGui gui) {
            gui.close(e);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        OpenGui s = plugin.sessions().get(e.getPlayer().getUniqueId());
        if (s != null) {
            s.finish();
        }
        plugin.lastRemind().remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!plugin.getConfig().getBoolean("reminder.enabled", true)
                || !plugin.getConfig().getBoolean("reminder.on-join", true)) {
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && p.hasPermission("kalendarz.use")
                    && !plugin.sessions().containsKey(p.getUniqueId())
                    && plugin.canClaim(plugin.store().get(p.getUniqueId()))) {
                plugin.remind(p, true);
            }
        }, 80L);
    }

    /** Fajerwerki z animacji są tylko ozdobą - nie mogą nikogo ranić. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFireworkDamage(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Firework fw
                && fw.getPersistentDataContainer().has(plugin.fxKey(), PersistentDataType.BYTE)) {
            e.setCancelled(true);
        }
    }
}
