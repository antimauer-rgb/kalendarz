package pl.kalendarz.adwent;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /kalendarz, /drop, /dropadmin */
public final class Commands implements TabExecutor {

    private final KalendarzPlugin plugin;

    public Commands(KalendarzPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "kalendarz" -> calendar(sender, args);
            case "drop" -> drop(sender);
            case "dropadmin" -> admin(sender, args);
            default -> {
            }
        }
        return true;
    }

    private void calendar(CommandSender s, String[] args) {
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "reload" -> {
                if (!s.hasPermission("kalendarz.admin")) {
                    plugin.send(s, "no-permission");
                    return;
                }
                plugin.reloadAll();
                plugin.send(s, "reloaded");
            }
            case "pomoc", "help" -> {
                plugin.send(s, "help");
                if (s.hasPermission("kalendarz.admin")) {
                    plugin.send(s, "admin-help");
                }
            }
            case "odbierz", "claim", "open" -> {
                if (!(s instanceof Player p)) {
                    plugin.send(s, "player-only");
                    return;
                }
                plugin.claim(p);
            }
            case "info", "status" -> {
                if (!(s instanceof Player p)) {
                    plugin.send(s, "player-only");
                    return;
                }
                PlayerData d = plugin.store().get(p.getUniqueId());
                String state;
                if (plugin.completed(d)) {
                    state = "<green>ukończony";
                } else if (plugin.remaining(d) == 0) {
                    state = "<green><bold>gotowy do odebrania!";
                } else {
                    state = "<yellow>za " + Msg.duration(plugin.remaining(d));
                }
                plugin.send(p, "status",
                        "{progress}", String.valueOf(Math.min(d.progress, plugin.days())),
                        "{days}", String.valueOf(plugin.days()),
                        "{state}", state);
            }
            default -> {
                if (!(s instanceof Player p)) {
                    plugin.send(s, "player-only");
                    return;
                }
                plugin.sound(p, Sound.BLOCK_CHEST_OPEN, 0.6f, 1.3f);
                p.openInventory(new CalendarGui(plugin, p).getInventory());
            }
        }
    }

    private void drop(CommandSender s) {
        if (!(s instanceof Player p)) {
            plugin.send(s, "player-only");
            return;
        }
        plugin.sound(p, Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);
        p.openInventory(new DropGui(plugin, p, false, false).getInventory());
    }

    private void admin(CommandSender s, String[] args) {
        if (!s.hasPermission("kalendarz.admin")) {
            plugin.send(s, "no-permission");
            return;
        }
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "reload" -> {
                plugin.reloadAll();
                plugin.send(s, "reloaded");
            }
            case "reset", "skip" -> {
                if (args.length < 2) {
                    plugin.send(s, "admin-help");
                    return;
                }
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t == null) {
                    plugin.send(s, "unknown-player");
                    return;
                }
                if (sub.equals("reset")) {
                    plugin.store().reset(t.getUniqueId());
                    plugin.send(s, "reset-done", "{player}", t.getName());
                } else {
                    plugin.store().get(t.getUniqueId()).lastClaim = 0;
                    plugin.store().save();
                    plugin.send(s, "skip-done", "{player}", t.getName());
                }
            }
            case "pomoc", "help" -> plugin.send(s, "admin-help");
            default -> {
                if (!(s instanceof Player p)) {
                    plugin.send(s, "admin-help");
                    return;
                }
                plugin.sound(p, Sound.BLOCK_CHEST_OPEN, 0.6f, 1.0f);
                p.openInventory(new DropGui(plugin, p, true, false).getInventory());
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        String name = cmd.getName().toLowerCase(Locale.ROOT);
        if (args.length == 1) {
            List<String> opts = new ArrayList<>();
            if (name.equals("kalendarz")) {
                opts.addAll(List.of("odbierz", "info", "pomoc"));
                if (sender.hasPermission("kalendarz.admin")) {
                    opts.add("reload");
                }
            } else if (name.equals("dropadmin") && sender.hasPermission("kalendarz.admin")) {
                opts.addAll(List.of("reload", "reset", "skip", "pomoc"));
            }
            for (String o : opts) {
                if (o.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(o);
                }
            }
        } else if (args.length == 2 && name.equals("dropadmin") && sender.hasPermission("kalendarz.admin")
                && (args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("skip"))) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(p.getName());
                }
            }
        }
        return out;
    }
}
