// NPC v1, by D4yv1d (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package npc;

import java.lang.reflect.Method;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

/** {top1}, {top2} and {top3}: the richest players, from EconomyAPI or whatever economy Vault has. Counted once a minute, and only if somebody is reading it. */
final class Money {
    private static final int MOST = 500;   // players that are looked at, the latest ones
    private final List<String> top = new ArrayList<>();
    private long next;

    String top(int n, String nobody) {
        if (System.currentTimeMillis() >= next) { next = System.currentTimeMillis() + 60000; count(); }
        return "§bTop " + n + "°§f\n§e" + (n <= top.size() ? top.get(n - 1) : nobody + "§f\n§7--/--");
    }

    private void count() {
        top.clear();
        try {
            Plugin ours = Bukkit.getPluginManager().getPlugin("EconomyAPI");
            if (ours != null && ours.isEnabled()) {
                Method how = ours.getClass().getMethod("myMoney", String.class);
                for (Object n : (List<?>) ours.getClass().getMethod("topMoney", int.class).invoke(ours, 3)) top.add(n + "§f\n§7" + shorter((Double) how.invoke(ours, n)));
                return;
            }
            Object bank = null;
            Method has = null;
            for (Class<?> c : Bukkit.getServicesManager().getKnownServices())
                if (c.getName().equals("net.milkbowl.vault.economy.Economy")) {
                    RegisteredServiceProvider<?> r = Bukkit.getServicesManager().getRegistration(c);
                    if (r != null) { bank = r.getProvider(); has = c.getMethod("getBalance", OfflinePlayer.class); }
                }
            if (bank == null) return;
            OfflinePlayer[] all = Bukkit.getOfflinePlayers();
            if (all.length > MOST) { Arrays.sort(all, Comparator.comparingLong(OfflinePlayer::getLastPlayed).reversed()); all = Arrays.copyOf(all, MOST); }
            Map<String, Double> money = new HashMap<>();
            for (OfflinePlayer p : all) if (p.getName() != null) money.put(p.getName(), ((Number) has.invoke(bank, p)).doubleValue());
            money.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(3).forEach(e -> top.add(e.getKey() + "§f\n§7" + shorter(e.getValue())));
        } catch (ReflectiveOperationException | RuntimeException x) { top.clear(); }   // an economy that does not answer is like having none
    }

    static String shorter(double n) {
        String[] units = {"", "K", "M", "B", "T", "Q"};
        int i = 0;
        for (; Math.abs(n) >= 1000 && i < 5; i++) n /= 1000;
        String s = String.format(Locale.ROOT, "%.1f", Math.floor(n * 10) / 10);
        return (s.endsWith(".0") ? s.substring(0, s.length() - 2) : s) + units[i];
    }
}
