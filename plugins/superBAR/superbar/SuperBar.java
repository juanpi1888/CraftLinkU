// SPDX-License-Identifier: GPL-3.0-or-later
// superBAR, by FaigerSYS, updated by JackMD (https://github.com/ifera-mc/superBAR). Java version made in December 2026 for CraftLink U.
package superbar;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class SuperBar extends JavaPlugin implements Listener {
    static final Map<String, Function<Player, String>> VARIABLES = new ConcurrentHashMap<>();

    final Vault vault = new Vault();
    private Hud hud;
    private BukkitTask task;
    private Plugin craftlink;
    private Method wiiu;

    /** For other plugins: adds a variable of the HUD, or changes one. name: "%SOMETHING%". With null, it is removed. */
    public static void variable(String name, Function<Player, String> value) {
        if (value == null) VARIABLES.remove(name); else VARIABLES.put(name, value);
    }

    @Override public void onEnable() {
        craftlink = Bukkit.getPluginManager().getPlugin("CraftLink");
        if (craftlink != null)
            try { wiiu = craftlink.getClass().getMethod("isWiiU", Player.class); } catch (NoSuchMethodException x) { craftlink = null; }
        try { load(); } catch (IOException x) {
            getLogger().severe(x.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        for (Player p : Bukkit.getOnlinePlayers()) hud.add(p);
        Bukkit.getScheduler().runTask(this, () -> {   // when every plugin is ready
            vault.find();
            if (!vault.groups().isEmpty()) try { load(); } catch (IOException x) { getLogger().warning(x.getMessage()); }
        });
    }

    @Override public void onDisable() { if (hud != null) hud.clear(); }

    private void load() throws IOException {
        Settings s = Settings.load(this, vault.groups());
        if (hud == null) hud = new Hud(this, s); else hud.settings = s;
        if (!s.wiiu) hud.clear();
        if (task != null) task.cancel();
        task = Bukkit.getScheduler().runTaskTimer(this, hud, s.timer, s.timer);
    }

    boolean onWiiU(Player p) {
        try { return craftlink != null && (Boolean) wiiu.invoke(craftlink, p); } catch (ReflectiveOperationException x) { return false; }
    }

    boolean may(CommandSender s, String what) { return s.hasPermission("superbar") || s.hasPermission("superbar." + what); }

    @EventHandler(priority = EventPriority.MONITOR) public void join(PlayerJoinEvent e) { hud.add(e.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR) public void quit(PlayerQuitEvent e) { hud.remove(e.getPlayer()); }

    /** The messages look like those of Minecraft. */
    private static boolean say(CommandSender s, String text) { s.sendMessage(text); return true; }
    private static boolean fail(CommandSender s, String text) { return say(s, ChatColor.RED + text); }
    private static boolean denied(CommandSender s) {
        return fail(s, "You do not have permission to use this command");
    }

    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String what = a.length == 0 ? "help" : a[0].toLowerCase(Locale.ROOT);
        if (!may(s, "cmd")) return denied(s);
        switch (what) {
            case "help":
                if (!may(s, "help")) return denied(s);
                s.sendMessage(ChatColor.DARK_GREEN + "--- Help of superBAR, by FaigerSYS ---");
                say(s, "/sb on - shows the information");
                say(s, "/sb off - hides it");
                if (may(s, "change")) say(s, "/sb set <setting> <value> - changes a setting");
                if (may(s, "reload")) say(s, "/sb reload - reads the settings again");
                return true;
            case "reload":
                if (!may(s, "reload")) return denied(s);
                return !reload(s) || say(s, "Settings reloaded");
            case "enable": case "on": case "disable": case "off":
                if (!may(s, "switch") || !may(s, "use")) return denied(s);
                if (!(s instanceof Player)) return fail(s, "Only players can use this command");
                boolean on = what.equals("enable") || what.equals("on");
                hud.show((Player) s, on);
                return on ? say(s, "Information shown") : say(s, "Information hidden");
            case "set": case "change":
                if (!may(s, "change")) return denied(s);
                if (a.length < 3) {
                    fail(s, "Usage: /sb set <setting> <value>");
                    s.sendMessage(String.join(", ", Settings.KEYS));
                    return true;
                }
                if (!Settings.KEYS.contains(a[1])) return fail(s, "There is no setting called " + a[1]);
                String v = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
                try { Settings.set(this, a[1], v); } catch (IOException x) { s.sendMessage(ChatColor.RED + x.getMessage()); return true; }
                return !reload(s) || say(s, a[1] + " is now " + v);
            default: return fail(s, "Unknown command. Try /sb help");
        }
    }

    /** False: the settings cannot be read, and the old ones stay. */
    private boolean reload(CommandSender s) {
        vault.find();
        try { load(); return true; } catch (IOException x) { s.sendMessage(ChatColor.RED + x.getMessage()); return false; }
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        List<String> l = new ArrayList<>();
        Collection<String> from = a.length == 1 ? Arrays.asList("help", "on", "off", "set", "reload") : a.length == 2 && (a[0].equalsIgnoreCase("set") || a[0].equalsIgnoreCase("change")) ? Settings.KEYS : l;
        for (String x : new ArrayList<>(from)) if (x.startsWith(a[a.length - 1].toLowerCase(Locale.ROOT))) l.add(x);
        return l;
    }
}
