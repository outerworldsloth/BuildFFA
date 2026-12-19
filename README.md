# BuildFFA

A block-decay free-for-all minigame plugin for Spigot 1.8.8.

Players fight with a kit, place blocks to bridge and defend, and the blocks they
place disappear after a few seconds. Staff can switch into a build mode where
their blocks are permanent, so maps can be edited on a live server. Around that
core sit statistics, a coin economy, kits with a layout editor, a shop,
cosmetics, map rotation with player voting, and timed random events.

- Java 8, Spigot 1.8.8 API, Maven
- PlaceholderAPI is optional; the built-in scoreboard works without it
- Player data is stored in SQLite (bundled with Spigot 1.8, nothing to install)

## Features

**Gameplay**
- Placed blocks decay after a configurable time and turn into a warning block shortly before they vanish
- Infinite block stacks, a height limit and a no-build radius around spawn points
- Spawn protection that ends early when the protected player attacks
- Kill streaks with announced milestones, assists, coin rewards and heal-on-kill
- Void line per arena, no hunger, weather, mob spawns, item drops or container access

**Build mode**
- `/build` toggles a mode where blocks are permanent and the player is not part of the fight
- Separate permissions for yourself and for other players

**Progression and economy**
- Kills, deaths, assists, best streak, blocks placed and coins per player
- Leaderboards for kills, deaths, assists, coins, best streak and K/D, cached and refreshed in the background
- Kits that are free, bought with coins, or unlocked by permission
- Kit editor: rearrange where a kit's items sit in the inventory; the layout is saved per player and kit
- Coin shop with items, short boosts and a heal
- Cosmetics: kill effects and movement trails

**Server features**
- Multiple arenas, rotated on a timer in `RANDOM`, `ORDERED` or `VOTE` mode
- Map vote with clickable chat options and a menu
- Random events: double coins, low gravity, speed frenzy and a bounty hunt
- Per-player sidebar with an animated title, driven by `scoreboard.yml`
- PlaceholderAPI expansion with player, server and leaderboard placeholders
- Rating-based divisions from Newbie through Ruby, with an Elo-style rating change on kills
- Configurable floating top-10 holograms for kills, lifetime rating and best killstreak
- Optional jump-start platform: players wait without a kit and receive it when they fall through the configured release Y level
- Import custom world folders from `plugins/BuildFFA/maps/`

**Staff tooling**
- One `/buildffa` command tree for arenas, maps, events, coins, stats, kits and cosmetics
- The command is invisible to players: without permission it answers like an unknown command
- `/buildffa help` lists only what the sender may run, in pages
- Wrong argument counts print the exact usage; misspelt subcommands, arenas, kits, players and materials get "Did you mean" suggestions
- Typing a near-miss of one of the plugin's commands (for example `/buildff`) shows staff the closest match

## Requirements

- Spigot or Paper 1.8.8
- Java 8 or newer on the server
- To build: JDK 8 or newer and Maven 3.6 or newer

## Building

```
mvn clean package
```

The plugin jar is written to `target/buildffa.jar`. Unit tests run as part of the
build; to run only the tests use `mvn test`.

The repository also contains a GitHub Actions workflow
(`.github/workflows/build.yml`) that runs the same build on every push and
uploads `buildffa.jar` as a build artifact, so a jar can be downloaded without a
local Maven installation.

## Installation

1. Copy `buildffa.jar` into the server's `plugins` folder.
2. Start the server once. The plugin creates its files in `plugins/BuildFFA`.
3. Set up an arena (below), then restart or run `/buildffa reload`.

## Setting up an arena

An arena is a loaded world plus one or more spawn points. Stand in the world and run:

```
/buildffa arena create mapname
/buildffa arena addspawn mapname        (repeat for each spawn point)
/buildffa arena setvoid mapname 40      (players below this Y die)
/buildffa arena setheight mapname 120   (highest Y players may build at)
/buildffa arena setname mapname &aMap Name
/buildffa arena seticon mapname SANDSTONE
```

For custom maps, copy each extracted world folder (it must contain `level.dat`) into
`plugins/BuildFFA/maps/`, then run `/buildffa map import <id> <folder>`. The plugin
copies it into the server world container and loads it. Add spawn points as above.

For the jump-start mode, stand at the centre of the elevated launch platform and run
`/buildffa arena setplatform <id>`, then configure a lower kit-release threshold with
`/buildffa arena setrelease <id> <y>`. Players wait on the platform without gear and
receive their selected kit as they fall below that Y level.

Place each leaderboard hologram by standing at its desired top line and running
`/buildffa hologram set kills`, `rating`, or `killstreak`.

The first arena that becomes playable is activated automatically. Add a second
one and the rotation starts. To edit a map while the server is running, use
`/build`: blocks placed in build mode stay.

## Configuration

| File | Purpose |
|------|---------|
| `config.yml` | Block decay, combat, rewards, rotation, events, sounds |
| `messages.yml` | Every player-facing message and the admin help layout |
| `kits.yml` | Kits: items by slot, armour, effects, price, permission |
| `shop.yml` | Coin shop entries |
| `cosmetics.yml` | Kill effects and trails |
| `events.yml` | Random events and their settings |
| `scoreboard.yml` | Sidebar title frames and lines |
| `holograms.yml` | Locations for floating top-10 displays |
| `arenas.yml` | Written by the plugin; edit through `/buildffa arena` |
| `data.db` | Player data (SQLite) |

Settings missing from a file fall back to built-in defaults, so files from an
older version keep working after an update. `/buildffa reload` re-reads all of them.

## Commands

### Player commands

| Command | Description |
|---------|-------------|
| `/kits` (`/kit`) | Choose or buy a kit. Right click a kit to edit its layout |
| `/kiteditor [kit]` (`/ke`) | Open the layout editor for a kit |
| `/shop` | Spend coins |
| `/cosmetics` | Equip kill effects and trails |
| `/stats [player]` | Show statistics (online players) |
| `/top [stat]` (`/lb`) | Leaderboard: `kills`, `deaths`, `assists`, `coins`, `killstreak`, `rating`, `kdr` |
| `/vote [map]` | Vote while a map vote is running |
| `/build [player]` | Toggle build mode (needs `buildffa.build`) |

### Staff commands

All staff commands live under `/buildffa` (alias `/bffa`) and need `buildffa.admin`.
`/buildffa help [page]` lists them for the sender.

| Command | Description |
|---------|-------------|
| `arena create <id> [world]` | Create an arena |
| `arena delete <id>` | Delete an arena (not the active one) |
| `arena list` / `arena info <id>` | Inspect arenas |
| `arena addspawn <id>` / `arena clearspawns <id>` | Manage spawn points |
| `arena setvoid <id> [y]` / `arena setheight <id> [y]` | Vertical limits |
| `arena setplatform <id>` / `arena setrelease <id> <y>` | Jump-start and kit release height |
| `map import <id> <folder>` | Import a world folder from `plugins/BuildFFA/maps/` |
| `hologram set <kills\|rating\|killstreak>` | Place a floating top-10 hologram at your location |
| `arena setname <id> <name...>` / `arena seticon <id> <material>` | Display name and icon |
| `arena tp <id>` | Teleport to a spawn |
| `map set <arena>` / `map next` | Change map now |
| `map vote` / `map cancelvote` / `map timer <seconds>` | Control the rotation |
| `event list` / `event start <event>` / `event random` / `event stop` | Events |
| `coins give\|take\|set <player> <amount>` | Edit balances |
| `stats set <player> <stat> <value>` / `stats reset <player>` | Edit statistics |
| `kit list` / `kit give\|unlock\|lock <player> <kit>` | Kits |
| `cosmetic list` / `cosmetic unlock\|lock <player> <cosmetic>` | Cosmetics |
| `build [player]` | Toggle build mode |
| `clearblocks` | Remove every temporary block now |
| `save` | Flush player data and refresh the leaderboards |
| `info` | Show plugin status |
| `reload` | Reload all configuration files |

Commands that edit player data need the target to be online.

### Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `buildffa.admin` | op | `/buildffa` and everything below |
| `buildffa.build` | op | Toggle build mode for yourself |
| `buildffa.build.others` | op | Toggle build mode for other players |
| `buildffa.rank.ruby` | false | Ruby Guardian kit also unlocks automatically at 35,000 rating |
| *(custom)* | | A kit or cosmetic can name its own permission in its config |

## Placeholders

Available as `%buildffa_<name>%` in PlaceholderAPI and in `scoreboard.yml`.

| Placeholder | Value |
|-------------|-------|
| `kills`, `deaths`, `assists`, `coins`, `blocks_placed` | Player totals |
| `kills_formatted`, `deaths_formatted`, `coins_formatted` | Same with thousands separators |
| `kdr` | Kill/death ratio |
| `killstreak`, `best_killstreak` | Current and best streak |
| `rating`, `rank` | Lifetime rating and current division |
| `kit` | Selected kit |
| `build_mode`, `build_mode_status` | `true`/`false`, or a coloured ON/OFF |
| `spawn_protected` | `true`/`false` |
| `arena`, `arena_name` | Active arena id and display name |
| `next_map_in`, `next_map_clock` | Time until the map changes, in seconds or `mm:ss` |
| `voting` | Whether a map vote is running |
| `players`, `builders`, `temp_blocks` | Online players, players in build mode, tracked temporary blocks |
| `event`, `event_active`, `event_time_left`, `event_clock`, `next_event_in` | Event state |
| `coin_multiplier` | Current coin multiplier |
| `date` | Current date, `dd/MM/yy` |
| `top_<stat>_<n>_name`, `top_<stat>_<n>_value`, `top_<stat>_<n>` | Leaderboard entry `n` (1 and up); `<stat>` is `kills`, `deaths`, `assists`, `coins`, `killstreak`, `rating` or `kdr` |

## Project layout

```
src/main/java/james/cyflixel/buildffa
  BuildFFAPlugin          wiring and lifecycle only
  arena/                  arenas, spawn points, persistence
  build/                  block decay tracker, build mode
  combat/                 damage tracking, kill and assist handling
  command/                command tree, router, help, "did you mean"
  config/                 typed settings, message access
  cosmetic/ kit/ shop/    catalogues and purchase rules
  data/                   profiles, SQLite repository, leaderboards
  event/                  random events
  game/                   putting a player into the fight
  gui/                    chest menus
  listener/               Bukkit event handlers
  placeholder/            placeholder resolver and PlaceholderAPI bridge
  rotation/               map rotation and voting
  scoreboard/             sidebar
src/main/resources        plugin.yml and the default configuration files
src/test/java             unit tests for the logic that does not need a server
```

## Design notes

- **Threading.** Everything that touches the world runs on the main thread. Player
  profiles are loaded during `AsyncPlayerPreLoginEvent`, and saving works on
  immutable `ProfileRow` snapshots handed to async tasks, so no live profile is
  shared between threads.
- **Block decay.** A single repeating task scans the pending blocks instead of
  scheduling one task per block. Temporary blocks are removed again on shutdown
  and on every map change.
- **PlaceholderAPI.** All placeholders go through one resolver. The only class that
  references PlaceholderAPI directly is loaded after the plugin was detected, so
  the plugin starts normally without it.
- **Commands.** `/buildffa` is a tree of nodes. Help, usage lines, tab completion
  and suggestions are generated from the tree, so adding a command means adding a
  node and nothing else.

## Limitations

- Statistics and data commands work on online players.
- All players share one active arena at a time.
- Targets Spigot 1.8.8; newer versions are not supported.

## License

No license has been chosen yet. Until one is added, all rights are reserved.


## Expanded kit selector and preview

The default `kits.yml` now includes 20 example kits: Starter, Builder, Archer, Tank,
Champion, Knight, Scout, Ruby Guardian, Assassin, Berserker, Miner, Ninja,
Pyromancer, Frost, Demolisher, Medic, Enderman, Fisherman, Gladiator and Phantom.

- `/kits` opens a paginated selector (14 kits per page).
- Left-click selects an unlocked kit or purchases a coin-priced kit.
- Right-click an unlocked kit to open the inventory layout editor.
- Shift-click any kit to inspect its armour, items, price and effects, including locked kits.
- Layout changes are saved per player and per kit; use the reset button in the editor to restore
  the original kit arrangement.
- Edit kit definitions, prices, permissions, armour, items, enchantments and potion effects in
  `plugins/BuildFFA/kits.yml`, then run `/buildffa reload` (or the configured reload command).


## Platform setup (jump-start)

1. Stand at one corner and run `/buildffa pos1`, or get the gold-axe selection wand with `/buildffa wand` and left-click a block.
2. Set the opposite corner with `/buildffa pos2`, or right-click it with the wand.
3. Save the protected cuboid with `/buildffa setplatform <arena-id>`.
4. Set the height at which players receive their kit with `/buildffa arena setrelease <arena-id> <y>`. The release Y must be below the platform.
5. Use `/buildffa arena clearplatform <arena-id>` to remove the region.

The selection and saved platform are admin-only. The selected cuboid is protected from normal block placement and breaking and is persisted in `arenas.yml`.

## Kit editor

Open `/kits`, right-click an unlocked kit to edit its layout, click an item and then the destination slot to move/swap it. Layout changes are saved to the player profile; use the Reset button to restore the kit's default layout. Left-click selects/buys a kit and shift-click previews it.
