# PlayerDoll (PlayerDoll26)
Standalone Fake Player Plugin for **Paper, Purpur, Spigot, and Folia** (`26.1`–`26.4.1`) `[Java 25+]`

[Modrinth](https://modrinth.com/plugin/playerdoll)

Documentation Wiki: **[English Wiki](./docs/en/Home.md)** | **[Wiki em Português](./docs/pt-BR/Home.md)** | [CHANGELOG.md](./CHANGELOG.md)

> **Looking for Minecraft `1.21.0`–`1.21.11` (Java 21)?** Use the **`v3.1.x`** release line (`PlayerDoll-3.1.0.jar`, `release/3.0-1.21.0-1.21.11`). Version **`4.0.0`** is dedicated to **Minecraft `26.1`–`26.4.1`** (**Java 25+**, unobfuscated server jars).

## Fork Notice

This repository is a maintained fork of the original project:

- Original project: https://github.com/sjavi4/PlayerDoll
- Original author: `sjavi4`
- Fork maintainer: `gago-git`

Attribution and publication notes are available in:

- `NOTICE.md` / `NOTICE.en.md`
- `CREDITS.md` / `CREDITS.en.md`

## Supported Versions (`v4.0.0`)

- **Minecraft**: **26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, and 26.4.1**
- **Platforms**: Paper, Purpur, Spigot, and Folia (`26.1.2`, `26.2`, `26.3`)
- **Java**: **Java 25+**
- **Current version**: **4.0.0**

### Active Unobfuscated NMS Modules (`26.1`–`26.4.1`)

- `Addon-Doll-v26_1` (`26.1`, `26.1.1`, `26.1.2` — protocol `775`)
- `Addon-Doll-v26_2` (`26.2` — protocol `776`)
- `Addon-Doll-v26_3` (`26.3` — protocol `777`)
- `Addon-Doll-v26_4` (`26.4` protocol `778`, `26.4.1` protocol `779`)
- `Addon-Wrapper-26` (shared across `26.1`–`26.4.1`)
- `Addon-Folia` (bundled inside the universal JAR and extracted automatically only on Folia)

## Disclaimer

**This plugin relies heavily on NMS. Small changes made by Mojang or server jar providers can break compatibility. Always test on a staging server before deploying to production.**

## How to Use

### Quick Installation (1 Single Universal JAR — Unobfuscated 26.x)

Starting with Minecraft `26.1`, server jars are shipped **unobfuscated** on Paper, Purpur, Spigot, and Folia — `v4.0.0` ships as **one single universal JAR** for all four platforms:

1. Download **`PlayerDoll-4.0.0.jar`** and drop it into your server's `plugins/` folder.
2. Start the server on **Java 25+**. On startup, PlayerDoll automatically:
   - Detects your server version (`26.1`–`26.4.1`, supporting Paper's `<mc>.build.<n>-<channel>` format and Spigot's `-R0.1-SNAPSHOT` format) and platform (`Folia` vs `Paper`/`Purpur`/`Spigot`);
   - Extracts **only** the 2 matching addons (or 3 on Folia, including `Addon-Folia.jar`) into `plugins/PlayerDoll/addon/` (cleaning obsolete bundled files on upgrades or platform migrations);
   - Caches startup state so subsequent restarts boot cleanly in a single `Ready` line.

> **Note for Minecraft `26.3+`:** Mojang changed the default value of `white-list` in `server.properties` to `true`. Make sure your server whitelist configuration matches your setup when spawning dolls.

### Upgrading from `v3.x`

1. Replace any previous `PlayerDoll-*.jar` in `plugins/` with **`PlayerDoll-4.0.0.jar`** (old `1.21.x` bundled addons are cleaned automatically on first startup).
2. Keep your existing `plugins/PlayerDoll/doll/*.yml` files intact.
3. To reload configuration files in-game or from console, use `/doll misc reload config`.

### In-Game Commands

1. Players without permission will not see the corresponding commands/arguments.
2. Main command families:
   - `/doll` or `/playerdoll:doll`
   - `/dollmanage` or `/playerdoll:dollmanage` *(OP by default; bypasses per-doll owner/permission checks)*
3. Basic workflow:
   - Create a doll: `/doll create <name> [skin | extern <playerName>]`
   - Spawn a doll: `/doll spawn <name>`
   - Despawn a doll: `/doll despawn <name>`
   - Change skin / open Skin Picker GUI: `/doll skin <name>` (or `/doll skin <name> <skin|url|self|reset>` — supports optional **SkinsRestorer v15** custom/URL/player skins and server catalog `skins.yml`)
   - Permanently delete a doll: `/doll remove <name>` *(works online or offline, cleaning `world/players/data/*.dat`)*
   - Configure doll flags: `/doll set <name>` (doll settings), `/doll gset <name>` (all players), `/doll pset <name> <player>` (per-player override)
   - Reload configs: `/doll misc reload config`

## Build (JDK 25+)

This repository includes the Apache Maven Wrapper (`mvnw` / `mvnw.cmd`):

```powershell
.\mvnw.cmd clean package -DskipTests
```

Prerequisites: install Spigot `26.1.2`, `26.2`, `26.3`, and `26.4.1` locally into `~/.m2` via Spigot `BuildTools.jar` on JDK 25.

The universal release JAR is generated at `Output_Addons/PlayerDoll-4.0.0.jar`.
