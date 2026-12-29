# CraftLink U

**Minecraft: Wii U Edition and Minecraft Java 1.12.2 in the same world.**

### ▶️ Video tutorial

https://github.com/user-attachments/assets/645a619f-aedb-4999-97ed-dc53b24c386d

![The same two players in the same world, seen from Minecraft Java and from Minecraft: Wii U Edition](docs/cover.png)

### ⬇️ [Download CraftLinkU.zip](../../releases/latest)

> **Beta.** On a real Wii U the game has frozen while joining a world. The latest version changes one possible cause, but the fix is not confirmed yet. Back up anything you care about first.

**Contents:** [Requirements](#requirements) · [Quick start](#quick-start) · [Features](#features) · [How it works](#how-it-works-layer-by-layer) · [Status](#what-works-and-what-does-not) · [Security](#security-and-privacy) · [Open and closed parts](#what-is-open-and-what-is-closed) · [Contributors](#contributors) · [License](#license)

## Requirements

| What | Version | Do you install it? |
|---|---|---|
| Windows | 10 or 11, 64-bit | Yes |
| Java | **8 or newer, 64-bit**. For Bedrock players: **21 or newer** | **Yes** |
| Python | 3.14 | **No.** CraftLink U is written in Python, and the download already carries its own copy |
| Paper server | 1.12.2 | No. The app creates a server for you, or takes you to the official download |
| Wii U | With [Aroma](https://aroma.foryour.cafe) and an SD card | Yes |
| Minecraft: Wii U Edition | Your own copy | Yes |
| Minecraft Java Edition | 1.12.2, for players on PC | Yes, if you play on PC |
| [Geyser](https://geysermc.org) and [ViaProxy](https://github.com/ViaVersion/ViaProxy) | Only for Bedrock (beta) | Downloaded separately |

If you want a single Java version that covers everything, choose Java 21 (64-bit).

## Quick start
1. Extract the whole `CraftLinkU.zip` to a folder and open `CraftLinkU.exe` inside it. Keep the files together. Windows may warn you, because the program is not signed.
2. In **Home**, create a server or choose the folder of yours. **Download Paper** gets Paper 1.12.2 from its official site. In **Settings** you can give your server a name for the Wii U, up to 10 letters.
3. In **Wii U**, install the plugin on the SD card.
4. Back in **Home**, press **Play**. If Windows asks about the firewall, allow it.
5. On the Wii U, open Minecraft, press L + R + Minus, pick a server and press **Connect**. Your own server is *This network's PC*. Nothing is selected until you do. The window closes; go to *Play Game → Join* and pick your server's name (*PaperMC* if you did not change it).

To choose another server later, go back to the main menu and press L + R + Minus. The list does not open while you are playing.

![The CraftLink U window](docs/play.png)

![The settings](docs/settings.png)

## Features
- Run your server and see its **console** and **files** without leaving the app.
- Worlds have the **edge of Wii U worlds**. Turn on **Endless worlds (beta)** in **Settings** to remove it: the console gets the world piece by piece and lets go of what is far away. The compass points to the start of the world from any piece. New worlds are made with ManyWorlds.
- Prefer normal Java worlds? Turn on **Plain Java worlds** in **Worlds**: no edge, no creature limits and Java's Nether. Your worlds are not deleted, but in a world you already play in, Nether portals may lead to another place.
- **Name your server**: the name appears under *Join* on the Wii U.
- Make a server **public** with one switch. It appears in a list on the PC and on the Wii U.
- Join a public server from the Wii U **without having your own PC on**.
- The servers with the most players come first, and the Wii U can keep **3 favorites** that go on top while they are open. They are saved on the SD card in two copies, when you close the list.
- **Several worlds** on one server with [ManyWorlds](https://github.com/Muirfield/ManyWorlds), by Alejandro Liu: `/mw create`, `/mw tp` and travel signs.
- **Floating texts** that run commands when you hit them, with a Java version of NPC v1, by D4yv1d. Wii U players can use them too.
- **Java messages on the Wii U:** titles, the line over the hotbar, and the names of renamed items and creatures.
- **Money and factions**, with Java versions of [EconomyAPI](https://github.com/onebone/EconomyS), by onebone, and FactionsPro, by Tethered_, DayKoala and Dorad.
- **Groups, permissions and chat formats**, with Java versions of PurePerms and PureChat, by 64FF00.
- **Information on the screen**, with [superBAR](https://github.com/ifera-mc/superBAR), by FaigerSYS: players online, world, position, time... On the Wii U it is drawn by the CraftLink U plugin for Aroma.
- **"Wii U" above the name** of console players, as seen from Java. The text and the color can be changed.
- **Wii U skins on Java:** choose which Java skin goes with each Wii U skin.
- **One plugin, one settings file:** turn each part on or off in `plugins/CraftLink/config.yml` or with `/craftlink`.
- Java sounds, particles and explosions on the Wii U too.
- A slider for the **player limit**, from 1 to 40. Up to 25 is expected to be stable; 26 to 40, worse.
- Up to **4 players on one console** (experimental), only on servers for 8 players or fewer.
- **Bedrock (beta)**, versions **26.40 to 26.71**, on the same network.
- **Update notice:** the app tells you when there is a new version and opens this page to download it.
- **Anti-cheat:** a plugin stops the most common cheats, such as flying, speed, reach and X-ray. It is on by default and has its own switch.
- **Java login:** Java players create a password with `/register` and use `/login` to come back. Wii U players join directly.

## How it works, layer by layer

The two games do not share a language, a world size or even the same list of items. CraftLink U sits between them. Each layer below solves one problem and hands the result to the next one.

| Layer | Problem it solves |
|---|---|
| 1. Console plugin | The Wii U only shows friends' games |
| 2. Joining | The console expects another console to answer |
| 3. Connection | Messages get lost or arrive out of order |
| 4. Translator | Each game speaks its own language |
| 5. World | Java worlds are too big for the console |
| 6. Blocks and items | Some things exist in only one of the games |
| 7. Players and creatures | Each game describes movement differently |
| 8. Menus | Chests, crafting and trading follow different rules |
| 9. Sound and effects | Each game has its own names for them |
| 10. Limits | The console has little memory |
| 11. Public list | Playing with people outside your home |

### 1. The console plugin
A small plugin runs inside Minecraft on the Wii U, thanks to Aroma. It has two jobs: making the server appear as one more game under *Join*, and drawing the server list on top of the game. The list is made for the GamePad's touch screen, buttons and sticks, and also for a Pro Controller. It shows 8 public servers per page, and the console only keeps the page you are looking at in memory. The plugin only works inside Minecraft and does nothing in the console's menu.

### 2. Joining the game
When you press *Join*, the console starts a long conversation with what it believes is another Wii U. Every answer has to arrive in the right order and in the form it expects. If one is wrong, you get an error code. Most of the early work was here: each new error code showed how far the conversation had got.

### 3. The connection
Messages can get lost on the way, more so over the internet. This layer numbers what is sent, checks what arrived and repeats what did not. The layers above can then work as if nothing was ever lost.

### 4. The translator
This is the heart of the project, and it runs on the PC. It has two faces:

- To the **console**, it looks like a Wii U game that somebody is hosting.
- To the **Java server**, it looks like a normal Java player.

When something happens on one side, the translator works out what it means and says the same thing in the other game's words. Each Wii U player has their own translator, so nobody's actions get mixed up. The server does not need to be modified to understand the console.

### 5. The world
The Java server owns the world. It keeps the blocks and decides what happens. The translator takes the land around the player, rebuilds it in the form the console understands and sends it piece by piece as the player walks.

Wii U worlds have an edge and Java worlds are practically endless. A server plugin gives every world the edge of the console's worlds. New worlds are made with ManyWorlds, which uses small biomes so that more of them fit inside.

### 6. Blocks and items
Each block and item is looked up in a table of equivalents. If the Wii U does not have it, it is replaced by something similar. Java 1.12.2 shields, for example, do not exist on the console. The important rule is that a game never receives something it does not know.

### 7. Players and creatures
Walking, jumping, turning the head, hitting and holding an item are all separate messages. The two games also divide them differently. One example: head and body turn separately, and until that was translated properly, Java players looked as if their necks were broken on the Wii U.

Creatures also carry details: the color of a sheep, a name tag, a baby that grows up, a creeper about to explode. Those are translated too, for the creatures whose format could be checked in recordings of real games between consoles.

### 8. Chests, crafting and trading
Opening a chest is a conversation: one side asks, the other answers, and each click has to be confirmed. The translator keeps track of what each side believes is in every slot, so items are not duplicated or lost. Crafting on the Wii U needs the **Classic Crafting** option.

### 9. Sound and effects
Java announces sounds and particles by name. The translator looks for the closest one on the console and plays it in the same place. Two things have no known equivalent and get a substitute: lightning is shown as a column of sparks, and a block that a Java player is mining gives off small pieces instead of cracks.

### 10. Limits
The Wii U has far less memory than a PC. The server limits how many creatures there are and allows only one dragon in the End. With split screen, the console's chat only shows who joins, who leaves and who dies, and split screen is only available on small servers. Public names are limited to 20 letters and descriptions to 40.

### 11. The public list
A server owner can publish their server in a shared list. The list does not show the owner's home IP: players come in through a [playit.gg](https://playit.gg) tunnel. A Wii U that joins a public server talks to that server's PC, so the player does not need one.

The servers with the most players come first. On the Wii U, press **X** (**2** on a Wii Remote) or touch the star to save up to three favorites. They go on top of the list, but only while they are open.

### 12. Several worlds
The server can have more than one world. To the Wii U they all look like the same place, so when a player changes world the translator removes the old land, waits for the new one and then puts the player there. Each world has the size of a Wii U world.

![The server list on the Wii U](docs/wiiu-list.png)

*The console window is in English. The PC app is in English and Spanish.*

### An example: placing a block
1. You press the button on the GamePad.
2. The Wii U says: "I am placing stone here".
3. The translator finds the same stone in Java and works out the position.
4. The Java server checks it, places the block and tells every player.
5. The translator turns the answer back into the console's language.
6. Everybody sees the block, whatever they are playing on.

### How it was made
1. **Listening** to how the console talks in a normal game between two Wii U consoles.
2. **Appearing** in the console's list of games.
3. **Getting in**, after many error codes and one completely empty world.
4. **Seeing the land**: the first Java world to show up on the Wii U was a savanna.
5. **Translating the rest**: chests, creatures, portals, sounds and particles.
6. **Testing** with a simulated Wii U that joins, plays and checks the result, even with a bad connection. Then on a real console.

There is also an illustrated version in `docs/index.html`: download it and open it in your browser.

## What works and what does not

| | State |
|---|---|
| Joining, seeing the Java world and moving around | Seen on a real Wii U |
| Freezing while joining | Known problem, being investigated |
| Villager trading | The window opens on a real Wii U without freezing since 2.8.0; buying and selling work in simulated tests |
| Enchanting, anvil and beacon | Work in simulated tests; not seen on a real console yet |
| Up to 4 players on one console | Work in simulated tests; not seen on a real console yet |
| Favorites, several worlds and seeing Java players sneak | Work in simulated tests; not seen on a real console yet |
| Creature details, name tags, speed and health effects, lightning and blocks being mined | Work in simulated tests; not seen on a real console yet |
| Other potion effects (night vision, jump boost, haste...), leashes and maps in the hand | Not shown on the Wii U: their format has not been seen in a real game yet |
| Titles, scoreboards, tab list, advancements and resource packs | Not possible: this version of the console has nothing to show them with |
| NPCs, "Wii U" tag and skins on Java | Work in simulated tests; not seen on a real console yet |
| More than 25 players | Possible, but expected to run worse |
| Bedrock | Beta, **versions 26.40 to 26.71**, same network only |

**Load test:** operators can use `/jugador insertar 20` to add 20 fake players that walk near you, and `/jugador quitar` to remove them.

## Several worlds
CraftLink U includes **[ManyWorlds](https://github.com/Muirfield/ManyWorlds), by Alejandro Liu (aliuly)**. The original is a plugin for PocketMine-MP; this is a Java version with the same commands, permissions and messages, in English and Spanish. Operators can use it in the game, and you can use it in the server console (without the `/`):

| Command | What it does |
|---|---|
| `/mw create <world> [seed] [generator] [preset]` | Creates a world. Generators: `normal`, `flat`, `nether`, `end`, `void`, `largebiomes`, `amplified` |
| `/mw tp [player] <world>` | Goes to a world, or sends a player there |
| `/mw ls [world]` | Lists the worlds, or shows the details of one |
| `/mw load <world>`, `/mw load --all` | Loads one world, or all of them |
| `/mw unload [-f] <world>` | Closes a world. Its folder is kept |
| `/mw default <world>` | Sets the main world, from the next time the server starts |
| `/mw lvdat <world> [attr=value]` | Changes `spawn`, `seed`, `generator` or `preset` in `level.dat` |
| `/mw fixname <world>` | Repairs the name inside `level.dat` |
| `/mw generators`, `/mw help` | Lists the generators, or the commands |

- For example: `/mw create flatland 404 flat` and then `/mw tp flatland`.
- **From the Wii U**, without typing: an operator on Java places a sign with `[World]` on the first line and the name of the world on the second. Anyone who touches it travels.
- To give a world called `castle` its own Nether and End, create `castle_nether` (generator `nether`) and `castle_the_end` (generator `end`).
- Players on the same console travel together, and the inventory is the same in every world.

## NPCs
CraftLink U includes a Java version of **NPC v1, by D4yv1d**: floating texts, with an item over them, that run commands when somebody hits them. The original is a plugin for PocketMine-MP. Wii U players see them and can hit them too. Only operators can create them, from Java:

| Command | What it does |
|---|---|
| `/npc add floating <world> <text>` | A floating text where you are, with the item in your hand over it |
| `/npc add text <world> <text>` | The same |
| `/npc addcmd <command>`, then hit it | The server runs that command every time somebody hits it. `{player}` is who hit it |
| Hit it with a bone | Removes it |
| `/sudo <player> <command>` | Makes a player run a command |

- For example: `/npc add floating world &eCastle{n}&fHit me to go`, then `/npc addcmd mw tp {player} castle`, and hit it.
- `{n}` is a new line, and `&a`, `&c`... are colors. These change on their own: `{o}` (players online), `{c}` (players in `<world>`), `{tps}`, `{date}`, `{hh:mm:ss}`, and `{top1}`, `{top2}` and `{top3}` (the richest players).
- **On the Wii U**, floating texts are signs with the item over them, which only Wii U players see: up to 8 lines of 15 letters, with their colors. A color takes the room of 2 letters, so a line of 14 or 15 letters is shown without it. Looking at one also shows its whole text with colors, drawn by the CraftLink U plugin for Aroma.
- Settings: `plugins/NPC/config.yml`. The messages are in English; `messages-language` changes them to Spanish or Portuguese.

## Messages and names on the Wii U
What Java shows in the middle of the screen is also seen on the console: titles, subtitles and the line over the hotbar. The CraftLink U plugin for Aroma draws them, version 5.5 or newer.

- Renamed items keep their name on the console. It is shown when you choose the item, and when you look at one on the ground.
- Looking at a creature with a name shows its name.
- They hide when a window or a menu opens, and in split screen each player has their own.
- To turn them off: `/craftlink popups off` and `/craftlink item-names off`.

## Chat on the Wii U

Whoever plays alone on their console sees the whole chat and can write in it. It needs version 5.6 or newer of the CraftLink U plugin for Aroma, and a GamePad, Pro Controller or Classic Controller.

- Touch the **Chat** button, at the top right of the GamePad screen, to open a keyboard (plugin 5.9 or newer). Controllers without a screen use **L + R + Up**. Type with the touch screen, or the buttons: A types, B deletes, X is shift, Y is a space, + sends and - closes.
- Only the last 5 messages are kept, and they fade after 10 seconds. The PC only sends those, so a busy chat does not slow the console down.
- In split screen there is no chat or keyboard. To turn it off: `/craftlink chat off`.

## Information on the screen
CraftLink U includes a Java version of **[superBAR](https://github.com/ifera-mc/superBAR), by FaigerSYS** and updated by JackMD: a small panel with the information you choose, plain and white like a scoreboard of Minecraft. It starts at the right side, in the middle, on Java and on the Wii U.

- **On the Wii U** it is drawn by the CraftLink U plugin for Aroma, version 5.5 or newer, and not by the game. It hides when a window or a menu opens. In split screen each player has their own.
- **Where it goes on the Wii U:** `/sb set position <place>`, with `top-left`, `top`, `top-right`, `left`, `center`, `right`, `bottom-left`, `bottom` or `bottom-right`.
- **What it says:** `hud-format` in `plugins/superBAR/config.yml`. The first line is the title. Then use `/sb reload`.
- **Split screen:** with two players, the plugin tries to see how the screen is split. If a panel is in the wrong half, use `/sb set split-screen horizontal` (one above the other) or `vertical` (side by side).
- Each player can turn it off with `/sb off` and on with `/sb on`. `/sb help` shows the rest.
- Nothing is sent or painted again if the text has not changed.

## Money and factions
CraftLink U includes Java versions of two PocketMine-MP plugins. Their messages look like those of Minecraft, in English. `messages-language` in their `config.yml` changes them to Spanish or Portuguese. On the Wii U, write the commands with the keyboard of the chat (the **Chat** button of the GamePad).

**Money, with [EconomyAPI](https://github.com/onebone/EconomyS), by onebone.** Everybody starts with $1000.

| Command | What it does |
|---|---|
| `/mymoney` | Your money |
| `/pay <player> <amount>` | Gives some of it to somebody |
| `/seemoney <player>`, `/topmoney` | The money of a player, and the richest ones |
| `/givemoney`, `/takemoney`, `/setmoney` `<player> <amount>` | Only operators |

**Factions, with FactionsPro, by Tethered_, DayKoala and Dorad.** `/f help` shows all the commands.

| Command | What it does |
|---|---|
| `/f create <name>` | Creates a faction. Then `/f invite <player>`, who answers with `/f accept` |
| `/f claim <15\|30\|60\|120>` | Claims the land around you: only your faction can build there or open its chests |
| `/f sethome`, `/f home` | The home of the faction |
| `/f deposit <amount>`, `/f withdraw <amount>` | The money of the faction |
| `/f ally`, `/f enemy`, `/f war` `<faction>` | Allies, enemies and wars of 2 minutes |
| `/f chat` | Talks only to your faction |

- Settings: `plugins/EconomyAPI/config.yml` and `plugins/FactionsPro/config.yml`. If your server already has another economy or factions plugin, the app does not install these.
- To see them on the screen, add `%MONEY%` or `%FACTION%` to `hud-format` in `plugins/superBAR/config.yml`.

## Groups, permissions and chat
CraftLink U includes Java versions of **PurePerms** and **PureChat**, the PocketMine-MP plugins by **64FF00**. If your server already has another plugin for permissions or for the chat, the app does not install these.

| Command | What it does |
|---|---|
| `/groups`, `/addgroup <group>`, `/rmgroup <group>` | Lists, creates or removes groups |
| `/setgroup <player> <group> [world]` | Puts a player in a group |
| `/setgperm <group> <permission>`, `/unsetgperm` | Gives a permission to a group, or takes it away |
| `/setuperm <player> <permission>`, `/unsetuperm` | The same, for one player |
| `/addparent <group> <parent>` | A group also gets the permissions of another |
| `/usrinfo <player>`, `/grpinfo <group>` | Shows the details |
| `/setformat <group> <global or world> <format>` | How that group is seen in the chat |
| `/setnametag <group> <global or world> <format>` | How the name is seen over the head |
| `/setprefix <text>`, `/setsuffix <text>` | Your own text before or after your name (operators, or whoever you allow) |

- Until you change something, the chat looks like the one of Minecraft.
- Nobody can give permissions that they do not have, or put anybody in a group above their own. The highest groups can only be given from the server console.
- Permissions only work after the player logs in with `/login`.
- Settings: `plugins/PurePerms/groups.yml` and `plugins/PureChat/config.yml`. `/ppreload` reads both again.

## The CraftLink plugin
The parts made for CraftLink U are in one plugin, `CraftLink.jar`. It is free to use and closed source. When it starts, it creates the folder `plugins/CraftLink` with `config.yml`, where every option is explained. You can also change the options from the game (operators) or from the server console (without the `/`):

| Command | What it does |
|---|---|
| `/craftlink` | Shows what is on and what is off |
| `/craftlink <option> on` or `off` | Changes one option and saves it |
| `/craftlink reload` | Reads `config.yml` again |
| `/craftlink skin <player> <Java name or MineSkin link>` | Chooses how Java players see that Wii U skin |
| `/skin <Java name or MineSkin link>` | Everyone: how Java players see you. Also from the Wii U, in the chat |
| `/skin wiiu <1-6>` | Everyone: which of the console's own skins Wii U players see on you |
| `/skin off` | Forgets both |

| Option | What it is |
|---|---|
| `wiiu-world` | Everything about Wii U worlds: with `off`, worlds are plain Java ones. Change it with the server stopped, on the **Worlds** page |
| `border` | The edge of the world. A Wii U cannot see what is beyond it, unless endless worlds are on in the program |
| `mob-limits` | As many creatures as on the console |
| `login` | Passwords for Java players. Only from the server console |
| `anti-cheat`, `anti-xray` | The anti-cheat. The first one, only from the server console; the second one, after a restart |
| `popups`, `item-names` | Java messages, and names of items and creatures, on the Wii U |
| `chat` | The whole chat, for whoever plays alone on their Wii U |
| `wiiu-tag` | "Wii U" above the name |
| `skins` | Skins on Java and on the Wii U |
| `signs`, `portals`, `split-screen` | World signs, portals of extra worlds, and players on one console travelling together |

**About skins:** the console tells the server the number of the skin, not the picture, and Java only shows skins signed by Mojang. That is why someone has to choose once. The easy way is that each player writes `/skin <Java name>`. An operator can also do it for a Wii U skin:
1. When a Wii U player joins with a new skin, the server console shows its number.
2. Type `/craftlink skin Juan Notch` to use the skin of a Java account. For the exact skin, upload its picture yourself to [MineSkin](https://mineskin.org) and use the link.
3. It is saved for that skin, so everyone who wears it looks the same. What a player chose with `/skin` goes first.

The Wii U cannot show the picture of a Java skin: Java players look like one of the skins of the console, and with `/skin wiiu <1-6>` they choose which one.

## Security and privacy
- The Wii U has no Java account, so the server uses `online-mode=false` and does not check Java accounts. **Java login**, on by default, protects names instead:
  - Until a Java player logs in, they cannot move, talk, use commands or touch anything. After 60 seconds they are removed.
  - Five wrong passwords block that name for a minute. New accounts are limited to five per minute.
  - Very common passwords are refused.
  - An operator name without a password can only be registered with a code shown in the server console.
  - Passwords are stored as salted hashes, never as text, and do not appear in the console or the logs.
  - A Java player cannot use the name of a Wii U player who has already joined, or the other way round.
  - The first person to register a name keeps it, so register yours before you share the server. To free a name, type `unregister <player>` in the console.
- Java login makes life harder for bots, but it cannot stop every attack.
- The app refuses to publish a server that has no login plugin or that has the Log4Shell flaw.
- **Modified Wii U consoles:** Wii U players do not use a password. Instead, each name belongs to the console that used it first.
  - Another console cannot join with that name or kick its player. If a player changes console, type `unregister <player>` in the server console.
  - `ban <player>` also stops the same console under another name. Do not use `ban-ip`: all Wii U players share one address, so the plugin undoes it.
  - Consoles that flood the server are removed for a minute, and Creative cannot create impossible items or command blocks.
  - Someone skilled could still fake a console's identity.
- **Anti-cheat:** it undoes the cheat, warns in the server console and removes players who insist. It never bans anyone.
  - Operators and players in Creative are not checked.
  - The limits are wide on purpose, so that lag does not get honest players removed. Small cheats can go unnoticed.
  - To turn off a single check, edit `plugins/CraftLink/config.yml` and type `/craftlink reload`.
- Operators **cannot join through the public list**, only from home.
- **Wii U players cannot be made operators.** `/op` with the name of a Wii U player is refused, in the game and in the server console. If one was already an operator before 3.3.2, type `deop <player>` in the console.
- The list does not show the owner's home IP.
- **The Wii U plugin:** when the SD card is in the PC, the app compares the plugin on it with the original and tells you if it is old, damaged or changed. **Install** puts the original back.
  - Each release lists the SHA-256 of both files, so you can check your download.
  - This cannot stop people from changing the plugin on their own console. That is why the server checks every player itself.
- When someone chooses a skin, the server asks Mojang or MineSkin for it. It does not send anything about the Wii U player.
- The app does not record the network traffic of the Wii U. While you play it only notes the port numbers that the console uses to join, and erases them when it closes.
- When it opens, the app asks GitHub for the latest version number. It sends nothing about you or your server.
- Only download CraftLink U from this page. The program has no paid signature, so Windows may warn you: compare the SHA-256 of the `.zip` with the one of the release before you open it. Up to 3.3.0 it was a single `.exe` that unpacked itself, and Microsoft Defender flagged it as `Wacatac.B!ml`. Since 3.3.1 it is a normal folder, with nothing hidden inside the `.exe`.

## Found a problem?
In **Console**, press **Copy report** and paste it in [Issues](../../issues). It leaves out IPs and names, but have a look at it first.

## What is open and what is closed?
**Open source:** the Java versions of plugins by other authors.
- **ManyWorlds**: GPL-2.0 or later. [Its source code is inside its `.jar`](licenses/README.md#manyworlds).
- **[NPC](plugins/NPC)**: a Java version of NPC v1, by D4yv1d. The original has no license text, so ask its author before you share it.
- **[superBAR](plugins/superBAR)**: GPL-3.0 or later.
- **[EconomyAPI](plugins/EconomyAPI)**: GPL-3.0 or later.
- **[FactionsPro](plugins/FactionsPro)**: a Java version of FactionsPro. The original has no license text, so ask its authors before you share it.
- **[PurePerms](plugins/PurePerms)** and **[PureChat](plugins/PureChat)**: Java versions of the plugins by 64FF00. GPL-3.0, like the originals.

**Closed source:** everything made for CraftLink U: the translator inside the app, the PC app, the Wii U plugin and `CraftLink.jar`, the server plugin. They are free to use, but their source code is not published. These are the reasons:

- **To protect players.** The project knows in detail how a Wii U joins a game and what it accepts. Publishing that would make it easier to build tools that attack consoles or other people's servers.
- **To avoid altered copies.** A copy with something harmful inside could look just like this one. There is one official download: this page.
- **To keep the public list healthy.** Everyone shares it, and the code would make it easier to flood it with fake servers.

Closed source does not make a program perfectly safe, and we do not claim that it does. That is why this page explains what each part does, what it can see and what it cannot protect you from. If you find a security problem, please [open an issue](../../issues) without publishing the details, and we will arrange how to talk about it.

The libraries by other authors keep their own licenses, and the files needed to replace the LGPL ones are in [licenses](licenses/README.md).

## Credits
- **[Alejandro Liu (aliuly)](https://github.com/alejandroliu)**: author of the original [ManyWorlds](https://github.com/Muirfield/ManyWorlds). The Java version was made for CraftLink U; the original author does not maintain it.
- **[onebone](https://github.com/onebone)**: author of the original [EconomyAPI](https://github.com/onebone/EconomyS). The Java version was made for CraftLink U; onebone does not maintain it.
- **Tethered_**, author of the original FactionsPro, and **DayKoala** and **Dorad**, who updated it. The Java version was made for CraftLink U; they do not maintain it.
- **64FF00**: author of the original PurePerms and PureChat for PocketMine-MP. PurePerms also names **ProjectInfinity**. The Java versions were made for CraftLink U; they do not maintain them.
- **D4yv1d**: author of the original NPC v1 for PocketMine-MP. The Java version was made for CraftLink U; D4yv1d does not maintain it.
- **[FaigerSYS](https://github.com/FaigerSYS)**, author of the original [superBAR](https://github.com/ifera-mc/superBAR), and **JackMD**, who updated it. The Java version was made for CraftLink U; they do not maintain it.

## Contributors
- **[juanpi1888](https://github.com/juanpi1888)**: idea, direction and tests on a real Wii U.
- **[Claude](https://claude.com/claude-code)**, Anthropic's AI model: programming, simulated tests and documentation.

## License
The Java versions of plugins by other authors are open source (see above). Everything else is free to use, closed source: see [LICENSE](LICENSE). Components by other authors are listed in [licenses](licenses/README.md).

Fan project, not affiliated with Nintendo, Mojang or Microsoft. It does not include the game.
