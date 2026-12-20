# Mecânicas e Inventários

> **Idioma**: Português (Brasil) | [English](../en/Mechanisms.md)

## Propriedades das Dolls

- **Prefixo**: por padrão, Dolls entram com `-` antes do nome (`doll-identifier` no `config.yml`).
- **Regras de nome**: máximo de 15 caracteres seguindo `[A-Za-z0-9_]` (para respeitar o limite de 16 caracteres do Minecraft somado ao prefixo).
- **Modo de jogo e mundo**: Dolls entram em modo Sobrevivência (Survival), não contam na porcentagem de sono do servidor e emulam um cliente Netty local completo (`Handshake → Login → Configuration → Play`, incluindo *Code of Conduct* na `1.21.9+`).
- **Segurança**: Dolls comuns nunca herdam o `PermissibleBase` nem permissões de OP de quem as invocou (mesmo quando spawnadas por um OP).
- **Morte**: quando uma Doll morre, todos os menus/inventários abertos por outros jogadores são fechados imediatamente (evitando dupes de itens) e a Doll desconecta obedecendo à gamerule `keepInventory`.
- **Despawn (`/doll despawn`)**: desconecta a Doll de forma limpa, salva última localização e `.yml`, mantendo todos os itens intactos.
- **Remoção (`/doll remove`)**:
  - Funciona com a Doll **online ou offline**.
  - Se estiver online, desconecta de forma limpa (`dollDisconnect()`) **sem matar nem dropar itens no chão**.
  - Apaga `plugins/PlayerDoll/doll/<nome>.yml`, além de `<mundoPrincipal>/playerdata/<uuid>.dat` e `.dat_old`.

---

## Atalho em Jogo

- **Agachar (`Shift`) + Clique Direito** na Doll com a **mão vazia** abre o menu de controle (`/doll menu <doll>`).

---

## Inventários da Doll

O PlayerDoll oferece duas telas de inventário + acesso ao Ender Chest:

1. **GUI Snapshot de Mochila (`/doll inv <doll>`)**:
   - Mostra armadura, mão secundária, hotbar e mochila da Doll com atalhos seguros estilo vanilla:
     - **Clique Esquerdo na hotbar**: define o slot segurado pela Doll.
     - **Clique Direito na hotbar**: seleciona o slot e executa `<use>` (usar item, sem colocar blocos).
     - **`Q` / `Shift + Q`**: dropa 1 item / o pack inteiro do slot clicado.
     - **`F`**: troca o slot clicado com a mão secundária.
     - **Shift-Clique / Teclas numéricas**: move ou troca itens com proteção contra dupes de double-click e validação de slots de armadura.
   - **Botão de Inventário Real (canto superior direito / slot 8)**: clique para abrir diretamente o inventário Bukkit real da Doll e colocar/retirar itens livremente.
2. **Ender Chest (`/doll echest <doll>`)**: abre diretamente o Ender Chest da Doll.
3. **Coleta de Itens**: jogando itens perto de uma Doll com a flag `pickable` ativada, ela os coleta normalmente.

---

## Convert Player (`convert-player: true`)

Quando `convert-player` está ativado em `config.yml`:
- Jogadores reais que entram no servidor são envolvidos como `ExtendPlayer` (`TransPlayer`), preservando seu próprio `PermissibleBase`.
- O jogador pode usar `_` como alvo para executar comandos de ação em si mesmo (`attack`, `use`, `swapHands`, `drop`, `dropStack`, `lookAt`, `stop`).
- **Atenção**: `/reload` do servidor não é recomendado com `convert-player` ativo; jogadores convertidos são desconectados de forma limpa no shutdown/disable.
