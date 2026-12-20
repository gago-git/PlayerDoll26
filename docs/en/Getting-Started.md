# Getting Started & Installation

> **Language**: English | [Português (Brasil)](../pt-BR/Getting-Started.md)

## Supported Versions (`v4.0.0` — Java 25+ Unobfuscated Line)

PlayerDoll26 `v4.0.0` requires **Java 25+** and supports **Minecraft `26.1` through `26.4.1`** (100% unobfuscated bytecode across Paper, Purpur, Spigot, and Folia):

| Minecraft Version | Protocol | Paper / Purpur | Spigot | Folia | Active NMS Modules |
| --- | :---: | :---: | :---: | :---: | --- |
| `26.1` / `26.1.1` / `26.1.2` | `775` | ✓ | ✓ | ✓ | `Addon-Doll-v26_1` + `Addon-Wrapper-26` |
| `26.2` | `776` | ✓ | ✓ | ✓ | `Addon-Doll-v26_2` + `Addon-Wrapper-26` |
| `26.3` | `777` | ✓ | ✓ | ✓ | `Addon-Doll-v26_3` + `Addon-Wrapper-26` |
| `26.4` / `26.4.1` | `778` / `779` | ✓ | ✓ | — | `Addon-Doll-v26_4` + `Addon-Wrapper-26` |

> Running **Minecraft `1.21.0`–`1.21.11`** on **Java 21+**? Use the `v3.1.x` line (`PlayerDoll-3.1.0.jar`). Always test on a staging server before deploying to production.

---

## Quick Installation (1 Single Universal JAR — 100% Automatic)

You do **not** need to choose a platform or download separate addon JARs. **`PlayerDoll-4.0.0.jar`** works automatically on **Paper, Purpur, Spigot, and Folia**:

### Steps
1. Download **`PlayerDoll-4.0.0.jar`** and drop it into your server's `plugins/` folder.
2. *(Optional)* Install **SkinsRestorer** for live Doll skin updates, the 93-skin SkinsRestorer Gallery, and custom/URL skins.
3. Start the server on **Java 25+**. On startup, PlayerDoll automatically:
   - Detects your exact Minecraft version (`26.1`–`26.4.1`) and server platform (`PAPERSERIES`, `SPIGOT`, or `FOLIA`);
   - Extracts **only** the 2 matching addons (or 3 on Folia, including `Addon-Folia.jar`) into `plugins/PlayerDoll/addon/` and removes obsolete bundled files during upgrades or server migrations;
   - Caches the detected state in `.bundled-state.properties` so subsequent restarts boot cleanly in a single `Ready` line.

> **Note for Minecraft `26.3+`:** Mojang changed the default value of `white-list` in `server.properties` to `true`. Ensure your whitelist setup matches your server configuration when spawning Dolls.

---

## Upgrading from `v3.x`

1. Stop the server and remove any old `PlayerDoll-*.jar` inside `plugins/`.
2. Drop **`PlayerDoll-4.0.0.jar`** into `plugins/` (keep your existing `plugins/PlayerDoll/doll/*.yml` files intact).
3. Start the server on **Java 25+** — old `1.21.x` addons are cleaned automatically on first boot.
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
