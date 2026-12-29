// PurePerms, by 64FF00 and ProjectInfinity (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package pureperms;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.command.*;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.permissions.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class PurePerms extends JavaPlugin implements Listener, TabExecutor {
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N}_-]{1,24}"), PLAYER = Pattern.compile("\\w{1,16}"), PERMISSION = Pattern.compile("-?(\\*|[\\w:-]+(\\.[\\w:-]+)*(\\.\\*)?)");
    private static final String OURS = "pureperms.player.";
    private static final int PAGE = 8;
    private static PurePerms instance;

    /** What a player has been given. */
    private static final class Given {
        PermissionAttachment with;
        Map<String, Boolean> what;
        String group;
    }

    private final Map<UUID, Given> given = new HashMap<>();
    private Store store;
    private Words words;
    private Plugin craftlink;
    private Method logged;

    public static PurePerms getInstance() { return instance; }

    @Override public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "groups.yml").exists()) saveResource("groups.yml", false);
        words = new Words(getConfig().getString("messages-language", "en"));
        craftlink = Bukkit.getPluginManager().getPlugin("CraftLink");
        if (craftlink != null) try { logged = craftlink.getClass().getMethod("isLoggedIn", Player.class); } catch (NoSuchMethodException x) { craftlink = null; }
        try { store = new Store(getDataFolder()); } catch (IOException | InvalidConfigurationException x) {
            getLogger().severe("The files cannot be read, so the plugin stops and does not touch them: " + x.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        instance = this;
        for (String c : getDescription().getCommands().keySet()) { getCommand(c).setExecutor(this); getCommand(c).setTabCompleter(this); }
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::everybody, 1, 20);   // who logs in, and plugins that register permissions later
    }

    @Override public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) drop(p);
        instance = null;
    }

    // ---------------------------------------------------------------- for other plugins
    /** The name of the group of a player, connected or not. */
    public String getGroup(String player) {
        Player p = Bukkit.getPlayerExact(player);
        Group g = store.of(player, p == null ? null : world(p));
        return g == null ? null : g.name;
    }

    public List<String> getGroups() {
        List<String> l = new ArrayList<>();
        for (Group g : store.groups.values()) l.add(g.name);
        return l;
    }

    /** Something that another plugin keeps in players.yml, like the prefix of PureChat. */
    public Object getNode(String player, String node) {
        Member m = store.members.get(Store.key(player));
        return m == null ? null : m.nodes.get(node);
    }

    public void setNode(String player, String node, Object value) {
        if (Arrays.asList("group", "permissions", "worlds").contains(node)) throw new IllegalArgumentException(node);
        if (value == null) store.open(player).nodes.remove(node); else store.open(player).nodes.put(node, value);
        saveMembers();
        Bukkit.getPluginManager().callEvent(new PPGroupChangedEvent(player, getGroup(player)));
    }

    // ---------------------------------------------------------------- giving the permissions
    private boolean byWorlds() { return getConfig().getBoolean("enable-multiworld-perms"); }

    private String world(Player p) { return byWorlds() ? p.getWorld().getName() : null; }

    /** Somebody who has not written the password yet could be anyone. */
    private boolean in(Player p) {
        try { return craftlink == null || (Boolean) logged.invoke(craftlink, p); } catch (ReflectiveOperationException x) { return true; }
    }

    private static void add(Map<String, Boolean> m, String n) {
        boolean yes = !n.startsWith("-");
        if (!yes) n = n.substring(1);
        if (!n.endsWith("*")) { m.remove(n); m.put(n, yes); return; }
        String start = n.substring(0, n.length() - 1);
        for (Permission q : Bukkit.getPluginManager().getPermissions()) {
            if (!q.getName().startsWith(start) || q.getName().startsWith(OURS)) continue;
            if (yes && (q.getDefault() == PermissionDefault.FALSE || q.getDefault() == PermissionDefault.NOT_OP)) continue;   // operators do not have it either
            m.remove(q.getName());
            m.put(q.getName(), yes);
        }
    }

    private Map<String, Boolean> due(Player p) {
        String w = world(p);
        Map<String, Boolean> m = new LinkedHashMap<>();
        for (String n : store.of(store.of(p.getName(), w), w)) add(m, n);
        Member u = store.members.get(Store.key(p.getName()));
        if (u != null) {
            for (String n : u.permissions) add(m, n);
            if (w != null && u.worlds.containsKey(w)) for (String n : u.worlds.get(w).permissions) add(m, n);
        }
        if (p.isOp()) m.values().removeIf(v -> !v);
        return m;
    }

    private void everybody() { for (Player p : Bukkit.getOnlinePlayers()) update(p); }

    /** One permission with all the others inside: that way the server only counts them once. */
    private void update(Player p) {
        if (!in(p)) { drop(p); return; }
        Given g = given.computeIfAbsent(p.getUniqueId(), k -> new Given());
        Map<String, Boolean> m = due(p);
        Group now = store.of(p.getName(), world(p));
        if (!m.equals(g.what)) {
            String n = OURS + p.getUniqueId();
            if (g.with != null) g.with.remove();
            Bukkit.getPluginManager().removePermission(n);
            Bukkit.getPluginManager().addPermission(new Permission(n, "PurePerms", PermissionDefault.FALSE, m));
            g.with = p.addAttachment(this, n, true);
            g.what = m;
        }
        String name = now == null ? "" : now.name;
        if (!name.equals(g.group)) { g.group = name; Bukkit.getPluginManager().callEvent(new PPGroupChangedEvent(p.getName(), name)); }
    }

    private void drop(Player p) {
        Given g = given.remove(p.getUniqueId());
        if (g == null) return;
        if (g.with != null) try { g.with.remove(); } catch (IllegalArgumentException x) { /* already gone */ }
        Bukkit.getPluginManager().removePermission(OURS + p.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerJoinEvent e) { update(e.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR) public void on(PlayerQuitEvent e) { drop(e.getPlayer()); }
    @EventHandler(priority = EventPriority.LOWEST) public void on(PlayerChangedWorldEvent e) { update(e.getPlayer()); }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true) public void on(PlayerCommandPreprocessEvent e) {
        if (!getConfig().getBoolean("disable-op")) return;
        String c = e.getMessage().replaceFirst("^/\\s*", "").split("\\s", 2)[0].toLowerCase(Locale.ROOT);
        if (!c.substring(c.indexOf(':') + 1).equals("op")) return;
        e.setCancelled(true);
        bad(e.getPlayer(), "op");
    }

    // ---------------------------------------------------------------- nobody gives more than they have
    private static boolean console(CommandSender s) { return s instanceof ConsoleCommandSender || s instanceof RemoteConsoleCommandSender; }

    private boolean superior(Group g) {
        for (String n : getConfig().getStringList("superadmin-ranks")) if (g == store.group(n)) return true;
        return false;
    }

    /** Whether this group can be changed by this person. If not, it says why. */
    private boolean mine(CommandSender s, Group g) {
        if (console(s) || !superior(g)) return true;
        return bad(s, "console", g.name);
    }

    private boolean covers(CommandSender s, Collection<String> l) {
        if (console(s) || s.isOp()) return true;
        for (String n : l) {
            if (n.startsWith("-")) continue;
            boolean has = !n.endsWith("*") && s.hasPermission(n);
            if (n.endsWith("*") && n.length() > 1) {
                Map<String, Boolean> m = new HashMap<>();
                add(m, n);
                has = s.hasPermission(n) || !m.isEmpty() && m.keySet().stream().allMatch(s::hasPermission);
            }
            if (!has) return bad(s, "more", n);
        }
        return true;
    }

    /** What a group gives in every world. */
    private List<String> everything(Group g) {
        List<String> l = new ArrayList<>();
        for (Group o : store.family(g)) { l.addAll(o.permissions); for (Group.World w : o.worlds.values()) l.addAll(w.permissions); }
        return l;
    }

    private boolean over(Group g) {   // above it there is one of those of the console
        for (Group o : store.family(g)) if (superior(o)) return true;
        return false;
    }

    // ---------------------------------------------------------------- commands
    private boolean say(CommandSender s, String k, Object... a) { s.sendMessage(words.get(s, k, a)); return true; }
    private boolean bad(CommandSender s, String k, Object... a) { s.sendMessage(ChatColor.RED + words.get(s, k, a)); return false; }
    private void head(CommandSender s, String k, Object... a) { s.sendMessage(ChatColor.DARK_GREEN + words.get(s, k, a)); }
    private void done(CommandSender s, String k, Object... a) { Command.broadcastCommandMessage(s, words.get(s, k, a)); }

    private void saveMembers() { try { store.saveMembers(); } catch (IOException x) { getLogger().warning("players.yml could not be saved: " + x.getMessage()); } }

    private void groupsChanged() {
        try { store.saveGroups(); } catch (IOException x) { getLogger().warning("groups.yml could not be saved: " + x.getMessage()); }
        everybody();
    }

    private Group group(CommandSender s, String n) {
        Group g = store.group(n);
        if (g == null) bad(s, "no-group", n);
        return g;
    }

    private Group parent(Group g, String p) { for (String n : g.parents) if (store.group(n) == store.group(p)) return store.group(n); return null; }

    /** The name with its capital letters if it is connected or known. */
    private String player(CommandSender s, String n) {
        Player p = Bukkit.getPlayerExact(n);
        if (p != null) return p.getName();
        if (!PLAYER.matcher(n).matches()) { bad(s, "no-player", n); return null; }
        Member m = store.members.get(Store.key(n));
        return m == null ? n : m.name;
    }

    private boolean touches(CommandSender s, String player) {   // only an operator changes an operator
        if (console(s) || s.isOp()) return true;
        for (org.bukkit.OfflinePlayer o : Bukkit.getOperators()) if (player.equalsIgnoreCase(o.getName())) return bad(s, "is-op", player);
        return true;
    }

    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String n = c.getName();
        if (!s.hasPermission("pperms.command." + n)) return !bad(s, "no-permission");
        int[] many = {0, 0};
        switch (n) {
            case "addgroup": case "rmgroup": many = new int[] {1, 1}; break;
            case "addparent": case "rmparent": many = new int[] {2, 2}; break;
            case "defgroup": case "grpinfo": case "usrinfo": case "fperms": many = new int[] {1, 2}; break;
            case "listgperms": case "listuperms": many = new int[] {1, 3}; break;
            case "setgperm": case "unsetgperm": case "setuperm": case "unsetuperm": case "setgroup": many = new int[] {2, 3}; break;
            default:
        }
        if (a.length < many[0] || a.length > many[1]) return !bad(s, "usage", c.getUsage());
        String w = null;
        if (many[1] > many[0] && a.length == many[1] && !n.equals("fperms")) {   // the last one is a world
            World q = Bukkit.getWorld(a[a.length - 1]);
            if (q == null) return !bad(s, "no-world", a[a.length - 1]);
            if (!byWorlds()) return !bad(s, "worlds-off");
            w = q.getName();
        }
        switch (n) {
            case "ppinfo": return say(s, "info", getDescription().getVersion(), "64FF00, ProjectInfinity");
            case "ppreload":
                try {
                    Store now = new Store(getDataFolder());
                    reloadConfig();
                    words = new Words(getConfig().getString("messages-language", "en"));
                    store = now;
                } catch (IOException | InvalidConfigurationException x) { return !bad(s, "failed", String.valueOf(x.getMessage()).split("\n")[0]); }
                Plugin chat = Bukkit.getPluginManager().getPlugin("PureChat");
                if (chat != null) chat.reloadConfig();
                everybody();
                for (Player p : Bukkit.getOnlinePlayers()) Bukkit.getPluginManager().callEvent(new PPGroupChangedEvent(p.getName(), getGroup(p.getName())));
                done(s, "reloaded");
                return true;
            case "groups":
                head(s, "groups", store.groups.size());
                s.sendMessage(String.join(", ", getGroups()));
                return true;
            case "fperms": {
                Plugin p = null;
                for (Plugin q : Bukkit.getPluginManager().getPlugins()) if (q.getName().equalsIgnoreCase(a[0])) p = q;
                List<String> l = new ArrayList<>();
                if (p != null) for (Permission q : p.getDescription().getPermissions()) l.add(q.getName());
                else if (a[0].equalsIgnoreCase("minecraft") || a[0].equalsIgnoreCase("bukkit")) {
                    for (Permission q : Bukkit.getPluginManager().getPermissions()) if (q.getName().startsWith(a[0].toLowerCase(Locale.ROOT) + ".")) l.add(q.getName());
                } else return !bad(s, "no-plugin", a[0]);
                return page(s, p == null ? a[0] : p.getName(), l, a, 1);
            }
            case "usrinfo": case "listuperms": case "setuperm": case "unsetuperm": case "setgroup": return people(s, n, a, w);
            default: return group(s, n, a, w);
        }
    }

    private boolean page(CommandSender s, String who, List<String> l, String[] a, int at) {
        if (l.isEmpty()) return say(s, "none", who);
        Collections.sort(l);
        int size = s instanceof Player ? PAGE : 48, all = (l.size() + size - 1) / size, i = 1;
        if (a.length > at) try { i = Math.max(1, Math.min(all, Integer.parseInt(a[at]))); } catch (NumberFormatException x) { /* the first one */ }
        head(s, "list", who, i, all);
        for (String t : l.subList((i - 1) * size, Math.min(l.size(), i * size))) s.sendMessage(t);
        return true;
    }

    private boolean people(CommandSender s, String n, String[] a, String w) {
        String p = player(s, a[0]);
        if (p == null) return true;
        Group is = store.of(p, w);
        Member m = store.members.get(Store.key(p));
        if (n.equals("usrinfo")) {
            head(s, "player", p);
            say(s, "in-group", is == null ? "-" : is.name);
            return say(s, "online", words.get(s, Bukkit.getPlayerExact(p) != null ? "yes" : "no"));
        }
        if (n.equals("listuperms")) {
            List<String> l = m == null ? new ArrayList<>() : new ArrayList<>(m.permissions);
            if (m != null && w != null && m.worlds.containsKey(w)) l.addAll(m.worlds.get(w).permissions);
            return page(s, p, l, a, 1);
        }
        if (!touches(s, p) || is != null && !mine(s, is)) return true;
        if (n.equals("setgroup")) {
            Group g = group(s, a[1]);
            if (g == null || !mine(s, g) || !console(s) && over(g) && !mine(s, store.family(g).stream().filter(this::superior).findFirst().get()) || !covers(s, everything(g))) return true;
            if (w == null) store.open(p).group = g.name; else store.open(p).world(w).group = g.name;
            saveMembers();
            Player on = Bukkit.getPlayerExact(p);
            if (on != null) { update(on); if (on != s && in(on)) say(on, "you", g.name); }
            done(s, "changed", p, g.name);
            return true;
        }
        String q = a[1];
        if (!PERMISSION.matcher(q).matches()) return !bad(s, "bad-permission", q);
        boolean yes = n.equals("setuperm");
        Set<String> l = m == null || w != null && !m.worlds.containsKey(w) ? Collections.emptySet() : m.own(w);
        if (yes == l.contains(q)) return !bad(s, yes ? "has" : "has-not", q, p);
        if (yes ? !covers(s, Collections.singleton(q)) : q.startsWith("-") && !covers(s, Collections.singleton(q.substring(1)))) return true;
        if (yes) { l = store.open(p).own(w); l.remove(q.startsWith("-") ? q.substring(1) : "-" + q); l.add(q); } else l.remove(q);
        saveMembers();
        Player on = Bukkit.getPlayerExact(p);
        if (on != null) update(on);
        done(s, yes ? "gave" : "took", q, p);
        return true;
    }

    private boolean group(CommandSender s, String n, String[] a, String w) {
        if (n.equals("addgroup")) {
            if (!NAME.matcher(a[0]).matches()) return !bad(s, "bad-name", a[0]);
            if (store.group(a[0]) != null) return !bad(s, "exists", store.group(a[0]).name);
            for (String q : getConfig().getStringList("superadmin-ranks")) if (q.equalsIgnoreCase(a[0]) && !console(s)) return !bad(s, "console", q);
            store.groups.put(Store.key(a[0]), new Group(a[0]));
            groupsChanged();
            done(s, "added", a[0]);
            return true;
        }
        Group g = group(s, a[0]);
        if (g == null) return true;
        if (n.equals("grpinfo")) {
            head(s, "group", g.name);
            if (!g.alias.isEmpty()) say(s, "alias", g.alias);
            say(s, "for-new", words.get(s, store.first(w) == g ? "yes" : "no"));
            return say(s, "parents", g.parents.isEmpty() ? "-" : String.join(", ", g.parents));
        }
        if (n.equals("listgperms")) return page(s, g.name, new ArrayList<>(new LinkedHashSet<>(store.of(g, w))), a, 1);
        if (!mine(s, g)) return true;
        switch (n) {
            case "rmgroup":
                if (store.first(null) == g) return !bad(s, "is-default", g.name);
                if (!covers(s, everything(g))) return true;
                store.groups.remove(Store.key(g.name));
                for (Group o : store.groups.values()) o.parents.removeIf(q -> q.equalsIgnoreCase(g.name) || !g.alias.isEmpty() && q.equalsIgnoreCase(g.alias));
                for (Member m : store.members.values()) {
                    if (g.name.equalsIgnoreCase(m.group)) m.group = null;   // if another one is made with that name, they are not in it
                    for (Member.World q : m.worlds.values()) if (g.name.equalsIgnoreCase(q.group)) q.group = null;
                }
                saveMembers();
                groupsChanged();
                done(s, "removed", g.name);
                return true;
            case "defgroup":
                if (!console(s) && over(g)) return !bad(s, "console", g.name);
                if (!covers(s, everything(g))) return true;
                for (Group o : store.groups.values()) if (w == null) o.first = false; else if (o.worlds.containsKey(w)) o.worlds.get(w).first = false;
                if (w == null) g.first = true; else g.world(w).first = true;
                groupsChanged();
                done(s, "default", g.name);
                return true;
            case "addparent": case "rmparent": {
                Group p = group(s, a[1]);
                if (p == null || !mine(s, p)) return true;
                if (n.equals("rmparent")) {
                    if (parent(g, p.name) == null) return !bad(s, "not-parent", g.name, p.name);
                    g.parents.removeIf(q -> store.group(q) == p);
                } else {
                    if (!console(s) && over(p)) return !bad(s, "console", p.name);
                    if (!covers(s, everything(p))) return true;
                    if (store.family(g).contains(p)) return !bad(s, "no-loop", g.name, p.name);
                    if (store.family(p).contains(g)) return !bad(s, "no-loop", p.name, g.name);
                    g.parents.add(p.name);
                }
                groupsChanged();
                done(s, n.equals("addparent") ? "parent" : "unparent", g.name, p.name);
                return true;
            }
            default: {   // setgperm, unsetgperm
                String q = a[1];
                if (!PERMISSION.matcher(q).matches()) return !bad(s, "bad-permission", q);
                boolean yes = n.equals("setgperm");
                Set<String> l = w != null && !g.worlds.containsKey(w) ? Collections.emptySet() : g.own(w);
                if (yes == l.contains(q)) return !bad(s, yes ? "has" : "has-not", q, g.name);
                if (yes ? !covers(s, Collections.singleton(q)) : q.startsWith("-") && !covers(s, Collections.singleton(q.substring(1)))) return true;
                if (yes) { l = g.own(w); l.remove(q.startsWith("-") ? q.substring(1) : "-" + q); l.add(q); } else l.remove(q);
                groupsChanged();
                done(s, yes ? "gave" : "took", q, g.name);
                return true;
            }
        }
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        String n = c.getName(), t = a[a.length - 1].toLowerCase(Locale.ROOT);
        List<String> l = new ArrayList<>();
        if (!s.hasPermission("pperms.command." + n)) return l;
        boolean people = Arrays.asList("usrinfo", "listuperms", "setuperm", "unsetuperm", "setgroup").contains(n);
        Collection<String> from = Collections.emptyList();
        if (a.length == 1) {
            if (people) return null;   // the names of the players
            if (n.equals("fperms")) { from = new ArrayList<>(Collections.singleton("minecraft")); for (Plugin p : Bukkit.getPluginManager().getPlugins()) from.add(p.getName()); }
            else if (!Arrays.asList("ppinfo", "ppreload", "groups", "addgroup").contains(n)) from = getGroups();
        } else if (a.length == 2) {
            if (n.endsWith("parent") || n.equals("setgroup")) from = getGroups();
            else if (n.equals("unsetgperm")) { Group g = store.group(a[0]); if (g != null) from = g.permissions; }
            else if (n.equals("unsetuperm")) { Member m = store.members.get(Store.key(a[0])); if (m != null) from = m.permissions; }
            else if (n.equals("setgperm") || n.equals("setuperm")) { from = new ArrayList<>(); for (Permission p : Bukkit.getPluginManager().getPermissions()) if (!p.getName().startsWith(OURS)) from.add(p.getName()); }
        }
        for (String q : from) if (q.toLowerCase(Locale.ROOT).startsWith(t) && l.size() < 60) l.add(q);
        Collections.sort(l);
        return l;
    }
}
