# Configuration Files

> **Language**: English | [Português (Brasil)](../pt-BR/Configs.md)

All configuration files live in `plugins/PlayerDoll/` and can be reloaded live with `/doll misc reload config` (requires `playerdoll.command.reload`).

---

## 1. `config.yml` (Basic Config)

```yaml
version: 34

# Force a specific server branch if auto-detection fails.
# Leave empty for automatic detection, or set: 'Spigot', 'PaperSeries', or 'Folia'.
server-mod: ''

# Language file loaded from plugins/PlayerDoll/language/<value>.yml
# Built-in values: 'default' (English), 'pt_BR' / 'pt-br' (Portuguese - Brazil)
plugin-language: default

# Check for plugin updates on startup
check-update: true

# Prefix character added before every spawned Doll's username (0 or 1 character).
# Avoid characters that conflict with vanilla selectors or other plugins.
doll-identifier: '-'

# Reserved Doll names (lowercase) that players cannot create
preserved-doll-name:
  - ''

# Dynamically increase max player slots while Dolls are online so real player capacity is unchanged
adjustable-max-player: true

# Maximum number of simultaneously online Dolls on the server
# -1 = unlimited | 0 = none allowed | N > 0 = max N online Dolls
server-max-doll-spawn: -1

# Broadcast messages for Doll lifecycle events
broadcast-doll-death: true
broadcast-doll-join: false
broadcast-doll-disconnect: false

# Include online Dolls in server list ping player count
display-doll-when-ping: false

# Allow OPs to see Dolls marked with the 'hidden' personal flag
op-can-see-hidden-doll: true

# Extra Bukkit permission nodes granted to every spawned Doll
doll-permission:
  - ''

# Custom Bukkit Metadata keys attached to every spawned Doll (useful for integration with other plugins)
doll-metadata:
  - ''

# Delay in ticks between each chat/command line in chat-when-join
chat-when-join-interval: 10

# Messages or commands (prefix with '/') sent by a Doll upon joining
# Placeholders: %name% (Doll name), %uuid% (Doll UUID)
chat-when-join:
  - ''

# Allow real players to be wrapped as ExtendPlayer so they can run doll actions on themselves ('_')
# Converted players are kicked cleanly on server shutdown/reload
convert-player: false
broadcast-convert-shutdown: true

# Force Doll loopback connections to use a custom IP/Port instead of the server's bound IP/Port
# (Blank / 0.0.0.0 / :: automatically normalizes to 127.0.0.1)
force-proxy-ip: false
proxy-ip: 127.0.0.1
proxy-port: 25565

# Delay in seconds between auto-spawning each Doll marked with 'join_at_start'
auto-join-delay: 1

# Optional SkinsRestorer v15 integration
skinsrestorer-integration: true

# Include SkinsRestorer .playerskin cache files inside the Custom & Favourites tab
skinsrestorer-include-player-cache: false

# How skins are applied to already-online Dolls:
# AUTO = instant live update via SkinsRestorer SkinApplier (falls back to Soft Respawn when absent or on Folia)
# SKINSRESTORER = live SkinsRestorer SkinApplier only
# RESPAWN = always perform in-place Soft Respawn
skin-live-apply-mode: AUTO
```

---

## 2. `flag.yml` (GUI Icons)

Controls the Bukkit `Material` icon displayed for each flag in `/doll set`, `/doll gset`, and `/doll pset` GUIs:

```yaml
version: 34

Global-Flag:
  glow: GLOW_INK_SAC
  gravity: GRAVEL
  hostility: TARGET
  hide_from_list: TINTED_GLASS
  invulnerable: TOTEM_OF_UNDYING
  join_at_start: RECOVERY_COMPASS
  large_step_size: STONE_STAIRS
  phantom: PHANTOM_MEMBRANE
  pickable: HOPPER
  pushable: ARMOR_STAND
  real_player_tick_update: FISHING_ROD
  real_player_tick_action: CARROT_ON_A_STICK

Personal-Flag:
  admin: WOODEN_PICKAXE
  attack: WOODEN_SWORD
  despawn: CRYING_OBSIDIAN
  dismount: MINECART
  drop: DROPPER
  echest: ENDER_EYE
  exp: EXPERIENCE_BOTTLE
  gset: CRAFTING_TABLE
  hidden: SPECTRAL_ARROW
  inv: CHEST_MINECART
  jump: RABBIT_FOOT
  look: SPYGLASS
  lookat: OBSERVER
  menu: BARREL
  mount: MINECART
  move: POWERED_RAIL
  pset: FURNACE
  set: LECTERN
  skin: ARMOR_STAND
  slot: HOPPER
  sneak: MAGMA_BLOCK
  spawn: RED_BED
  sprint: ICE
  stop: BLAZE_POWDER
  swap: DAYLIGHT_DETECTOR
  tp: ENDER_PEARL
  turn: IRON_TRAPDOOR
  unsneak: MAGMA_BLOCK
  unsprint: ICE
  use: OAK_BUTTON
```

---

## 3. `perm.yml` (Group Limits & Prefixes)

Assign per-group creation limits and display prefixes/suffixes using your permission plugin (e.g., LuckPerms):

```yaml
version: 34

# Set to true to enforce max-doll-create limits and prefixes/suffixes below
enable: false

playerdoll:
  perm:
    max-doll-create: # Grant: playerdoll.perm.max-doll-create.<group>
      default: 1
      # vip: 3
      # staff: 10
    doll-prefix:     # Grant: playerdoll.perm.doll-prefix.<group>
      default: '[BOT]'
    doll-suffix:     # Grant: playerdoll.perm.doll-suffix.<group>
      default: ''
```

> **Note (`v3.0.1+`)**: When a player has multiple `playerdoll.perm.max-doll-create.<group>` permissions, PlayerDoll automatically applies the **highest numeric limit** (`Math.max`), regardless of group ordering in `perm.yml`.

---

## 4. `skins.yml` (Server Skin Catalog — `v3.1.0+`)

Defines curated skins displayed in the **Server Catalog** tab of `/doll skin <doll>`. Entries support player usernames, custom SkinsRestorer skin names, direct image URLs (with SkinsRestorer), or raw Base64 `value` + `signature` textures:

```yaml
version: 34

skins:
  steve:
    display-name: '&fSteve'
    skin: 'MHF_Steve'
  # custom_knight:
  #   display-name: '&bRoyal Knight'
  #   skin: 'https://example.com/knight.png'
  #   variant: 'CLASSIC' # or 'SLIM'
```
