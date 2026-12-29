// NPC v1, by D4yv1d (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package npc;

import com.destroystokyo.paper.event.player.PlayerUseUnknownEntityEvent;
import com.mojang.authlib.properties.Property;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class NPCMain extends JavaPlugin implements Listener, TabExecutor {
    private static final Pattern VARIABLE = Pattern.compile("\\{(o|tps|c|date|hh:mm:ss|top[123])\\}", Pattern.CASE_INSENSITIVE);
    private static final Pattern PLAYER = Pattern.compile("[\\p{L}\\p{N}_.-]{1,32}");
    private static final Material[] FLOATS = {Material.DIAMOND, Material.EMERALD, Material.GOLD_INGOT, Material.NETHER_STAR, Material.ENDER_PEARL, Material.GOLDEN_APPLE,
        Material.DIAMOND_SWORD, Material.BOOK, Material.COMPASS, Material.CAKE, Material.BEACON, Material.GRASS, Material.CHEST, Material.TNT};

    final List<NPC> npcs = new ArrayList<>();
    final double[] far = new double[2];
    boolean signs;
    private Words words;
    private Show show;
    private ZoneId zone;
    private final Money money = new Money();
    private final Map<UUID, String> adding = new HashMap<>();   // who has to hit an NPC to give it this command
    private final Map<UUID, Long> clicked = new HashMap<>();
    private Plugin craftlink;
    private Method wiiu, ready;

    @Override public void onEnable() {
        saveDefaultConfig();
        words = new Words(getConfig().getString("language"));
        signs = getConfig().getBoolean("wiiu-signs");
        far[0] = Math.max(4, Math.min(128, getConfig().getDouble("distance")));
        far[1] = Math.max(4, Math.min(64, getConfig().getDouble("wiiu-distance")));
        zone = ZoneId.systemDefault();
        String z = getConfig().getString("timezone", "");
        if (!z.isEmpty()) try { zone = ZoneId.of(z); } catch (DateTimeException x) { getLogger().warning("Unknown timezone in config.yml: " + z); }
        craftlink = Bukkit.getPluginManager().getPlugin("CraftLink");
        if (craftlink != null)
            try {
                wiiu = craftlink.getClass().getMethod("isWiiU", Player.class);
                ready = craftlink.getClass().getMethod("isLoggedIn", Player.class);
            } catch (NoSuchMethodException x) { craftlink = null; getLogger().warning("Update CraftLink: this version does not say who plays on a Wii U."); }
        if (!load()) { Bukkit.getPluginManager().disablePlugin(this); return; }
        for (String c : new String[] {"npc", "sudo"}) { getCommand(c).setExecutor(this); getCommand(c).setTabCompleter(this); }
        show = new Show(this);
        show.open();
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override public void onDisable() { if (show != null) show.close(); }

    private boolean ask(Method m, Player p, boolean without) {
        try { return craftlink == null ? without : (Boolean) m.invoke(craftlink, p); } catch (ReflectiveOperationException x) { return without; }
    }

    boolean onWiiU(Player p) { return ask(wiiu, p, false); }

    void left(Player p) { adding.remove(p.getUniqueId()); clicked.remove(p.getUniqueId()); }

    // ---------------------------------------------------------------- npcs.yml
    private File file() { return new File(getDataFolder(), "npcs.yml"); }

    private boolean load() {
        if (!file().exists()) return true;
        YamlConfiguration y = new YamlConfiguration();
        try { y.load(file()); } catch (IOException | InvalidConfigurationException x) {
            getLogger().severe("npcs.yml cannot be read, so the plugin stops and does not touch it: " + x.getMessage());
            return false;
        }
        for (String k : y.getKeys(false)) {
            NPC n = new NPC();
            try { n.id = Integer.parseInt(k); } catch (NumberFormatException x) { continue; }
            n.type = y.getString(k + ".type", "human");
            n.text = y.getString(k + ".text", "");
            n.world = y.getString(k + ".world", "");
            n.map = y.getString(k + ".map", n.world);
            n.x = y.getDouble(k + ".x"); n.y = y.getDouble(k + ".y"); n.z = y.getDouble(k + ".z");
            n.yaw = (float) y.getDouble(k + ".yaw"); n.pitch = (float) y.getDouble(k + ".pitch");
            n.skin = y.getString(k + ".skin"); n.signature = y.getString(k + ".signature");
            n.item = y.getItemStack(k + ".item");
            if (n.item == null || n.item.getType() == Material.AIR) n.item = new ItemStack(Material.DIAMOND);
            n.commands.addAll(y.getStringList(k + ".commands"));
            n.shown = fill(n);
            npcs.add(n);
        }
        return true;
    }

    /** First to another file: if the power goes out, the old list is still there. */
    private void save(Player p) {
        YamlConfiguration y = new YamlConfiguration();
        for (NPC n : npcs) {
            String k = n.id + ".";
            y.set(k + "type", n.type); y.set(k + "text", n.text); y.set(k + "world", n.world); y.set(k + "map", n.map);
            y.set(k + "x", n.x); y.set(k + "y", n.y); y.set(k + "z", n.z); y.set(k + "yaw", n.yaw); y.set(k + "pitch", n.pitch);
            y.set(k + "skin", n.skin); y.set(k + "signature", n.signature);
            if (!n.human()) y.set(k + "item", n.item);
            y.set(k + "commands", n.commands);
        }
        Path f = file().toPath(), t = f.resolveSibling("npcs.yml.new");
        try {
            Files.write(t, y.saveToString().getBytes(StandardCharsets.UTF_8));
            Files.move(t, f, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException x) {
            getLogger().warning("npcs.yml could not be saved: " + x.getMessage());
            p.sendMessage(Words.HEAD + words.get("not-saved"));
        }
    }

    // ---------------------------------------------------------------- texts
    static String colors(String s) { return ChatColor.translateAlternateColorCodes('&', s.replaceAll("(?i)\\{(n|line)\\}", "\n")); }

    String fill(NPC n) {
        if (!n.changes()) return n.text;
        Matcher m = VARIABLE.matcher(n.text);
        StringBuffer s = new StringBuffer();
        while (m.find()) m.appendReplacement(s, Matcher.quoteReplacement(value(n, m.group(1).toLowerCase(Locale.ROOT), m.group())));
        return m.appendTail(s).toString();
    }

    private String value(NPC n, String k, String same) {
        switch (k) {
            case "o": return "" + Bukkit.getOnlinePlayers().size();
            case "tps": return String.format(Locale.ROOT, "%.1f", Math.min(20, Bukkit.getTPS()[0]));
            case "c": World w = Bukkit.getWorld(n.map); return "" + (w == null ? 0 : w.getPlayers().size());
            case "date": return ZonedDateTime.now(zone).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            case "hh:mm:ss": return ZonedDateTime.now(zone).format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            default: return n.human() ? money.top(k.charAt(3) - '0', words.get("nobody")) : same;
        }
    }

    // ---------------------------------------------------------------- commands
    private void popup(Player p, String t) { p.sendActionBar(Words.NAME + " " + t); }
    private void sound(Player p, Sound s) { p.playSound(p.getLocation(), s, 1, 1); }

    private boolean wrong(Player p, String t) {
        sound(p, Sound.ENTITY_BLAZE_SHOOT);
        p.sendMessage(Words.HEAD + t);
        return true;
    }

    private static String rest(String[] a, int from) { return String.join(" ", Arrays.asList(a).subList(Math.min(from, a.length), a.length)).trim(); }

    @Override public boolean onCommand(CommandSender s, Command c, String alias, String[] a) {
        if (c.getName().equals("sudo")) {
            if (a.length < 2) { s.sendMessage(Words.HEAD + words.get("sudo-use")); return true; }
            Player p = Bukkit.getPlayerExact(a[0]);
            if (p == null) { s.sendMessage(Words.HEAD + words.get("no-player")); return true; }
            if (p.isOp() && !s.isOp()) { s.sendMessage(Words.HEAD + words.get("no-op")); return true; }   // it would be a way to get the permissions of an operator
            getLogger().info(s.getName() + " makes " + p.getName() + " run: " + rest(a, 1));
            Bukkit.dispatchCommand(p, rest(a, 1).replaceFirst("^/", ""));
            return true;
        }
        if (!(s instanceof Player)) { s.sendMessage(words.get("in-game")); return true; }
        Player p = (Player) s;
        switch (a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT)) {
            case "add": return add(p, a);
            case "addcmd":
                String cmd = rest(a, 1).replaceFirst("^/", "");
                if (cmd.isEmpty()) return wrong(p, words.get("write-command"));
                adding.put(p.getUniqueId(), cmd);
                sound(p, Sound.ENTITY_ITEM_PICKUP);
                popup(p, words.get("hit-it"));
                return true;
            case "list-entitys": p.sendMessage(Words.HEAD + words.get("types")); return true;
            default: return wrong(p, words.get("use"));
        }
    }

    private boolean add(Player p, String[] a) {
        String type = a.length < 2 ? "" : a[1].toLowerCase(Locale.ROOT);
        if (!type.matches("human|floating|text")) return wrong(p, words.get("list"));
        World map = a.length < 3 ? null : Bukkit.getWorld(a[2]);
        if (map == null) {
            sound(p, Sound.ENTITY_BLAZE_SHOOT);
            popup(p, words.get("no-map", a.length < 3 ? "?" : a[2]));
            return true;
        }
        NPC n = new NPC();
        for (NPC o : npcs) n.id = Math.max(n.id, o.id);
        n.id++;
        n.type = type;
        n.text = colors(rest(a, 3));
        n.map = map.getName();
        Location l = p.getLocation();
        n.world = l.getWorld().getName();
        n.x = l.getX(); n.y = l.getY(); n.z = l.getZ(); n.yaw = l.getYaw(); n.pitch = l.getPitch();
        ItemStack hand = p.getInventory().getItemInMainHand();
        n.item = hand == null || hand.getType() == Material.AIR ? new ItemStack(FLOATS[new Random().nextInt(FLOATS.length)]) : hand.clone();
        n.item.setAmount(1);
        for (Property t : ((CraftPlayer) p).getHandle().getProfile().getProperties().get("textures")) { n.skin = t.getValue(); n.signature = t.getSignature(); }
        n.shown = fill(n);
        npcs.add(n);
        save(p);
        popup(p, words.get("created"));
        p.sendMessage(Words.HEAD + words.get("texts") + n.shown);
        sound(p, Sound.ENTITY_ITEM_PICKUP);
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String alias, String[] a) {
        List<String> r = new ArrayList<>();
        if (c.getName().equals("sudo")) return a.length == 1 ? null : r;
        if (a.length == 1) r.addAll(Arrays.asList("add", "addcmd", "list-entitys"));
        else if (a[0].equalsIgnoreCase("add") && a.length == 2) r.addAll(Arrays.asList("human", "floating", "text"));
        else if (a[0].equalsIgnoreCase("add") && a.length == 3) for (World w : Bukkit.getWorlds()) r.add(w.getName());
        r.removeIf(x -> !x.toLowerCase(Locale.ROOT).startsWith(a[a.length - 1].toLowerCase(Locale.ROOT)));
        return r;
    }

    // ---------------------------------------------------------------- hits
    @EventHandler public void hit(PlayerUseUnknownEntityEvent e) {
        Player p = e.getPlayer();
        NPC n = show.hit(p, e.getEntityId());
        if (n == null || !e.isAttack() && !getConfig().getBoolean("right-click")) return;
        if (!ask(ready, p, true) || p.isDead() || p.getGameMode() == GameMode.SPECTATOR) return;
        long t = System.nanoTime() / 1000000;
        Long before = clicked.put(p.getUniqueId(), t);
        if (before != null && t - before < Math.max(150, getConfig().getInt("click-delay"))) return;   // one right click arrives several times
        String cmd = adding.remove(p.getUniqueId());
        if (cmd != null && p.hasPermission("npc.command")) {
            n.commands.add(cmd);
            save(p);
            popup(p, words.get("added"));
            sound(p, Sound.BLOCK_ANVIL_LAND);
            return;
        }
        if (p.isOp() && p.hasPermission("npc.command") && p.getInventory().getItemInMainHand().getType() == Material.BONE) {
            show.remove(n);
            npcs.remove(n);
            save(p);
            popup(p, words.get("removed"));
            return;
        }
        if (!PLAYER.matcher(p.getName()).matches()) return;   // a strange name could add words to the command
        for (String k : new ArrayList<>(n.commands)) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), k.replace("{player}", p.getName()));
    }
}
