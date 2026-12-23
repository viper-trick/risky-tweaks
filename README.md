# Risky Tweaks

An add-on for [PvP Tweaks](https://github.com/viper-trick/pvp-tweaks) with features that were left out of the main mod because some servers may not allow them.

> **Check the rules of a server before you use this there.** You could be kicked or banned. PvP Tweaks itself does not include any of these features.

**Status:** early development. The add-on loads and has its settings page, but has no features yet.

## Using it

Install it together with PvP Tweaks 1.9.8 or newer (Minecraft 1.21.4 to 26.4, Fabric), then open the PvP Tweaks menu and go to **Addons**.

Everything is off until you turn on **Enable Risky Tweaks**.

## Building

Needs JDK 25.

```sh
./gradlew build
```

This downloads PvP Tweaks from Modrinth. To use a local build of it instead:

```sh
./gradlew build -Ppvptweaks_jar=/path/to/pvp-tweaks-1.9.8-mc26.3.jar
```

The jar ends up in `build/libs/`. How add-ons work is explained in the [PvP Tweaks add-on guide](https://github.com/viper-trick/pvp-tweaks/blob/master/docs/ADDONS.md).

## License

[GPL v3](LICENSE.md)
