package pl.kalendarz.adwent;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;

/** Wspólny interfejs wszystkich okien pluginu. Każde kliknięcie w nich jest anulowane przez GuiListener. */
public interface AdventGui extends InventoryHolder {

    void click(InventoryClickEvent e);

    default void close(InventoryCloseEvent e) {
    }
}
