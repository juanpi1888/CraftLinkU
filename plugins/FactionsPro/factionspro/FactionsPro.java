// FactionsPro, by Tethered_, updated by DayKoala and Dorad (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package factionspro;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.Function;
import net.minecraft.server.v1_12_R1.TileEntity;
import net.minecraft.server.v1_12_R1.TileEntityMobSpawner;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.craftbukkit.v1_12_R1.CraftChunk;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public final class FactionsPro extends JavaPlugin implements TabExecutor {
    private static final Map<Integer, Integer> COST = new TreeMap<>();   // blocks wide: power
    static { COST.put(15, 20); COST.put(30, 40); COST.put(60, 70); COST.put(120, 130); }
    private static final Map<String, String> SAME = new HashMap<>();
    static {
        String[] s = {"mapa", "map", "dilema", "desc", "description", "desc", "c", "chat", "ac", "allychat", "perfil", "profile", "menu", "info", "balance", "money", "leaderof", "info",
            "membersof", "info", "officersof", "info", "ourmembers", "info", "ourofficers", "info", "ourleader", "info", "delete", "del", "about", "help"};
        for (int i = 0; i < s.length; i += 2) SAME.put(s[i], s[i + 1]);
    }
    private static final Set<String> CONSOLE = new HashSet<>(Arrays.asList("info", "top", "pf", "spawners", "profile"));
    private static final long ANSWER = 60000, WAR = 120000;
    private static final String TEAM = "fac.";

    /** Somebody has asked for something, and it can be answered for one minute. */
    private static final class Ask {
        final String from, to;
        final long until = System.currentTimeMillis() + ANSWER;
        Ask(String from, String to) { this.from = from; this.to = to; }
    }

    Store store;
    Words words;
    final Map<UUID, Integer> chat = new java.util.concurrent.ConcurrentHashMap<>();   // 1: faction, 2: and allies. The chat runs apart
    final Map<UUID, String> watching = new HashMap<>();   // /f map on: whose land they are in
    private final Map<String, Ask> invitations = new HashMap<>(), alliances = new HashMap<>(), wars = new HashMap<>();
    private final Map<UUID, Long> asked = new HashMap<>();
    private final Map<String, String> fighting = new HashMap<>();   // both ways
    private Bank bank;
    private Plugin craftlink;
    private Method wiiu, logged;
    private int longest;

    @Override public void onEnable() {
        saveDefaultConfig();
        words = new Words(getConfig().getString("messages-language", "en"));
        longest = Math.max(2, Math.min(12, getConfig().getInt("max-name-length")));   // what fits in the name of a team
        store = new Store(getDataFolder());
        try { store.load(); } catch (IOException | InvalidConfigurationException x) {
            getLogger().severe("factions.yml cannot be read, so the plugin stops and does not touch it: " + x.getMessage());
            store = null;
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        craftlink = Bukkit.getPluginManager().getPlugin("CraftLink");
        if (craftlink != null)
            try {
                wiiu = craftlink.getClass().getMethod("isWiiU", Player.class);
                logged = craftlink.getClass().getMethod("isLoggedIn", Player.class);
            } catch (NoSuchMethodException x) { craftlink = null; }
        bank = new Bank();
        variable("%FACTION%", p -> { Faction f = store.of(p.getName()); return f == null ? null : f.name; });
        getCommand("f").setExecutor(this);
        getCommand("f").setTabCompleter(this);
        Bukkit.getPluginManager().registerEvents(new Guard(this), this);
        Bukkit.getScheduler().runTaskTimer(this, this::save, 200, 200);
        Bukkit.getScheduler().runTaskTimer(this, this::watch, 10, 10);
        for (Team t : new ArrayList<>(board().getTeams())) if (t.getName().startsWith(TEAM)) t.unregister();
        for (Player p : Bukkit.getOnlinePlayers()) tag(p.getName());
    }

    @Override public void onDisable() {
        if (store == null) return;
        save();
        variable("%FACTION%", null);
        for (Team t : new ArrayList<>(board().getTeams())) if (t.getName().startsWith(TEAM)) t.unregister();
    }

    private void save() {
        try { store.save(); } catch (IOException x) { getLogger().warning("factions.yml could not be saved: " + x.getMessage()); }
        long now = System.currentTimeMillis();
        for (Map<String, Ask> m : Arrays.asList(invitations, alliances, wars)) m.values().removeIf(a -> a.until < now);
        asked.values().removeIf(t -> t < now);
    }

    /** For superBAR. */
    /** For PureChat and others: the faction of a player, or null. */
    public String factionOf(String player) { Faction f = store == null ? null : store.of(player); return f == null ? null : f.name; }

    /** ** leader, * officer, or nothing. */
    public String rankOf(String player) {
        Faction f = store == null ? null : store.of(player);
        return f == null ? "" : Faction.key(player).equals(f.leader) ? "**" : f.officer(player) ? "*" : "";
    }

    private static void variable(String name, Function<Player, String> value) {
        Plugin b = Bukkit.getPluginManager().getPlugin("superBAR");
        if (b != null) try { b.getClass().getMethod("variable", String.class, Function.class).invoke(null, name, value); } catch (ReflectiveOperationException x) { /* another version */ }
    }

    // ---------------------------------------------------------------- players
    private boolean ask(Method m, Player p, boolean without) {
        try { return craftlink == null ? without : (Boolean) m.invoke(craftlink, p); } catch (ReflectiveOperationException x) { return without; }
    }
    boolean onWiiU(Player p) { return ask(wiiu, p, false); }
    /** Somebody who has not written the password yet could be anyone. */
    boolean in(Player p) { return ask(logged, p, true); }

    private Player online(String name) { Player p = Bukkit.getPlayerExact(name); return p != null && in(p) ? p : null; }
    List<Player> online(Faction f) {
        List<Player> l = new ArrayList<>();
        for (String m : f.members.values()) { Player p = online(m); if (p != null) l.add(p); }
        return l;
    }

    void say(CommandSender s, String k, Object... a) { s.sendMessage(words.get(s, k, a)); }
    private boolean ok(CommandSender s, String k, Object... a) { say(s, k, a); return true; }
    private boolean fail(CommandSender s, String k, Object... a) { s.sendMessage(ChatColor.RED + words.get(s, k, a)); return true; }
    void tell(Faction f, String k, Object... a) { for (Player p : online(f)) say(p, k, a); }

    // ---------------------------------------------------------------- power
    int[] power(String player) { int[] p = store.power.get(Faction.key(player)); return p == null ? new int[] {0, Math.max(0, getConfig().getInt("max-player-power"))} : p; }

    void power(String player, int now, int most) {
        most = Math.max(0, Math.min(100000, most));
        store.power.put(Faction.key(player), new int[] {Math.max(0, Math.min(most, now)), most});
        store.written.put(Faction.key(player), player);
        store.changed = true;
    }

    int power(Faction f) {
        long n = getConfig().getInt("starting-power") + f.bonus + (f.members.size() - 1L) * getConfig().getInt("power-per-member") + (long) f.allies.size() * getConfig().getInt("power-per-ally");
        for (String m : f.members.keySet()) n += power(m)[0];
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, n));
    }

    // ---------------------------------------------------------------- names
    private static Scoreboard board() { return Bukkit.getScoreboardManager().getMainScoreboard(); }

    /** The faction before the name, like the teams of Minecraft. If the player is in another team, it is left alone. */
    void tag(String player) {
        if (!getConfig().getBoolean("name-tag")) return;
        Team was = board().getEntryTeam(player);
        if (was != null && !was.getName().startsWith(TEAM)) return;
        Faction f = store.of(player);
        String name = f == null ? null : TEAM + f.key();
        if (was != null && !was.getName().equals(name)) { was.removeEntry(player); if (was.getSize() == 0) was.unregister(); }
        if (f == null || Bukkit.getPlayerExact(player) == null) return;
        Team t = board().getTeam(name);
        if (t == null) { t = board().registerNewTeam(name); t.setPrefix("[" + f.name + "] "); }
        if (!t.hasEntry(player)) t.addEntry(player);
    }

    void untag(String player) {
        Team t = board().getEntryTeam(player);
        if (t != null && t.getName().startsWith(TEAM)) { t.removeEntry(player); if (t.getSize() == 0) t.unregister(); }
    }

    // ---------------------------------------------------------------- land
    private void watch() {
        for (Iterator<Map.Entry<UUID, String>> i = watching.entrySet().iterator(); i.hasNext();) {
            Map.Entry<UUID, String> e = i.next();
            Player p = Bukkit.getPlayer(e.getKey());
            if (p == null) { i.remove(); continue; }
            Faction f = here(p);
            String now = f == null ? "" : f.name;
            if (now.equals(e.getValue())) continue;
            e.setValue(now);
            p.sendActionBar(f == null ? words.get(p, "wild") : words.get(p, "land-of", f.name));
        }
    }

    private Faction here(Player p) { Location l = p.getLocation(); return store.at(l.getWorld().getName(), l.getBlockX(), l.getBlockZ()); }

    private boolean claim(Player p, Faction f, String size) {
        Integer cost = size.matches("\\d{1,3}") ? COST.get(Integer.parseInt(size)) : null;
        if (cost == null) return fail(p, "usage", "/f claim <15|30|60|120>");
        int n = Integer.parseInt(size), have = power(f);
        if (have < cost) return fail(p, "claim-power", cost, have);
        Location l = p.getLocation();
        int x = l.getBlockX() - n / 2, z = l.getBlockZ() - n / 2;
        Faction.Land land = new Faction.Land(l.getWorld().getName(), x, z, x + n - 1, z + n - 1);
        for (Faction o : store.all.values()) if (o != f && o.land != null && o.land.touches(land)) return fail(p, "claim-taken", o.name);
        Location s = l.getWorld().getSpawnLocation();
        int r = Math.max(8, Bukkit.getSpawnRadius());
        if (l.getWorld() == Bukkit.getWorlds().get(0) && land.touches(new Faction.Land(land.world, s.getBlockX() - r, s.getBlockZ() - r, s.getBlockX() + r, s.getBlockZ() + r))) return fail(p, "claim-spawn");
        f.land = land;
        store.changed = true;
        edges(p, land);
        return ok(p, "claimed", n, n, land.x1, land.z1, land.x2, land.z2);
    }

    /** The edges that are near, for ten seconds, and only for this player. */
    private void edges(Player p, Faction.Land l) {
        int near = onWiiU(p) ? 10 : 24;
        new BukkitRunnable() {
            int left = 10;
            @Override public void run() {
                if (left-- == 0 || !p.isOnline() || !p.getWorld().getName().equals(l.world)) { cancel(); return; }
                Location c = p.getLocation();
                int px = c.getBlockX(), pz = c.getBlockZ();
                for (int x = Math.max(l.x1, px - near); x <= Math.min(l.x2 + 1, px + near); x += 2) { dot(x, l.z1, c); dot(x, l.z2 + 1, c); }
                for (int z = Math.max(l.z1, pz - near); z <= Math.min(l.z2 + 1, pz + near); z += 2) { dot(l.x1, z, c); dot(l.x2 + 1, z, c); }
            }
            private void dot(int x, int z, Location c) {
                if (Math.abs(x - c.getX()) <= near && Math.abs(z - c.getZ()) <= near) p.spawnParticle(Particle.VILLAGER_HAPPY, x, c.getY() + .6, z, 1, 0, 0, 0, 0);
            }
        }.runTaskTimer(this, 1, 20);
    }

    private void map(Player p) {
        Location l = p.getLocation();
        String w = l.getWorld().getName();
        int px = l.getBlockX(), pz = l.getBlockZ();
        Faction mine = store.of(p.getName()), here = here(p);
        p.sendMessage(px + " " + pz + ": " + (here == null ? words.get(p, "wild") : words.get(p, "land-of", here.name)));
        if (onWiiU(p)) {   // there is no room for the drawing
            List<Faction> near = new ArrayList<>();
            for (Faction f : store.all.values()) if (f != here && f.land != null && f.land.world.equals(w) && away(f.land, px, pz)[2] <= 250) near.add(f);
            near.sort(Comparator.comparingInt(f -> away(f.land, px, pz)[2]));
            if (near.isEmpty()) say(p, "map-none");
            for (Faction f : near.subList(0, Math.min(3, near.size()))) {
                int[] d = away(f.land, px, pz);
                say(p, "map-near", f.name, d[2], words.get(p, "dirs").split(",")[(int) Math.round(Math.atan2(-d[0], d[1]) / Math.PI * 4 + 8) % 8]);
            }
            return;
        }
        Set<String> seen = new LinkedHashSet<>();
        for (int j = -4; j <= 4; j++) {   // north is up, and each square is 8 blocks
            StringBuilder s = new StringBuilder();
            for (int i = -13; i <= 13; i++) {
                Faction f = store.at(w, px + i * 8, pz + j * 8);
                if (f != null) seen.add(f.name);
                s.append(i == 0 && j == 0 ? ChatColor.WHITE : f == null ? ChatColor.DARK_GRAY : f == mine ? ChatColor.GREEN : mine != null && mine.allies.contains(f.key()) ? ChatColor.AQUA : ChatColor.RED).append('\u2588');
            }
            p.sendMessage(s.toString());
        }
        if (!seen.isEmpty()) p.sendMessage(String.join(", ", seen));
    }

    /** From a point to the nearest one of an area: x, z and distance. */
    private static int[] away(Faction.Land l, int x, int z) {
        int dx = Math.max(l.x1, Math.min(l.x2, x)) - x, dz = Math.max(l.z1, Math.min(l.z2, z)) - z;
        return new int[] {dx, dz, (int) Math.round(Math.hypot(dx, dz))};
    }

    private int spawners(Faction f) {
        World w = f.land == null ? null : Bukkit.getWorld(f.land.world);
        int n = 0;
        if (w != null)
            for (int x = f.land.x1 >> 4; x <= f.land.x2 >> 4; x++)
                for (int z = f.land.z1 >> 4; z <= f.land.z2 >> 4; z++)
                    if (w.isChunkLoaded(x, z))
                        for (TileEntity t : ((CraftChunk) w.getChunkAt(x, z)).getHandle().tileEntities.values())
                            if (t instanceof TileEntityMobSpawner && f.land.has(f.land.world, t.getPosition().getX(), t.getPosition().getZ())) n++;
        return n;
    }

    private boolean go(Player p, Faction f, Faction.Home h) {
        Location l = h == null ? null : h.at();
        if (l == null) return fail(p, "home-none");
        if (p.isInsideVehicle()) p.leaveVehicle();
        p.setFallDistance(0);
        return p.teleport(l) ? ok(p, "home-now", f.name) : true;
    }

    // ---------------------------------------------------------------- commands
    private static String rest(String[] a, int from) { return String.join(" ", Arrays.asList(a).subList(Math.min(from, a.length), a.length)).trim(); }
    private static String or(String s, String other) { return s.isEmpty() ? other : s; }
    private static long amount(String s) { return s.matches("\\d{1,10}([.,]\\d{1,2})?") ? Math.round(Double.parseDouble(s.replace(',', '.')) * 100) : 0; }

    private boolean soon(Player p) {
        long now = System.currentTimeMillis();
        if (asked.getOrDefault(p.getUniqueId(), 0L) > now) return true;
        asked.put(p.getUniqueId(), now + 3000);
        return false;
    }

    private String names(Collection<String> keys, Function<String, String> how) {
        StringJoiner j = new StringJoiner(", ");
        for (String k : keys) j.add(how.apply(k));
        return j.toString();
    }

    @Override public boolean onCommand(CommandSender s, Command c, String alias, String[] a) {
        if (!s.hasPermission("f.command")) return fail(s, "no-permission");
        String what = a.length == 0 ? "help" : a[0].toLowerCase(Locale.ROOT);
        what = SAME.getOrDefault(what, what);
        if (what.equals("help") || what.matches("\\d{1,3}")) return help(s, what.equals("help") ? a.length > 1 ? a[1] : "1" : what);
        for (String[] h : Words.ADMIN) if (h[0].equals(what)) return s.hasPermission("f.admin") ? admin(s, h, a) : fail(s, "no-permission");
        String[] use = null;
        for (String[] h : Words.HELP) if (h[0].equals(what)) use = h;
        if (use == null) return fail(s, "unknown");
        if (use[1].startsWith("<") && a.length < 1 + use[1].split(" ").length) return fail(s, "usage", "/f " + what + " " + use[1]);
        if (!(s instanceof Player) && !CONSOLE.contains(what)) return fail(s, "in-game");
        switch (what) {
            case "info": return info(s, a);
            case "top": return top(s, a[1].toLowerCase(Locale.ROOT));
            case "pf": case "profile": return profile(s, what, a);
            case "spawners":
                Faction g = a.length > 1 ? store.get(a[1]) : store.of(s.getName());
                return g == null ? a.length > 1 ? fail(s, "no-faction", a[1]) : fail(s, "need-faction") : ok(s, "spawners", g.name, spawners(g));
            default: return player((Player) s, what, a);
        }
    }

    private boolean help(CommandSender s, String number) {
        List<String[]> l = new ArrayList<>(Arrays.asList(Words.HELP));
        if (s.hasPermission("f.admin")) l.addAll(Arrays.asList(Words.ADMIN));
        int each = s instanceof Player && onWiiU((Player) s) ? 4 : 7, pages = (l.size() + each - 1) / each;   // the console only keeps five messages
        if (!number.matches("\\d{1,3}")) return fail(s, "number", number);
        int page = Math.max(1, Math.min(pages, Integer.parseInt(number)));
        s.sendMessage(ChatColor.DARK_GREEN + words.get(s, "help", page, pages));
        for (String[] h : l.subList((page - 1) * each, Math.min(l.size(), page * each))) s.sendMessage("/f " + h[0] + (h[1].isEmpty() ? "" : " " + h[1]) + " - " + h[2 + words.language(s)]);
        return true;
    }

    private boolean info(CommandSender s, String[] a) {
        Faction f = a.length > 1 ? store.get(a[1]) : store.of(s.getName());
        if (f == null) return a.length > 1 ? fail(s, "no-faction", a[1]) : fail(s, "need-faction");
        String none = words.get(s, "none");
        List<String> rows = new ArrayList<>();
        rows.add(words.get(s, "i-name", f.name));
        if (!f.desc.isEmpty()) rows.add(words.get(s, "i-desc", f.desc));
        rows.add(words.get(s, "i-leader", f.members.get(f.leader)));
        if (!f.officers.isEmpty()) rows.add(words.get(s, "i-officers", names(f.officers, f.members::get)));
        rows.add(words.get(s, "i-members", f.members.size(), getConfig().getInt("max-players"), online(f).size(), String.join(", ", f.members.values())));
        rows.add(words.get(s, "i-power", power(f)));
        rows.add(words.get(s, "i-allies", or(names(f.allies, k -> store.all.get(k).name), none)));
        if (!f.enemies.isEmpty()) rows.add(words.get(s, "i-enemies", names(f.enemies, k -> store.all.get(k).name)));
        if (bank.works()) rows.add(words.get(s, "i-money", bank.format(f.money)));
        if (f.land != null && (f == store.of(s.getName()) || s.hasPermission("f.admin"))) rows.add(words.get(s, "i-land", f.land.world, f.land.x1, f.land.z1, f.land.x2, f.land.z2));
        if (!(s instanceof Player && onWiiU((Player) s))) { for (String r : rows) s.sendMessage(r); return true; }
        for (int i = 0; i < rows.size(); i += 2) s.sendMessage(rows.get(i) + (i + 1 < rows.size() ? "\n" + rows.get(i + 1) : ""));   // so that they fit
        return true;
    }

    private boolean profile(CommandSender s, String what, String[] a) {
        if (a.length < 2 && !(s instanceof Player)) return fail(s, "usage", "/f " + what + " <player>");
        String who = a.length < 2 ? s.getName() : a[1];
        Player p = Bukkit.getPlayerExact(who);
        Faction f = store.of(who);
        if (p != null) who = p.getName(); else if (f != null) who = f.members.get(Faction.key(who)); else if (!store.power.containsKey(Faction.key(who))) return fail(s, "no-player", who);
        if (what.equals("pf")) return f == null ? ok(s, "player-none", who) : ok(s, "i-name", f.name);
        int[] n = power(who);
        say(s, "i-player", who);
        say(s, "i-name", f == null ? words.get(s, "none") : f.name);
        say(s, "i-ppower", n[0], n[1]);
        if (bank.works() && bank.of(who) >= 0) say(s, "i-money", bank.format(bank.of(who)));
        return true;
    }

    private boolean top(CommandSender s, String by) {
        by = by.equals("poder") ? "power" : by.equals("dinero") ? "money" : by;
        Map<String, Long> n = new HashMap<>();
        switch (by) {
            case "power": for (Map.Entry<String, int[]> e : store.power.entrySet()) n.put(store.written.get(e.getKey()), (long) e.getValue()[0]); break;
            case "factions": for (Faction f : store.all.values()) n.put(f.name, (long) power(f)); break;
            case "money": for (Faction f : store.all.values()) n.put(f.name, f.money); break;
            case "spawners": for (Faction f : store.all.values()) n.put(f.name, (long) spawners(f)); break;
            default: return fail(s, "usage", "/f top <factions|power|money|spawners>");
        }
        if (by.equals("money") && !bank.works()) return fail(s, "no-money");
        if (n.isEmpty()) return fail(s, "nobody");
        List<Map.Entry<String, Long>> l = new ArrayList<>(n.entrySet());
        l.sort(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        s.sendMessage(ChatColor.DARK_GREEN + words.get(s, "t-" + by));
        int most = s instanceof Player && onWiiU((Player) s) ? 4 : 10;
        for (int i = 0; i < Math.min(most, l.size()); i++) s.sendMessage((i + 1) + ". " + l.get(i).getKey() + ": " + (by.equals("money") ? bank.format(l.get(i).getValue()) : l.get(i).getValue()));
        return true;
    }

    private boolean admin(CommandSender s, String[] use, String[] a) {
        if (a.length != 1 + use[1].split(" ").length) return fail(s, "usage", "/f " + use[0] + " " + use[1]);
        boolean player = use[0].contains("ppower");
        Faction f = player ? null : store.get(a[1]);
        if (!player && f == null) return fail(s, "no-faction", a[1]);
        if (use[0].equals("forceunclaim")) {
            f.land = null;
            store.changed = true;
            Command.broadcastCommandMessage(s, f.name + ": " + words.get(s, "unclaimed"));
            return true;
        }
        if (use[0].equals("forcedelete")) {
            if (f.money > 0) bank.give(f.members.get(f.leader), f.money);
            Command.broadcastCommandMessage(s, words.get(s, "deleted", f.name));
            delete(f);
            return true;
        }
        if (!a[2].matches("-?\\d{1,5}")) return fail(s, "number", a[2]);
        int n = Integer.parseInt(a[2]);
        if (!player) {
            f.bonus = Math.max(-1000000, Math.min(1000000, f.bonus + n));
            store.changed = true;
            Command.broadcastCommandMessage(s, words.get(s, "done", f.name, power(f)));
            return true;
        }
        Player p = Bukkit.getPlayerExact(a[1]);
        if (p == null) return fail(s, "no-player", a[1]);
        int[] w = power(p.getName());
        if (use[0].equals("addppower")) power(p.getName(), w[0] + n, w[1]); else power(p.getName(), w[0], w[1] + n);
        w = power(p.getName());
        Command.broadcastCommandMessage(s, words.get(s, "done", p.getName(), w[0] + "/" + w[1]));
        return true;
    }

    private void delete(Faction f) {
        List<String> were = new ArrayList<>(f.members.values());
        tell(f, "deleted", f.name);
        store.delete(f);
        String o = fighting.remove(f.key());
        if (o != null) fighting.remove(o);
        for (Map<String, Ask> m : Arrays.asList(alliances, wars)) m.remove(f.key());
        for (String m : were) out(m);
    }

    /** Somebody is no longer in a faction. */
    private void out(String player) {
        tag(player);
        Player p = Bukkit.getPlayerExact(player);
        if (p != null) chat.remove(p.getUniqueId());
    }

    /** Whoever plays. The one who writes is always in the game and has already written the password. */
    private boolean player(Player p, String what, String[] a) {
        String me = p.getName();
        Faction f = store.of(me);
        switch (what) {   // these do not need a faction
            case "create":
                if (f != null) return fail(p, "in-one");
                if (!a[1].matches("[A-Za-z0-9]{2," + longest + "}")) return fail(p, "name", longest);
                for (String b : getConfig().getStringList("banned-names")) if (b.equalsIgnoreCase(a[1])) return fail(p, "name-banned");
                if (store.get(a[1]) != null) return fail(p, "name-used");
                f = new Faction(a[1]);
                f.leader = Faction.key(me);
                store.all.put(f.key(), f);
                store.join(f, me);
                tag(me);
                return ok(p, "created", f.name);
            case "accept": case "deny":
                Ask i = invitations.remove(Faction.key(me));
                if (i == null || i.until < System.currentTimeMillis() || store.get(i.from) == null) return fail(p, "no-invitation");
                if (what.equals("deny")) return ok(p, "denied");
                if (f != null) return fail(p, "in-one");
                f = store.get(i.from);
                if (f.members.size() >= getConfig().getInt("max-players")) return fail(p, "full");
                store.join(f, me);
                tag(me);
                tell(f, "joined", me);
                return true;
            case "plotinfo":
                Faction h = here(p);
                return h == null ? ok(p, "free") : ok(p, "land-of", h.name);
            case "map":
                if (a.length > 1 && a[1].equalsIgnoreCase("on")) { watching.put(p.getUniqueId(), "?"); return ok(p, "map-on"); }
                if (a.length > 1 && a[1].equalsIgnoreCase("off")) { watching.remove(p.getUniqueId()); return ok(p, "map-off"); }
                map(p);
                return true;
            case "publichome":
                Faction v = store.get(a[1]) != null ? store.get(a[1]) : store.of(a[1]);
                return v == null ? fail(p, "no-faction", a[1]) : go(p, v, v.open);
            default:
        }
        if (f == null) return fail(p, "need-faction");
        boolean leader = f.leader.equals(Faction.key(me));
        switch (what) {   // any member
            case "leave":
                if (leader) return fail(p, "give-first");
                store.leave(f, me);
                out(me);
                tell(f, "left", me);
                return ok(p, "left-you", f.name);
            case "home": return go(p, f, f.home);
            case "chat": case "allychat":
                int mode = what.equals("chat") ? 1 : 2;
                if (chat.getOrDefault(p.getUniqueId(), 0) == mode) { chat.remove(p.getUniqueId()); return ok(p, "chat-off"); }
                chat.put(p.getUniqueId(), mode);
                return ok(p, mode == 1 ? "chat-on" : "achat-on");
            case "say": talk(p, rest(a, 1), 1); return true;
            case "money": return bank.works() ? ok(p, "bank", f.name, bank.format(f.money)) : fail(p, "no-money");
            case "deposit": return money(p, f, what, null, a[1]);
            case "invite": return invite(p, f, a[1]);
            case "claim":
                if (!leader && !(getConfig().getBoolean("officers-can-claim") && f.officer(me))) return fail(p, "only-leader");
                return claim(p, f, a[1]);
            case "war": if (a[1].equalsIgnoreCase("tp")) return enemy(p, f); break;
            default:
        }
        if (!leader) return fail(p, "only-leader");
        switch (what) {
            case "del":
                if (f.money > 0 && !bank.give(me, f.money)) return fail(p, "money-fail");
                delete(f);
                return true;
            case "kick": case "promote": case "demote": case "leader": return member(p, f, what, a[1]);
            case "desc":
                String d = ChatColor.stripColor(rest(a, 1));
                f.desc = d.substring(0, Math.min(100, d.length()));
                store.changed = true;
                return ok(p, "desc-set");
            case "unclaim":
                if (f.land == null) return fail(p, "no-land");
                f.land = null;
                store.changed = true;
                return ok(p, "unclaimed");
            case "overclaim": return overclaim(p, f);
            case "sethome": case "setpublichome":
                Faction h = here(p);
                if (h != null && h != f) return fail(p, "home-enemy");
                if (what.equals("sethome")) f.home = new Faction.Home(p.getLocation()); else f.open = new Faction.Home(p.getLocation());
                store.changed = true;
                return ok(p, "home-set");
            case "unsethome": f.home = null; store.changed = true; return ok(p, "home-gone");
            case "unsetpublichome": f.open = null; store.changed = true; return ok(p, "home-gone");
            case "withdraw": return money(p, f, what, null, a[1]);
            case "pay": return store.get(a[1]) == null ? fail(p, "no-faction", a[1]) : money(p, f, what, store.get(a[1]), a[2]);
            case "allyok": case "allyno": return answer(p, f, what.equals("allyok"));
            default:
        }
        Faction o = store.get(a[1]);
        if (o == null) return fail(p, "no-faction", a[1]);
        if (o == f) return fail(p, "own");
        return other(p, f, what, o);
    }

    private boolean invite(Player p, Faction f, String name) {
        if (getConfig().getBoolean("only-leader-and-officers-invite") && !f.officer(p.getName())) return fail(p, "only-officers");
        if (f.members.size() >= getConfig().getInt("max-players")) return fail(p, "full");
        Player q = online(name);
        if (q == null) return fail(p, "no-player", name);
        if (store.of(q.getName()) != null) return fail(p, "player-in-one", q.getName());
        if (soon(p)) return fail(p, "wait");
        invitations.put(Faction.key(q.getName()), new Ask(f.name, q.getName()));
        say(q, "invitation", p.getName(), f.name);
        return ok(p, "invited", q.getName());
    }

    private boolean member(Player p, Faction f, String what, String name) {
        String k = Faction.key(name), who = f.members.get(k);
        if (who == null) return fail(p, "not-member", name);
        if (k.equals(f.leader)) return fail(p, "yourself");
        switch (what) {
            case "kick":
                store.leave(f, who);
                out(who);
                Player q = online(who);
                if (q != null) say(q, "kicked-you", f.name);
                tell(f, "kicked", who);
                break;
            case "promote":
                if (!f.officers.add(k)) return fail(p, "already-officer", who);
                tell(f, "promoted", who);
                break;
            case "demote":
                if (!f.officers.remove(k)) return fail(p, "not-officer", who);
                tell(f, "demoted", who);
                break;
            default:
                if (online(who) == null) return fail(p, "no-player", who);
                f.leader = k;
                f.officers.remove(k);
                tell(f, "new-leader", who);
        }
        store.changed = true;
        return true;
    }

    private boolean overclaim(Player p, Faction f) {
        if (!getConfig().getBoolean("overclaim")) return fail(p, "over-off");
        Faction o = here(p);
        if (o == null || o == f) return fail(p, "over-none");
        int a = power(f), b = power(o);
        if (a <= b) return fail(p, "over-weak", o.name, b, a);
        f.land = o.land;
        o.land = null;
        store.changed = true;
        tell(f, "over-done", f.name, o.name);
        tell(o, "over-done", f.name, o.name);
        return true;
    }

    private boolean money(Player p, Faction f, String what, Faction to, String text) {
        if (!bank.works()) return fail(p, "no-money");
        long n = amount(text);
        if (n <= 0) return fail(p, "number", text);
        if (what.equals("deposit")) {
            if (bank.of(p.getName()) < n) return fail(p, "money-lack");
            if (!bank.take(p.getName(), n)) return fail(p, "money-fail");
            f.money += n;
            tell(f, "bank-in", p.getName(), bank.format(n));
        } else {
            if (to == f) return fail(p, "own");
            if (f.money < n) return fail(p, "bank-lack", bank.format(f.money));
            if (to == null && !bank.give(p.getName(), n)) return fail(p, "money-fail");
            f.money -= n;
            if (to == null) tell(f, "bank-out", p.getName(), bank.format(n));
            else {
                to.money += n;
                tell(f, "bank-paid", f.name, bank.format(n), to.name);
                tell(to, "bank-paid", f.name, bank.format(n), to.name);
            }
        }
        store.changed = true;
        save();   // both files soon: nobody should gain or lose if the power goes out
        return true;
    }

    // ---------------------------------------------------------------- allies, enemies and wars
    private boolean other(Player p, Faction f, String what, Faction o) {
        Player l = online(o.members.get(o.leader));
        int limit = getConfig().getInt("ally-limit");
        switch (what) {
            case "ally":
                if (f.allies.contains(o.key())) return fail(p, "ally-already");
                if (l == null) return fail(p, "leader-off");
                for (Faction x : new Faction[] {f, o}) if (x.allies.size() >= limit) return fail(p, "ally-limit", x.name);
                if (soon(p)) return fail(p, "wait");
                alliances.put(o.key(), new Ask(f.name, o.name));
                say(l, "ally-ask", f.name);
                return ok(p, "asked", o.name);
            case "unally":
                if (!f.allies.remove(o.key())) return fail(p, "ally-not");
                o.allies.remove(f.key());
                store.changed = true;
                tell(f, "ally-broken", f.name, o.name);
                tell(o, "ally-broken", f.name, o.name);
                return true;
            case "enemy":
                if (f.allies.contains(o.key())) return fail(p, "ally-already");
                if (soon(p)) return fail(p, "wait");
                boolean now = f.enemies.add(o.key());
                if (!now) f.enemies.remove(o.key());
                store.changed = true;
                tell(f, now ? "enemy-now" : "enemy-over", f.name, o.name);
                tell(o, now ? "enemy-now" : "enemy-over", f.name, o.name);
                return true;
            default:   // war
                if (!f.enemies.contains(o.key()) && !o.enemies.contains(f.key())) return fail(p, "war-enemy", o.name);
                if (fighting.containsKey(f.key()) || fighting.containsKey(o.key())) return fail(p, "war-already");
                Ask w = wars.get(f.key());
                if (w != null && w.from.equals(o.name) && w.until > System.currentTimeMillis()) {
                    wars.remove(f.key());
                    fighting.put(f.key(), o.key());
                    fighting.put(o.key(), f.key());
                    for (Player q : Bukkit.getOnlinePlayers()) if (in(q)) say(q, "war-start", o.name, f.name);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (!fighting.remove(f.key(), o.key())) return;
                        fighting.remove(o.key());
                        for (Player q : Bukkit.getOnlinePlayers()) if (in(q)) say(q, "war-end", o.name, f.name);
                    }, WAR / 50);
                    return true;
                }
                if (l == null) return fail(p, "leader-off");
                if (soon(p)) return fail(p, "wait");
                wars.put(o.key(), new Ask(f.name, o.name));
                say(l, "war-ask", f.name, f.name);
                return ok(p, "asked", o.name);
        }
    }

    private boolean answer(Player p, Faction f, boolean yes) {
        Ask i = alliances.remove(f.key());
        Faction o = i == null || i.until < System.currentTimeMillis() ? null : store.get(i.from);
        if (o == null) return fail(p, "ally-none");
        if (!yes) { tell(o, "ally-refused", f.name); return ok(p, "ally-refused", f.name); }
        for (Faction x : new Faction[] {f, o}) if (x.allies.size() >= getConfig().getInt("ally-limit")) return fail(p, "ally-limit", x.name);
        f.allies.add(o.key());
        o.allies.add(f.key());
        f.enemies.remove(o.key());
        o.enemies.remove(f.key());
        store.changed = true;
        tell(f, "allies-now", o.name, f.name);
        tell(o, "allies-now", o.name, f.name);
        return true;
    }

    private boolean enemy(Player p, Faction f) {
        Faction o = store.all.get(fighting.getOrDefault(f.key(), ""));
        if (o == null) return fail(p, "war-none");
        List<Player> l = online(o);
        l.removeIf(q -> q.isDead() || q.getGameMode() == GameMode.SPECTATOR);
        if (l.isEmpty()) return fail(p, "war-nobody");
        if (p.isInsideVehicle()) p.leaveVehicle();
        p.setFallDistance(0);
        p.teleport(l.get(new Random().nextInt(l.size())));
        return true;
    }

    /** To the faction, and with 2, to its allies too. */
    void talk(Player p, String text, int mode) {
        Faction f = store.of(p.getName());
        if (f == null) { chat.remove(p.getUniqueId()); fail(p, "need-faction"); return; }
        if (!in(p) || text.isEmpty()) return;
        String t = "[" + f.name + "] <" + p.getName() + "> " + text;
        List<Player> to = online(f);
        if (mode == 2) for (String k : f.allies) to.addAll(online(store.all.get(k)));
        for (Player q : to) q.sendMessage(t);
        getLogger().info(t);
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String alias, String[] a) {
        List<String> r = new ArrayList<>();
        List<String[]> l = new ArrayList<>(Arrays.asList(Words.HELP));
        if (s.hasPermission("f.admin")) l.addAll(Arrays.asList(Words.ADMIN));
        if (a.length == 1) { r.add("help"); for (String[] h : l) r.add(h[0]); }
        else if (a.length == 2)
            for (String[] h : l) {
                if (!h[0].equalsIgnoreCase(a[0])) continue;
                if (h[1].contains("faction>") || h[1].contains("faction]") || h[1].contains("faction|")) for (Faction f : store.all.values()) r.add(f.name);
                if (h[1].contains("player")) return null;   // null: the names of the players
                if (h[1].contains("|")) for (String x : h[1].substring(1, h[1].length() - 1).split("\\|")) if (!x.equals("faction")) r.add(x);
            }
        String t = a[a.length - 1].toLowerCase(Locale.ROOT);
        r.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(t));
        return r;
    }
}
