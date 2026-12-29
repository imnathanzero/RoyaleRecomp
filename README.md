# RoyaleRecomp

**RoyaleRecomp** is an Android app that runs **your own copy** of Persona 5 Royal
(Nintendo Switch, version 1.0.0) natively on an arm64 phone or tablet, forked from
[Brandon04Gonzalez/p5r-android](https://github.com/Brandon04Gonzalez/p5r-android). The Switch's operating system
services, its audio, video and input, and NVN (the Switch's graphics API) are reimplemented on Android, with Vulkan for
the graphics. The game's own code runs directly on the phone's CPU: the Switch and Android phones share the same CPU
architecture (AArch64).

**No PC needed:** install the APK, pick your game file (`.nsp` or `.xci`) and your `prod.keys` on the phone, let it
prepare the game once (a few minutes), and play. The game is read from your file as it is; nothing is extracted.

> [!IMPORTANT]
> **No game files are included, here or in the APK.** This repository and its releases hold no game code, assets,
> shaders, keys or firmware. The APK is only the engine: it reads the game from your own dump. You need your own
> legally dumped copy of the game (the base game, version 1.0.0) and your own `prod.keys`. How to dump them from your
> console is **not** covered here. Please do not ask for game files or keys.

Persona 5 Royal is © ATLUS / © SEGA. This is an unofficial fan project, not affiliated with or endorsed by ATLUS,
SEGA or Nintendo.

## Install

1. Copy your **Persona 5 Royal 1.0.0** `.nsp` (or `.xci`) and your `prod.keys` to the phone (the Download folder is
   fine). The base game only: not the update.
2. Install **RoyaleRecomp** from the [Releases](../../releases) page (allow installing apps from your browser or file manager
   when Android asks).
3. Open it and allow "All files access" (for its folder `Internal storage/RoyaleRecomp`: settings, saves, shaders).
4. **Game file → Choose**: pick your `.nsp`/`.xci`. **Keys → Choose**: pick your `prod.keys` (and `title.keys` too, if
   your dump needs it; you can select both). The app keeps the keys in its private storage; they are not uploaded or
   included in the APK.
5. Press **Prepare the game**. Keep the app open: it checks the game and translates its ~30,000 shaders for your GPU
   (about two minutes on a mid-range tablet; once).
6. Press **Play**.

Keep the game file where it is: every start reads the game from it. Saves are kept in
`Internal storage/RoyaleRecomp/user/save`; the home screen can import and export them. Mods (experimental native
**Aemulus / Reloaded-II loose CPK files**, LayeredFS `romfs/`, and ExeFS `.ips`/`.pchtxt` patches) go in
`Internal storage/RoyaleRecomp/mods/<ModName>/` and can be imported, reordered, and enabled or disabled from the
**Mods** tab (see [docs/MODS.md](docs/MODS.md)).

### Options

Text language, resolution (360p, 480p, 720p, or 1080p), interface resolution, graphics (texture detail), frame rate
cap (30, or 60 experimental), shadows, FPS counter, **Fullscreen (stretch)**, **Crowd NPCs** (toggle off to boost FPS in busy areas like Shibuya), **Post-processing / Bloom** (toggle off for lighter GPU load), **Touch controls** (show, size, opacity, L3/R3 buttons, and custom layout editor), **Touch stick & camera sensitivity** (50% to 250%), **Physical gamepad layout** (Nintendo vs Xbox/Android A/B and X/Y swap), **Import CPK** (for fan translations / language packs), and **Export logs** (generate and share debug logs directly from the device).

## Requirements

- An arm64 Android phone or tablet with **Android 10 or newer** and **Vulkan 1.1**, 6 GB of RAM or more (8 GB
  recommended).
- Storage: the game file (about 15 GB) plus about 1 GB for the translated shaders and saves.
- Your own dump of **Persona 5 Royal 1.0.0** (US `01005CA01580E000`, EU `01004B10157F2000`, JP `0100B880154FC000`, or Asia `01006BB00C6F0000`) and your console's `prod.keys`.

## How it works

- **Native execution (the loader).** The APK reads `main` and `sdk` from your game file's ExeFS, maps and links them
  as the Switch's loader would, and runs them on the phone's CPU (`runtime/src/nce/`). The few instructions that cannot
  run on Android as they are get patched into small stubs: system calls (`svc`), the thread-pointer registers, and the
  system counter. Calls into Switch system libraries go to the runtime's implementations.
- **The game file, read in place.** The NSP/XCI is opened with your keys (`android/wonder/importer/nxgame.h`) and the
  game's files are decrypted on the fly as the game reads them (`runtime/src/game_image.cpp`).
- **Shaders** are translated once, on the phone, from the game's Maxwell shaders to SPIR-V with
  [Ryujinx](https://github.com/Ryubing/Ryujinx)'s shader translator (MIT), compiled to a native Android library with
  .NET NativeAOT (`libspirvharness.so`). The extraction is `games/p5r/import/`.
- **The runtime** is the Switch runtime of
  [Super Mario Bros. Wonder Recomp](https://github.com/BelmanteGu/SuperMarioWonderRecomp) (SwitchGamesRecomp, MIT,
  by BelmanteGu / Projeto Belmante). It provides the kernel, the services, NVN on Vulkan, audio (AAudio), hardware video
  decoding (MediaCodec) and touch controls. This port adds Persona 5 Royal's needs and the native loader.

The project started as a static recompilation (the game's code translated to C++), the upstream project's approach.
That build is still there for debugging on Windows (`games/p5r/tools/build_pc.cmd`), but it needs your own
recompiled game code, so it is private by nature. The Android APK is the native build (`NX_NCE`), which holds no game
code and can be shared. `games/p5r/tools/prepare_data.ps1` still prepares a data folder on a PC, for that build or
for testing.

## Reporting problems

Open an issue with your phone's model, SoC/GPU, Android version and RAM, what you did and what happened, and the log:
```
adb logcat -s p5r:V > p5r-log.txt
```
(run it before starting the game). Never attach game files, keys, or screenshots of copyrighted content beyond what
the report needs.

## Credits and license

- Original base fork: [p5r-android](https://github.com/Brandon04Gonzalez/p5r-android) by Brandon04Gonzalez, MIT.
- Runtime: [SwitchGamesRecomp / Super Mario Bros. Wonder Recomp](https://github.com/BelmanteGu/SuperMarioWonderRecomp)
  by BelmanteGu (Projeto Belmante), MIT.
- On-demand runtime shader translation, aligned AES-CTR read optimization, and Android event-loop sleep: adapted from [nxdevxz/p4g-android](https://github.com/nxdevxz/p4g-android), MIT.
- Shader translation: Ryujinx's shader translator (Ryubing), MIT, built into the APK as a native library.
- The native-execution idea is the one Switch emulators call NCE; this implementation is written for this runtime.
- Like the upstream project, this port was written with a lot of AI assistance (Anthropic's Claude), directed and
  tested by a human.

MIT License, see [LICENSE](LICENSE).
