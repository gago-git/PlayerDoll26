# Cautions & Known Issues

> **Language**: English | [Português (Brasil)](../pt-BR/Cautions-and-Known-Issues.md)

## Folia Servers

- **Maps in Item Frames / Handheld Maps**: Avoid letting Dolls enter regions with active **handheld maps** or **hanging maps in item frames**. Folia's regionized map tracking may crash when tracking a fake player across region boundaries.
  - **Workaround**: In `config/paper-world-defaults.yml`, set:
    ```yaml
    item-frame-cursor-update-interval: 0
    ```
- **Region Threading**: PlayerDoll26 `v3.0.1+` schedules Folia operations through `Addon-Folia` (`FoliaScheduler` with `entityTask`/`globalTask`), and avoids off-thread Bukkit API calls from Netty threads. Always use the dedicated **`PlayerDoll-Main-*-Folia.jar`** bundle on Folia.

---

## Proxy Setups

- **Velocity**: Supported directly without extra configuration (Dolls connect over local loopback automatically).
- **Custom Bind IP / Docker / Pterodactyl**: If `server-ip` is blank, `0.0.0.0`, or `::`, PlayerDoll automatically normalizes loopback connections to `127.0.0.1`. If your network topology requires a custom address, enable `force-proxy-ip: true` and set `proxy-ip` / `proxy-port` in `config.yml`.
- **Proxy-Protocol**: Not officially tested.
- **BungeeCord**: Legacy BungeeCord mode is unsupported since upstream `v2.0`.

---

## Known Vanilla / NMS Limitations

- **Slime Blocks + Pistons**: Dolls may not be pushed identically to real clients by slime-block piston contraptions.
- **Spawn Protection**: Certain Doll interactions (`attack`, `use`, block breaking/placing) are restricted inside vanilla `spawn-protection` unless the Doll has appropriate permissions or spawn protection is set to `0`.
- **NMS Dependency**: Because Dolls subclass NMS `ServerPlayer`, new Minecraft releases require dedicated `Addon-Doll` and `Addon-Wrapper` modules compiled with the corresponding server mappings.

---

## Notes for Addon Developers

- **Paper / Purpur / Folia (`1.20.5+`)** run natively with **Mojang mappings** and unversioned `org.bukkit.craftbukkit.*` packages; **Spigot** runs with **Spigot mappings**.
- In PlayerDoll26's build pipeline, every `Addon-Doll` and `Addon-Wrapper` compiles once against Mojang mappings and is automatically remapped via `specialsource-maven-plugin` into `-Mojang.jar` and `-Spigot.jar`, then bundled into the 3 unified JARs by the `Output` module.
