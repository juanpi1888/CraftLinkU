# NPC for Java (Paper 1.12.2)
Floating texts, with an item over them, that run commands when somebody hits them.

The original, NPC v1, is a PocketMine-MP plugin by **D4yv1d**. This is a version written again in Java in December 2026 for CraftLink U. D4yv1d does not maintain it. [What is different](PORT.txt).

- It works on its own, on any Paper 1.12.2 server. With CraftLink U, players on a Wii U see them too.
- Commands: `/npc add <floating|text> <world> <text{n}another line>`, `/npc addcmd <command>` and `/sudo <player> <command>`. An operator removes one by hitting it with a bone.
- Settings: `plugins/NPC/config.yml`. The NPCs are saved in `npcs.yml`.

To build it: `python build.py <server folder> [output folder]`. You need a JDK and a Paper 1.12.2 server that has been started once.

License: the original came without a license text, so its rights belong to its author. Ask D4yv1d before you share or reuse this version.
