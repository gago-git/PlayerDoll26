# PlayerDoll (PlayerDoll26)
Standalone Fake Player Plugin for **Paper, Purpur, Spigot, and Folia** (`1.21.0`–`1.21.11`) `[Java 21+]`

[Modrinth](https://modrinth.com/plugin/playerdoll)

Documentation Wiki: **[English Wiki](./docs/en/Home.md)** | **[Wiki em Português](./docs/pt-BR/Home.md)** | [CHANGELOG.md](./CHANGELOG.md)

## Fork Notice

This repository is a maintained fork of the original project:

- Original project: https://github.com/sjavi4/PlayerDoll
- Original author: `sjavi4`
- Fork maintainer: `gago-git`

Attribution and publication notes are available in:

- `NOTICE.md` / `NOTICE.en.md`
- `CREDITS.md` / `CREDITS.en.md`

## Supported Versions (Unified `1.21.x` Line)

- **Minecraft**: **1.21.0 through 1.21.11** (`1.21`, `1.21.1`, `1.21.2`, `1.21.3`, `1.21.4`, `1.21.5`, `1.21.6`, `1.21.7`, `1.21.8`, `1.21.9`, `1.21.10`, `1.21.11`)
- **Platforms**: Paper, Purpur, Spigot, and Folia
- **Java**: **Java 21+**
- **Current version**: **3.1.0** *(for Minecraft `26.1`–`26.4.1` on Java 25+, see the `v4.0.0` release line)*

### Active NMS modules (`1.21.0`–`1.21.11`)

- `Addon-Doll-v1_21_0-1_21_1` (`1.21`, `1.21.1`) + `Addon-Wrapper-1_20_2-1_21_1`
- `Addon-Doll-v1_21_2-1_21_3` (`1.21.2`, `1.21.3`) + `Addon-Wrapper-1_21_2-1_21_4`
- `Addon-Doll-v1_21_4` (`1.21.4`) + `Addon-Wrapper-1_21_2-1_21_4`
- `Addon-Doll-v1_21_5` (`1.21.5`) + `Addon-Wrapper-1_21_5`
- `Addon-Doll-v1_21_6A` (`1.21.6`) + `Addon-Wrapper-1_21_6`
- `Addon-Doll-v1_21_7-1_21_8` (`1.21.7`, `1.21.8`) + `Addon-Wrapper-1_21_7_1_21_8`
- `Addon-Doll-v1_21_9` (`1.21.9`) + `Addon-Wrapper-1_21_9`
- `Addon-Doll-v1_21_10` (`1.21.10`) + `Addon-Wrapper-1_21_10`
- `Addon-Doll-v1_21_11` (`1.21.11`) + `Addon-Wrapper-1_21_11`
- `Addon-Folia` (bundled automatically in the Folia JAR)

## Key New Features in `v3.1.0`

- **Optional SkinsRestorer v15 Integration**: seamlessly hooks into SkinsRestorer (`softdepend`, zero hard dependency) for live skin updates without disconnecting Dolls, with automatic Soft Respawn fallback when SkinsRestorer is absent or on Folia.
- **Interactive 4-Tab Skin Picker GUI (`/doll skin <doll>`)**: browse SkinsRestorer's built-in Gallery (~93 skins), Custom & Favourite SkinsRestorer skins, the customizable Server Catalog (`skins.yml`), and Online Players — plus quick buttons for *Use My Skin*, *Type Name/URL*, and *Reset Skin*.
- **Full 2nd-Layer Skin Rendering (`0x7F`)**: fixes missing outer skin layers and black limbs across all `1.21.0`–`1.21.11` versions.
- **Single Universal JAR (`PlayerDoll-3.1.0.jar`)**: one single file works automatically on **Paper, Purpur, Spigot, and Folia** (`1.21.0`–`1.21.11`), extracting **only** the 2–3 matching addons for your exact server version, mapping, and platform, and booting in a single clean `Ready` line on subsequent restarts.

## Disclaimer

**This plugin relies heavily on NMS. Small changes made by Mojang or server jar providers can break compatibility. Always test on a staging server before deploying to production.**

## How to Use

### Quick Installation (1 Single Universal JAR — 100% Automatic)

No manual addon downloads, platform selection, or mapping setup are required — `v3.1.0` ships as **one single universal JAR** for Paper, Purpur, Spigot, and Folia (`1.21.0`–`1.21.11`):

1. Download **`PlayerDoll-3.1.0.jar`** and drop it into your server's `plugins/` folder.
2. Start the server. On startup, PlayerDoll automatically:
   - Detects your Minecraft version (`1.21.0`–`1.21.11`), runtime mapping (`mojang` vs `spigot`), and platform (`Paper`/`Purpur`/`Spigot`/`Folia`);
   - Extracts **only** the 2 matching addons (or 3 on Folia, including `Addon-Folia.jar`) into `plugins/PlayerDoll/addon/` (cleaning obsolete bundled files on upgrades or server migrations);
   - Caches the detected state so future restarts boot cleanly in a single log line.

### Upgrading from older versions

1. Replace the old `PlayerDoll-*.jar` in `plugins/` with the new unified JAR (bundled addons are refreshed automatically on startup).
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
   - Change doll skin (GUI or direct): `/doll skin <name> [skinName | url | self | reset]`
   - Despawn a doll: `/doll despawn <name>`
   - Permanently delete a doll: `/doll remove <name>` *(works online or offline)*
   - Configure doll flags: `/doll set <name>` (doll settings), `/doll gset <name>` (all players), `/doll pset <name> <player>` (per-player override)
   - Reload configs: `/doll misc reload config`

## Build (JDK 21+)

This repository includes the Apache Maven Wrapper (`mvnw` / `mvnw.cmd`):

```powershell
.\mvnw.cmd clean package -DskipTests
```

The universal release JAR is generated at `Output_Addons/PlayerDoll-3.1.0.jar`.
