// NPC v1, by D4yv1d (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package npc;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_12_R1.CraftWorld;
import org.bukkit.craftbukkit.v1_12_R1.inventory.CraftItemStack;
import org.bukkit.inventory.ItemStack;

/** One NPC: what is saved and how it is drawn, one way for Java and another for the Wii U. */
final class NPC {
    /** Tells the translator to leave a name as it is, with its colors. */
    private static final String RAW = "\uf8ff";
    private static final int WIDE = 15;   // letters of a sign, and of a name of the console with its colors
    private static final double ROW = 0.25;

    int id;
    String type, text, world, map, skin, signature;
    double x, y, z;
    float yaw, pitch;
    ItemStack item;
    final List<String> commands = new ArrayList<>();

    /** The text with its variables already changed. */
    String shown = "";
    long tagged;   // when the name on the console last changed

    static final class Look {
        final List<Packet<?>> show = new ArrayList<>();
        final List<EntityArmorStand> rows = new ArrayList<>();
        final List<Integer> ids = new ArrayList<>();
        String tag;
        List<String> sign = Collections.emptyList();
        Entity named;
    }
    private Look java, wiiu;

    boolean human() { return type.equals("human"); }
    boolean changes() { return text.indexOf('{') >= 0; }
    void forget() { java = wiiu = null; }
    void forgetJava() { java = null; }
    void forgetWiiU() { wiiu = null; }

    Look look(boolean console) {
        WorldServer w = ((CraftWorld) Bukkit.getWorld(world)).getHandle();
        if (console) return wiiu == null ? wiiu = forWiiU(w) : wiiu;
        return java == null ? java = forJava(w) : java;
    }

    // ---------------------------------------------------------------- pieces
    private static Field field(Class<?> c, String n) {
        try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException x) { throw new ExceptionInInitializerError(x); }
    }
    private static final Field LIST = field(PacketPlayOutPlayerInfo.class, "b"), TEAM = field(PacketPlayOutScoreboardTeam.class, "a"), SEEN = field(PacketPlayOutScoreboardTeam.class, "e"),
        PUSH = field(PacketPlayOutScoreboardTeam.class, "f"), WHO = field(PacketPlayOutScoreboardTeam.class, "h"), WHAT = field(PacketPlayOutScoreboardTeam.class, "i");

    @SuppressWarnings("unchecked")
    private static Packet<?> listed(boolean in, GameProfile g) {
        PacketPlayOutPlayerInfo k = new PacketPlayOutPlayerInfo(in ? PacketPlayOutPlayerInfo.EnumPlayerInfoAction.ADD_PLAYER : PacketPlayOutPlayerInfo.EnumPlayerInfoAction.REMOVE_PLAYER, Collections.<EntityPlayer>emptyList());
        try { ((List<Object>) LIST.get(k)).add(k.new PlayerInfoData(g, 0, EnumGamemode.SURVIVAL, null)); } catch (IllegalAccessException x) { throw new IllegalStateException(x); }
        return k;
    }

    /** The team whose names are not drawn. create: starts it empty; if not, name goes in. */
    static Packet<?> team(boolean create, String name) {
        PacketPlayOutScoreboardTeam k = new PacketPlayOutScoreboardTeam();
        try {
            TEAM.set(k, "npc-v1"); SEEN.set(k, "never"); PUSH.set(k, "never");
            WHAT.setInt(k, create ? 0 : 3);
            WHO.set(k, name == null ? new ArrayList<>() : new ArrayList<>(Collections.singletonList(name)));
        } catch (IllegalAccessException x) { throw new IllegalStateException(x); }
        return k;
    }

    private UUID uuid() { return new UUID(0x4e50430000002000L, 0x8000000000000000L | id); }   // version 2: no real player has one
    /** Nobody reads it: in Java the text is on the lines above. */
    String hidden() { return "npc" + ChatColor.COLOR_CHAR + "r" + id; }
    Packet<?> unlist() { return listed(false, new GameProfile(uuid(), hidden())); }

    private EntityHuman body(Look l, WorldServer w, String name, boolean skinned) {
        GameProfile g = new GameProfile(uuid(), name);
        if (skinned && skin != null && signature != null) g.getProperties().put("textures", new Property("textures", skin, signature));
        EntityHuman e = new EntityHuman(w, g) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean z() { return false; }
        };
        e.setPositionRotation(x, y, z, yaw, pitch);
        e.getDataWatcher().set(new DataWatcherObject<>(13, DataWatcherRegistry.a), (byte) 127);   // every layer of the skin
        l.show.add(listed(true, g));
        l.ids.add(e.getId());
        return e;
    }

    private void stand(Look l, EntityHuman e) {
        l.show.add(new PacketPlayOutNamedEntitySpawn(e));
        l.show.add(new PacketPlayOutEntityHeadRotation(e, (byte) (int) (yaw * 256 / 360)));
    }

    static Packet<?> data(Entity e) { return new PacketPlayOutEntityMetadata(e.getId(), e.getDataWatcher(), true); }

    private Entity item(Look l, WorldServer w, double x, double y, double z) {
        EntityItem e = new EntityItem(w, x, y, z, CraftItemStack.asNMSCopy(item));
        e.motX = e.motY = e.motZ = 0;
        e.setNoGravity(true);
        l.show.add(new PacketPlayOutSpawnEntity(e, 2, 1));
        l.show.add(data(e));
        l.ids.add(e.getId());
        return e;
    }

    // ---------------------------------------------------------------- Java
    static boolean blank(String s) { return ChatColor.stripColor(s).trim().isEmpty(); }

    private Look forJava(WorldServer w) {
        Look l = new Look();
        double top = y + 1.8;
        if (human()) stand(l, body(l, w, hidden(), true));
        else {
            EntityArmorStand e = new EntityArmorStand(w);   // what the clicks hit
            e.setInvisible(true);
            e.setNoGravity(true);
            e.setPosition(x, y, z);
            l.show.add(new PacketPlayOutSpawnEntityLiving(e));
            l.ids.add(e.getId());
            top = y + 1.2;
        }
        String[] t = shown.split("\n", -1);
        for (int i = 0; i < t.length; i++) {
            EntityArmorStand e = new EntityArmorStand(w);
            e.setInvisible(true);
            e.setMarker(true);
            e.setNoGravity(true);
            e.setPosition(x, top + (t.length - 1 - i) * ROW, z);
            e.setCustomName(t[i]);
            e.setCustomNameVisible(!blank(t[i]));
            l.rows.add(e);
            l.show.add(new PacketPlayOutSpawnEntityLiving(e));
            l.ids.add(e.getId());
        }
        if (!human()) item(l, w, x, top + t.length * ROW + .55, z);
        return l;
    }

    // ---------------------------------------------------------------- Wii U
    /** Fewest color codes that write the same: the console draws the colors, and bold and the rest only take up room. */
    private static String write(List<String> l) {
        StringBuilder s = new StringBuilder();
        char now = 'f';
        for (String c : l) {
            if (c.charAt(0) != ' ' && c.charAt(1) != now) s.append(ChatColor.COLOR_CHAR).append(now = c.charAt(1));
            s.append(c.charAt(0));
        }
        return s.toString();
    }

    /** Each letter with its color. */
    private static List<String> letters(String s) {
        List<String> l = new ArrayList<>();
        char now = 'f';
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != ChatColor.COLOR_CHAR) { if (c >= ' ') l.add("" + c + now); continue; }
            if (++i == s.length()) break;
            c = Character.toLowerCase(s.charAt(i));
            if ("0123456789abcdef".indexOf(c) >= 0) now = c; else if (c == 'r') now = 'f';
        }
        while (!l.isEmpty() && l.get(0).charAt(0) == ' ') l.remove(0);
        while (!l.isEmpty() && l.get(l.size() - 1).charAt(0) == ' ') l.remove(l.size() - 1);
        return l;
    }

    /** What fits of a line, without cutting words if it can be helped, and what is left of it. */
    private static String[] cut(List<String> l, boolean colors) {
        int n = l.size();
        while ((colors ? write(l.subList(0, n)).length() : n) > WIDE) n--;
        int k = n;
        if (n < l.size()) {
            while (k > 0 && l.get(k).charAt(0) != ' ') k--;
            if (k == 0) k = n;
        }
        String a = write(l.subList(0, k)), b = write(l.subList(k, l.size()));
        return new String[] {a, b};
    }

    static String tag(String line, List<String> rest) {
        List<String> l = letters(line);
        if (write(l).length() > WIDE && l.size() <= WIDE) l = letters(ChatColor.stripColor(write(l)));   // better whole than with colors
        String[] t = cut(l, true);
        if (!t[1].isEmpty()) rest.add(t[1]);
        return RAW + (t[0].isEmpty() ? "NPC" : t[0]) + " ";   // the space: the console does not draw who is called like one of its players
    }

    /** The lines with their colors. A color takes the room of two letters on the console, unless then the text would not fit. */
    static List<String> sign(List<String> lines, int most) {
        List<String> r = sign(lines, true);
        if (r.size() > most) r = sign(lines, false);
        return r.size() > most ? new ArrayList<>(r.subList(0, most)) : r;
    }

    private static List<String> sign(List<String> lines, boolean colors) {
        List<String> r = new ArrayList<>();
        for (String s : lines) {
            List<String> l = letters(s);
            boolean wide = colors && l.size() > WIDE;   // it is cut anyway: with room for its color in every piece
            if (l.isEmpty()) r.add("");
            while (!l.isEmpty()) {
                String[] t = cut(l, wide);
                r.add(t[0]);
                l = letters(t[1]);
            }
        }
        while (!r.isEmpty() && r.get(r.size() - 1).isEmpty()) r.remove(r.size() - 1);
        return r;
    }

    /** Name and sign that the console should have now. */
    Object[] onWiiU() {
        List<String> t = new ArrayList<>(Arrays.asList(shown.split("\n", -1))), rest = new ArrayList<>();
        if (!human()) return new Object[] {null, sign(t, 8)};
        String name = tag(t.remove(0), rest);
        rest.addAll(t);
        return new Object[] {name, sign(rest, 4)};
    }

    @SuppressWarnings("unchecked")
    private Look forWiiU(WorldServer w) {
        Look l = new Look();
        Object[] t = onWiiU();
        l.tag = (String) t[0];
        l.sign = (List<String>) t[1];
        if (human()) {
            EntityHuman e = body(l, w, l.tag, false);
            e.setCustomName(shown);   // the whole text, for whoever looks at it
            l.named = e;
            stand(l, e);
            return l;
        }
        // Something invisible holds the text that is read when looking at it
        double cx = Math.floor(x) + .5, cz = Math.floor(z) + .5, up = Math.floor(y + .01) + (l.sign.size() > 4 ? 2 : 1) + .1;
        EntitySilverfish s = new EntitySilverfish(w);
        s.setPositionRotation(cx, up, cz, 0, 0);
        s.setInvisible(true);
        s.setNoGravity(true);
        s.setCustomName(shown);
        l.named = s;
        l.show.add(new PacketPlayOutSpawnEntityLiving(s));
        l.ids.add(s.getId());
        item(l, w, cx, up + .2, cz);   // on the console it falls: the translator holds it
        return l;
    }

    /** Where its signs go, from top to bottom: nothing real is covered. */
    List<Block> signs(int rows) {
        if (rows == 0) return Collections.emptyList();
        org.bukkit.World w = Bukkit.getWorld(world);
        int bx = (int) Math.floor(x), by = (int) Math.floor(y + .01), bz = (int) Math.floor(z);
        if (!human()) {
            List<Block> l = new ArrayList<>();
            for (int i = rows > 4 ? 1 : 0; i >= 0; i--) l.add(w.getBlockAt(bx, by + i, bz));
            for (Block b : l) if (!b.isEmpty()) return Collections.emptyList();
            return l;
        }
        double a = Math.toRadians(yaw);
        int fx = (int) Math.floor(x - Math.sin(a)), fz = (int) Math.floor(z + Math.cos(a));
        for (Block b : new Block[] {w.getBlockAt(fx, by, fz), w.getBlockAt(bx, by + 3, bz)}) if (b.isEmpty()) return Collections.singletonList(b);
        return Collections.emptyList();
    }

    byte turned() { return (byte) (Math.round(yaw * 16 / 360) & 15); }
}
