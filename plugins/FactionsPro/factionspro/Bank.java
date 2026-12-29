// FactionsPro, by Tethered_, updated by DayKoala and Dorad (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package factionspro;

import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/** The money of the players, from EconomyAPI. In cents. */
final class Bank {
    private Plugin from;
    private Method my, add, reduce, format;

    Bank() {
        from = Bukkit.getPluginManager().getPlugin("EconomyAPI");
        if (from == null) return;
        try {
            Class<?> c = from.getClass();
            my = c.getMethod("myMoney", String.class);
            add = c.getMethod("addMoney", String.class, double.class, String.class);
            reduce = c.getMethod("reduceMoney", String.class, double.class, String.class);
            format = c.getMethod("format", double.class);
        } catch (NoSuchMethodException x) { from = null; }
    }

    private Object call(Method m, Object... a) {
        try { return m.invoke(from, a); } catch (ReflectiveOperationException x) { return null; }
    }

    boolean works() { return from != null && from.isEnabled(); }
    long of(String player) { Object n = call(my, player); return n == null ? -1 : Math.round((Double) n * 100); }
    boolean give(String player, long n) { return Integer.valueOf(1).equals(call(add, player, n / 100.0, "FactionsPro")); }
    boolean take(String player, long n) { return Integer.valueOf(1).equals(call(reduce, player, n / 100.0, "FactionsPro")); }
    String format(long n) { return works() ? String.valueOf(call(format, n / 100.0)) : "-"; }
}
