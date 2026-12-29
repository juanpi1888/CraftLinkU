// FactionsPro, by Tethered_, updated by DayKoala and Dorad (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package factionspro;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

final class Faction {
    /** An area, from the bottom of the world to the top. */
    static final class Land {
        final String world;
        final int x1, z1, x2, z2;   // the smallest and the biggest, both inside
        Land(String world, int x1, int z1, int x2, int z2) { this.world = world; this.x1 = x1; this.z1 = z1; this.x2 = x2; this.z2 = z2; }
        boolean has(String w, int x, int z) { return x >= x1 && x <= x2 && z >= z1 && z <= z2 && world.equals(w); }
        boolean touches(Land o) { return world.equals(o.world) && x1 <= o.x2 && o.x1 <= x2 && z1 <= o.z2 && o.z1 <= z2; }
        @Override public String toString() { return x1 + " " + z1 + " " + x2 + " " + z2 + " " + world; }
        static Land read(String s) {
            String[] p = s == null ? new String[0] : s.split(" ", 5);
            return p.length < 5 ? null : new Land(p[4], Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
        }
    }

    static final class Home {
        final String world;
        final double x, y, z;
        final float yaw;
        Home(String world, double x, double y, double z, float yaw) { this.world = world; this.x = x; this.y = y; this.z = z; this.yaw = yaw; }
        Home(Location l) { this(l.getWorld().getName(), l.getX(), l.getY(), l.getZ(), l.getYaw()); }
        Location at() { World w = Bukkit.getWorld(world); return w == null ? null : new Location(w, x, y, z, yaw, 0); }
        @Override public String toString() { return String.format(Locale.ROOT, "%.2f %.2f %.2f %.1f %s", x, y, z, yaw, world); }
        static Home read(String s) {
            String[] p = s == null ? new String[0] : s.split(" ", 5);
            return p.length < 5 ? null : new Home(p[4], Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]), Float.parseFloat(p[3]));
        }
    }

    final String name;
    String leader;   // these are in lower case; members says how each one is written
    final Map<String, String> members = new LinkedHashMap<>();
    final Set<String> officers = new LinkedHashSet<>(), allies = new LinkedHashSet<>(), enemies = new LinkedHashSet<>();
    String desc = "";
    Land land;
    Home home, open;
    int bonus;       // power given by an operator
    long money;      // cents

    Faction(String name) { this.name = name; }

    static String key(String s) { return s.toLowerCase(Locale.ROOT); }
    String key() { return key(name); }
    boolean officer(String player) { return key(player).equals(leader) || officers.contains(key(player)); }
}
