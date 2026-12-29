// SPDX-License-Identifier: GPL-3.0-or-later
// superBAR, by FaigerSYS, updated by JackMD (https://github.com/ifera-mc/superBAR). Java version made in December 2026 for CraftLink U.
package superbar;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.ChatColor;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/** config.yml and groups.yml. */
final class Settings {
    /** What /sb set can change. */
    static final List<String> KEYS = Arrays.asList("hud-format", "hud-shift-level", "timer", "time-format", "no-faction", "timezone", "position", "split-screen", "type", "default-enabled",
        "wiiu", "bar-color", "bar-style", "separator", "show-ip");
    private static final String[] OF_GROUPS = {"hud-format", "hud-shift-level", "type", "time-format"};
    private static final String DEFAULT = "%DEFAULT%";
    /** What came in config.yml before: 2.0.0-java1 and java2. */
    private static final List<String> OLD = Arrays.asList("&6&lINFORMACIÓN\n&7Jugador: &f%NICK%\n&7En línea: &a%ONLINE%/%MAX_ONLINE%\n&7Mundo: &f%LEVEL%\n&7Posición: &f%X% %Y% %Z%\n&7Bajas: &c%KILLS%\n&7Hora: &f%TIME%",
        "Información\nJugador: %NICK%\nEn línea: %ONLINE%/%MAX_ONLINE%\nMundo: %LEVEL%\nPosición: %X% %Y% %Z%\nBajas: %KILLS%\nHora: %TIME%");

    /** How the HUD is for the players of one group. */
    static final class Look {
        List<Part[]> lines = new ArrayList<>();
        String type;
        int shift;
        DateTimeFormatter time;
    }
    /** A piece of the text: something fixed or a variable. */
    static final class Part {
        final String text;
        final boolean variable;
        Part(String text, boolean variable) { this.text = text; this.variable = variable; }
    }

    Look normal;
    final Map<String, Look> groups = new HashMap<>();
    boolean enabled, wiiu, showIp;
    int timer, position, split;
    String noFaction, separator;
    ZoneId zone;
    BarColor color;
    BarStyle style;

    private Settings() {}

    static YamlConfiguration read(File f) throws IOException {
        YamlConfiguration y = new YamlConfiguration();
        try { y.loadFromString(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8)); }
        catch (InvalidConfigurationException x) { throw new IOException(f.getName() + ": " + x.getMessage()); }
        return y;
    }

    static Settings load(SuperBar bar, Collection<String> names) throws IOException {
        File f = new File(bar.getDataFolder(), "config.yml");
        if (!f.exists()) bar.saveDefaultConfig();
        YamlConfiguration y = read(f);
        if (OLD.contains(y.getString("hud-format"))) {   // nobody had changed it: it gets the new look
            set(bar, "hud-format", YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(bar.getResource("config.yml"), StandardCharsets.UTF_8)).getString("hud-format").replace("\n", "\\n"));
            y = read(f);
        }
        Settings s = new Settings();
        s.enabled = y.getBoolean("default-enabled", true);
        s.wiiu = y.getBoolean("wiiu", true);
        s.showIp = y.getBoolean("show-ip", false);
        s.timer = Math.max(1, Math.min(40, y.getInt("timer", 20)));
        s.position = where(bar, "position", y.getString("position", "right"), PLACES, 5);
        s.split = where(bar, "split-screen", y.getString("split-screen", "auto"), SPLITS, 0);
        s.noFaction = color(y.getString("no-faction", "-"));
        s.separator = color(y.getString("separator", "  "));
        s.color = pick(bar, "bar-color", y.getString("bar-color", "green"), BarColor.GREEN);
        s.style = pick(bar, "bar-style", y.getString("bar-style", "solid"), BarStyle.SOLID);
        String z = String.valueOf(y.get("timezone", "false"));
        s.zone = ZoneId.systemDefault();
        if (!z.equals("false") && !z.isEmpty())
            try { s.zone = ZoneId.of(z); } catch (DateTimeException x) { bar.getLogger().warning("timezone: " + z + " does not exist"); }
        s.normal = look(y, null, s.zone);
        if (!names.isEmpty()) {
            File g = new File(bar.getDataFolder(), "groups.yml");
            YamlConfiguration all = g.exists() ? read(g) : new YamlConfiguration();
            StringBuilder add = new StringBuilder(g.exists() ? "" : "# Settings of each permission group. %DEFAULT% takes the value of config.yml. New groups are added here with /sb reload\n");
            for (String n : names) {
                ConfigurationSection c = all.getConfigurationSection(n);
                if (c != null) { s.groups.put(n, look(y, c, s.zone)); continue; }
                add.append(quote(n)).append(":\n");
                for (String k : OF_GROUPS) add.append("  ").append(k).append(": \"" + DEFAULT + "\"\n");
            }
            if (add.length() > 0 && add.indexOf(":\n") > 0)
                Files.write(g.toPath(), add.toString().getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        }
        return s;
    }

    private static final List<String> PLACES = Arrays.asList("top-left", "top", "top-right", "left", "center", "right", "bottom-left", "bottom", "bottom-right"),
        SPLITS = Arrays.asList("auto", "horizontal", "vertical");

    private static int where(SuperBar bar, String key, String v, List<String> all, int other) {
        int i = all.indexOf(v.trim().toLowerCase(Locale.ROOT).replace('_', '-').replace(' ', '-'));
        if (i < 0) bar.getLogger().warning(key + ": " + v + " does not exist. Use one of these: " + String.join(", ", all));
        return i < 0 ? other : i;
    }

    private static <T extends Enum<T>> T pick(SuperBar bar, String key, String v, T other) {
        try { return Enum.valueOf(other.getDeclaringClass(), v.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException x) { bar.getLogger().warning(key + ": " + v + " does not exist"); return other; }
    }

    private static String get(YamlConfiguration y, ConfigurationSection group, String key, String other) {
        String v = y.getString(key, other);
        return group == null || !group.contains(key) ? v : group.getString(key).replace(DEFAULT, v);
    }

    private static Look look(YamlConfiguration y, ConfigurationSection group, ZoneId zone) {
        Look l = new Look();
        for (String line : color(get(y, group, "hud-format", "")).split("\n")) l.lines.add(parts(line));
        try { l.shift = Math.max(-100, Math.min(100, Integer.parseInt(get(y, group, "hud-shift-level", "0").trim()))); } catch (NumberFormatException x) { l.shift = 0; }
        l.type = get(y, group, "type", "sidebar").trim().toLowerCase(Locale.ROOT);
        l.time = time(get(y, group, "time-format", "H:i:s")).withZone(zone);
        return l;
    }

    private static final Pattern VARIABLE = Pattern.compile("%[A-Za-z0-9_]+%");

    private static Part[] parts(String line) {
        List<Part> l = new ArrayList<>();
        Matcher m = VARIABLE.matcher(line);
        int at = 0;
        while (m.find()) {
            if (m.start() > at) l.add(new Part(line.substring(at, m.start()), false));
            l.add(new Part(m.group(), true));
            at = m.end();
        }
        if (at < line.length()) l.add(new Part(line.substring(at), false));
        return l.toArray(new Part[0]);
    }

    /** The letters of PHP in those of Java. */
    static DateTimeFormatter time(String php) {
        String from = "HhGgisdjmnYyAaDlMFN", to[] = {"HH", "hh", "H", "h", "mm", "ss", "dd", "d", "MM", "M", "yyyy", "yy", "a", "a", "EEE", "EEEE", "MMM", "MMMM", "e"};
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < php.length(); i++) {
            char c = php.charAt(i);
            int k = from.indexOf(c);
            if (c == '\\' && ++i < php.length()) { c = php.charAt(i); k = -1; }
            s.append(k >= 0 ? to[k] : c == '\'' ? "''" : "'" + c + "'");
        }
        return DateTimeFormatter.ofPattern(s.toString().replaceAll("(?<!')''(?!')", ""), Locale.ENGLISH);
    }

    static String color(String s) { return ChatColor.translateAlternateColorCodes('&', s); }

    private static String quote(String v) { return "\"" + v.replaceAll("\\\\(?!n)", "\\\\\\\\").replace("\"", "\\\"") + "\""; }

    /** Changes only that line of config.yml: the notes stay. */
    static void set(SuperBar bar, String key, String v) throws IOException {
        File f = new File(bar.getDataFolder(), "config.yml");
        String was = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        String line = key + ": " + (v.matches("-?\\d+|true|false") ? v : quote(v));
        Matcher m = Pattern.compile("(?m)^" + Pattern.quote(key) + ":[^\\r\\n]*").matcher(was);
        String now = m.find() ? was.substring(0, m.start()) + line + was.substring(m.end()) : was + (was.endsWith("\n") ? "" : "\n") + line + "\n";
        try { new YamlConfiguration().loadFromString(now); } catch (InvalidConfigurationException x) { throw new IOException(x.getMessage()); }
        Files.write(f.toPath(), now.getBytes(StandardCharsets.UTF_8));
    }
}
