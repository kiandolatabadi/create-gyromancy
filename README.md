![Create: Gyromancy](docs/banner.jpg)

**Rotation is magic.** Draw a circle to cast a spell, or spin a wheel and let your machines cast it for you.

Create: Gyromancy is an addon for [Create](https://modrinth.com/mod/create) on Minecraft 1.21.1 (NeoForge). It adds a magic system built from 62 glyphs, hidden currents that run through the world, metal flowers that turn them into rotation, and a boss above the clouds. English and French.

### [Read the full page, with every spell, block and recipe](https://kiandolatabadi.github.io/create-gyromancy/)
### [Download the mod, the modpack and the map](https://github.com/kiandolatabadi/create-gyromancy/releases/latest)

| | |
|---|---|
| ![Zenith: lightning from the sky](docs/n-zenith.jpg) | ![Skyfall, one of the 13 Legends](docs/n-skyfall.jpg) |
| ![Firewave](docs/n-burst.jpg) | ![Dome](docs/n-dome.jpg) |

## Write spells like sentences

First where, then what. *Touch, Flame* burns what you look at. *Touch, Bolt, Flame* throws it. *Touch, Area, Area, Stronger, Storm* calls lightning onto the hill you are looking at.

You trace glyphs in the air above a singing stand, then cast by drawing a circle with the mouse. A projectile can take an effect into itself: 18 infused spells, from the Hookshot to the Saw Ring. Triggers carry one spell inside another, and Pair and Trio do two or three things at once.

![A bolt bursts into a ring of fire](docs/blast.gif)

## Earn the Legends

Thirteen spells that change the day: call a meteor, ride a dragon, stop time, open the great wheel above the clouds. Each one asks for a feat first, then for three words you have to guess. The grimoire helps with riddles.

| | |
|---|---|
| ![Tempest](docs/n-tempest.jpg) | ![The Great Wheel](docs/n-greatwheel.jpg) |
| ![The crater of Skyfall](docs/n-crater.jpg) | ![Black Hole](docs/n-blackhole.jpg) |

## Find the hidden currents

Wind, Tide, Deep, Sky, Ember and Void run through the world. Only a current lens shows them. Pylons bend them to your base and braid them together: 15 blends, and Unison when all six meet.

| | | |
|---|---|---|
| ![Wind](docs/n-wind.jpg) | ![Ember](docs/n-ember.jpg) | ![Void](docs/n-void.jpg) |

## Grow blooms

A bloom is a metal flower that sleeps until a current passes, then opens, turns to the line and gives you rotation. Put a colored amethyst in its heart and it drinks only that current.

![A bloom wakes up](docs/wake.gif)

![Six blooms on one braid](docs/n-six.jpg)

## Let machines cast

Set runes on a wheel, spin it, and a rune reader casts one spell per turn. Seal a spell in a crystal and it comes alive. Put a spell helm on a ship, and everyone aboard gets its magic.

![A spell wheel over its field](docs/n-wheel.jpg)

## Face the Keeper

![The Keeper](docs/n-keeper-0.jpg)

## Install

| You want | Do this |
|---|---|
| Only the mod | Put [Create 6.0.10](https://modrinth.com/mod/create) and `gyromancy-1.3.0.jar` in the `mods` folder of a NeoForge 1.21.1 game |
| The modpack | Import the `.mrpack` in Prism Launcher. It downloads its 62 other mods by itself (Create, Aeronautics, Terralith, FTB Quests and more), and holds the quests and the map |
| Only the map | Unzip it into the `saves` folder of a game that has both mods. Its signs are in French |

JEI is optional. The mod has been played in singleplayer; it has not been tested on a server yet. To share discoveries between players, set `share_discoveries` in `config/gyromancy-common.toml` on the server.

## Build it yourself

You need Java 21.

```
./gradlew build                 # the jar lands in build/libs
./gradlew runClient             # the game, with Create and the mod
./gradlew runGameTestServer     # the automatic tests, inside the real game
```

Textures, models, texts, Ponder scenes and sounds are drawn by the scripts in `tools`. `python3 tools/make_assets.py` makes them again (it needs ffmpeg for the sounds).

| Folder | What is in it |
|---|---|
| `src/main/java` | The mod |
| `src/dev/java` | Tests, the presentation map, and the pictures of the page. Not in the jar |
| `src/main/resources` | What the scripts made |
| `tools` | The scripts |
| `docs` | The page |
| `curseforge` | The same page, ready for CurseForge |

## License

All rights reserved, see [LICENSE](LICENSE). You may play it, read the code, and make videos about it. For anything else, open an issue and ask.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft, and not made by the Create team.
