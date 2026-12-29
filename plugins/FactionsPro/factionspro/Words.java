// FactionsPro, by Tethered_, updated by DayKoala and Dorad (PocketMine-MP). Java version made in December 2026 for CraftLink U.
package factionspro;

import java.util.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** The messages, written like those of Minecraft. In English, unless config.yml says another language. */
final class Words {
    private static final List<String> LANGUAGES = Arrays.asList("es", "en", "pt");
    private static final Map<String, String[]> ALL = new HashMap<>();
    private static void put(String k, String... t) { ALL.put(k, t); }
    /** Command, what to write after it, and what it does. */
    static final String[][] HELP = {
        {"create", "<name>", "crea una facción", "creates a faction", "cria uma facção"},
        {"invite", "<player>", "invita a un jugador", "invites a player", "convida um jogador"},
        {"accept", "", "acepta la invitación", "accepts the invitation", "aceita o convite"},
        {"deny", "", "rechaza la invitación", "refuses the invitation", "recusa o convite"},
        {"leave", "", "sales de tu facción", "leaves your faction", "sai da sua facção"},
        {"del", "", "borra tu facción", "deletes your faction", "apaga sua facção"},
        {"kick", "<player>", "echa a un miembro", "removes a member", "expulsa um membro"},
        {"promote", "<player>", "lo hace oficial", "makes an officer", "promove a oficial"},
        {"demote", "<player>", "deja de ser oficial", "no longer an officer", "deixa de ser oficial"},
        {"leader", "<player>", "le da el liderazgo", "gives the leadership", "passa a liderança"},
        {"info", "[faction]", "datos de una facción", "about a faction", "dados de uma facção"},
        {"desc", "<text>", "cambia la descripción", "changes the description", "muda a descrição"},
        {"claim", "<15|30|60|120>", "reclama el terreno", "claims the land", "reivindica o terreno"},
        {"unclaim", "", "deja el terreno", "leaves the land", "deixa o terreno"},
        {"overclaim", "", "quita el terreno a otra", "takes the land of another", "toma o terreno de outra"},
        {"plotinfo", "", "de quién es el terreno", "whose land this is", "de quem é o terreno"},
        {"map", "[on|off]", "terrenos cercanos", "lands nearby", "terrenos próximos"},
        {"sethome", "", "pone la casa", "sets the home", "marca a casa"},
        {"unsethome", "", "quita la casa", "removes the home", "remove a casa"},
        {"home", "", "vas a la casa", "goes to the home", "vai para a casa"},
        {"setpublichome", "", "pone la casa pública", "sets the public home", "marca a casa pública"},
        {"unsetpublichome", "", "quita la casa pública", "removes the public home", "remove a casa pública"},
        {"publichome", "<faction>", "visita una facción", "visits a faction", "visita uma facção"},
        {"ally", "<faction>", "propone una alianza", "asks for an alliance", "propõe uma aliança"},
        {"allyok", "", "acepta la alianza", "accepts the alliance", "aceita a aliança"},
        {"allyno", "", "rechaza la alianza", "refuses the alliance", "recusa a aliança"},
        {"unally", "<faction>", "rompe la alianza", "breaks the alliance", "rompe a aliança"},
        {"enemy", "<faction>", "enemiga, o haz las paces", "enemy, or make peace", "inimiga, ou faça as pazes"},
        {"war", "<faction|tp>", "guerra de 2 minutos", "a war of 2 minutes", "guerra de 2 minutos"},
        {"chat", "", "chat de la facción", "faction chat", "chat da facção"},
        {"allychat", "", "chat con los aliados", "chat with allies", "chat com os aliados"},
        {"say", "<text>", "mensaje a la facción", "message to the faction", "mensagem à facção"},
        {"money", "", "dinero de la facción", "money of the faction", "dinheiro da facção"},
        {"deposit", "<amount>", "mete dinero", "puts money in", "deposita dinheiro"},
        {"withdraw", "<amount>", "saca dinero", "takes money out", "retira dinheiro"},
        {"pay", "<faction> <amount>", "paga a otra facción", "pays another faction", "paga a outra facção"},
        {"pf", "<player>", "facción de un jugador", "faction of a player", "facção de um jogador"},
        {"profile", "[player]", "datos de un jugador", "about a player", "dados de um jogador"},
        {"top", "<factions|power|money|spawners>", "clasificaciones", "rankings", "classificações"},
        {"spawners", "[faction]", "sus generadores", "its spawners", "seus geradores"},
    };
    static final String[][] ADMIN = {
        {"addstrto", "<faction> <power>", "da poder a una facción", "gives power to a faction", "dá poder a uma facção"},
        {"addppower", "<player> <power>", "da poder a un jugador", "gives power to a player", "dá poder a um jogador"},
        {"addmaxppower", "<player> <power>", "sube su poder máximo", "raises the most power", "aumenta o poder máximo"},
        {"forceunclaim", "<faction>", "le quita el terreno", "removes its land", "remove o terreno"},
        {"forcedelete", "<faction>", "borra la facción", "deletes the faction", "apaga a facção"},
    };
    static {
        put("usage", "Uso: %s", "Usage: %s", "Uso: %s");
        put("unknown", "Comando desconocido. Prueba /f help", "Unknown command. Try /f help", "Comando desconhecido. Tente /f help");
        put("in-game", "Solo los jugadores pueden usar este comando", "Only players can use this command", "Só jogadores podem usar este comando");
        put("no-permission", "No tienes permiso para usar este comando", "You do not have permission to use this command", "Você não tem permissão para usar este comando");
        put("help", "--- Mostrando la página %s de %s de la ayuda (/f help <página>) ---", "--- Showing help page %s of %s (/f help <page>) ---", "--- Mostrando a página %s de %s da ajuda (/f help <página>) ---");
        put("no-player", "No se ha encontrado al jugador %s", "Player %s cannot be found", "O jogador %s não foi encontrado");
        put("no-faction", "No existe la facción %s", "There is no faction called %s", "A facção %s não existe");
        put("need-faction", "No estás en ninguna facción", "You are not in a faction", "Você não está em nenhuma facção");
        put("player-none", "%s no está en ninguna facción", "%s is not in a faction", "%s não está em nenhuma facção");
        put("in-one", "Ya estás en una facción", "You are already in a faction", "Você já está em uma facção");
        put("player-in-one", "%s ya está en una facción", "%s is already in a faction", "%s já está em uma facção");
        put("not-member", "%s no está en tu facción", "%s is not in your faction", "%s não está na sua facção");
        put("only-leader", "Solo el líder puede hacer eso", "Only the leader can do that", "Só o líder pode fazer isso");
        put("only-officers", "Solo el líder y los oficiales pueden hacer eso", "Only the leader and the officers can do that", "Só o líder e os oficiais podem fazer isso");
        put("yourself", "No puedes hacértelo a ti mismo", "You cannot do that to yourself", "Você não pode fazer isso a si mesmo");
        put("own", "Esa es tu propia facción", "That is your own faction", "Essa é a sua própria facção");
        put("number", "'%s' no es un número válido", "'%s' is not a valid number", "'%s' não é um número válido");
        put("name", "El nombre debe tener de 2 a %s letras o números", "The name must have 2 to %s letters or numbers", "O nome deve ter de 2 a %s letras ou números");
        put("name-banned", "Ese nombre no se puede usar", "That name cannot be used", "Esse nome não pode ser usado");
        put("name-used", "Ya existe una facción con ese nombre", "There is already a faction with that name", "Já existe uma facção com esse nome");
        put("created", "Has creado la facción %s", "You have created the faction %s", "Você criou a facção %s");
        put("full", "La facción está llena", "The faction is full", "A facção está cheia");
        put("invited", "Has invitado a %s", "You have invited %s", "Você convidou %s");
        put("invitation", "%s te ha invitado a la facción %s. Escribe /f accept o /f deny", "%s has invited you to the faction %s. Type /f accept or /f deny", "%s convidou você para a facção %s. Digite /f accept ou /f deny");
        put("no-invitation", "No tienes ninguna invitación", "You have no invitation", "Você não tem nenhum convite");
        put("denied", "Has rechazado la invitación", "You have refused the invitation", "Você recusou o convite");
        put("joined", "%s se ha unido a la facción", "%s has joined the faction", "%s entrou na facção");
        put("left", "%s ha dejado la facción", "%s has left the faction", "%s saiu da facção");
        put("left-you", "Has salido de la facción %s", "You have left the faction %s", "Você saiu da facção %s");
        put("give-first", "Primero dale el liderazgo a otro con /f leader, o borra la facción con /f del", "First give the leadership to somebody with /f leader, or delete the faction with /f del", "Primeiro passe a liderança com /f leader, ou apague a facção com /f del");
        put("deleted", "La facción %s ya no existe", "The faction %s no longer exists", "A facção %s não existe mais");
        put("kicked", "%s ha sido expulsado de la facción", "%s was kicked from the faction", "%s foi expulso da facção");
        put("kicked-you", "Te han expulsado de la facción %s", "You were kicked from the faction %s", "Você foi expulso da facção %s");
        put("promoted", "%s ahora es oficial", "%s is now an officer", "%s agora é oficial");
        put("demoted", "%s ya no es oficial", "%s is no longer an officer", "%s não é mais oficial");
        put("already-officer", "%s ya es oficial", "%s is already an officer", "%s já é oficial");
        put("not-officer", "%s no es oficial", "%s is not an officer", "%s não é oficial");
        put("new-leader", "%s ahora es líder de la facción", "%s is now the leader of the faction", "%s agora é líder da facção");
        put("i-name", "Facción: %s", "Faction: %s", "Facção: %s");
        put("i-desc", "Descripción: %s", "Description: %s", "Descrição: %s");
        put("i-leader", "Líder: %s", "Leader: %s", "Líder: %s");
        put("i-officers", "Oficiales: %s", "Officers: %s", "Oficiais: %s");
        put("i-members", "Miembros (%s/%s, %s en línea): %s", "Members (%s/%s, %s online): %s", "Membros (%s/%s, %s online): %s");
        put("i-allies", "Aliadas: %s", "Allies: %s", "Aliadas: %s");
        put("i-enemies", "Enemigas: %s", "Enemies: %s", "Inimigas: %s");
        put("i-power", "Poder: %s", "Power: %s", "Poder: %s");
        put("i-money", "Dinero: %s", "Money: %s", "Dinheiro: %s");
        put("i-land", "Terreno: %s, de %s %s a %s %s", "Land: %s, from %s %s to %s %s", "Terreno: %s, de %s %s até %s %s");
        put("i-player", "Jugador: %s", "Player: %s", "Jogador: %s");
        put("i-ppower", "Poder: %s de %s", "Power: %s of %s", "Poder: %s de %s");
        put("none", "ninguna", "none", "nenhuma");
        put("desc-set", "Descripción cambiada", "Description changed", "Descrição alterada");
        put("claim-power", "Hacen falta %s de poder y tenéis %s", "%s power is needed and you have %s", "São necessários %s de poder e vocês têm %s");
        put("claim-taken", "Ese terreno toca el de %s", "That land touches the one of %s", "Esse terreno toca o de %s");
        put("claim-spawn", "Está demasiado cerca del punto de aparición", "It is too close to the spawn point", "Está perto demais do ponto de surgimento");
        put("claimed", "Terreno de %sx%s reclamado, de %s %s a %s %s", "Claimed a land of %sx%s, from %s %s to %s %s", "Terreno de %sx%s reivindicado, de %s %s até %s %s");
        put("no-land", "La facción no tiene terreno", "The faction has no land", "A facção não tem terreno");
        put("unclaimed", "La facción ya no tiene terreno", "The faction no longer has land", "A facção não tem mais terreno");
        put("over-off", "En este servidor no se puede quitar el terreno a otra facción", "On this server, land cannot be taken from another faction", "Neste servidor não se pode tomar o terreno de outra facção");
        put("over-none", "Aquí no hay terreno de otra facción", "There is no land of another faction here", "Aqui não há terreno de outra facção");
        put("over-weak", "%s tiene más poder: %s contra %s", "%s has more power: %s against %s", "%s tem mais poder: %s contra %s");
        put("over-done", "La facción %s se ha quedado con el terreno de %s", "The faction %s has taken the land of %s", "A facção %s tomou o terreno de %s");
        put("free", "Este terreno está libre", "This land is free", "Este terreno está livre");
        put("land-of", "Terreno de %s", "Land of %s", "Terreno de %s");
        put("wild", "Zona libre", "Free land", "Zona livre");
        put("map-on", "Al cambiar de terreno se verá de quién es", "When you enter a land you will see whose it is", "Ao mudar de terreno você verá de quem é");
        put("map-off", "Ya no se verá de quién es cada terreno", "Whose land it is will not be shown any more", "Não será mais mostrado de quem é cada terreno");
        put("map-none", "No hay terrenos cerca", "There is no land nearby", "Não há terrenos por perto");
        put("map-near", "%s: a %s bloques al %s", "%s: %s blocks to the %s", "%s: a %s blocos ao %s");
        put("dirs", "sur,suroeste,oeste,noroeste,norte,noreste,este,sureste", "south,south-west,west,north-west,north,north-east,east,south-east", "sul,sudoeste,oeste,noroeste,norte,nordeste,leste,sudeste");
        put("protected", "Este terreno es de %s", "This land belongs to %s", "Este terreno é de %s");
        put("attack", "Hay explosiones en tu terreno", "There are explosions in your land", "Há explosões no seu terreno");
        put("home-enemy", "No puedes poner la casa en el terreno de otra facción", "You cannot set the home in the land of another faction", "Você não pode marcar a casa no terreno de outra facção");
        put("home-set", "Casa guardada", "Home set", "Casa marcada");
        put("home-gone", "Casa quitada", "Home removed", "Casa removida");
        put("home-none", "La facción no tiene casa", "The faction has no home", "A facção não tem casa");
        put("home-now", "Has ido a la casa de %s", "Teleported to the home of %s", "Teletransportado para a casa de %s");
        put("allies-now", "Las facciones %s y %s ahora son aliadas", "The factions %s and %s are now allies", "As facções %s e %s agora são aliadas");
        put("ally-already", "Ya sois aliadas", "You are already allies", "Vocês já são aliadas");
        put("ally-not", "No sois aliadas", "You are not allies", "Vocês não são aliadas");
        put("ally-limit", "%s ya tiene demasiadas aliadas", "%s already has too many allies", "%s já tem aliadas demais");
        put("leader-off", "El líder de esa facción no está conectado", "The leader of that faction is not online", "O líder dessa facção não está online");
        put("asked", "Se lo has propuesto a %s", "You have asked %s", "Você propôs a %s");
        put("ally-ask", "La facción %s quiere una alianza. Escribe /f allyok o /f allyno", "The faction %s wants an alliance. Type /f allyok or /f allyno", "A facção %s quer uma aliança. Digite /f allyok ou /f allyno");
        put("ally-none", "Nadie os ha propuesto una alianza", "Nobody has asked you for an alliance", "Ninguém propôs uma aliança");
        put("ally-refused", "La facción %s ha rechazado la alianza", "The faction %s has refused the alliance", "A facção %s recusou a aliança");
        put("ally-broken", "Las facciones %s y %s ya no son aliadas", "The factions %s and %s are no longer allies", "As facções %s e %s não são mais aliadas");
        put("enemy-now", "Las facciones %s y %s ahora son enemigas", "The factions %s and %s are now enemies", "As facções %s e %s agora são inimigas");
        put("enemy-over", "La facción %s ya no considera enemiga a %s", "The faction %s no longer has %s as an enemy", "A facção %s não considera mais %s inimiga");
        put("war-enemy", "Primero tiene que ser enemiga: /f enemy %s", "First it has to be an enemy: /f enemy %s", "Primeiro ela tem que ser inimiga: /f enemy %s");
        put("war-ask", "La facción %s quiere una guerra. Para empezarla, escribe /f war %s", "The faction %s wants a war. To start it, type /f war %s", "A facção %s quer uma guerra. Para começar, digite /f war %s");
        put("war-start", "Ha empezado la guerra entre %s y %s. Dura 2 minutos", "The war between %s and %s has started. It lasts 2 minutes", "A guerra entre %s e %s começou. Dura 2 minutos");
        put("war-end", "Ha terminado la guerra entre %s y %s", "The war between %s and %s is over", "A guerra entre %s e %s terminou");
        put("war-already", "Esa facción o la tuya ya está en guerra", "That faction or yours is already at war", "Essa facção ou a sua já está em guerra");
        put("war-none", "Tu facción no está en guerra", "Your faction is not at war", "Sua facção não está em guerra");
        put("war-nobody", "No hay ningún enemigo conectado", "No enemy is online", "Não há nenhum inimigo online");
        put("chat-on", "Ahora hablas solo con tu facción", "You now talk only to your faction", "Agora você fala só com sua facção");
        put("achat-on", "Ahora hablas con tu facción y sus aliadas", "You now talk to your faction and its allies", "Agora você fala com sua facção e as aliadas");
        put("chat-off", "Ahora hablas con todos", "You now talk to everyone", "Agora você fala com todos");
        put("no-money", "En este servidor no hay dinero", "There is no money on this server", "Neste servidor não há dinheiro");
        put("bank", "La facción %s tiene %s", "The faction %s has %s", "A facção %s tem %s");
        put("bank-lack", "La facción solo tiene %s", "The faction only has %s", "A facção só tem %s");
        put("money-lack", "No tienes suficiente dinero", "You do not have enough money", "Você não tem dinheiro suficiente");
        put("money-fail", "No se ha podido mover el dinero", "The money could not be moved", "Não foi possível mover o dinheiro");
        put("bank-in", "%s ha metido %s en la facción", "%s put %s in the faction", "%s depositou %s na facção");
        put("bank-out", "%s ha sacado %s de la facción", "%s took %s out of the faction", "%s retirou %s da facção");
        put("bank-paid", "La facción %s ha pagado %s a %s", "The faction %s paid %s to %s", "A facção %s pagou %s a %s");
        put("killed", "%s ha sido asesinado por %s", "%s was slain by %s", "%s foi morto por %s");
        put("t-factions", "--- Facciones con más poder ---", "--- Factions with the most power ---", "--- Facções com mais poder ---");
        put("t-power", "--- Jugadores con más poder ---", "--- Players with the most power ---", "--- Jogadores com mais poder ---");
        put("t-money", "--- Facciones con más dinero ---", "--- Factions with the most money ---", "--- Facções com mais dinheiro ---");
        put("t-spawners", "--- Facciones con más generadores ---", "--- Factions with the most spawners ---", "--- Facções com mais geradores ---");
        put("spawners", "Generadores de %s en la zona cargada: %s", "Spawners of %s in the loaded area: %s", "Geradores de %s na área carregada: %s");
        put("nobody", "Todavía no hay nadie", "There is nobody yet", "Ainda não há ninguém");
        put("wait", "Espera un momento antes de volver a pedirlo", "Wait a moment before asking again", "Espere um momento antes de pedir de novo");
        put("done", "Hecho: %s ahora tiene %s de poder", "Done: %s now has %s power", "Feito: %s agora tem %s de poder");
    }
    private final int fixed;

    Words(String language) { fixed = LANGUAGES.indexOf(String.valueOf(language).toLowerCase(Locale.ROOT)); }

    int language(CommandSender s) {
        if (fixed >= 0) return fixed;
        if (!(s instanceof Player)) return 0;
        String l = String.valueOf(((Player) s).getLocale()).toLowerCase(Locale.ROOT);
        int i = LANGUAGES.indexOf(l.substring(0, Math.min(2, l.length())));
        return i < 0 ? 1 : i;
    }

    String get(CommandSender s, String k, Object... a) { return String.format(ALL.get(k)[language(s)], a); }
}
