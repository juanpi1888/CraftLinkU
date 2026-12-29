// SPDX-License-Identifier: GPL-3.0-or-later
// superBAR, by FaigerSYS, updated by JackMD (https://github.com/ifera-mc/superBAR). Java version made in December 2026 for CraftLink U.
package superbar;

import java.lang.reflect.Method;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Money and permission groups, from EconomyAPI and PurePerms, or any plugin that gives them to Vault. Nothing happens if there is none. */
final class Vault {
    private Object economy, permission;
    private Method balance, format, primary, all, has, shown, groupOf, groupsOf;
    private Plugin ours, perms;

    /** The other plugins may register later: it is looked up again with /sb reload. */
    void find() {
        economy = permission = null;
        ours = Bukkit.getPluginManager().getPlugin("EconomyAPI");
        if (ours != null)
            try { has = ours.getClass().getMethod("myMoney", String.class); shown = ours.getClass().getMethod("format", double.class); } catch (NoSuchMethodException x) { ours = null; }
        perms = Bukkit.getPluginManager().getPlugin("PurePerms");
        if (perms != null)
            try { groupOf = perms.getClass().getMethod("getGroup", String.class); groupsOf = perms.getClass().getMethod("getGroups"); } catch (NoSuchMethodException x) { perms = null; }
        try {
            Class<?> c = service("net.milkbowl.vault.economy.Economy");
            if (c != null && (economy = provider(c)) != null) {
                balance = c.getMethod("getBalance", OfflinePlayer.class);
                format = c.getMethod("format", double.class);
            }
            c = service("net.milkbowl.vault.permission.Permission");
            if (c != null && (permission = provider(c)) != null) {
                primary = c.getMethod("getPrimaryGroup", Player.class);
                all = c.getMethod("getGroups");
            }
        } catch (NoSuchMethodException x) { economy = permission = null; }
    }

    private static Class<?> service(String name) {
        for (Class<?> c : Bukkit.getServicesManager().getKnownServices()) if (c.getName().equals(name)) return c;
        return null;
    }

    private static Object provider(Class<?> c) {
        RegisteredServiceProvider<?> r = Bukkit.getServicesManager().getRegistration(c);
        return r == null ? null : r.getProvider();
    }

    private static Object call(Object on, Method m, Object... a) {
        try { return on == null ? null : m.invoke(on, a); } catch (ReflectiveOperationException x) { return null; }   // some plugins have no groups
    }

    String money(Player p) {
        if (ours != null && ours.isEnabled()) {
            Object n = call(ours, has, p.getName());
            return n == null || (Double) n < 0 ? null : (String) call(ours, shown, n);
        }
        Object n = call(economy, balance, p);
        return n == null ? null : (String) call(economy, format, n);
    }

    String group(Player p) {
        if (perms != null && perms.isEnabled()) return (String) call(perms, groupOf, p.getName());
        return (String) call(permission, primary, p);
    }

    @SuppressWarnings("unchecked") List<String> groups() {
        if (perms != null && perms.isEnabled()) return (List<String>) call(perms, groupsOf);
        Object g = call(permission, all);
        return g == null ? Collections.emptyList() : Arrays.asList((String[]) g);
    }
}
