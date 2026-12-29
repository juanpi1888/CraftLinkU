// NPC v1, by D4yv1d (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package npc;

import java.util.*;

/** The messages. The Portuguese ones are those of the original. */
final class Words {
    static final String NAME = "§l§aNPC§r§a v1", HEAD = NAME + "§r§l »§r ";
    private static final Map<String, String[]> ALL = new HashMap<>();
    private static final List<String> LANGUAGES = Arrays.asList("es", "en", "pt");
    private static void put(String k, String... t) { ALL.put(k, t); }
    static {
        String use = "Usa: §a/npc add <human|floating|text> <mundo> <texto{n}otra línea>§r o §a/npc addcmd <comando>§r o §a/npc list-entitys";
        put("use", use, "Use: §a/npc add <human|floating|text> <world> <text{n}another line>§r or §a/npc addcmd <command>§r or §a/npc list-entitys",
            "Use: §a\"/npc <addcmd|add> <add:type|addcmd:command> <add:type> <add:level> <add:text...>\"");
        put("no-map", "§eNo existe el mundo %s.", "§eThere is no world called %s.", "§eO mapa %s não foi encontrado.");
        put("created", "§e¡Creado!", "§eCreated!", "§eEntidade spawnada com sucesso!");
        put("texts", "Este NPC tiene el siguiente texto:\n", "This NPC has the following text:\n", "A entidade spawnada conteve os seguintes textos:\n");
        put("types", "Tipos de NPC (3): §ahuman, floating, text", "Types of NPC (3): §ahuman, floating, text", "Tipos de npc disponiveis (3): §aHuman, Floating, Text");
        put("list", "Usa §a/npc list-entitys§r para ver los tipos.", "Use §a/npc list-entitys§r to see the types.", "Use §a\"/npc list-entitys\"§r para uma lista de entidades.");
        put("write-command", "Escribe un comando.", "Write a command.", "Coloque um comando.");
        put("hit-it", "§ePégale a un NPC para darle el comando.", "§eHit an NPC to give it the command.", "§eClique em um npc para adicionar o comando.");
        put("added", "§eComando añadido.", "§eCommand added.", "§eComando adicionado.");
        put("removed", "§eNPC quitado.", "§eNPC removed.", "§eEntidade removida.");
        put("sudo-use", "Usa: §a/sudo <jugador> <comando>", "Use: §a/sudo <player> <command>", "Use: §a\"/sudo <player:string> <comando...:string>\"");
        put("no-player", "Ese jugador no está.", "That player is not here.", "O player não foi encontrado.");
        put("no-op", "Ese jugador es operador.", "That player is an operator.", "Esse jogador é operador.");
        put("nobody", "Nadie", "Nobody", "Sem player.");
        put("not-saved", "§cNo se pudo guardar npcs.yml.", "§cnpcs.yml could not be saved.", "§cNão foi possível salvar npcs.yml.");
        put("in-game", "Solo se puede usar dentro del juego.", "Only inside the game.", "Somente dentro do jogo.");
    }
    private final int i;
    Words(String language) { i = Math.max(0, LANGUAGES.indexOf(String.valueOf(language).toLowerCase(Locale.ROOT))); }
    String get(String k, Object... a) { String t = ALL.get(k)[i]; return a.length == 0 ? t : String.format(t, a); }
}
