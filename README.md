# Risky Tweaks

An addon for [PvP Tweaks](https://github.com/viper-trick/pvp-tweaks), for features that some servers may not allow.

> ⚠️ **Check the server's rules first.** Using these features where they are not allowed can get you banned.

**This project has just started.** It has a settings page, but no features yet.

## Install

1. Install PvP Tweaks 1.9.8 or newer (**not released yet**).
2. Put Risky Tweaks in the same `mods` folder.
3. In the game, open the PvP Tweaks menu, go to **Addons → Risky Tweaks**, and turn on **Enable Risky Tweaks**.

Everything is off until you turn it on.

## Build

You need JDK 25 and a PvP Tweaks jar for Minecraft 26.3:

```sh
./gradlew build -Ppvptweaks_jar=/path/to/pvp-tweaks-1.9.8-mc26.3.jar
```

The jar ends up in `build/libs/`.

## License

[GPL v3](LICENSE.md) © 2026 viper-trick
