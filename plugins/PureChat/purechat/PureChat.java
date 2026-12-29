// PureChat, by 64FF00 (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package purechat;

import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.command.*;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import pureperms.PPGroupChangedEvent;
import pureperms.PurePerms;

public final class PureChat extends JavaPlugin implements Listener, TabExecutor {
    private static final Pattern TAG = Pattern.compile("\\{(display_name|msg|prefix|suffix|world|faction|fac_name|fac_rank)}");
    private static final String TEAM = "pch.";
    private static final char NONE = '\u0000', NAME = '\u0001', MSG = '\u0002';   // the names of the worlds have dots; the place of the name and of the message
    private static final int ROOM = 16, LONG = 24;   // letters that a team admits at each side; those of a prefix

    private final Map<UUID, String> chat = new ConcurrentHashMap<>();   // the messages do not come in the main thread
    private final Set<UUID> colors = ConcurrentHashMap.newKeySet();
    private YamlConfiguration config;
    private Words words = new Words("auto");
    private Plugin factions;
    private Method factionOf, rankOf;
    private int number;

    @Override public void onEnable() {
        saveDefaultConfig();
        reloadConfig();
        factions = Bukkit.getPluginManager().getPlugin("FactionsPro");
        if (factions != null) try {
            factionOf = factions.getClass().getMethod("factionOf", String.class);
            rankOf = factions.getClass().getMethod("rankOf", String.class);
        } catch (NoSuchMethodException x) { factions = null; }
        for (String c : getDescription().getCommands().keySet()) { getCommand(c).setExecutor(this); getCommand(c).setTabCompleter(this); }
        Bukkit.getPluginManager().registerEvents(this, this);
        clean();
        Bukkit.getScheduler().runTaskTimer(this, this::everybody, 1, 20);
    }

    @Override public void onDisable() { clean(); }

    private void everybody() { for (Player p : Bukkit.getOnlinePlayers()) update(p); }

    // ---------------------------------------------------------------- config.yml
    @Override public FileConfiguration getConfig() { if (config == null) reloadConfig(); return config; }

    /** /ppreload uses it too. A file with mistakes does not replace what there was. */
    @Override public void reloadConfig() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator(NONE);
        try { y.load(new File(getDataFolder(), "config.yml")); } catch (IOException | InvalidConfigurationException x) {
            getLogger().warning("config.yml cannot be read: " + x.getMessage());
            if (config != null) return;
            y = new YamlConfiguration();
            y.options().pathSeparator(NONE);
            y.set("broken", true);
        }
        config = y;
        words = new Words(y.getString("messages-language", "en"));
    }

    private boolean save() {
        if (config.getBoolean("broken")) return false;
        Path f = new File(getDataFolder(), "config.yml").toPath(), t = f.resolveSibling("config.yml.new");
        try {
            Files.write(t, config.saveToString().getBytes(StandardCharsets.UTF_8));
            Files.move(t, f, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException x) { getLogger().warning(x.getMessage()); return false; }
    }

    private String format(String group, String world, String what) {
        String g = "groups" + NONE + group + NONE, t = world == null ? null : config.getString(g + "worlds" + NONE + world + NONE + what);
        if (t == null) t = config.getString(g + what);
        return t != null ? t : what.equals("chat") ? "{prefix}&8[" + group + "]&r <{display_name}{suffix}> {msg}" : "{prefix}&8[" + group + "]&r {faction}{display_name}{suffix}";
    }

    // ---------------------------------------------------------------- the tags
    private static String node(Player p, String n) {
        Object t = PurePerms.getInstance().getNode(p.getName(), n);
        return t == null ? "" : String.valueOf(t);
    }

    private String faction(Method m, Player p) {
        try { Object t = factions == null || !factions.isEnabled() ? null : m.invoke(factions, p.getName()); return t == null ? "" : String.valueOf(t); } catch (ReflectiveOperationException x) { return ""; }
    }

    /** All the tags at once: what is inside one is never looked at again. */
    private String fill(String format, Player p, boolean faction) {
        Matcher m = TAG.matcher(ChatColor.translateAlternateColorCodes('&', format.replace(NAME, ' ').replace(MSG, ' ')));
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            String t;
            switch (m.group(1)) {
                case "display_name": t = String.valueOf(NAME); break;
                case "msg": t = String.valueOf(MSG); break;
                case "prefix": case "suffix": t = node(p, m.group(1)).replace(NAME, ' ').replace(MSG, ' '); break;
                case "world": t = p.getWorld().getName(); break;
                case "fac_name": t = faction(factionOf, p); break;
                case "fac_rank": t = faction(rankOf, p); break;
                default: t = faction ? faction(factionOf, p) : ""; if (!t.isEmpty()) t = "[" + t + "] ";
            }
            m.appendReplacement(b, Matcher.quoteReplacement(t));
        }
        return m.appendTail(b).toString();
    }

    private static String cut(String t) {
        if (t.length() > ROOM) t = t.substring(0, ROOM);
        return t.endsWith("\u00a7") ? t.substring(0, t.length() - 1) : t;
    }

    private void update(Player p) {
        PurePerms perms = PurePerms.getInstance();
        if (perms == null) return;
        String group = perms.getGroup(p.getName()), w = config.getBoolean("enable-multiworld-chat") ? p.getWorld().getName() : null;
        if (group == null) return;
        String t = fill(format(group, w, "chat"), p, true).replace("%", "%%");
        chat.put(p.getUniqueId(), t.replace(String.valueOf(NAME), "%1$s").replace(String.valueOf(MSG), "%2$s"));
        if (p.hasPermission("pchat.coloredMessages")) colors.add(p.getUniqueId()); else colors.remove(p.getUniqueId());
        String before = "", after = "";
        if (config.getBoolean("nametags", true)) {
            String f = format(group, w, "nametag");
            String[] s = sides(fill(f, p, true));
            if (s[0].length() > ROOM && f.contains("{faction}")) {   // it does not fit before the name: after it
                String[] no = sides(fill(f, p, false));
                s = new String[] {no[0], no[1] + " [" + faction(factionOf, p) + "]"};
            }
            before = cut(s[0]);
            after = cut(s[1]);
        }
        tag(p.getName(), before, after);
    }

    private static String[] sides(String t) {
        t = t.replace(String.valueOf(MSG), "");
        int i = t.indexOf(NAME);
        return i < 0 ? new String[] {"", ""} : new String[] {t.substring(0, i), t.substring(i + 1).replace(String.valueOf(NAME), "")};
    }

    // ---------------------------------------------------------------- the names over the heads
    private static Scoreboard board() { return Bukkit.getScoreboardManager().getMainScoreboard(); }

    private static void clean() { for (Team t : new ArrayList<>(board().getTeams())) if (t.getName().startsWith(TEAM)) t.unregister(); }

    private static void leave(Team t, String player) { t.removeEntry(player); if (t.getSize() == 0) t.unregister(); }

    /** All those who have the same around their names are in one team. */
    private void tag(String player, String before, String after) {
        Team was = board().getEntryTeam(player);
        if (was != null && was.getName().startsWith(TEAM) && was.getPrefix().equals(before) && was.getSuffix().equals(after)) return;
        if (was != null && !was.getName().startsWith(TEAM) && !was.getName().startsWith("fac.")) return;   // of the server or of another plugin
        if (was != null && was.getName().startsWith("fac.") && was.getPrefix().equals(before) && was.getSuffix().equals(after)) return;   // FactionsPro already does the same
        if (before.isEmpty() && after.isEmpty()) { if (was != null && was.getName().startsWith(TEAM)) leave(was, player); return; }
        if (was != null) leave(was, player);
        Team t = null;
        for (Team q : board().getTeams()) if (q.getName().startsWith(TEAM) && q.getPrefix().equals(before) && q.getSuffix().equals(after)) t = q;
        if (t == null) {
            while (board().getTeam(TEAM + number) != null) number++;
            t = board().registerNewTeam(TEAM + number);
            t.setPrefix(before);
            t.setSuffix(after);
        }
        t.addEntry(player);
    }

    @EventHandler(priority = EventPriority.HIGH) public void on(PlayerJoinEvent e) { update(e.getPlayer()); }

    @EventHandler(priority = EventPriority.HIGH) public void on(PlayerQuitEvent e) {
        chat.remove(e.getPlayer().getUniqueId());
        colors.remove(e.getPlayer().getUniqueId());
        Team t = board().getEntryTeam(e.getPlayer().getName());
        if (t != null && t.getName().startsWith(TEAM)) leave(t, e.getPlayer().getName());
    }

    @EventHandler public void on(PPGroupChangedEvent e) {
        Player p = Bukkit.getPlayerExact(e.getPlayerName());
        if (p != null) update(p);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true) public void on(AsyncPlayerChatEvent e) {
        String f = chat.get(e.getPlayer().getUniqueId()), t = e.getMessage();
        t = colors.contains(e.getPlayer().getUniqueId()) ? ChatColor.translateAlternateColorCodes('&', t) : t.replace("\u00a7", "");
        if (!ChatColor.stripColor(t).trim().isEmpty()) e.setMessage(t);
        if (f != null) e.setFormat(f);
    }

    // ---------------------------------------------------------------- commands
    private boolean say(CommandSender s, String k, Object... a) { s.sendMessage(words.get(s, k, a)); return true; }
    private boolean bad(CommandSender s, String k, Object... a) { s.sendMessage(ChatColor.RED + words.get(s, k, a)); return true; }

    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String n = c.getName();
        if (!s.hasPermission("pchat.command." + n)) return bad(s, "no-permission");
        if (n.equals("setprefix") || n.equals("setsuffix")) {
            if (!(s instanceof Player)) return bad(s, "in-game");
            if (a.length == 0) return bad(s, "usage", c.getUsage());
            String t = String.join(" ", a).replace("{BLANK}", " "), what = n.substring(3);
            if (a.length == 1 && a[0].equalsIgnoreCase("off")) { PurePerms.getInstance().setNode(s.getName(), what, null); return say(s, "nothing"); }
            if (t.length() > LONG) return bad(s, "long", LONG);
            t = s.hasPermission("pchat.coloredMessages") ? ChatColor.translateAlternateColorCodes('&', t) : t.replace("\u00a7", "");
            if (!t.equals(ChatColor.stripColor(t))) t += ChatColor.RESET;
            PurePerms.getInstance().setNode(s.getName(), what, t + (what.equals("prefix") && !ChatColor.stripColor(t).endsWith(" ") ? " " : ""));
            return say(s, what, t + ChatColor.RESET);
        }
        if (a.length < 3) return bad(s, "usage", c.getUsage());
        String group = null, world = null, what = n.equals("setformat") ? "chat" : "nametag";
        for (String g : PurePerms.getInstance().getGroups()) if (g.equalsIgnoreCase(a[0])) group = g;
        if (group == null) return bad(s, "no-group", a[0]);
        if (!a[1].equalsIgnoreCase("global") && !a[1].equalsIgnoreCase("null")) {
            World w = Bukkit.getWorld(a[1]);
            if (w == null) return bad(s, "no-world", a[1]);
            world = w.getName();
        }
        String t = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
        if (!t.contains("{display_name}")) return bad(s, "no-name");
        if (what.equals("chat") && !t.contains("{msg}")) return bad(s, "no-msg");
        config.set("groups" + NONE + group + NONE + (world == null ? "" : "worlds" + NONE + world + NONE) + what, t);
        if (!save()) return bad(s, "failed");
        everybody();
        Command.broadcastCommandMessage(s, words.get(s, n.substring(3), group));
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        List<String> l = new ArrayList<>(), from = new ArrayList<>();
        if (!s.hasPermission("pchat.command." + c.getName())) return l;
        if (c.getName().equals("setprefix") || c.getName().equals("setsuffix")) from.add("off");
        else if (a.length == 1) from.addAll(PurePerms.getInstance().getGroups());
        else if (a.length == 2) { from.add("global"); for (World w : Bukkit.getWorlds()) from.add(w.getName()); }
        else from.addAll(Arrays.asList("{prefix}", "{display_name}", "{suffix}", "{faction}", "{fac_name}", "{fac_rank}", "{world}", "{msg}"));
        for (String q : from) if (q.toLowerCase(Locale.ROOT).startsWith(a[a.length - 1].toLowerCase(Locale.ROOT))) l.add(q);
        return l;
    }
}
