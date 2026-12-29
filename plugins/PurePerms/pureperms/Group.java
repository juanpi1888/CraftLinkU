// PurePerms, by 64FF00 and ProjectInfinity (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package pureperms;

import java.util.*;

/** A group of groups.yml. */
final class Group {
    static final class World {
        boolean first;
        final Set<String> permissions = new LinkedHashSet<>();
    }

    final String name;
    String alias = "";
    boolean first;   // the one of the new players
    final Set<String> parents = new LinkedHashSet<>(), permissions = new LinkedHashSet<>();
    final Map<String, World> worlds = new LinkedHashMap<>();

    Group(String name) { this.name = name; }

    World world(String w) { return worlds.computeIfAbsent(w, k -> new World()); }

    Set<String> own(String w) { return w == null ? permissions : world(w).permissions; }
}
