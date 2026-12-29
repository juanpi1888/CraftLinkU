// PurePerms, by 64FF00 and ProjectInfinity (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package pureperms;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/** groups.yml and players.yml. */
final class Store {
    private static final char NONE = '\u0000';   // names and permissions have dots
    final Map<String, Group> groups = new LinkedHashMap<>();
    final Map<String, Member> members = new HashMap<>();
    private final File folder;
    private String header = "";

    Store(File folder) throws IOException, InvalidConfigurationException {
        this.folder = folder;
        YamlConfiguration y = read("groups.yml");
        header = String.valueOf(y.options().header());
        for (String k : y.getKeys(false)) {
            ConfigurationSection s = y.getConfigurationSection(k);
            if (s == null) throw new InvalidConfigurationException("groups.yml: " + k + " is not a group");
            Group g = new Group(k);
            g.alias = s.getString("alias", "");
            g.first = s.getBoolean("isDefault");
            g.parents.addAll(s.getStringList("inheritance"));
            g.permissions.addAll(s.getStringList("permissions"));
            ConfigurationSection w = s.getConfigurationSection("worlds");
            if (w != null) for (String n : w.getKeys(false)) {
                g.world(n).first = w.getBoolean(n + NONE + "isDefault");
                g.world(n).permissions.addAll(w.getStringList(n + NONE + "permissions"));
            }
            if (groups.put(key(k), g) != null) throw new InvalidConfigurationException("groups.yml: there are two groups called " + k);
        }
        if (groups.isEmpty()) throw new InvalidConfigurationException("groups.yml has no groups");
        y = read("players.yml");
        for (String k : y.getKeys(false)) {
            ConfigurationSection s = y.getConfigurationSection(k);
            if (s == null) throw new InvalidConfigurationException("players.yml: " + k + " is not a player");
            Member m = new Member(k);
            for (String n : s.getKeys(false)) {
                ConfigurationSection w = s.getConfigurationSection(n);
                if (n.equals("group")) m.group = s.getString(n);
                else if (n.equals("permissions")) m.permissions.addAll(s.getStringList(n));
                else if (n.equals("worlds")) { if (w != null) for (String q : w.getKeys(false)) {
                    m.world(q).group = w.getString(q + NONE + "group");
                    m.world(q).permissions.addAll(w.getStringList(q + NONE + "permissions"));
                } } else m.nodes.put(n, s.get(n));
            }
            members.put(key(k), m);
        }
    }

    static String key(String n) { return n.toLowerCase(Locale.ROOT); }

    private YamlConfiguration read(String n) throws IOException, InvalidConfigurationException {
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator(NONE);
        File f = new File(folder, n);
        if (f.exists()) y.load(f);
        return y;
    }

    /** By name or by alias. */
    Group group(String n) {
        if (n == null) return null;
        Group g = groups.get(key(n));
        if (g == null) for (Group o : groups.values()) if (!o.alias.isEmpty() && o.alias.equalsIgnoreCase(n)) return o;
        return g;
    }

    /** The group of who has none. If nobody marked one, the first without parents. */
    Group first(String w) {
        if (w != null) for (Group g : groups.values()) if (g.worlds.containsKey(w) && g.worlds.get(w).first) return g;
        for (Group g : groups.values()) if (g.first) return g;
        for (Group g : groups.values()) if (g.parents.isEmpty() && !g.permissions.contains("*")) return g;
        return null;
    }

    Group of(String player, String w) {
        Member m = members.get(key(player));
        Group g = null;
        if (m != null && w != null && m.worlds.containsKey(w)) g = group(m.worlds.get(w).group);
        if (g == null && w != null) for (Group o : groups.values()) if (o.worlds.containsKey(w) && o.worlds.get(w).first) g = o;
        if (g == null && m != null) g = group(m.group);
        return g == null ? first(null) : g;
    }

    Member open(String player) { return members.computeIfAbsent(key(player), k -> new Member(player)); }

    /** This group and all those over it, the farthest first. */
    List<Group> family(Group g) {
        LinkedHashSet<Group> l = new LinkedHashSet<>();
        climb(g, l, new HashSet<>());
        return new ArrayList<>(l);
    }

    private void climb(Group g, Set<Group> l, Set<Group> seen) {
        if (g == null || !seen.add(g)) return;
        for (String p : g.parents) climb(group(p), l, seen);
        l.add(g);
    }

    /** What a group gives, in order: the last one wins. */
    List<String> of(Group g, String w) {
        List<String> l = new ArrayList<>();
        for (Group o : family(g)) {
            l.addAll(o.permissions);
            if (w != null && o.worlds.containsKey(w)) l.addAll(o.worlds.get(w).permissions);
        }
        return l;
    }

    void saveGroups() throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator(NONE).header(header.equals("null") ? null : header);
        for (Group g : groups.values()) {
            ConfigurationSection s = y.createSection(g.name);
            s.set("alias", g.alias);
            s.set("isDefault", g.first);
            s.set("inheritance", new ArrayList<>(g.parents));
            s.set("permissions", new ArrayList<>(g.permissions));
            for (Map.Entry<String, Group.World> w : g.worlds.entrySet()) {
                if (!w.getValue().first && w.getValue().permissions.isEmpty()) continue;
                s.set("worlds" + NONE + w.getKey() + NONE + "isDefault", w.getValue().first);
                s.set("worlds" + NONE + w.getKey() + NONE + "permissions", new ArrayList<>(w.getValue().permissions));
            }
        }
        write("groups.yml", y);
    }

    void saveMembers() throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator(NONE);
        for (Member m : members.values()) {
            ConfigurationSection s = y.createSection(m.name);
            if (m.group != null) s.set("group", m.group);
            if (!m.permissions.isEmpty()) s.set("permissions", new ArrayList<>(m.permissions));
            for (Map.Entry<String, Member.World> w : m.worlds.entrySet()) {
                if (w.getValue().group != null) s.set("worlds" + NONE + w.getKey() + NONE + "group", w.getValue().group);
                if (!w.getValue().permissions.isEmpty()) s.set("worlds" + NONE + w.getKey() + NONE + "permissions", new ArrayList<>(w.getValue().permissions));
            }
            for (Map.Entry<String, Object> n : m.nodes.entrySet()) s.set(n.getKey(), n.getValue());
            if (s.getKeys(false).isEmpty()) y.set(m.name, null);
        }
        write("players.yml", y);
    }

    /** First to another file: if the power goes out, the old one is still there. */
    private void write(String n, YamlConfiguration y) throws IOException {
        Path f = new File(folder, n).toPath(), t = f.resolveSibling(n + ".new");
        Files.write(t, y.saveToString().getBytes(StandardCharsets.UTF_8));
        Files.move(t, f, StandardCopyOption.REPLACE_EXISTING);
    }
}
