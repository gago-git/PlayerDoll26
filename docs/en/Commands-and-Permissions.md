# Commands & Permissions

> **Language**: English | [Português (Brasil)](../pt-BR/Commands-and-Permissions.md)

PlayerDoll uses **two layered access systems**:
1. **Command Permissions** — Bukkit permission nodes controlling which `/doll` subcommands a player can see and execute.
2. **Doll Access** — Per-doll authorization granted by being the **Doll owner**, via **`/doll gset`** (all players) or **`/doll pset`** (specific player override), or bypassed with **`/dollmanage`** (OP by default).

---

## Base & Administrative Permissions

| Permission | Description | Default |
| --- | --- | --- |
| `playerdoll.doll` | Access to `/doll` and `/playerdoll:doll` | Everyone (`true`) |
| `playerdoll.dollmanage` | Access to `/dollmanage` and `/playerdoll:dollmanage` (bypasses owner/flag checks) | OP |
| `playerdoll.command.reload` | Access to `/doll misc reload config` | OP |
| `playerdoll.argument.create.skin` | Standalone permission to specify a skin in `/doll create` *(not included in wildcards)* | OP |
| `playerdoll.skin.url` | Standalone permission to apply custom skin URLs (`https://...`) via `/doll skin` *(requires SkinsRestorer)* | OP |

### Wildcards

| Permission | Description |
| --- | --- |
| `playerdoll.command.*` | Grants all `/doll` command permissions (except standalone `playerdoll.argument.create.skin` and `playerdoll.command.reload`) |
| `playerdoll.globalflag.*` | Grants permission to toggle all Global Flags (`/doll set`) |
| `playerdoll.personalflag.*` | Grants permission to toggle all Personal Flags (`/doll gset` / `/doll pset`) |

---

## Commands Reference (Brigadier)

> Commands are registered natively in Brigadier with dynamic tab-completion and hover tooltips. Players without permission will not see restricted branches.

| Command & Syntax | Required Permission | Description & Notes |
| --- | --- | --- |
| `/doll create <name>` | `playerdoll.command.create` | Creates a new Doll with default skin (max 15 chars, `[A-Za-z0-9_]`) |
| `/doll create <name> <player>` | `playerdoll.command.create` + `playerdoll.argument.create.skin` | Creates a Doll copying an online/known player's skin profile |
| `/doll create <name> extern <skinName>` | `playerdoll.command.create` + `playerdoll.argument.create.skin` | Creates a Doll fetching an external Mojang skin **asynchronously** (5s timeout) |
| `/doll spawn <name>` | `playerdoll.command.spawn` | Spawns an existing Doll at your location (respects `server-max-doll-spawn` and auto-whitelists if whitelist is enabled) |
| `/doll despawn <doll>` | `playerdoll.command.despawn` | Disconnects an online Doll and saves its location & config |
| `/doll remove <name>` | `playerdoll.command.remove` | Permanently deletes a Doll (works online or offline). Online Dolls disconnect cleanly **without killing/dropping items** and delete `.yml`, `.dat`, and `.dat_old` |
| `/doll give <name> <player>` | `playerdoll.command.give` | Transfers ownership of an **offline** Doll to another online player |
| `/doll tp <doll> [center]` | `playerdoll.command.tp` | Teleports the Doll to you; add `center` to snap cleanly to block center (`x.5, z.5`) |
| `/doll info [doll]` | `playerdoll.command.info` | Lists online Dolls or shows details (affected by `hide_from_list`) |
| `/doll menu <doll>` | `playerdoll.command.menu` | Opens the Doll control & information GUI (shortcut: Sneak + Right-Click with empty hand; includes the **Skin** button at slot 5) |
| `/doll skin <doll> [skinName \| url \| self \| reset]` | `playerdoll.command.skin` *(+ `playerdoll.skin.url` for URLs)* | Opens the 4-tab **Skin Picker GUI** (SkinsRestorer Gallery, Custom & Favourites, Server Catalog `skins.yml`, Online Players) or applies/resets a Doll's skin directly |
| `/doll inv <doll>` | `playerdoll.command.inv` | Opens the Doll Backpack GUI (snapshot with vanilla shortcuts + top-right button for real inventory) |
| `/doll echest <doll>` | `playerdoll.command.echest` | Opens the Doll's Ender Chest directly |
| `/doll exp <doll> [all \| <levels>] [asOrb]` | `playerdoll.command.exp` | Transfers XP from the Doll (default: `1` level; add `asOrb` to spawn XP orbs) |
| `/doll set <doll> [flag <bool>]` | `playerdoll.command.set` | Opens Doll global settings GUI or toggles a Global Flag via command |
| `/doll gset <doll> [flag <bool>]` | `playerdoll.command.gset` | Sets default per-doll permissions for **all players** (overridden by `pset`) |
| `/doll pset <doll> <player> [flag <bool>]` | `playerdoll.command.pset` | Sets per-doll permission overrides for a **specific player** |
| `/doll attack <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.attack` | Left-click attack/mine along line of sight |
| `/doll use <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.use` | Right-click interact/use/place along line of sight |
| `/doll jump <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.jump` | Makes the Doll jump *(not supported on converted players)* |
| `/doll look <doll> <north\|south\|east\|west\|up\|down\|at <x y z>\|<yaw pitch>>` | `playerdoll.command.look` | Sets the Doll's exact head orientation |
| `/doll lookAt <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.look` | Continuously tracks the entity under your crosshair *(note: checks `playerdoll.command.look` in code)* |
| `/doll turn <doll> <left\|right\|back\|<yaw pitch>>` | `playerdoll.command.turn` | Rotates the Doll's head relative to current facing |
| `/doll move <doll> [forward\|backward\|left\|right]` | `playerdoll.command.move` | Moves the Doll in a direction (omit direction to stop movement) |
| `/doll sneak <doll>` / `/doll unSneak <doll>` | `playerdoll.command.sneak` | Toggles sneaking on/off |
| `/doll sprint <doll>` / `/doll unSprint <doll>` | `playerdoll.command.sprint` | Toggles sprinting on/off |
| `/doll slot <doll> <1..9>` | `playerdoll.command.slot` | Selects the Doll's active hotbar slot |
| `/doll swapHands <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.swap` | Swaps main hand and off-hand items |
| `/doll drop <doll> [once \| continuous \| interval <ticks> \| all \| mainhand \| offhand \| helmet \| chestplate \| leggings \| boots]` | `playerdoll.command.drop` | Drops a single item (or specific armor/hand slot) |
| `/doll dropStack <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.drop` | Drops a full item stack |
| `/doll mount <doll>` | `playerdoll.command.mount` | Mounts the nearest rideable entity (boat, minecart, horse, etc.) |
| `/doll dismount <doll>` | `playerdoll.command.mount` | Dismounts from current vehicle *(note: checks `playerdoll.command.mount` in code)* |
| `/doll stop <doll>` | `playerdoll.command.stop` | Stops all active actions and movement |
| `/doll misc version` | `playerdoll.doll` | Displays the running PlayerDoll version |
| `/doll misc reload config` | `playerdoll.command.reload` | Reloads `config.yml`, `flag.yml`, `perm.yml`, `skins.yml`, and language files live |

---

## Global Flag Permissions (`/doll set`)

| Permission | Description |
| --- | --- |
| `playerdoll.globalflag.glow` | Toggle glowing outline effect |
| `playerdoll.globalflag.gravity` | Toggle gravity |
| `playerdoll.globalflag.hostility` | Whether hostile mobs can target the Doll |
| `playerdoll.globalflag.hide_from_list` | Hide Doll from `/doll info` listings |
| `playerdoll.globalflag.invulnerable` | Ignore damage |
| `playerdoll.globalflag.join_at_start` | Automatically spawn the Doll on server startup |
| `playerdoll.globalflag.large_step_size` | Step up `1.0` block (instead of default `0.6`) |
| `playerdoll.globalflag.phantom` | Reset phantom insomnia timer (`TIME_SINCE_REST`) automatically |
| `playerdoll.globalflag.pickable` | Allow Doll to pick up nearby items and XP orbs |
| `playerdoll.globalflag.pushable` | Allow entities to push/collide with the Doll |
| `playerdoll.globalflag.real_player_tick_update` | Run tick updates like a real player |
| `playerdoll.globalflag.real_player_tick_action` | Schedule action pack ticks like a real player |

## Personal Flag Permissions (`/doll gset` & `/doll pset`)

All personal flags follow the pattern `playerdoll.personalflag.<flag>`:
- `admin` (full per-doll management access), `hidden` (vanish doll from non-OP players),
- `attack`, `despawn`, `dismount`, `drop`, `echest`, `exp`, `gset`, `inv`, `jump`, `look`, `lookat`, `menu`, `mount`, `move`, `pset`, `set`, `skin`, `slot`, `sneak`, `spawn`, `sprint`, `stop`, `swap`, `tp`, `turn`, `unsneak`, `unsprint`, `use`.

---

## Tab-Completion Hover Tooltips

When selecting a Doll target in chat, Brigadier displays live contextual hover text:

| Subcommands | Hover Tooltip Displayed |
| --- | --- |
| `spawn`, `give`, `remove` | Owner name |
| `tp`, `despawn` | Doll coordinates (`X, Y, Z`) |
| `look`, `turn` | Current facing direction |
| `slot` | Active hotbar slot (`1–9`) |
| `exp` | Current XP level |
| `mount`, `dismount` | Whether currently riding a vehicle |
| `sneak`, `unSneak` | Whether currently sneaking |
| `sprint`, `unSprint` | Whether currently sprinting |
| `set`, `gset` | Enabled flags summary |
| `pset` | Players with personal overrides |
| Action commands (`attack`, `use`, `drop`, etc.) | Items held in main hand / off-hand |
