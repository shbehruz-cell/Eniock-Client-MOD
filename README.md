# Smooth Menus

Smooth animations for every Minecraft menu (Fabric, Minecraft 26.4).

## Features
- Opening animation for every menu: Slide Up / Down / Left / Right, Zoom In / Out (or None)
- 7 easing curves (Smooth, Snappy, Bouncy, ...) and adjustable duration (50 to 1000 ms)
- Buttons fade in while a menu opens
- The dark in-game menu background fades in instead of popping in
- Smooth (gliding) scrolling in lists: worlds, servers, options, mods, ...
- Can be limited to title-screen menus only (In-Game Menus toggle)
- Small button next to **Minecraft Realms** on the title screen opens the settings
- Mod Menu integration (config button)
- English and Uzbek translations

Settings are saved in `config/smoothmenus.json`.

## Install
1. Install Fabric Loader 0.20.1+ for Minecraft 26.4.
2. Put `smooth-menus-<version>.jar` into `.minecraft/mods`. Fabric API is not required (the needed part is bundled).

## Build
```
./gradlew build
```
Requires JDK 25. The jar is in `build/libs/`.

CI also starts the game under Xvfb and takes screenshots of the animation (`.github/selftest.sh`).

## License
GPL-3.0-or-later
