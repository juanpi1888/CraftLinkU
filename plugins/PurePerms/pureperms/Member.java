// PurePerms, by 64FF00 and ProjectInfinity (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package pureperms;

import java.util.*;

/** What players.yml says of a player. */
final class Member {
    static final class World {
        String group;
        final Set<String> permissions = new LinkedHashSet<>();
    }

    final String name;
    String group;
    final Set<String> permissions = new LinkedHashSet<>();
    final Map<String, World> worlds = new LinkedHashMap<>();
    final Map<String, Object> nodes = new LinkedHashMap<>();   // prefix and suffix of PureChat, and those of other plugins

    Member(String name) { this.name = name; }

    World world(String w) { return worlds.computeIfAbsent(w, k -> new World()); }

    Set<String> own(String w) { return w == null ? permissions : world(w).permissions; }
}
