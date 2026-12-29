// SPDX-License-Identifier: GPL-3.0-or-later
// EconomyAPI, Copyright (C) 2013-2015 onebone (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package economyapi;

import java.io.*;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class EconomyAPI extends JavaPlugin implements TabExecutor {
    public static final int RET_CANCELLED = -2, RET_NOT_FOUND = -1, RET_INVALID = 0, RET_SUCCESS = 1;
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,10}([.,]\\d{1,2})?");
    private static final long LIMIT = 999999999999999L;   // cents. Up to here a file keeps them exactly
    private static final int PAGE = 5;
    private static EconomyAPI instance;

    /** Whole cents. */
    private static final class Account {
        final String name;
        long money;
        Account(String name, long money) { this.name = name; this.money = money; }
    }

    private final Map<String, Account> accounts = new HashMap<>();
    private boolean changed, ready;
    private Words words;
    private String unit;
    private long most, first;
    private Plugin craftlink;
    private Method logged;

    public static EconomyAPI getInstance() { return instance; }

    @Override public void onEnable() {
        saveDefaultConfig();
        words = new Words(getConfig().getString("messages-language", "en"));
        unit = getConfig().getString("monetary-unit", "$");
        most = Math.max(0, Math.min(LIMIT, Math.round(getConfig().getDouble("max-money") * 100)));
        first = Math.max(0, Math.min(most, Math.round(getConfig().getDouble("default-money") * 100)));
        craftlink = Bukkit.getPluginManager().getPlugin("CraftLink");
        if (craftlink != null) try { logged = craftlink.getClass().getMethod("isLoggedIn", Player.class); } catch (NoSuchMethodException x) { craftlink = null; }
        try { load(); } catch (IOException | InvalidConfigurationException x) {
            getLogger().severe("Money.yml cannot be read, so the plugin stops and does not touch it: " + x.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        ready = true;
        instance = this;
        for (String c : getDescription().getCommands().keySet()) { getCommand(c).setExecutor(this); getCommand(c).setTabCompleter(this); }
        Bukkit.getScheduler().runTaskTimer(this, () -> { for (Player p : Bukkit.getOnlinePlayers()) open(p); }, 20, 20);
        Bukkit.getScheduler().runTaskTimer(this, this::save, 200, 200);
    }

    @Override public void onDisable() { if (ready) save(); instance = null; }

    // ---------------------------------------------------------------- Money.yml
    private File file() { return new File(getDataFolder(), "Money.yml"); }

    private static YamlConfiguration yaml() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator('\u0000');   // a name can have dots
        return y;
    }

    private void load() throws IOException, InvalidConfigurationException {
        if (!file().exists()) return;
        YamlConfiguration y = yaml();
        y.load(file());
        ConfigurationSection m = y.getConfigurationSection("money");
        if (m == null) throw new InvalidConfigurationException("there is no \"money\"");
        for (String k : m.getKeys(false)) {
            Object v = m.get(k);
            double d = v instanceof Number ? ((Number) v).doubleValue() : Double.NaN;
            if (!(d >= 0 && d <= LIMIT / 100.0)) throw new InvalidConfigurationException("the money of " + k + " is not a number");
            accounts.put(key(k), new Account(k, Math.round(d * 100)));
        }
    }

    /** First to another file: if the power goes out, the old one is still there. */
    private void save() {
        if (!changed) return;
        YamlConfiguration y = yaml();
        y.set("version", 2);
        ConfigurationSection m = y.createSection("money");
        for (Account a : accounts.values()) m.set(a.name, a.money / 100.0);
        Path f = file().toPath(), t = f.resolveSibling("Money.yml.new");
        try {
            Files.write(t, y.saveToString().getBytes(StandardCharsets.UTF_8));
            Files.move(t, f, StandardCopyOption.REPLACE_EXISTING);
            changed = false;
        } catch (IOException x) { getLogger().warning("Money.yml could not be saved: " + x.getMessage()); }
    }

    // ---------------------------------------------------------------- accounts
    private static String key(String name) { return name.toLowerCase(Locale.ROOT); }

    /** Somebody who has not written the password yet could be anyone. */
    private boolean in(Player p) {
        try { return craftlink == null || (Boolean) logged.invoke(craftlink, p); } catch (ReflectiveOperationException x) { return true; }
    }

    private Account open(Player p) {
        Account a = accounts.get(key(p.getName()));
        if (a == null && in(p)) { accounts.put(key(p.getName()), a = new Account(p.getName(), first)); changed = true; }
        return a;
    }

    private int change(Account a, MoneyEvent.Type type, long amount, String issuer) {
        if (a == null) return RET_NOT_FOUND;
        long now = type == MoneyEvent.Type.ADD ? a.money + amount : type == MoneyEvent.Type.REDUCE ? a.money - amount : amount;
        if (now < 0 || now > most && now > a.money) return RET_INVALID;
        MoneyEvent e = new MoneyEvent(a.name, type, amount / 100.0, issuer);
        long before = a.money;
        Bukkit.getPluginManager().callEvent(e);
        if (e.isCancelled() || a.money != before) return RET_CANCELLED;   // a listener changed it meanwhile
        a.money = now;
        changed = true;
        return RET_SUCCESS;
    }

    private int change(String player, MoneyEvent.Type type, double amount, String issuer) {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("EconomyAPI: main thread only");
        if (!(amount >= 0 && amount <= LIMIT / 100.0)) return RET_INVALID;   // neither NaN
        long n = Math.round(amount * 100);
        return n == 0 && type != MoneyEvent.Type.SET ? RET_INVALID : change(accounts.get(key(player)), type, n, issuer);
    }

    // ---------------------------------------------------------------- for other plugins
    public boolean accountExists(String player) { return accounts.containsKey(key(player)); }
    /** -1: that player has no account. */
    public double myMoney(String player) { Account a = accounts.get(key(player)); return a == null ? -1 : a.money / 100.0; }
    public int addMoney(String player, double amount, String issuer) { return change(player, MoneyEvent.Type.ADD, amount, issuer); }
    public int reduceMoney(String player, double amount, String issuer) { return change(player, MoneyEvent.Type.REDUCE, amount, issuer); }
    public int setMoney(String player, double amount, String issuer) { return change(player, MoneyEvent.Type.SET, amount, issuer); }
    public String getMonetaryUnit() { return unit; }
    public String format(double amount) { return format(Math.round(amount * 100)); }
    /** Names of the richest players, from first to last. */
    public List<String> topMoney(int n) {
        List<String> r = new ArrayList<>();
        for (Account a : top()) if (r.size() < n) r.add(a.name);
        return r;
    }

    private String format(long n) { return unit + n / 100 + (n % 100 == 0 ? "" : String.format(".%02d", n % 100)); }

    private List<Account> top() {
        Set<String> out = new HashSet<>();
        for (org.bukkit.BanEntry b : Bukkit.getBanList(BanList.Type.NAME).getBanEntries()) out.add(key(b.getTarget()));
        if (!getConfig().getBoolean("add-op-at-rank")) for (OfflinePlayer o : Bukkit.getOperators()) if (o.getName() != null) out.add(key(o.getName()));
        List<Account> l = new ArrayList<>();
        for (Map.Entry<String, Account> e : accounts.entrySet()) if (!out.contains(e.getKey())) l.add(e.getValue());
        l.sort(Comparator.comparingLong((Account a) -> -a.money).thenComparing(a -> a.name));
        return l;
    }

    // ---------------------------------------------------------------- commands
    private void say(CommandSender s, String k, Object... a) { s.sendMessage(words.get(s, k, a)); }
    private boolean fail(CommandSender s, String k, Object... a) { s.sendMessage(ChatColor.RED + words.get(s, k, a)); return true; }

    private boolean wrong(CommandSender s, int result, Account a) {
        return result == RET_CANCELLED ? fail(s, "stopped") : fail(s, "full", a.name, format(most));
    }

    @Override public boolean onCommand(CommandSender s, Command c, String alias, String[] a) {
        String what = c.getName();
        if (!s.hasPermission("economyapi.command." + what)) return fail(s, "no-permission");
        boolean two = what.equals("pay") || what.equals("givemoney") || what.equals("takemoney") || what.equals("setmoney");
        if (a.length != (two ? 2 : what.equals("seemoney") ? 1 : 0) && !(what.equals("topmoney") && a.length == 1)) return fail(s, "usage", c.getUsage());
        if (what.equals("topmoney")) return top(s, a);
        Account mine = null;
        if (what.equals("mymoney") || what.equals("mystatus") || what.equals("pay")) {
            if (!(s instanceof Player) || (mine = open((Player) s)) == null) return fail(s, "in-game");
            if (what.equals("mymoney")) { say(s, "mine", format(mine.money)); return true; }
            if (what.equals("mystatus")) {
                double all = 0;
                for (Account x : accounts.values()) all += x.money;
                say(s, "status", String.format(Locale.ROOT, "%.2f", all == 0 ? 0 : mine.money * 100 / all));
                return true;
            }
        }
        Player p = Bukkit.getPlayerExact(a[0]);
        Account to = p != null ? open(p) : accounts.get(key(a[0]));
        if (to == null) return fail(s, "no-player", a[0]);
        if (p != null && !in(p)) p = null;
        if (what.equals("seemoney")) { say(s, "other", to.name, format(to.money)); return true; }
        long n = AMOUNT.matcher(a[1]).matches() ? Math.round(Double.parseDouble(a[1].replace(',', '.')) * 100) : -1;
        if (n < 0 || n == 0 && !what.equals("setmoney")) return fail(s, "number", a[1]);
        int r;
        switch (what) {
            case "pay":
                if (to == mine) return fail(s, "self");
                if (mine.money < n) return fail(s, "lack", format(mine.money));
                if (to.money + n > most) return fail(s, "full", to.name, format(most));
                if (change(mine, MoneyEvent.Type.REDUCE, n, "pay") != RET_SUCCESS) return fail(s, "stopped");
                if (change(to, MoneyEvent.Type.ADD, n, "pay") != RET_SUCCESS) { mine.money += n; return fail(s, "stopped"); }
                getLogger().info(mine.name + " paid " + format(n) + " to " + to.name);
                say(s, "paid", format(n), to.name);
                if (p != null) say(p, "got", mine.name, format(n));
                return true;
            case "givemoney":
                if ((r = change(to, MoneyEvent.Type.ADD, n, s.getName())) != RET_SUCCESS) return wrong(s, r, to);
                Command.broadcastCommandMessage(s, words.get(s, "gave", format(n), to.name));
                if (p != null && p != s) say(p, "given", format(n));
                return true;
            case "takemoney":
                if (to.money < n) return fail(s, "other-lack", to.name, format(to.money));
                if ((r = change(to, MoneyEvent.Type.REDUCE, n, s.getName())) != RET_SUCCESS) return wrong(s, r, to);
                Command.broadcastCommandMessage(s, words.get(s, "took", format(n), to.name));
                if (p != null && p != s) say(p, "taken", format(n));
                return true;
            default:
                if ((r = change(to, MoneyEvent.Type.SET, n, s.getName())) != RET_SUCCESS) return wrong(s, r, to);
                Command.broadcastCommandMessage(s, words.get(s, "set", to.name, format(n)));
                if (p != null && p != s) say(p, "was-set", format(n));
                return true;
        }
    }

    private boolean top(CommandSender s, String[] a) {
        if (a.length == 1 && !a[0].matches("\\d{1,6}")) return fail(s, "number", a[0]);
        List<Account> l = top();
        if (l.isEmpty()) return fail(s, "nobody");
        int pages = (l.size() + PAGE - 1) / PAGE, page = Math.max(1, Math.min(pages, a.length == 0 ? 1 : Integer.parseInt(a[0])));
        s.sendMessage(ChatColor.DARK_GREEN + words.get(s, "top", page, pages));
        for (int i = (page - 1) * PAGE; i < Math.min(l.size(), page * PAGE); i++) s.sendMessage((i + 1) + ". " + l.get(i).name + ": " + format(l.get(i).money));
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String alias, String[] a) {
        return a.length == 1 && s.hasPermission("economyapi.command." + c.getName()) && c.getUsage().contains("<player>") ? null : Collections.emptyList();   // null: the names of the players
    }
}
