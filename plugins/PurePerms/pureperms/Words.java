// PurePerms, by 64FF00 and ProjectInfinity (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package pureperms;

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
        put("no-group", "No existe el grupo %s", "There is no group called %s", "Não existe o grupo %s");
        put("no-world", "No existe el mundo %s", "There is no world called %s", "Não existe o mundo %s");
        put("no-player", "'%s' no es un nombre de jugador", "'%s' is not the name of a player", "'%s' não é um nome de jogador");
        put("no-plugin", "No existe el plugin %s", "There is no plugin called %s", "Não existe o plugin %s");
        put("worlds-off", "Los permisos por mundos están apagados. Pon enable-multiworld-perms: true en config.yml", "Permissions by worlds are off. Set enable-multiworld-perms: true in config.yml", "As permissões por mundos estão desligadas. Ponha enable-multiworld-perms: true em config.yml");
        put("console", "El grupo %s solo se puede cambiar desde la consola del servidor", "The group %s can only be changed from the console of the server", "O grupo %s só pode ser alterado no console do servidor");
        put("more", "No puedes dar un permiso que no tienes: %s", "You cannot give a permission that you do not have: %s", "Você não pode dar uma permissão que não tem: %s");
        put("is-op", "%s es operador: solo otro operador puede cambiarlo", "%s is an operator: only another operator can change that", "%s é operador: só outro operador pode alterar isso");
        put("op", "/op solo se puede usar desde la consola del servidor", "/op can only be used from the console of the server", "/op só pode ser usado no console do servidor");
        put("bad-name", "'%s' no es un nombre válido para un grupo", "'%s' is not a valid name for a group", "'%s' não é um nome válido para um grupo");
        put("bad-permission", "'%s' no es un permiso válido", "'%s' is not a valid permission", "'%s' não é uma permissão válida");
        put("exists", "Ya existe el grupo %s", "The group %s already exists", "O grupo %s já existe");
        put("added", "Se ha creado el grupo %s", "Added the group %s", "Grupo %s criado");
        put("removed", "Se ha eliminado el grupo %s", "Removed the group %s", "Grupo %s removido");
        put("is-default", "%s es el grupo de los jugadores nuevos. Elige antes otro con /defgroup", "%s is the group of the new players. Choose another one first with /defgroup", "%s é o grupo dos jogadores novos. Escolha outro antes com /defgroup");
        put("default", "Ahora el grupo de los jugadores nuevos es %s", "The group of the new players is now %s", "Agora o grupo dos jogadores novos é %s");
        put("parent", "Ahora %s tiene también lo de %s", "%s now also has what %s has", "Agora %s também tem o que %s tem");
        put("no-loop", "%s ya tiene lo de %s", "%s already has what %s has", "%s já tem o que %s tem");
        put("unparent", "Ahora %s ya no tiene lo de %s", "%s no longer has what %s has", "Agora %s não tem mais o que %s tem");
        put("not-parent", "%s no tiene como padre a %s", "%2$s is not a parent of %1$s", "%2$s não é pai de %1$s");
        put("gave", "Se ha dado %s a %s", "Gave %s to %s", "%s dado a %s");
        put("took", "Se ha quitado %s a %s", "Took %s from %s", "%s retirado de %s");
        put("has", "%2$s ya tiene %1$s", "%2$s already has %1$s", "%2$s já tem %1$s");
        put("has-not", "%2$s no tiene %1$s", "%2$s does not have %1$s", "%2$s não tem %1$s");
        put("changed", "Ahora %s está en el grupo %s", "%s is now in the group %s", "Agora %s está no grupo %s");
        put("you", "Ahora estás en el grupo %s", "You are now in the group %s", "Agora você está no grupo %s");
        put("groups", "Hay %s grupos:", "There are %s groups:", "Há %s grupos:");
        put("list", "--- Permisos de %s, página %s de %s ---", "--- Permissions of %s, page %s of %s ---", "--- Permissões de %s, página %s de %s ---");
        put("none", "%s no tiene permisos propios", "%s has no permissions of its own", "%s não tem permissões próprias");
        put("group", "--- Grupo %s ---", "--- Group %s ---", "--- Grupo %s ---");
        put("alias", "Alias: %s", "Alias: %s", "Alias: %s");
        put("for-new", "Para jugadores nuevos: %s", "For new players: %s", "Para jogadores novos: %s");
        put("parents", "Tiene lo de: %s", "Has what these have: %s", "Tem o que estes têm: %s");
        put("yes", "sí", "yes", "sim");
        put("no", "no", "no", "não");
        put("player", "--- %s ---", "--- %s ---", "--- %s ---");
        put("in-group", "Grupo: %s", "Group: %s", "Grupo: %s");
        put("online", "Conectado: %s", "Online: %s", "Conectado: %s");
        put("reloaded", "Se han vuelto a leer los archivos de PurePerms", "The files of PurePerms were read again", "Os arquivos do PurePerms foram lidos novamente");
        put("failed", "No se han podido leer los archivos. Todo sigue como estaba: %s", "The files could not be read. Everything stays as it was: %s", "Não foi possível ler os arquivos. Tudo continua como estava: %s");
        put("info", "PurePerms %s, de %s", "PurePerms %s, by %s", "PurePerms %s, de %s");
    }
    private final int fixed;

    Words(String language) { fixed = LANGUAGES.indexOf(String.valueOf(language).toLowerCase(Locale.ROOT)); }

    String get(CommandSender s, String k, Object... a) {
        int i = fixed;
        if (i < 0 && s instanceof Player) { String l = String.valueOf(((Player) s).getLocale()).toLowerCase(Locale.ROOT); i = LANGUAGES.indexOf(l.substring(0, Math.min(2, l.length()))); if (i < 0) i = 1; }
        return String.format(ALL.get(k)[Math.max(0, i)], a);
    }
}
