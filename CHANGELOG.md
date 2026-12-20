# Changelog — PlayerDoll26

Todas as alterações notáveis deste projeto são documentadas neste arquivo.
O versionamento segue o padrão `MAJOR.MINOR.PATCH` (ex.: correções na linha `3.0` incrementam sempre o patch: `3.0.1`, `3.0.2`, ...).

---

## [3.1.0] - 2026-12-20

### Novidades — Integração Opcional com SkinsRestorer v15 & Menu de Skins (`DollSkinMenu`)
- **Integração opcional com SkinsRestorer v15 (`softdepend: [SkinsRestorer]`)**: hook leve e opcional (nunca embutido no JAR, zero `NoClassDefFoundError` quando o SkinsRestorer não está instalado), testado com SkinsRestorer `15.12.7`.
- **Novo Menu Interativo de Skins (`DollSkinMenu`, 54 slots paginados por visualizador)** com 4 abas:
  1. **Galeria SkinsRestorer**: carrega as ~93 skins recomendadas embutidas do SkinsRestorer (`SkinStorageImpl.recommendationsState`) com preview real da cabeça (`SkullMeta`).
  2. **Customizadas & Favoritas (SR)**: lê skins customizadas, URLs e favoritas salvas no SkinsRestorer via `StorageAdapter` (compatível com armazenamento em arquivo e MySQL).
  3. **Catálogo do Servidor (`skins.yml`)**: lista personalizável pelo administrador com suporte a nomes de jogadores, URLs ou Base64.
  4. **Jogadores Online**: aplica a skin atual de qualquer jogador online (priorizando a skin ativa do SkinsRestorer, com fallback para `CraftPlayer.getProfile()` compatível com Spigot e Paper).
  - Botões rápidos integrados no rodapé: **Usar Minha Skin**, **Digitar Nome/URL**, **Resetar Skin** e **Voltar**; novo botão **Skin** (`ARMOR_STAND`) no slot 5 do menu principal da Doll (`DollInfoMenu`).
- **Novo comando `/doll skin <doll> [nome|url|self|reset]`** (e `/dollmanage skin ...`): abre o menu de skins ou aplica diretamente via comando, com novas permissões (`playerdoll.command.skin`, `playerdoll.personalflag.skin`, `playerdoll.skin.url`) e personal flag `SKIN` em `/doll gset` e `/doll pset`.
- **Aplicação inteligente (Modo AUTO)**: atualiza a skin instantaneamente via `SkinApplier` do SkinsRestorer sem desconectar a Doll quando disponível, com fallback automático para *Soft Respawn* no mesmo local (em servidores sem SkinsRestorer ou no Folia).
- **Novas configurações e traduções (`version: 34`)**: gerado automaticamente `skins.yml`, novas chaves em `config.yml`, `flag.yml`, `perm.yml` e traduções atualizadas em Inglês (`default.yml`) e Português do Brasil (`pt_BR.yml` / `pt-br.yml`).

### Correções & Melhorias Visuais (`1.21.0`–`1.21.11`)
- **JAR Único Universal (`PlayerDoll-3.1.0.jar`) para Paper, Purpur, Spigot e Folia**: unificados todos os antigos JARs separados em **1 único arquivo universal** (~1,18 MB, contendo 35 addons internos: 1 Folia + 17 Mojang + 17 Spigot). Em tempo de execução, o plugin detecta automaticamente a versão do Minecraft (`1.21.0`–`1.21.11`), o mapeamento real (`mojang` vs `spigot`) e a plataforma (`folia=true|false`), extraindo para `plugins/PlayerDoll/addon/` **apenas os 2 addons exatos** (Paper/Purpur/Spigot) ou **3 addons** (Folia), com guarda dupla também em `loadAddon()`.
- **Correção das camadas externas da skin (`0x7F` / perna esquerda preta)**: todos os 9 módulos `Addon-Doll-v1_21_*` (`1.21.0`–`1.21.11`) agora inicializam `ClientInformation` dinamicamente via `RecordComponent` com `modelCustomisation = 0x7F` (todas as 7 camadas: chapéu, jaqueta, mangas, calças e capa) e reforçam o metadata em `ServerDoll.refreshSkinLayers()` ao entrar e após trocas de skin — eliminando pernas/braços pretos e falta de 2ª camada no Paper, Purpur, Spigot e Folia.
- **Listagem instantânea da aba Customizadas (SkinsRestorer)**: removidas chamadas HTTP de fallback (`findSkinData`) durante a listagem em massa de `gui.custom.list` / `.customskin` em `SkinsRestorerBridge`, tornando a abertura da aba instantânea mesmo offline ou sob rate-limit da Mojang.
- **Inicialização limpa com cache (`.bundled-state.properties` e `.logged-notices.txt`)**: o cache agora registra `pluginVersion`, `mcVersion`, `mapping`, `folia`, `managedFiles` e `serverBranch` — reinicializações normais exibem uma única linha limpa (`Ready [1.21.x | ...]`), e migrações de pasta entre Paper/Spigot/Folia invalidam o cache e trocam os addons automaticamente.
- **Console colorido (`ColoredConsoleLogger`)**: prefixo `[PlayerDoll]` em dourado/amarelo com destaque semântico de cores no console (estilo SkinsRestorer).

### Validação E2E Ao Vivo — Mesmo `PlayerDoll-3.1.0.jar` em Todas as Plataformas (JDK 21 + Netty `PARANOID`)
- **Paper `1.21.11` + SkinsRestorer `15.12.7` (Boot #1 e Boot #2 cache)**: `19/19 PASS` em ambos os boots (`mapping=mojang`, 2 addons, 1 linha `Ready` no Boot #2), `0` erros/leaks.
- **Purpur `1.21.11` + SkinsRestorer `15.12.7`**: `19/19 PASS` (`mapping=mojang`, 2 addons, `layersByte=127`), `0` erros/leaks.
- **Spigot `1.21.11` + SkinsRestorer `15.12.7`**: `19/19 PASS` (`mapping=spigot`, 2 addons `-Spigot.jar`, `layersByte=127`), `0` erros/leaks.
- **Folia `1.21.11` (com migração da pasta `plugins/PlayerDoll/` do Paper)**: `10/10 PASS` (`mapping=mojang`, `folia=true`, 3 addons incluindo `Addon-Folia.jar`, `FoliaScheduler` ativo, `layersByte=127`), `0` erros/leaks.
- **Paper `1.21.1` + SkinsRestorer `15.12.7` (faixa legada `1.21.0–1.21.5`)**: `19/19 PASS` (`Addon-Doll-v1_21_0-1_21_1-Mojang`, `layersByte=127`), `0` erros/leaks.
- **Paper `1.21.11` sem SkinsRestorer**: `12/12 PASS`, `0` `NoClassDefFoundError`, fallback *Soft Respawn* validado.

---

## [3.0.2] - 2026-12-15

### Empacotamento e Suporte Oficial (`1.21.6`–`1.21.11`)
- **Bundles unificados enxutos (`Output/pom.xml`)**: removidos os módulos legados `1.21.0`–`1.21.5` (`Addon-Doll` e `Addon-Wrapper`) dos 3 JARs unificados (`PaperPurpur`, `Spigot` e `Folia`), mantendo apenas a faixa oficial validada **`1.21.6`, `1.21.7`, `1.21.8`, `1.21.9`, `1.21.10` e `1.21.11`** (`10` addons em PaperPurpur/Spigot e `11` em Folia).
- **Limpeza automática em upgrades**: ao atualizar para a `3.0.2`, o `extractBundledAddons()` remove automaticamente da pasta `plugins/PlayerDoll/addon/` os addons `1.21.0–1.21.5` extraídos em versões anteriores.

### Documentação
- Atualizados `README.md`, `README.pt-BR.md` e `MODRINTH_DESCRIPTION.pt-BR.md` com a faixa oficial `1.21.6`–`1.21.11` (`Java 21+`, `v3.0.2`) e a seção **How to Use / Como Usar** explicando a instalação com JAR único e detecção/mapeamento automático.

---

## [3.0.1] - 2026-12-15

### Segurança
- **Bloqueio de escalação de privilégio ao spawnar dolls**: removido `ReflectionUtil.setConvertPlayerPermBase` do construtor base `ExtServerPlayer` em todos os 10 módulos `Addon-Doll-v1_21_*` e mantido exclusivamente em `TransPlayer` (conversão de jogador real). Dolls comuns invocadas por OPs não herdam mais o `PermissibleBase` do invocador. Adicionadas guardas nulas e de auto-referência em `ReflectionUtil.setConvertPlayerPermBase`.
- **Respeito a `AsyncPlayerPreLoginEvent`**: `DollLoginListener` (todas as versões `1.21.0–1.21.11`) agora respeita `Result != ALLOWED`, fecha o canal Netty em caso de bloqueio, protege `handleHello` com `AtomicBoolean` contra execução dupla e compara UUID com `.equals()`.

### Correções Críticas e de Compatibilidade (`1.21.0–1.21.11`)
- **Paper/Folia `1.21.6` e Spigot `1.21.7/1.21.8` (`Output/pom.xml`)**: incluído `Addon-Doll-v1_21_6A-Mojang.jar` nos bundles **PaperPurpur** e **Folia** e removido o módulo legado duplicado `Addon-Doll-v1_21_6P` de todos os 3 bundles (evitando conflito de `AddonClassLoader` e `ClassCastException`).
- **Build `1.21.9`**: corrigido `<craftbukkit.version>` de `1.21.10-R0.1-SNAPSHOT` para `1.21.9-R0.1-SNAPSHOT` em `Addon-Doll-v1_21_9/pom.xml` e `Addon-Wrapper-1_21_9/pom.xml`.
- **Minecraft `1.21.11` (`hasClientLoaded`)**: movido `@Override public boolean hasClientLoaded() { return true; }` para `ServerGamePlayListener` (remapeado automaticamente pelo SpecialSource para `q()` no Spigot), corrigindo o método morto que estava em `ServerDoll`.
- **Bukkit `1.21.3+` (`Attribute.GENERIC_MAX_HEALTH`)**: substituída a referência direta removida no 1.21.3+ por `ReflectionUtil.getMaxHealth(Player)` (com suporte a `MAX_HEALTH` e fallback `GENERIC_MAX_HEALTH`) em `PlayerDisconnect` e `DollInfoMenu`.
- **Reflection dual Mojang/Spigot**: adicionados fallbacks duais via `ReflectionUtil.firstClass(...)` em `ClientPackets`, `ServerPackets`, `CommandRegisterHelper`, `DollCommandSource`, `Post1_20_R4_Protocols` e `AsyncPlayerPreLogin`, além de cache `ClassValue<Method>` para `getBukkitEntity`.
- **Suporte a `Code of Conduct` (`1.21.9+`)**: `PacketHandler` responde automaticamente `ClientboundCodeOfConductPacket` com `ServerboundAcceptCodeOfConductPacket`.
- **Protocolo futuro-seguro**: `Post1_20_R4_Protocols` refatorado de comparações fixas `v1_21_R4..v1_21_R8` para `getProtocol() >= AbsServerVersion.v1_21_R4.getProtocol()`.
- **Persistência de `/doll pset` e `DollConfig`**: corrigido o case mismatch (`Player-Setting` vs `player-setting`) em `DollConfig` e trocado `.put(...)` por `computeIfAbsent` em `DollMenuHolder.getPSetMenu` e `DollConfig.getOnlineConfig`.
- **Versão de configs (`AbstractConfig`)**: corrigida a condição invertida `if (checkVersion())` que impedia a gravação de `version: 32` em `config.yml`, `flag.yml` e `perm.yml` (eliminando avisos falsos em todo restart e reload).

### Estabilidade Netty, Folia e Ciclo de Vida
- **Zero vazamentos Netty (`PARANOID`)**: `DollPacketInjector` libera `ByteBuf` suprimidos com `ReferenceCountUtil.release(msg)` e `promise.trySuccess()`.
- **Handshake assíncrono**: `HandshakeHandler` trocou `Thread.sleep` no EventLoop por `ctx.executor().schedule(...)`, usa `getHostString()` e comprimento UTF-8 real no VarInt.
- **Reload seguro**: `DollConnection` usa `eventLoopGroup` por instância; `PlayerDoll.onEnable()` detecta a versão antes de carregar addons, fecha streams de `addon.yml` e extrai o nome via `file.getName()`; `AddonClassLoader.unloadJarFiles()` chama `super.close()`; `onDisable()` limpa registries estáticos (`WrapperRegistry`, `CommandArgUtil`, `CommandBuilder`, `DollStorage`).
- **Loopback IPv4/IPv6**: `Connection` normaliza IP vazio/`0.0.0.0`/`::` para `127.0.0.1`; `ConnectionFetcher` trata `SocketAddress` com guardas nulas.
- **`GamePlayHandler`**: usa `ctx.executor().schedule` (evitando `Bukkit.getPlayer` fora de thread no Folia) e filtra `WIN_GAME (4)` no `gameEvent`.
- **Folia & Concorrência**: `DollStorage` migrado para `ConcurrentHashMap`; `FoliaScheduler` com guardas nulas; `DollJoin`, `PlayerJoin`, `PlayerDeath`, `PlayerDisconnect` e `PlayerConvertInjector` endurecidos para Folia (`DollJoin` não sobrescreve mais `PUSHABLE = false`; `PlayerJoin` usa `DollConfig.getOnlineConfig(doll)`; `PlayerConvertInjector` enfileira pacotes durante `suspend`).

### Proteção Anti-Dupe e Inventário
- **`AbstractMenu`**: adicionada flag `initialized` para garantir a população inicial do GUI na primeira abertura.
- **`DollBackpackMenu`**: clique no slot `8` cancelado com abertura real agendada via `entityTask`, bloqueio de `DOUBLE_CLICK` e shift-click nos slots `0..8`, validação dos slots de armadura `0..3` e guarda contra doll morta/offline.
- **`PlayerDeath`**: fecha automaticamente todos os visualizadores de GUI abertos da doll no momento da morte, bloqueando a janela de dupe.

### Comandos e Utilitários
- **`/doll misc reload config`**: implementado via `ConfigLoader.reloadAll()`.
- **`/doll create <name> extern <skin>`**: consulta de skin assíncrona (`CompletableFuture.supplyAsync`) via `SkinFactory` com timeouts de 5s (`HttpURLConnection`) e try-with-resources; limite de grupos corrigido com `Math.max`.
- **`/doll spawn`**: corrigida condição invertida em `serverMaxDollSpawn` e atualização de whitelist Folia-safe.
- **`/doll remove`**: desconexão limpa via `dollDisconnect()` (sem matar/dropar itens no chão), limpeza de caches antes da exclusão e remoção correta de `.dat`/`.dat_old` usando o diretório real do mundo principal (`FileUtil.getPlayerDataDir()`).
- **`/doll give`**, **`ActionPack`**, **`/doll tp <doll> center`**, **`LangFormatter`**, **`DollNameUtil`**, **`Use`**: corrigidos NPE/validação de `.yml`, laço reverso em `ActionPack`, parâmetro `true` em `tp center`, `Matcher.quoteReplacement`, `String.replace` literal e checagem `ItemFrame`.

### Build e Qualidade
- Adicionado **Apache Maven Wrapper** (`mvnw`, `mvnw.cmd` — Maven `3.9.9`) para builds reprodutíveis com JDK 21.
- Configurado `maven-jar-plugin` com `<forceCreation>true</forceCreation>` no `pom.xml` raiz, garantindo que builds incrementais nunca corrompam `Output_Addons/Mojang/*` com bytecode remapeado para Spigot.
- Validado com bateria automatizada E2E ao vivo em **6 versões do Paper (`1.21.6` até `1.21.11`)** com `-Dio.netty.leakDetection.level=PARANOID`: **90/90 testes aprovados**, `0` erros/exceções/leaks.

---

## [3.0] - 2026-02-15

### Adicionado
- Módulo `Output/pom.xml` gerando 3 JARs unificados prontos para uso (`PaperPurpur`, `Spigot` e `Folia`) com extração automática de `bundled-addons/` em `PlayerDoll.java`.
- Suporte completo à linha Minecraft `1.21.0–1.21.11` com compatibilidade Mojang (Paper/Purpur/Folia) e Spigot em `1.21.7–1.21.11`.
- Tradução PT-BR embutida (`pt_BR.yml` / `pt-br.yml`) e `README.pt-BR.md`.
