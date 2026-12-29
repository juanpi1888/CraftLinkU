#!/bin/sh
# Rebuilds CraftLinkU.wps with your own version of libwups or libfunctionpatcher.
# Needs: devkitPro (devkitPPC, wut) + WUPS. DEVKITPRO=/opt/devkitpro
set -e
cd "$(dirname "$0")"
: "${DEVKITPRO:=/opt/devkitpro}"
export DEVKITPRO DEVKITPPC="$DEVKITPRO/devkitPPC"
B="$DEVKITPPC/bin/powerpc-eabi"
"$B-g++" -specs="$DEVKITPRO/wut/share/wut.specs" -T"$DEVKITPRO/wups/share/wups.ld" -specs="$DEVKITPRO/wups/share/wups.specs" \
  craftlink.o -L. -L"$DEVKITPRO/wut/lib" -lwups -lfunctionpatcher -lwut -o CraftLinkU.elf
"$B-strip" -g CraftLinkU.elf
"$DEVKITPRO/tools/bin/elf2rpl" CraftLinkU.elf CraftLinkU.wps
printf 'PL' | dd of=CraftLinkU.wps bs=1 seek=9 conv=notrunc 2>/dev/null   # plugin mark
rm CraftLinkU.elf
echo "CraftLinkU.wps"
