# Third-party components

CraftLink U is closed source, except for the server plugins by other authors (`ManyWorlds.jar`, `NPC.jar`, `superBAR.jar`, `EconomyAPI.jar`, `FactionsPro.jar`, `PurePerms.jar` and `PureChat.jar`), which carry their source code inside. It also uses these components, which keep their own licenses.

| Component | Where | License |
|---|---|---|
| [libwups](https://github.com/wiiu-env/WiiUPluginSystem) | `CraftLinkU.wps` | LGPL-3.0 |
| [libfunctionpatcher](https://github.com/wiiu-env/libfunctionpatcher) | `CraftLinkU.wps` | LGPL-3.0 |
| [wut](https://github.com/devkitPro/wut) | `CraftLinkU.wps` | zlib |
| [SDL2](https://www.libsdl.org) (shader) | `CraftLinkU.wps` | zlib |
| Aileron (font) | `CraftLinkU.wps` | CC0 |
| [ManyWorlds](https://github.com/Muirfield/ManyWorlds), Copyright (C) 2015 Alejandro Liu (aliuly), Java version | `ManyWorlds.jar` | GPL-2.0-or-later |
| NPC v1, by D4yv1d, Java version | `NPC.jar` | The original has no license text |
| [superBAR](https://github.com/ifera-mc/superBAR), by FaigerSYS, JackMD, Java version | `superBAR.jar` | GPL-3.0-or-later |
| [EconomyAPI](https://github.com/onebone/EconomyS), by onebone, Java version | `EconomyAPI.jar` | GPL-3.0-or-later |
| FactionsPro, by Tethered_, DayKoala, Dorad, Java version | `FactionsPro.jar` | The original has no license text |
| PurePerms and PureChat, by 64FF00 (PurePerms also ProjectInfinity), Java versions | `PurePerms.jar`, `PureChat.jar` | GPL-3.0 |
| Python, Tcl/Tk, customtkinter, darkdetect, packaging, pycryptodome | `CraftLinkU.zip` | in this folder |

## ManyWorlds
`ManyWorlds.jar` is a Java (Paper 1.12.2) version of ManyWorlds 2.1.0, the PocketMine-MP plugin by Alejandro Liu (aliuly), translated from PHP
in December 2026. It is a separate plugin that you may use, change and share under the GPL, version 2 or later. A `.jar` is a `.zip`: open it to
find the license (`LICENSE`), the list of changes (`PORT.txt`) and the complete source code (`source`).

You can download it here: [ManyWorlds.jar](manyworlds/ManyWorlds.jar).

## NPC
`NPC.jar` is a Java (Paper 1.12.2) version of NPC v1, the PocketMine-MP plugin by D4yv1d, written again in Java in December 2026. The original came without
a license text: its rights belong to its author. Ask D4yv1d before you publish or share this version. The `.jar` has the list of changes (`PORT.txt`) and the
complete source code (`source`).

The source code is also in [plugins/NPC](../plugins/NPC).

## EconomyAPI
`EconomyAPI.jar` is a Java (Paper 1.12.2) version of EconomyAPI 2.0.9, part of EconomyS, the PocketMine-MP plugin by onebone, written again in Java in December 2026. Its license, the changes (`PORT.txt`) and all its source code are inside the `.jar`. The source code is also in [plugins/EconomyAPI](../plugins/EconomyAPI).

## FactionsPro
`FactionsPro.jar` is a Java (Paper 1.12.2) version of FactionsPro 0.3, the PocketMine-MP plugin by Tethered_, updated by DayKoala and Dorad, written again in Java in December 2026. The original came without a license text: ask its authors before you share it. The changes (`PORT.txt`) and its source code are inside the `.jar`. The source code is also in [plugins/FactionsPro](../plugins/FactionsPro).

## PurePerms and PureChat
`PurePerms.jar` and `PureChat.jar` are Java (Paper 1.12.2) versions of PurePerms 1.3.7 and PureChat 1.4.0, the PocketMine-MP plugins by 64FF00 (PurePerms also names ProjectInfinity), written again in Java in December 2026. You may use, change and share them under the GPL-3.0, like the originals ([PurePerms](https://github.com/poggit-orphanage/PurePerms), [PureChat](https://github.com/poggit-orphanage/PureChat)). The license, the changes (`PORT.txt`) and the source code are inside each `.jar`. It is also in [plugins/PurePerms](../plugins/PurePerms) and [plugins/PureChat](../plugins/PureChat).

## superBAR
`superBAR.jar` is a Java (Paper 1.12.2) version of superBAR 2.0.0, the PocketMine-MP plugin by FaigerSYS, updated by JackMD, written again in Java in
December 2026. It is a separate plugin that you may use, change and share under the GPL, version 3 or later. The `.jar` has the license (`LICENSE`), the
list of changes (`PORT.txt`) and the complete source code (`source`).

The source code is also in [plugins/superBAR](../plugins/superBAR).

## LGPL
`wiiu-plugin/` has what you need to relink the plugin with your own version of libwups or libfunctionpatcher: CraftLink U's
compiled code (`craftlink.o`), both libraries and `relink.sh`. Only debug information and build paths were removed from the
libraries; their source is at the links above.
