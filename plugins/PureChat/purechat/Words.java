// PureChat, by 64FF00 (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package purechat;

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
        put("no-group", "No existe el grupo %s", "There is no group called %s", "Não existe o grupo %s");
        put("no-world", "No existe el mundo %s", "There is no world called %s", "Não existe o mundo %s");
        put("long", "Como mucho, %s letras", "At most %s letters", "No máximo %s letras");
        put("no-name", "Falta {display_name}: es donde va el nombre", "{display_name} is missing: that is where the name goes", "Falta {display_name}: é onde vai o nome");
        put("no-msg", "Falta {msg}: es donde va el mensaje", "{msg} is missing: that is where the message goes", "Falta {msg}: é onde vai a mensagem");
        put("format", "Se ha cambiado el chat del grupo %s", "Changed the chat of the group %s", "O chat do grupo %s foi alterado");
        put("nametag", "Se ha cambiado el nombre del grupo %s", "Changed the names of the group %s", "O nome do grupo %s foi alterado");
        put("prefix", "Ahora llevas %s delante del nombre", "You now have %s before your name", "Agora você tem %s antes do nome");
        put("suffix", "Ahora llevas %s detrás del nombre", "You now have %s after your name", "Agora você tem %s depois do nome");
        put("nothing", "Ya no llevas nada ahí", "You have nothing there now", "Agora você não tem nada aí");
        put("failed", "No se ha podido guardar config.yml", "config.yml could not be saved", "Não foi possível salvar config.yml");
    }
    private final int fixed;

    Words(String language) { fixed = LANGUAGES.indexOf(String.valueOf(language).toLowerCase(Locale.ROOT)); }

    String get(CommandSender s, String k, Object... a) {
        int i = fixed;
        if (i < 0 && s instanceof Player) { String l = String.valueOf(((Player) s).getLocale()).toLowerCase(Locale.ROOT); i = LANGUAGES.indexOf(l.substring(0, Math.min(2, l.length()))); if (i < 0) i = 1; }
        return String.format(ALL.get(k)[Math.max(0, i)], a);
    }
}
