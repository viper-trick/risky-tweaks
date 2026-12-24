# Risky Tweaks

An addon for [PvP Tweaks](https://github.com/viper-trick/pvp-tweaks), for features that some servers may not allow.

> ⚠️ **Check the server's rules first.** Using these features where they are not allowed can get you banned.

## Features

Everything is off until you turn it on.

| Feature | What it does |
|---|---|
| **Crystal Optimizer** | An End Crystal disappears the moment you hit it, without waiting for the server. It comes back if the server did not accept the hit. |
| **Anchor Optimizer** | The same for a charged Respawn Anchor. Does nothing in the Nether, where anchors do not explode. |
| **Totem Counter** | How many totems each opponent used since they last died. |
| **Target HUD** | Health, armor, held items and used totems of the player you hit last. |
| **Dynamic Hitbox** | Shows the hitbox of opponents, in another color when they are close enough to hit. Hitboxes do not get bigger, and you cannot see them through walls. |

You can move and resize both HUDs.

## Install

1. Install [PvP Tweaks](https://modrinth.com/mod/pvptweak) 1.9.8 or newer for Minecraft 26.3, and Fabric API.
2. Put Risky Tweaks in the same `mods` folder.
3. In the game, open the PvP Tweaks menu, go to **Addons → Risky Tweaks**, turn on **Enable Risky Tweaks**, and then the features you want.

## For server owners

A server can turn features off. Send the player a plugin message on the channel `riskytweaks:rules`. Its content is plain UTF-8 text with the features to block, separated by commas:

```
crystal_optimizer,target_hud
```

- The names are `crystal_optimizer`, `anchor_optimizer`, `totem_counter`, `target_hud` and `dynamic_hitbox`.
- `*` blocks everything, including features added later. An empty message allows everything again.
- The last message counts, until the player leaves the server.

On Paper, send it when the player's client registers the channel:

```java
// In onEnable: getServer().getMessenger().registerOutgoingPluginChannel(this, "riskytweaks:rules");
@EventHandler
public void onChannel(PlayerRegisterChannelEvent event) {
    if (event.getChannel().equals("riskytweaks:rules")) {
        event.getPlayer().sendPluginMessage(this, "riskytweaks:rules", "*".getBytes(StandardCharsets.UTF_8));
    }
}
```

## Build

You need JDK 25 and a PvP Tweaks jar for Minecraft 26.3:

```sh
./gradlew build -Ppvptweaks_jar=/path/to/pvp-tweaks-1.9.8-mc26.3.jar
```

The jar ends up in `build/libs/`.

## License

[GPL v3](LICENSE.md) © 2026 viper-trick
