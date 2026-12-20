# PlayerDoll26

Standalone Fake Player ("Doll") plugin for **Paper, Purpur, Spigot, and Folia** — featuring **1 single universal JAR per Java line**, automatic version/mapping/platform detection, and optional **SkinsRestorer** integration with an in-game **4-tab Skin Picker GUI**.

<p>
  <a href="https://modrinth.com/plugin/playerdoll26"><img src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/modrinth_vector.svg" height="56" alt="Available on Modrinth"></a>
  <a href="https://github.com/gago-git/PlayerDoll26/releases"><img src=".github/assets/badge-releases.png" height="56" alt="Download Releases"></a>
  <a href="https://github.com/gago-git/PlayerDoll26/wiki"><img src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/documentation/ghpages_vector.svg" height="56" alt="Documentation Wiki"></a>
</p>

<p>
  <img src=".github/assets/badge-paper.png" height="48" alt="Available for Paper">
  <img src=".github/assets/badge-purpur.png" height="48" alt="Available for Purpur">
  <img src=".github/assets/badge-spigot.png" height="48" alt="Available for Spigot">
  <img src=".github/assets/badge-folia.png" height="48" alt="Available for Folia">
</p>

---

## Release Lines & Source Branches

This repository keeps `main` clean as an overview hub, while source code is organized into two dedicated release branches:

| Release Line | Minecraft Versions | Java | Universal JAR | Source Branch | Platforms |
| --- | --- | :---: | --- | --- | --- |
| **`v3.1.0`** | **`1.21.0` – `1.21.11`** | **Java 21+** | `PlayerDoll-3.1.0.jar` | [`v3.1.x`](https://github.com/gago-git/PlayerDoll26/tree/v3.1.x) | Paper, Purpur, Spigot, Folia |
| **`v4.0.0`** | **`26.1` – `26.4.1`** | **Java 25+** | `PlayerDoll-4.0.0.jar` | [`v4.0.x`](https://github.com/gago-git/PlayerDoll26/tree/v4.0.x) | Paper, Purpur, Spigot, Folia *(unobfuscated)* |

> **Built-in languages**: English (`default`) and Brazilian Portuguese (`pt_BR` / `pt-br`).
> **Changelogs**: [v3.1.x](https://github.com/gago-git/PlayerDoll26/blob/v3.1.x/CHANGELOG.md) | [v4.0.x](https://github.com/gago-git/PlayerDoll26/blob/v4.0.x/CHANGELOG.md)

---

## Quick Installation (1 Single Universal JAR — 100% Automatic)

You do **not** need to choose a server platform, download separate addon JARs, or configure Mojang/Spigot mappings manually:

1. Download **`PlayerDoll-3.1.0.jar`** (for Minecraft `1.21.0`–`1.21.11`, Java 21+) or **`PlayerDoll-4.0.0.jar`** (for Minecraft `26.1`–`26.4.1`, Java 25+) from [Releases](https://github.com/gago-git/PlayerDoll26/releases) or [Modrinth](https://modrinth.com/plugin/playerdoll26).
2. Drop the `.jar` into your server's `plugins/` folder and start the server.
3. On startup, PlayerDoll automatically detects your Minecraft version, runtime mapping, and server platform (`Paper`, `Purpur`, `Spigot`, or `Folia`), extracts **only** the 2–3 matching addons into `plugins/PlayerDoll/addon/`, and caches the state for clean subsequent restarts.

---

## Key Features

- **1 Universal JAR per Java Line**: works out-of-the-box on Paper, Purpur, Spigot, and Folia with automatic selective addon extraction and clean cached startup.
- **Optional SkinsRestorer v15 Integration & 4-Tab Skin Picker GUI (`/doll skin <doll>`)**:
  - Browse SkinsRestorer's built-in Gallery (~93 skins), Server Custom & Favourite skins (File & MySQL), customizable Server Catalog (`skins.yml`), and Online Players — plus one-click *Use My Skin*, *Type Name/URL*, and *Reset Skin*.
  - Instant live skin updates on online Dolls via SkinsRestorer `SkinApplier`, with automatic in-place Soft Respawn fallback when SkinsRestorer is absent or on Folia.
- **Technical & AFK Automation**: keep chunks loaded with random ticks, run AFK mob farms, attack, use items, mine, place blocks, and collect XP/items.
- **In-Game Management & Security**: Brigadier commands (`/doll` and `/dollmanage`), GUI (`Shift + Right-Click` with empty hand), per-doll sharing (`/doll set`, `/doll gset`, `/doll pset`), live config reload (`/doll misc reload config`), anti-dupe inventory protections, zero Netty leaks, and Folia-safe scheduling.

---

## Basic Commands

- `/doll create <name> [skin | extern <playerName>]` — create a Doll
- `/doll spawn <name>` / `/doll despawn <name>` — spawn or disconnect a Doll
- `/doll skin <name> [skinName | url | self | reset]` — open Skin Picker GUI or set/reset Doll skin
- `/doll menu <name>` — open Doll control GUI *(or `Shift + Right-Click` with empty hand)*
- `/doll remove <name>` — permanently delete a Doll (online or offline)
- `/doll set <name>` / `/doll gset <name>` / `/doll pset <name> <player>` — configure flags and permissions
- `/doll misc reload config` — reload configs and language files live

For full documentation, see the **[English Wiki](https://github.com/gago-git/PlayerDoll26/wiki)** or **[Wiki em Português](https://github.com/gago-git/PlayerDoll26/wiki/PT-BR-Home)**.

---

## Fork Attribution & Disclaimer

- **Primary inspiration**: Fake player system from [Carpet Mod](https://github.com/gnembon/fabric-carpet)
- **Original project (deprecated)**: https://github.com/sjavi4/PlayerDoll
- **Original author**: `sjavi4`
- **Fork maintainer**: `gago-git`

**Disclaimer**: This plugin relies heavily on NMS internals. Small changes by Mojang or server jar providers may affect compatibility. Always test on a staging server before deploying to production.
