// SPDX-License-Identifier: GPL-3.0-or-later
// EconomyAPI, Copyright (C) 2013-2015 onebone (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package economyapi;

import java.util.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** The messages, written like those of Minecraft. In English, unless config.yml says another language. */
final class Words {
    private static final List<String> LANGUAGES = Arrays.asList("es", "en", "pt");
    private static final Map<String, String[]> ALL = new HashMap<>();
    private static void put(String k, String... t) { ALL.put(k, t); }
    static {
        put("usage", "Uso: %s", "Usage: %s", "Uso: %s");
        put("no-permission", "No tienes permiso para usar este comando", "You do not have permission to use this command", "Você não tem permissão para usar este comando");
        put("in-game", "Solo los jugadores pueden usar este comando", "Only players can use this command", "Só jogadores podem usar este comando");
        put("no-player", "No se ha encontrado al jugador %s", "Player %s cannot be found", "O jogador %s não foi encontrado");
        put("number", "'%s' no es una cantidad válida", "'%s' is not a valid amount", "'%s' não é uma quantia válida");
        put("mine", "Tienes %s", "You have %s", "Você tem %s");
        put("other", "%s tiene %s", "%s has %s", "%s tem %s");
        put("lack", "No tienes suficiente dinero. Tienes %s", "You do not have enough money. You have %s", "Você não tem dinheiro suficiente. Você tem %s");
        put("other-lack", "%s solo tiene %s", "%s only has %s", "%s só tem %s");
        put("full", "%s no puede tener más de %s", "%s cannot have more than %s", "%s não pode ter mais de %s");
        put("self", "No puedes pagarte a ti mismo", "You cannot pay yourself", "Você não pode pagar a si mesmo");
        put("stopped", "No se ha podido cambiar el dinero", "The money could not be changed", "Não foi possível alterar o dinheiro");
        put("paid", "Has pagado %s a %s", "Paid %s to %s", "Você pagou %s a %s");
        put("got", "%s te ha pagado %s", "%s paid you %s", "%s pagou %s a você");
        put("gave", "Se ha dado %s a %s", "Gave %s to %s", "%s dado a %s");
        put("given", "Has recibido %s", "You have received %s", "Você recebeu %s");
        put("took", "Se ha quitado %s a %s", "Took %s from %s", "%s retirado de %s");
        put("taken", "Has perdido %s", "You have lost %s", "Você perdeu %s");
        put("set", "Ahora %s tiene %s", "%s now has %s", "Agora %s tem %s");
        put("was-set", "Ahora tienes %s", "You now have %s", "Agora você tem %s");
        put("top", "--- Jugadores con más dinero, página %s de %s (/topmoney <página>) ---", "--- Showing the richest players, page %s of %s (/topmoney <page>) ---", "--- Jogadores mais ricos, página %s de %s (/topmoney <página>) ---");
        put("nobody", "Todavía no hay nadie", "There is nobody yet", "Ainda não há ninguém");
        put("status", "Tienes el %s%% de todo el dinero", "You have %s%% of all the money", "Você tem %s%% de todo o dinheiro");
    }
    private final int fixed;

    Words(String language) { fixed = LANGUAGES.indexOf(String.valueOf(language).toLowerCase(Locale.ROOT)); }

    String get(CommandSender s, String k, Object... a) {
        int i = fixed;
        if (i < 0 && s instanceof Player) { String l = String.valueOf(((Player) s).getLocale()).toLowerCase(Locale.ROOT); i = LANGUAGES.indexOf(l.substring(0, Math.min(2, l.length()))); if (i < 0) i = 1; }
        return String.format(ALL.get(k)[Math.max(0, i)], a);
    }
}
