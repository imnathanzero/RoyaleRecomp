# Mods (Aemulus Loose Files, LayeredFS RomFS & ExeFS Patches)

Place mod folders in `Internal storage/RoyaleRecomp/mods/<ModName>/`, or import a `.zip` package directly from the
**Mods** tab on the RoyaleRecomp home screen.

## Supported Mod Formats

1. **Aemulus & Reloaded-II Loose CPK Files (Experimental, no CPK repacking needed):**
   - `mods/<ModName>/p5r/bind/...` and `mods/<ModName>/p5r/mods.cpk` (Aemulus Switch output layout)
   - `mods/<ModName>/MODEL/...`, `BUSTUP/...`, `FIELD/...`, `FONT/...`, `INIT/...`, `SOUND/...`, `MSG/...`, etc.
   - `mods/<ModName>/EN/...`, `ES/...`, `FR/...`, `DE/...`, `IT/...`, `JA/...`, `BASE/...`, `SOUND_E/...`, `SOUND_J/...`
   - `mods/<ModName>/CPK/<Folder>/...` or `mods/<ModName>/CPK/ALL_USEU.CPK/...`
   - `mods/<ModName>/P5REssentials/CPK/<Folder>/...`
   - Optional `Package.xml` (Aemulus) or `ModConfig.json` (Reloaded-II) metadata is shown automatically in the Mods tab.
   - Loose files are mounted natively at boot through an in-memory virtual `PATCH1.CPK` TOC overlay and streamed directly from disk.
2. **Switch LayeredFS RomFS Overlays:**
   - `mods/<ModName>/romfs/...` (matching paths inside the game's RomFS).
3. **ExeFS Binary Patches (`.ips` / `.pchtxt`):**
   - `mods/<ModName>/exefs/*.ips` or `*.pchtxt` (matched against the loaded NSO module Build ID).

## Managing Load Order & Toggling Mods

- Open the **Mods** tab in RoyaleRecomp to view detected mods, verify which mods loaded on the last game launch, enable or disable individual mods, and adjust priority order (top overrides bottom).
- Mod states and priority order are saved in `Internal storage/RoyaleRecomp/mods/mods.txt`. Folders prefixed with `_` (for example `_MyMod`) also default to disabled when first discovered.
- The game's `.nsp`/`.xci` file is never modified.
