// NPC v1, by D4yv1d (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package npc;

import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.WorldUnloadEvent;

/** What each player sees. Each one is looked at twice a second, and the texts once. */
final class Show implements Listener {
    private static final int LOOK = 10, LISTED = 60, RENAME = 100;   // ticks

    private static final class Watcher {
        final Player p;
        final boolean wiiu;
        final Map<NPC, List<Block>> sees = new LinkedHashMap<>();   // and its signs, on a Wii U
        boolean team;
        long ready;
        Watcher(Player p, boolean wiiu) { this.p = p; this.wiiu = wiiu; }
    }

    private final NPCMain main;
    private final Map<UUID, Watcher> all = new LinkedHashMap<>();
    private long now;

    Show(NPCMain main) { this.main = main; }

    void open() {
        Bukkit.getPluginManager().registerEvents(this, main);
        for (Player p : Bukkit.getOnlinePlayers()) join(p);
        Bukkit.getScheduler().runTaskTimer(main, this::tick, 1, 1);
    }

    void close() { for (Watcher w : all.values()) for (NPC n : new ArrayList<>(w.sees.keySet())) hide(w, n); }

    private static void send(Watcher w, Packet<?> k) { ((CraftPlayer) w.p).getHandle().playerConnection.sendPacket(k); }

    private void tick() {
        now++;
        if (all.isEmpty() || main.npcs.isEmpty()) return;
        if (now % 20 == 0) texts();
        int i = 0;
        for (Watcher w : all.values()) if ((now + i++) % LOOK == 0 && now >= w.ready && !w.p.isDead()) look(w);
    }

    private void look(Watcher w) {
        Location l = w.p.getLocation();
        String here = l.getWorld().getName();
        double d = w.wiiu ? main.far[1] : main.far[0];
        for (NPC n : main.npcs) {
            boolean seen = w.sees.containsKey(n);
            double max = seen ? d + 4 : d, x = l.getX() - n.x, y = l.getY() - n.y, z = l.getZ() - n.z;
            boolean near = n.world.equals(here) && x * x + y * y + z * z <= max * max;
            if (near && !seen) draw(w, n); else if (!near && seen) hide(w, n);
        }
    }

    private void draw(Watcher w, NPC n) {
        if (n.changes()) {
            String t = main.fill(n);
            if (!t.equals(n.shown)) change(n, t);   // nobody was looking and it is old
        }
        NPC.Look l = n.look(w.wiiu);
        if (n.human() && !w.wiiu) {
            if (!w.team) { w.team = true; send(w, NPC.team(true, null)); }
            send(w, NPC.team(false, n.hidden()));
            Bukkit.getScheduler().runTaskLater(main, () -> { if (all.get(w.p.getUniqueId()) == w) send(w, n.unlist()); }, LISTED);   // time to load the skin
        }
        for (Packet<?> k : l.show) send(w, k);
        w.sees.put(n, Collections.emptyList());
        if (w.wiiu) sign(w, n, l);
    }

    /** Signs that only this Wii U has. The translator turns hitting them into hitting the NPC. */
    @SuppressWarnings("deprecation")
    private void sign(Watcher w, NPC n, NPC.Look l) {
        List<Block> at = main.signs ? n.signs(l.sign.size()) : Collections.emptyList();
        for (Block b : w.sees.get(n)) if (!at.contains(b)) w.p.sendBlockChange(b.getLocation(), b.getType(), b.getData());
        w.sees.put(n, at);
        PacketDataSerializer d = new PacketDataSerializer(Unpooled.buffer());
        d.d(l.ids.get(0));
        for (int i = 0; i < at.size(); i++) {
            Block b = at.get(i);
            String[] t = {"", "", "", ""};
            for (int k = 0; k < 4 && i * 4 + k < l.sign.size(); k++) t[k] = l.sign.get(i * 4 + k);
            w.p.sendBlockChange(b.getLocation(), org.bukkit.Material.SIGN_POST, n.turned());
            w.p.sendSignChange(b.getLocation(), t);
            d.writeInt(b.getX()); d.writeInt(b.getY()); d.writeInt(b.getZ());
        }
        send(w, new PacketPlayOutCustomPayload("CraftLink|Npc", d));
    }

    @SuppressWarnings("deprecation")
    private void hide(Watcher w, NPC n) {
        for (Block b : w.sees.remove(n)) if (b.getWorld() == w.p.getWorld()) w.p.sendBlockChange(b.getLocation(), b.getType(), b.getData());
        send(w, new PacketPlayOutEntityDestroy(n.look(w.wiiu).ids.stream().mapToInt(Integer::intValue).toArray()));
    }

    void remove(NPC n) { for (Watcher w : all.values()) if (w.sees.containsKey(n)) hide(w, n); n.forget(); }

    // ---------------------------------------------------------------- texts that change
    private void texts() {
        Set<NPC> seen = new LinkedHashSet<>();
        for (Watcher w : all.values()) for (NPC n : w.sees.keySet()) if (n.changes()) seen.add(n);
        for (NPC n : seen) {
            String t = main.fill(n);
            if (!t.equals(n.shown) || late(n)) change(n, t);
        }
    }

    /** The name over the head on a Wii U is still an old one. */
    private boolean late(NPC n) { return n.human() && now - n.tagged >= RENAME && watched(n, true) && !n.onWiiU()[0].equals(n.look(true).tag); }

    private boolean watched(NPC n, boolean wiiu) {
        for (Watcher w : all.values()) if (w.wiiu == wiiu && w.sees.containsKey(n)) return true;
        return false;
    }

    @SuppressWarnings("unchecked")
    private void change(NPC n, String t) {
        boolean pc = watched(n, false), console = watched(n, true);
        NPC.Look a = pc ? n.look(false) : null, b = console ? n.look(true) : null;
        String[] rows = t.split("\n", -1);
        Object[] want = null;
        boolean again = pc && a.rows.size() != rows.length, rename = false;
        String before = n.shown;
        n.shown = t;
        if (console) {
            want = n.onWiiU();
            rename = n.human() && !want[0].equals(b.tag) && now - n.tagged >= RENAME   // only a new character can have another name: not all the time
                || !n.human() && b.sign.size() > 4 != ((List<String>) want[1]).size() > 4;
        }
        List<Watcher> redraw = new ArrayList<>();
        n.shown = before;
        for (Watcher w : all.values()) if (w.sees.containsKey(n) && (w.wiiu ? rename : again)) { hide(w, n); redraw.add(w); }
        n.shown = t;
        if (!pc || again) n.forgetJava();
        if (!console || rename) { n.forgetWiiU(); if (rename) n.tagged = now; }
        for (Watcher w : redraw) draw(w, n);
        if (pc && !again)
            for (int i = 0; i < rows.length; i++) {
                EntityArmorStand e = a.rows.get(i);
                if (e.getCustomName().equals(rows[i])) continue;
                e.setCustomName(rows[i]);
                e.setCustomNameVisible(!NPC.blank(rows[i]));
                for (Watcher w : all.values()) if (!w.wiiu && w.sees.containsKey(n)) send(w, NPC.data(e));
            }
        if (console && !rename) {
            boolean other = !want[1].equals(b.sign);
            b.sign = (List<String>) want[1];
            b.named.setCustomName(t);
            for (Watcher w : all.values()) if (w.wiiu && w.sees.containsKey(n)) { send(w, NPC.data(b.named)); if (other) sign(w, n, b); }
        }
    }

    // ---------------------------------------------------------------- hits
    NPC hit(Player p, int entity) {
        Watcher w = all.get(p.getUniqueId());
        if (w == null) return null;
        for (NPC n : w.sees.keySet())
            if (n.look(w.wiiu).ids.contains(entity)) {
                Location l = p.getLocation();
                double x = l.getX() - n.x, y = l.getY() - n.y, z = l.getZ() - n.z;
                return l.getWorld().getName().equals(n.world) && x * x + y * y + z * z <= 64 ? n : null;
            }
        return null;
    }

    // ---------------------------------------------------------------- players
    private void join(Player p) {
        Watcher w = new Watcher(p, main.onWiiU(p));
        w.ready = now + 10;
        all.put(p.getUniqueId(), w);
    }

    /** The game forgets everything it was drawing when it changes worlds or dies. */
    private void forget(Player p) {
        Watcher w = all.get(p.getUniqueId());
        if (w == null) return;
        w.sees.clear();
        w.ready = now + 10;
    }

    @EventHandler(priority = EventPriority.MONITOR) public void join(PlayerJoinEvent e) { join(e.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR) public void quit(PlayerQuitEvent e) { all.remove(e.getPlayer().getUniqueId()); main.left(e.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR) public void world(PlayerChangedWorldEvent e) { forget(e.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR) public void respawn(PlayerRespawnEvent e) { forget(e.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void unload(WorldUnloadEvent e) {
        for (NPC n : main.npcs) if (n.world.equals(e.getWorld().getName())) n.forget();   // the drawings remember the world
    }
}
