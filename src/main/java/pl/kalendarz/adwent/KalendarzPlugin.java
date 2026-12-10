package pl.kalendarz.adwent;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class KalendarzPlugin extends JavaPlugin {

    private RewardManager rewards;
    private PlayerStore store;
    private NamespacedKey fxKey;
    private final Map<UUID, OpenGui> sessions = new HashMap<>();
    private final Map<UUID, Long> lastRemind = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "rewards.yml").exists()) {
            saveResource("rewards.yml", false);
        }
        fxKey = new NamespacedKey(this, "fx");

        rewards = new RewardManager(this);
        rewards.load();
        store = new PlayerStore(this);
        store.load();

        Commands cmds = new Commands(this);
        for (String name : List.of("kalendarz", "drop", "dropadmin")) {
            PluginCommand pc = getCommand(name);
            if (pc != null) {
                pc.setExecutor(cmds);
                pc.setTabCompleter(cmds);
            }
        }
        Bukkit.getPluginManager().registerEvents(new GuiListener(this), this);

        // odświeżanie otwartego kalendarza (animacja drzwiczek + odliczanie)
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                InventoryHolder h = p.getOpenInventory().getTopInventory().getHolder();
                if (h instanceof CalendarGui g) {
                    g.refresh();
                }
            }
        }, 10L, 10L);

        // przypomnienia o nieodebranym prezencie
        Bukkit.getScheduler().runTaskTimer(this, this::reminderTick, 600L, 600L);
        // autozapis
        Bukkit.getScheduler().runTaskTimer(this, () -> store.save(), 6000L, 6000L);

        getLogger().info("Kalendarz adwentowy włączony. Rzadkości: " + rewards.list().size());
    }

    @Override
    public void onDisable() {
        for (OpenGui g : new ArrayList<>(sessions.values())) {
            g.finish();
        }
        sessions.clear();
        if (store != null) {
            store.save();
        }
    }

    // ------------------------------------------------------------------ dostęp

    public RewardManager rewards() {
        return rewards;
    }

    public PlayerStore store() {
        return store;
    }

    public Map<UUID, OpenGui> sessions() {
        return sessions;
    }

    public Map<UUID, Long> lastRemind() {
        return lastRemind;
    }

    public NamespacedKey fxKey() {
        return fxKey;
    }

    // ------------------------------------------------------------------ ustawienia

    public int days() {
        return Math.max(1, Math.min(28, getConfig().getInt("calendar.days", 24)));
    }

    public long cooldownMs() {
        return (long) (getConfig().getDouble("calendar.cooldown-hours", 24) * 3_600_000L);
    }

    public long remaining(PlayerData d) {
        if (d.lastClaim <= 0) {
            return 0;
        }
        return Math.max(0, d.lastClaim + cooldownMs() - System.currentTimeMillis());
    }

    /** Kalendarz ukończony i bez zapętlania. */
    public boolean completed(PlayerData d) {
        return !getConfig().getBoolean("calendar.loop", true) && d.progress >= days();
    }

    public boolean canClaim(PlayerData d) {
        return !completed(d) && remaining(d) == 0;
    }

    public void reloadAll() {
        reloadConfig();
        rewards.load();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof AdventGui) {
                p.closeInventory();
            }
        }
    }

    // ------------------------------------------------------------------ wiadomości

    public List<Component> lines(String key, String... kv) {
        String path = "messages." + key;
        List<String> raw;
        if (getConfig().isList(path)) {
            raw = getConfig().getStringList(path);
        } else {
            raw = List.of(getConfig().getString(path, "<red>[brak wiadomości: " + key + "]"));
        }
        String prefix = getConfig().getString("prefix", "");
        List<Component> out = new ArrayList<>();
        for (String line : raw) {
            String t = line.replace("{prefix}", prefix);
            for (int i = 0; i + 1 < kv.length; i += 2) {
                t = t.replace(kv[i], kv[i + 1]);
            }
            out.add(Msg.mm(t));
        }
        return out;
    }

    public void send(CommandSender to, String key, String... kv) {
        for (Component c : lines(key, kv)) {
            to.sendMessage(c);
        }
    }

    public void sound(Player p, Sound s, float volume, float pitch) {
        p.playSound(p.getLocation(), s, volume, pitch);
    }

    // ------------------------------------------------------------------ odbieranie prezentu

    /** Próbuje odebrać prezent: sprawdza oczekiwanie, losuje, zapisuje i uruchamia animację. */
    public boolean claim(Player p) {
        UUID id = p.getUniqueId();
        if (sessions.containsKey(id)) {
            return false;
        }
        PlayerData d = store.get(id);
        if (completed(d)) {
            send(p, "completed");
            return false;
        }
        long rem = remaining(d);
        if (rem > 0) {
            send(p, "cooldown", "{time}", Msg.duration(rem));
            sound(p, Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
            return false;
        }
        int days = days();
        boolean newCycle = d.progress >= days;
        int door = newCycle ? 0 : d.progress;

        int minIdx = 0;
        if (door == days - 1) {
            Rarity min = rewards.get(getConfig().getString("calendar.final-day-min-rarity", ""));
            if (min != null) {
                minIdx = rewards.indexOf(min);
            }
        }
        Roll roll = rewards.roll(minIdx);
        if (roll == null) {
            send(p, "no-rewards");
            return false;
        }

        if (newCycle) {
            d.resetCycle();
        }
        d.lastClaim = System.currentTimeMillis();
        d.progress = door + 1;
        d.total++;
        d.doors.put(door, roll.ref());
        store.save();
        lastRemind.remove(id);

        OpenGui gui = new OpenGui(this, p, roll, door);
        sessions.put(id, gui);
        gui.start();
        return true;
    }

    /** Wręcza nagrodę, wysyła wiadomości, tytuł, efekty i (dla rzadkich) anonimowe ogłoszenie. */
    public void deliver(Player p, Roll roll, int door) {
        Rarity r = roll.rarity();
        RewardEntry e = roll.entry();

        if (e.isCommand()) {
            String cmd = e.command.replace("%player%", p.getName());
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            } catch (Exception ex) {
                getLogger().warning("Błąd komendy nagrody '" + cmd + "': " + ex.getMessage());
            }
        } else {
            Map<Integer, ItemStack> left = p.getInventory().addItem(e.item.clone());
            if (!left.isEmpty()) {
                for (ItemStack it : left.values()) {
                    p.getWorld().dropItemNaturally(p.getLocation(), it);
                }
                send(p, "inventory-full");
            }
        }

        // wiadomość tylko dla gracza - o każdym dropie
        Component self = lines("drop-self", "{rarity}", r.bold(), "{day}", String.valueOf(door + 1)).get(0);
        p.sendMessage(self.append(e.name()));
        p.showTitle(Title.title(
                Msg.mm(r.bold()),
                Msg.mm("<gray>Dzień <white>" + (door + 1) + " <dark_gray>» ").append(e.name()),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700))));

        revealSound(p, r);
        if (r.firework) {
            fireworks(p, r);
        }

        getLogger().info(p.getName() + " odebrał dzień " + (door + 1) + ": " + roll.ref());

        // ogłoszenie dla wszystkich - anonimowe
        if (r.broadcast && getConfig().getBoolean("announce.enabled", true)) {
            boolean showItem = getConfig().getBoolean("announce.show-item", false);
            boolean snd = getConfig().getBoolean("announce.sound", true);
            List<Component> banner = lines("broadcast", "{rarity}", r.bold());
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (other.getUniqueId().equals(p.getUniqueId())) {
                    continue;
                }
                for (Component c : banner) {
                    other.sendMessage(c);
                }
                if (showItem) {
                    other.sendMessage(lines("broadcast-item").get(0).append(e.name()));
                }
                if (snd) {
                    sound(other, Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 0.7f);
                }
            }
            send(p, "drop-broadcasted");
        }
    }

    private void revealSound(Player p, Rarity r) {
        int idx = rewards.indexOf(r);
        int n = rewards.list().size();
        if (r.firework || r.broadcast) {
            sound(p, Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        } else if (idx >= n / 2) {
            sound(p, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        } else {
            sound(p, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.1f);
        }
    }

    private void fireworks(Player p, Rarity r) {
        Location loc = p.getLocation().add(0, 2.2, 0);
        Color c = r.rgb();
        for (int i = 0; i < 2; i++) {
            Firework fw = p.getWorld().spawn(loc, Firework.class);
            FireworkMeta meta = fw.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .with(i == 0 ? FireworkEffect.Type.BALL_LARGE : FireworkEffect.Type.STAR)
                    .withColor(c)
                    .withFade(Color.WHITE)
                    .trail(true)
                    .flicker(true)
                    .build());
            meta.setPower(0);
            fw.setFireworkMeta(meta);
            // znacznik: GuiListener anuluje obrażenia od tych fajerwerków
            fw.getPersistentDataContainer().set(fxKey, PersistentDataType.BYTE, (byte) 1);
            Bukkit.getScheduler().runTaskLater(this, fw::detonate, 2L + i * 8L);
        }
    }

    // ------------------------------------------------------------------ przypomnienia

    private void reminderTick() {
        if (!getConfig().getBoolean("reminder.enabled", true)) {
            return;
        }
        long interval = (long) (getConfig().getDouble("reminder.interval-minutes", 20) * 60_000L);
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.hasPermission("kalendarz.use") || sessions.containsKey(p.getUniqueId())) {
                continue;
            }
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof AdventGui) {
                continue;
            }
            if (!canClaim(store.get(p.getUniqueId()))) {
                continue;
            }
            Long last = lastRemind.get(p.getUniqueId());
            if (last == null || now - last >= interval) {
                remind(p, false);
            }
        }
    }

    public void remind(Player p, boolean join) {
        for (Component c : lines(join ? "join-available" : "reminder")) {
            p.sendMessage(c);
        }
        sound(p, Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.4f);
        lastRemind.put(p.getUniqueId(), System.currentTimeMillis());
    }
}
