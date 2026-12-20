# Getting Started & Installation

> **Language**: English | [Português (Brasil)](../pt-BR/Getting-Started.md)

## Supported Versions (`v3.1.0` — Java 21+ Line)

PlayerDoll26 `v3.1.0` requires **Java 21+** and supports the entire **Minecraft `1.21.0` through `1.21.11`** line:

| Minecraft Version | Paper / Purpur | Spigot | Folia | Active NMS Modules |
| --- | :---: | :---: | :---: | --- |
| `1.21` / `1.21.1` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_0-1_21_1` + `Addon-Wrapper-1_20_2-1_21_1` |
| `1.21.2` / `1.21.3` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_2-1_21_3` + `Addon-Wrapper-1_21_2-1_21_4` |
| `1.21.4` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_4` + `Addon-Wrapper-1_21_2-1_21_4` |
| `1.21.5` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_5` + `Addon-Wrapper-1_21_5` |
| `1.21.6` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_6A` + `Addon-Wrapper-1_21_6` |
| `1.21.7` / `1.21.8` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_7-1_21_8` + `Addon-Wrapper-1_21_7_1_21_8` |
| `1.21.9` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_9` + `Addon-Wrapper-1_21_9` |
| `1.21.10` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_10` + `Addon-Wrapper-1_21_10` |
| `1.21.11` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_11` + `Addon-Wrapper-1_21_11` |

> Running **Minecraft `26.1`–`26.4.1`** on **Java 25+**? Use the `v4.0.x` line (`PlayerDoll-4.0.0.jar`). Always test on a staging server before deploying to production.

---

## Quick Installation (1 Single Universal JAR — 100% Automatic)

You do **not** need to pick a platform, download separate addon JARs, or configure Mojang/Spigot mappings manually. **`PlayerDoll-3.1.0.jar`** works automatically on **Paper, Purpur, Spigot, and Folia**:

### Steps
1. Download **`PlayerDoll-3.1.0.jar`** and drop it into your server's `plugins/` folder.
2. *(Optional)* Install **SkinsRestorer v15** for live Doll skin updates, the 93-skin SkinsRestorer Gallery, and custom/URL skins.
3. Start the server. On startup, PlayerDoll automatically:
   - Detects your exact Minecraft version (`1.21.0`–`1.21.11`), runtime mapping (`mojang` vs `spigot`), and platform (`PAPERSERIES`, `SPIGOT`, or `FOLIA`);
   - Extracts **only** the 2 matching addons (or 3 on Folia, including `Addon-Folia.jar`) into `plugins/PlayerDoll/addon/` and removes obsolete bundled files during upgrades or server migrations;
   - Caches the detected state in `.bundled-state.properties` so subsequent restarts boot cleanly in a single `Ready` line.

---

## Upgrading from Previous Versions

1. Stop the server and remove any old `PlayerDoll-*.jar` inside `plugins/`.
2. Drop **`PlayerDoll-3.1.0.jar`** into `plugins/` (keep your existing `plugins/PlayerDoll/doll/*.yml` files intact).
3. Start the server — bundled addons and configs (`version: 34`) are refreshed automatically.
4. To reload `config.yml`, `flag.yml`, `perm.yml`, `skins.yml`, and language files without restarting, run:
   ```text
   /doll misc reload config
   ```

---

## Built-in Languages

Set `plugin-language` in `plugins/PlayerDoll/config.yml` (the language file is extracted automatically on startup/reload):

| `plugin-language` Value | Language | Status |
| --- | --- | --- |
| `default` | English | Built-in |
| `pt_BR` or `pt-br` | Portuguese (Brazil) | Built-in |
| Custom (`<name>`) | Any custom file placed in `plugins/PlayerDoll/language/<name>.yml` | Supported |
