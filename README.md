# Risky Tweaks

An addon for [PvP Tweaks](https://github.com/viper-trick/pvp-tweaks), for features that some servers may not allow.

> ⚠️ **Check the server's rules first.** Using these features where they are not allowed can get you banned.

## Features

Everything is off until you turn it on. Target HUD, Armor Alert, Gapple Alert and Shield Timer only notice opponents you can see: not when they are invisible or behind blocks. Pearl Tracker names the thrower only if you saw them.

| Feature | What it does |
|---|---|
| **Crystal Optimizer** | An End Crystal disappears the moment you hit it, without waiting for the server. It comes back if the server did not accept the hit. |
| **Anchor Optimizer** | The same for a charged Respawn Anchor. Does nothing in the Nether, where anchors do not explode. |
| **Explosion Damage** | How much the crystal or charged anchor you look at would hurt you, and whether it would kill you. Counts your armor, enchantments and cover, but not a raised shield. |
| **Totem Counter** | How many totems each opponent used since they last died. |
| **Target HUD** | Health, armor, held items and used totems of the player you hit last. |
| **Shield Timer** | After an axe disables an opponent's shield: how long until they can block again. An estimate, based on the sound and Minecraft's five seconds. |
| **Armor Alert** | When armor of the player you hit last is about to break, or just broke. |
| **Gapple Alert** | When an opponent near you eats a golden apple, and how soon they finish. |
| **Dynamic Hitbox** | Shows the hitbox of opponents, in another color when they are close enough to hit. Hitboxes do not get bigger, and you cannot see them through walls. |
| **Trajectory** | A line to where your pearl, arrow or trident will land. Not exact, because the game adds a small random spread. |
| **Pearl Tracker** | Where pearls thrown by other players will land, and in how many seconds. |

You can move and resize every HUD.

## Install

Works on Minecraft 1.21.4 to 26.4, with the same file for every version.

1. Install [PvP Tweaks](https://modrinth.com/mod/pvptweak) 1.9.8 or newer for your Minecraft version, and Fabric API.
2. Put Risky Tweaks in the same `mods` folder.
3. In the game, open the PvP Tweaks menu, go to **Addons → Risky Tweaks**, turn on **Enable Risky Tweaks**, and then the features you want.

## For server owners

A server can turn features off. Send the player a plugin message on the channel `riskytweaks:rules`. Its content is plain UTF-8 text with the features to block, separated by commas:

```
crystal_optimizer,target_hud
```

- The names are `crystal_optimizer`, `anchor_optimizer`, `crystal_damage` (Explosion Damage), `totem_counter`, `target_hud`, `shield_timer`, `armor_alert`, `gapple_alert`, `dynamic_hitbox`, `trajectory` and `pearl_tracker`.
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

You need JDK 25:

```sh
./gradlew build
```

The jar for players ends up in `build/libs/`. It holds one jar for each group of Minecraft versions, and Fabric loads the one that fits.

To use your own build of PvP Tweaks instead of the one on Modrinth, add `-Ppvptweaks_jars=/path/to/folder`. The folder needs the jars of all versions, with names like `pvp-tweaks-1.9.9-mc26.3.jar`.

| Folder | What is in it |
|---|---|
| `src/main` | Everything that is the same in all versions: the features themselves |
| `src/1.21.4-10`, `src/26.1`, ... | What changed in Minecraft, for the versions in the name |
| `versions/` | Minecraft and Fabric API versions, and which `src` folders each one uses |
| `src/bundle` | The outer jar |

## License

[MIT](LICENSE.md) © 2026 viper-trick
