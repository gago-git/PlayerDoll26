# Mechanisms & Inventories

> **Language**: English | [Português (Brasil)](../pt-BR/Mechanisms.md)

## Doll Properties

- **Prefix**: Dolls spawn with `-` as their default username identifier (`doll-identifier` in `config.yml`).
- **Name rules**: Maximum 15 characters matching `[A-Za-z0-9_]` (to stay within Minecraft's 16-character username limit with the prefix).
- **Game mode & world rules**: Dolls spawn in Survival mode, do not count toward server sleeping percentage, and emulate a real local Netty client through `Handshake → Login → Configuration → Play` (including `1.21.9+` Code of Conduct).
- **Security**: Normal Dolls never inherit their summoner's `PermissibleBase` or OP privileges (even when spawned by an OP).
- **Death**: When a Doll dies, all open Doll GUI viewers are closed immediately (preventing item duplication), and the Doll disconnects obeying the world's `keepInventory` gamerule.
- **Despawn (`/doll despawn`)**: Disconnects the Doll cleanly, saves its last location and `.yml` config, and keeps all items intact.
- **Remove (`/doll remove`)**:
  - Works whether the Doll is **online or offline**.
  - If online, disconnects the Doll cleanly (`dollDisconnect()`) **without killing it or dropping items on the ground**.
  - Deletes `plugins/PlayerDoll/doll/<name>.yml` as well as `<mainWorld>/playerdata/<uuid>.dat` and `.dat_old`.

---

## In-World Shortcut

- **Sneak + Right-Click** on a Doll with an **empty hand** opens the Doll control menu (`/doll menu <doll>`).

---

## Doll Inventories

PlayerDoll provides two inventory views plus Ender Chest access:

1. **Backpack Snapshot GUI (`/doll inv <doll>`)**:
   - Displays the Doll's armor, off-hand, hotbar, and backpack with safe vanilla-like shortcuts:
     - **Left-Click hotbar slot**: sets the Doll's held slot.
     - **Right-Click hotbar slot**: selects the slot and triggers `<use>` (item use, without placing blocks).
     - **`Q` / `Shift + Q`**: drops 1 item / full stack from the clicked slot.
     - **`F`**: swaps the clicked slot with the Doll's off-hand.
     - **Shift-Click / Number keys**: moves or swaps items safely inside the Doll's inventory (protected against double-click and armor-slot dupes).
   - **Real Inventory Button (top-right slot / slot 8)**: click to open the Doll's live Bukkit inventory directly so you can put in and take out items freely.
2. **Ender Chest (`/doll echest <doll>`)**: opens the Doll's Ender Chest directly for inserting/removing items.
3. **Item Pickup**: dropping items near a Doll with the `pickable` flag enabled lets the Doll pick them up naturally.

---

## Convert Player (`convert-player: true`)

When `convert-player` is enabled in `config.yml`:
- Joining real players are wrapped as `ExtendPlayer` (`TransPlayer`), preserving their own `PermissibleBase`.
- Players can target themselves using `_` in supported action commands (`attack`, `use`, `swapHands`, `drop`, `dropStack`, `lookAt`, `stop`).
- **Caution**: Server `/reload` is not recommended when `convert-player` is enabled; converted players are kicked cleanly on shutdown/disable.
