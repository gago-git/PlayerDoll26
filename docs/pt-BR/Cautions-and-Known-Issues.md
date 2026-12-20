# Avisos e Limitações Conhecidas

> **Idioma**: Português (Brasil) | [English](../en/Cautions-and-Known-Issues.md)

## Servidores Folia

- **Mapas em Molduras / Mapas na Mão**: evite que Dolls entrem em regiões com **mapas na mão** ou **mapas pendurados em molduras (Item Frames)**. O rastreamento de mapas regionalizado do Folia pode travar o servidor ao rastrear um fake player entre regiões.
  - **Solução alternativa**: em `config/paper-world-defaults.yml`, defina:
    ```yaml
    item-frame-cursor-update-interval: 0
    ```
- **Threading por Região**: no PlayerDoll26 `v3.0.1+`, as operações do Folia usam `Addon-Folia` (`FoliaScheduler` com `entityTask`/`globalTask`), evitando chamadas Bukkit fora de thread a partir do Netty. Use sempre o JAR dedicado **`PlayerDoll-Main-*-Folia.jar`** no Folia.

---

## Proxies e Redes

- **Velocity**: suportado diretamente sem configuração extra (as Dolls conectam automaticamente via loopback local).
- **IP customizado / Docker / Pterodactyl**: se `server-ip` estiver vazio, `0.0.0.0` ou `::`, o PlayerDoll normaliza automaticamente o loopback para `127.0.0.1`. Se sua topologia exigir outro endereço, ative `force-proxy-ip: true` e defina `proxy-ip` / `proxy-port` no `config.yml`.
- **Proxy-Protocol**: não testado oficialmente.
- **BungeeCord**: modo legado de BungeeCord não é suportado desde a `v2.0` do projeto original.

---

## Limitações Conhecidas (Vanilla / NMS)

- **Blocos de Slime + Pistões**: Dolls podem não ser empurradas de forma idêntica a jogadores reais por sistemas de pistão com bloco de slime.
- **Spawn Protection**: certas ações da Doll (`attack`, `use`, quebrar/colocar blocos) podem ser bloqueadas dentro da área de `spawn-protection` do vanilla, salvo com permissão adequada ou `spawn-protection=0`.
- **Dependência de NMS**: como as Dolls estendem `ServerPlayer` (NMS), novas versões do Minecraft exigem módulos `Addon-Doll` e `Addon-Wrapper` dedicados compilados com os mapeamentos daquela versão.

---

## Notas para Desenvolvedores de Addons

- **Paper / Purpur / Folia (`1.20.5+`)** rodam nativamente com **Mojang mappings** e pacote `org.bukkit.craftbukkit.*` sem sufixo de versão; **Spigot** roda com **Spigot mappings**.
- No pipeline de build do PlayerDoll26, cada `Addon-Doll` e `Addon-Wrapper` compila uma vez contra Mojang mappings, é remapeado automaticamente via `specialsource-maven-plugin` em `-Mojang.jar` e `-Spigot.jar`, e empacotado nos 3 JARs unificados pelo módulo `Output`.
