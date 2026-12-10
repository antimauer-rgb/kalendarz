package pl.kalendarz.adwent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Pojedyncza nagroda: przedmiot albo komenda wykonywana z konsoli. */
public final class RewardEntry {

    public final String id;
    public double weight;
    /** Nagroda-przedmiot (null dla komendy). */
    public ItemStack item;
    /** Nagroda-komenda (null dla przedmiotu). */
    public String command;
    public ItemStack icon;
    public String display;

    private RewardEntry(String id, double weight) {
        this.id = id;
        this.weight = weight;
    }

    public static RewardEntry ofItem(String id, double weight, ItemStack item) {
        RewardEntry e = new RewardEntry(id, weight);
        e.item = item;
        return e;
    }

    public static RewardEntry ofCommand(String id, double weight, String command, ItemStack icon, String display) {
        RewardEntry e = new RewardEntry(id, weight);
        e.command = command;
        e.icon = icon;
        e.display = display;
        return e;
    }

    public boolean isCommand() {
        return command != null;
    }

    public ItemStack iconStack() {
        return (isCommand() ? icon : item).clone();
    }

    /** Nazwa do wiadomości: "8x Chleb" (nazwa przedmiotu tłumaczy się u klienta). */
    public Component name() {
        if (isCommand()) {
            return Msg.mm(display);
        }
        Component base = null;
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            base = meta.displayName();
        }
        if (base == null) {
            base = Component.translatable(item.getType().translationKey());
        }
        return Component.text(item.getAmount() + "x ", NamedTextColor.WHITE).append(base);
    }
}
