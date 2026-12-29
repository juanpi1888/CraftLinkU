// FactionsPro, by Tethered_, updated by DayKoala and Dorad (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package factionspro;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.projectiles.ProjectileSource;

/** Protects the land, and what happens to the players. */
final class Guard implements Listener {
    private static final Set<InventoryType> KEPT = EnumSet.of(InventoryType.CHEST, InventoryType.DISPENSER, InventoryType.DROPPER, InventoryType.HOPPER, InventoryType.FURNACE,
        InventoryType.BREWING, InventoryType.SHULKER_BOX, InventoryType.BEACON);
    private static final Set<Material> USED = EnumSet.of(Material.JUKEBOX, Material.FLOWER_POT, Material.CAKE_BLOCK, Material.DRAGON_EGG);
    private final FactionsPro main;
    private final Map<String, Long> warned = new HashMap<>();

    Guard(FactionsPro main) { this.main = main; }

    /** Land of a faction that is not the one of this player. */
    private boolean no(Player p, Location l) {
        Faction f = main.store.at(l.getWorld().getName(), l.getBlockX(), l.getBlockZ());
        if (f == null || f == main.store.of(p.getName())) return false;
        p.sendActionBar(main.words.get(p, "protected", f.name));
        return true;
    }

    private static Player who(Entity e) {
        ProjectileSource s = e instanceof Projectile ? ((Projectile) e).getShooter() : null;
        return e instanceof Player ? (Player) e : s instanceof Player ? (Player) s : null;
    }

    @EventHandler(ignoreCancelled = true) public void on(BlockBreakEvent e) { if (no(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void on(BlockPlaceEvent e) { if (no(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void on(BlockMultiPlaceEvent e) {   // the other half of a bed or a door
        for (org.bukkit.block.BlockState b : e.getReplacedBlockStates()) if (no(e.getPlayer(), b.getLocation())) { e.setCancelled(true); return; }
    }
    @EventHandler(ignoreCancelled = true) public void on(PlayerBucketEmptyEvent e) { if (no(e.getPlayer(), e.getBlockClicked().getRelative(e.getBlockFace()).getLocation())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void on(PlayerBucketFillEvent e) {
        Block b = e.getBlockClicked();
        if (no(e.getPlayer(), b.getLocation()) || no(e.getPlayer(), b.getRelative(e.getBlockFace()).getLocation())) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void on(BlockIgniteEvent e) { if (e.getPlayer() != null && no(e.getPlayer(), e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void on(PlayerInteractEvent e) {
        Block b = e.getClickedBlock();
        if (b != null && e.getAction() != Action.LEFT_CLICK_BLOCK && (e.getAction() == Action.PHYSICAL ? b.getType() == Material.SOIL : USED.contains(b.getType())) && no(e.getPlayer(), b.getLocation())) e.setCancelled(true);
    }

    /** Pistons, water and lava do not go into a land from outside, nor take anything out of it. */
    private boolean crosses(Block from, Block to) {
        Faction f = main.store.at(to.getWorld().getName(), to.getX(), to.getZ());
        return f != null && !f.land.has(from.getWorld().getName(), from.getX(), from.getZ());
    }
    private boolean crosses(Block piston, List<Block> moved, BlockFace to) {
        for (Block b : moved) if (crosses(piston, b) || crosses(piston, b.getRelative(to))) return true;
        return false;
    }
    @EventHandler(ignoreCancelled = true) public void on(BlockPistonExtendEvent e) { if (crosses(e.getBlock(), e.getBlocks(), e.getDirection())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void on(BlockPistonRetractEvent e) { if (crosses(e.getBlock(), e.getBlocks(), e.getDirection())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void on(BlockFromToEvent e) { if (crosses(e.getBlock(), e.getToBlock())) e.setCancelled(true); }

    @EventHandler(ignoreCancelled = true) public void on(InventoryOpenEvent e) {
        Location l = KEPT.contains(e.getInventory().getType()) && e.getPlayer() instanceof Player ? e.getInventory().getLocation() : null;   // null: a window that is not in the world
        if (l != null && l.getWorld() != null && no((Player) e.getPlayer(), l)) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void on(HangingPlaceEvent e) { if (e.getPlayer() != null && no(e.getPlayer(), e.getEntity().getLocation())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void on(HangingBreakByEntityEvent e) {
        Player p = who(e.getRemover());
        if (p != null && no(p, e.getEntity().getLocation())) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void on(PlayerInteractEntityEvent e) {
        if (e.getRightClicked() instanceof ItemFrame && no(e.getPlayer(), e.getRightClicked().getLocation())) e.setCancelled(true);
    }
    @EventHandler(ignoreCancelled = true) public void on(PlayerArmorStandManipulateEvent e) { if (no(e.getPlayer(), e.getRightClicked().getLocation())) e.setCancelled(true); }

    @EventHandler(ignoreCancelled = true) public void on(EntityDamageByEntityEvent e) {
        Player p = who(e.getDamager());
        if (p == null) return;
        if (e.getEntity() instanceof ItemFrame || e.getEntity() instanceof ArmorStand) { if (no(p, e.getEntity().getLocation())) e.setCancelled(true); return; }
        if (!(e.getEntity() instanceof Player) || e.getEntity() == p) return;
        Faction a = main.store.of(p.getName()), b = main.store.of(e.getEntity().getName());
        if (a != null && b != null && (a == b || a.allies.contains(b.key()))) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true) public void on(EntityExplodeEvent e) {
        Set<Faction> hit = new HashSet<>();
        for (Block b : e.blockList()) { Faction f = main.store.at(b.getWorld().getName(), b.getX(), b.getZ()); if (f != null) hit.add(f); }
        long now = System.currentTimeMillis();
        for (Faction f : hit) {
            if (warned.getOrDefault(f.name, 0L) > now) continue;
            warned.put(f.name, now + 3000);
            for (Player p : main.online(f)) p.sendActionBar(main.words.get(p, "attack"));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR) public void on(PlayerDeathEvent e) {
        Player p = e.getEntity(), k = p.getKiller();
        if (k == null || k == p) return;
        int[] a = main.power(k.getName()), b = main.power(p.getName());
        if (a[0] < a[1]) main.power(k.getName(), a[0] + 1, a[1]);
        if (b[0] > 0) main.power(p.getName(), b[0] - 1, b[1]);
        Faction f = main.store.of(p.getName());
        if (f != null) for (Player q : main.online(f)) if (q != p && q != k && q.getWorld().getGameRuleValue("showDeathMessages").equals("false")) main.say(q, "killed", p.getName(), k.getName());   // if not, everybody already sees it
    }

    /** The chat runs apart from the game, so the message is delivered in the next tick. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true) public void on(AsyncPlayerChatEvent e) {
        Integer mode = main.chat.get(e.getPlayer().getUniqueId());
        if (mode == null) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        String t = e.getMessage();
        Bukkit.getScheduler().runTask(main, () -> { if (p.isOnline()) main.talk(p, t, mode); });
    }

    @EventHandler(priority = EventPriority.MONITOR) public void on(PlayerJoinEvent e) { main.tag(e.getPlayer().getName()); }
    @EventHandler(priority = EventPriority.MONITOR) public void on(PlayerQuitEvent e) {
        main.untag(e.getPlayer().getName());
        main.chat.remove(e.getPlayer().getUniqueId());
        main.watching.remove(e.getPlayer().getUniqueId());
    }
}
