// SPDX-License-Identifier: GPL-3.0-or-later
// superBAR, by FaigerSYS, updated by JackMD (https://github.com/ifera-mc/superBAR). Java version made in December 2026 for CraftLink U.
package superbar;

import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import net.minecraft.server.v1_12_R1.*;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Statistic;
import org.bukkit.boss.BossBar;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Writes the HUD of each player. A variable is worked out only if somebody has it on the screen, and nothing is sent if the text has not changed.
 *  On a Wii U it is drawn by the CraftLink U plugin of the console: it gets the text and the place. */
final class Hud implements Runnable {
    private static final int BARS = 5, ROWS = 15;

    private static final class Viewer {
        final long since = System.currentTimeMillis();
        final boolean wiiu;
        boolean on;
        final List<BossBar> bars = new ArrayList<>();
        Side side;
        String sent;   // what the Wii U has
        Viewer(boolean wiiu) { this.wiiu = wiiu; }
    }

    private final SuperBar main;
    private final Map<UUID, Viewer> viewers = new HashMap<>();
    private final Map<String, String> shared = new HashMap<>();   // what is the same for everybody, in this update
    private final Set<String> broken = new HashSet<>();
    Settings settings;

    Hud(SuperBar main, Settings settings) { this.main = main; this.settings = settings; }

    void add(Player p) {
        Viewer v = new Viewer(main.onWiiU(p));
        v.on = settings.enabled && main.may(p, "use");
        viewers.put(p.getUniqueId(), v);
    }

    void remove(Player p) {
        Viewer v = viewers.remove(p.getUniqueId());
        if (v != null) clearBars(v);
    }

    void show(Player p, boolean on) {
        Viewer v = viewers.get(p.getUniqueId());
        if (v == null) return;
        if (v.on && !on && !v.wiiu && v.side == null) p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
        v.on = on;
        if (!on) clear(p, v);
    }

    void clear() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Viewer v = viewers.get(p.getUniqueId());
            if (v != null) clear(p, v);
        }
    }

    private static void clear(Player p, Viewer v) {
        clearBars(v);
        if (v.side != null) { v.side.remove(p); v.side = null; }
        if (v.sent != null) { console(p, new byte[2]); v.sent = null; }
    }

    private static void clearBars(Viewer v) {
        for (BossBar b : v.bars) b.removeAll();
        v.bars.clear();
    }

    /** For the plugin of the console: the place, how the screen is split, and the lines. Nothing more: hide it. */
    private static void console(Player p, byte[] what) {
        ((CraftPlayer) p).getHandle().playerConnection.sendPacket(new PacketPlayOutCustomPayload("CraftLink|Hud", new PacketDataSerializer(Unpooled.wrappedBuffer(what))));
    }

    private void console(Player p, Viewer v, List<String> lines) {
        String all = settings.position + "|" + settings.split + "|" + String.join("\n", lines);
        if (all.equals(v.sent)) return;
        v.sent = all;
        byte[] text = String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
        byte[] b = new byte[text.length + 2];
        b[0] = (byte) settings.position;
        b[1] = (byte) settings.split;
        System.arraycopy(text, 0, b, 2, text.length);
        console(p, b);
    }

    /** The list at the right of the screen of Java, in the middle. It does not touch the scoreboards of the server. */
    private static final class Side {
        private final Scoreboard board = new Scoreboard();   // our own: nobody else sees it
        private final ScoreboardObjective o = new ScoreboardObjective(board, "superbar", IScoreboardCriteria.b);
        private String title;
        private List<String> rows = new ArrayList<>();

        void show(Player p, List<String> lines) {
            PlayerConnection c = ((CraftPlayer) p).getHandle().playerConnection;
            String t = cut(lines.isEmpty() ? "" : lines.get(0), 32);
            if (!t.equals(title)) {
                o.setDisplayName(t);
                c.sendPacket(new PacketPlayOutScoreboardObjective(o, title == null ? 0 : 2));
                if (title == null) c.sendPacket(new PacketPlayOutScoreboardDisplayObjective(1, o));
                title = t;
            }
            List<String> now = new ArrayList<>();
            for (int i = 1; i < lines.size() && i <= ROWS; i++) {
                String s = cut(lines.get(i), 34);
                for (int k = 0; now.contains(s); k++) s = cut(lines.get(i), 34) + ChatColor.values()[k];   // Java does not repeat a line
                now.add(s);
            }
            for (String s : rows) if (!now.contains(s)) c.sendPacket(new PacketPlayOutScoreboardScore(s, o));
            for (int i = 0; i < now.size(); i++) {
                int was = rows.indexOf(now.get(i));
                if (was >= 0 && rows.size() - was == now.size() - i) continue;
                ScoreboardScore x = new ScoreboardScore(board, o, now.get(i));
                x.setScore(now.size() - i);
                c.sendPacket(new PacketPlayOutScoreboardScore(x));
            }
            rows = now;
        }

        void remove(Player p) { ((CraftPlayer) p).getHandle().playerConnection.sendPacket(new PacketPlayOutScoreboardObjective(o, 1)); }

        private static String cut(String s, int n) {
            if (s.length() > n) s = s.substring(0, n);
            return s.endsWith("\u00a7") ? s.substring(0, s.length() - 1) : s;
        }
    }

    @Override public void run() {
        shared.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Viewer v = viewers.get(p.getUniqueId());
            if (v == null || !v.on || v.wiiu && !settings.wiiu) continue;
            Settings.Look l = settings.normal;
            if (!settings.groups.isEmpty()) l = settings.groups.getOrDefault(String.valueOf(main.vault.group(p)), l);
            List<String> lines = new ArrayList<>();
            for (Settings.Part[] parts : l.lines) {
                StringBuilder s = new StringBuilder();
                for (Settings.Part x : parts) s.append(x.variable ? value(x.text, p, v, l) : x.text);
                lines.add(s.toString());
            }
            if (v.wiiu) { console(p, v, lines); continue; }
            if (v.side != null && !l.type.equals("sidebar") || !v.bars.isEmpty() && !l.type.equals("bossbar")) clear(p, v);
            if (l.type.equals("bossbar")) bars(p, v, lines);
            else if (l.type.equals("sidebar")) {
                if (v.side == null) v.side = new Side();
                v.side.show(p, lines);
            } else {
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(shifted(String.join(settings.separator, lines), l.shift)));
            }
        }
    }

    private void bars(Player p, Viewer v, List<String> lines) {
        lines.removeIf(s -> ChatColor.stripColor(s).trim().isEmpty());
        int n = Math.min(BARS, lines.size());
        while (v.bars.size() > n) v.bars.remove(v.bars.size() - 1).removeAll();
        for (int i = 0; i < n; i++) {
            if (i == v.bars.size()) {
                BossBar b = Bukkit.createBossBar(lines.get(i), settings.color, settings.style);
                b.addPlayer(p);
                v.bars.add(b);
                continue;
            }
            BossBar b = v.bars.get(i);
            if (!b.getTitle().equals(lines.get(i))) b.setTitle(lines.get(i));   // nothing is sent if it has not changed
            if (b.getColor() != settings.color) b.setColor(settings.color);
            if (b.getStyle() != settings.style) b.setStyle(settings.style);
        }
    }

    private static String shifted(String s, int n) {
        char[] c = new char[Math.abs(n)];
        Arrays.fill(c, ' ');
        return n < 0 ? s + new String(c) : new String(c) + s;
    }

    static final String NO_PLUGIN = "-";

    private String value(String name, Player p, Viewer v, Settings.Look l) {
        Function<Player, String> own = SuperBar.VARIABLES.get(name);
        if (own != null)
            try { return String.valueOf(own.apply(p)); }
            catch (RuntimeException x) { if (broken.add(name)) main.getLogger().warning(name + ": " + x); return "?"; }
        ItemStack hand;
        switch (name) {
            case "%NICK%": return p.getName();
            case "%MONEY%": return or(main.vault.money(p));
            case "%PP_GROUP%": return or(main.vault.group(p));
            case "%FACTION%": return SuperBar.VARIABLES.isEmpty() ? NO_PLUGIN : settings.noFaction;
            case "%ITEM_ID%": return "" + id(p.getInventory().getItemInMainHand());
            case "%ITEM_META%": hand = p.getInventory().getItemInMainHand(); return hand == null ? "0" : "" + hand.getDurability();
            case "%TIME%": return l.time.format(Instant.now());
            case "%ONLINE%": return shared.computeIfAbsent(name, k -> "" + Bukkit.getOnlinePlayers().size());
            case "%MAX_ONLINE%": return shared.computeIfAbsent(name, k -> "" + Bukkit.getMaxPlayers());
            case "%X%": return "" + p.getLocation().getBlockX();
            case "%Y%": return "" + p.getLocation().getBlockY();
            case "%Z%": return "" + p.getLocation().getBlockZ();
            case "%IP%": return !settings.showIp || p.getAddress() == null ? "***" : p.getAddress().getAddress().getHostAddress();
            case "%TAG%": return p.getDisplayName();
            case "%LEVEL%": return p.getWorld().getName();
            case "%KILLS%": return "" + p.getStatistic(Statistic.PLAYER_KILLS);
            case "%DEATHS%": return "" + p.getStatistic(Statistic.DEATHS);
            case "%GT%": return clock((System.currentTimeMillis() - v.since) / 1000, false);
            case "%AGT%": return clock(p.getStatistic(Statistic.PLAY_ONE_TICK) / 20, true);
            case "%TPS%": return shared.computeIfAbsent(name, k -> String.format(Locale.ROOT, "%.1f", Math.min(20, Bukkit.getTPS()[0])));
            case "%LOAD%": return shared.computeIfAbsent(name, k -> {
                long sum = 0;
                long[] t = MinecraftServer.getServer().h;   // how long each of the last 100 ticks took, in nanoseconds
                for (long x : t) sum += x;
                return "" + Math.min(100, Math.round(sum / 500000.0 / t.length));
            });
            default: return name;
        }
    }

    private static String or(String s) { return s == null ? NO_PLUGIN : s; }

    @SuppressWarnings("deprecation")
    private static int id(ItemStack i) { return i == null ? 0 : i.getTypeId(); }

    private static String clock(long s, boolean hours) {
        return hours ? String.format("%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%02d:%02d", s / 60, s % 60);
    }
}
