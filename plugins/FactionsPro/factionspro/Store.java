// FactionsPro, by Tethered_, updated by DayKoala and Dorad (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package factionspro;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/** Factions and power of the players, in memory and in factions.yml. Main thread only. */
final class Store {
    final Map<String, Faction> all = new TreeMap<>();
    private final Map<String, Faction> of = new HashMap<>();      // player: faction
    final Map<String, int[]> power = new HashMap<>();             // player: now, most
    final Map<String, String> written = new HashMap<>();          // player: how the name is written
    private final File file;
    boolean changed;

    Store(File folder) { file = new File(folder, "factions.yml"); }

    Faction get(String name) { return all.get(Faction.key(name)); }
    Faction of(String player) { return of.get(Faction.key(player)); }
    Faction at(String world, int x, int z) {
        for (Faction f : all.values()) if (f.land != null && f.land.has(world, x, z)) return f;
        return null;
    }

    void join(Faction f, String player) { f.members.put(Faction.key(player), player); of.put(Faction.key(player), f); changed = true; }
    void leave(Faction f, String player) { f.members.remove(Faction.key(player)); f.officers.remove(Faction.key(player)); of.remove(Faction.key(player)); changed = true; }
    void delete(Faction f) {
        all.remove(f.key());
        for (String m : f.members.keySet()) of.remove(m);
        for (Faction o : all.values()) { o.allies.remove(f.key()); o.enemies.remove(f.key()); }
        changed = true;
    }

    // ----------------------------------------------------------------
    void load() throws IOException, InvalidConfigurationException {
        if (!file.exists()) return;
        YamlConfiguration y = new YamlConfiguration();
        y.load(file);
        try {
            for (String s : y.getStringList("power")) {
                String[] p = s.split(" ");
                power.put(Faction.key(p[2]), new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1])});
                written.put(Faction.key(p[2]), p[2]);
            }
            ConfigurationSection c = y.getConfigurationSection("factions");
            if (c != null) for (String k : c.getKeys(false)) {
                ConfigurationSection s = c.getConfigurationSection(k);
                Faction f = new Faction(k);
                for (String m : s.getStringList("members")) if (of(m) == null) join(f, m);
                f.leader = Faction.key(s.getString("leader"));
                if (!f.members.containsKey(f.leader)) throw new IllegalArgumentException(k + " has no leader");
                f.officers.addAll(s.getStringList("officers"));
                f.allies.addAll(s.getStringList("allies"));
                f.enemies.addAll(s.getStringList("enemies"));
                f.desc = s.getString("description", "");
                f.land = Faction.Land.read(s.getString("land"));
                f.home = Faction.Home.read(s.getString("home"));
                f.open = Faction.Home.read(s.getString("public-home"));
                f.bonus = s.getInt("bonus-power");
                f.money = Math.max(0, s.getLong("money-cents"));
                all.put(f.key(), f);
            }
        } catch (RuntimeException x) { throw new InvalidConfigurationException(String.valueOf(x.getMessage()), x); }
        for (Faction f : all.values()) {
            f.allies.removeIf(o -> !all.containsKey(o) || !all.get(o).allies.contains(f.key()));
            f.enemies.removeIf(o -> !all.containsKey(o));
            f.officers.removeIf(o -> !f.members.containsKey(o));
        }
        changed = false;
    }

    /** First to another file: if the power goes out, the old one is still there. */
    void save() throws IOException {
        if (!changed) return;
        YamlConfiguration y = new YamlConfiguration();
        List<String> p = new ArrayList<>();
        for (Map.Entry<String, int[]> e : power.entrySet()) p.add(e.getValue()[0] + " " + e.getValue()[1] + " " + written.getOrDefault(e.getKey(), e.getKey()));
        y.set("power", p);
        for (Faction f : all.values()) {
            String k = "factions." + f.name + ".";
            y.set(k + "leader", f.leader);
            y.set(k + "members", new ArrayList<>(f.members.values()));
            y.set(k + "officers", new ArrayList<>(f.officers));
            y.set(k + "allies", new ArrayList<>(f.allies));
            y.set(k + "enemies", new ArrayList<>(f.enemies));
            y.set(k + "description", f.desc);
            y.set(k + "land", f.land == null ? null : f.land.toString());
            y.set(k + "home", f.home == null ? null : f.home.toString());
            y.set(k + "public-home", f.open == null ? null : f.open.toString());
            y.set(k + "bonus-power", f.bonus);
            y.set(k + "money-cents", f.money);
        }
        Path to = file.toPath(), t = to.resolveSibling("factions.yml.new");
        Files.createDirectories(to.getParent());
        Files.write(t, y.saveToString().getBytes(StandardCharsets.UTF_8));
        Files.move(t, to, StandardCopyOption.REPLACE_EXISTING);
        changed = false;
    }
}
