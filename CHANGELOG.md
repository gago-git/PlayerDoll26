# Changelog — PlayerDoll26

Todas as alterações notáveis deste projeto são documentadas neste arquivo.
O versionamento segue o padrão `MAJOR.MINOR.PATCH` (linha `3.0.x` para Minecraft `1.21.6–1.21.11` em Java 21; linha `4.0.x` para Minecraft `26.1–26.4.1` em Java 25+).

---

## [4.0.0] - 2026-12-20

### Suporte Completo ao Ciclo Minecraft `26.x` (`26.1`–`26.4.1`, Java 25+)
- **Arquitetura 100% Java 25 e desofuscada**: removidos os 18 módulos legados `1.20.x–1.21.x`, o pipeline legado `Pre1_20_R4_*` e a dependência de `specialsource-maven-plugin` (a partir do Minecraft `26.1`, Mojang, Paper, Purpur, Spigot e Folia utilizam bytecode nativamente desofuscado).
- **Novos módulos NMS `26.x`**:
  - `Addon-Doll-v26_1` (`26.1`, `26.1.1`, `26.1.2` — protocolo `775`, `v26_1_R1`)
  - `Addon-Doll-v26_2` (`26.2` — protocolo `776`, `v26_2_R1`)
  - `Addon-Doll-v26_3` (`26.3` — protocolo `777`, `v26_3_R1`)
  - `Addon-Doll-v26_4` (`26.4` protocolo `778` `v26_4_R1`, `26.4.1` protocolo `779` `v26_4_R2`)
  - `Addon-Wrapper-26` (módulo compartilhado cobrindo `26.1`–`26.4.1`)
- **1 Único JAR Universal (`Output/pom.xml` → `PlayerDoll-4.0.0.jar`, ~559 KB)**:
  - Compatível automaticamente com **Paper, Purpur, Spigot e Folia** (`26.1`–`26.4.1`, contendo 6 addons internos: `Addon-Folia`, `Addon-Wrapper-26` e `Addon-Doll-v26_1..4`).
  - Detecta em tempo de execução se o servidor é Folia (`config.yml -> server-mod` ou `RegionizedServer`), extraindo **apenas** 2 addons no Paper/Purpur/Spigot ou 3 no Folia (`+ Addon-Folia.jar`), com guarda dupla em `loadAddon()` e chave `folia` no cache `.bundled-state.properties`.

### Integração Opcional com SkinsRestorer (API v15) e Menu Gráfico de Skins (`DollSkinMenu`)
- **Hook opcional `SkinsRestorer` (`softdepend: [SkinsRestorer]`, `skinsrestorer-api:15.12.6` em `scope: provided`)**:
  - Detecta automaticamente o SkinsRestorer no servidor sem gerar dependência obrigatória (fallback nativo para `SkinFactory` / `PlayerProfile` quando ausente).
  - Resolve skins customizadas (`/sr createcustom`), skins cacheadas, skins por URL (`https://...` via MineSkin do SkinsRestorer) e a skin ativa de qualquer jogador (`PlayerStorage`).
  - Atualização ao vivo configurável (`skin-live-apply-mode: AUTO | SKINSRESTORER | RESPAWN`): no modo `AUTO`, aplica instantaneamente na Doll online via `SkinApplier<Player>` sem desconectá-la, com fallback automático para *Soft Respawn* no mesmo local (Folia ou servidores sem SkinsRestorer).
- **Novo Menu Gráfico de Skins (`DollSkinMenu` — 54 slots)**:
  - Acessível via **`/doll skin <doll>`** ou pelo novo botão **`Skin`** no slot `5` do `/doll menu <doll>` (`DollInfoMenu`).
  - Grade paginada (36 cabeças `PLAYER_HEAD` por página com textura 3D real decodificada via `Bukkit.createPlayerProfile`), **4 abas** (**Galeria SkinsRestorer** carregando todas as 93+ recomendações embutidas do `/skins`, **Custom & Favoritos (SR)** via `StorageAdapter` com suporte a arquivo e MySQL, **Catálogo `skins.yml`** e **Jogadores Online**), além de ações rápidas (**Usar Minha Skin**, **Digitar Nome/URL** com atalho clicável no chat, **Resetar Skin** e **Voltar**).
- **Correção das camadas externas da skin (`0x7F` / `127`) nos 4 módulos `Addon-Doll-v26_1..4`**:
  - Substituído `ClientInformation.createDefault()` (`modelCustomisation = 0`) por `ExtServerPlayer.DEFAULT_DOLL_CLIENT_INFO` (`modelCustomisation = 0x7F`) e `ExtServerPlayer.createDollCookie(...)` (clonagem via `RecordComponent` compatível com Paper, Purpur, Spigot e Folia), corrigindo a perda da 2ª camada da skin (chapéu/franja, jaqueta, mangas e calças — que deixava partes como a perna esquerda pretas) tanto no spawn quanto após `SkinApplier.applySkin(...)`.
- **Novos comandos, catálogo e permissões**:
  - `/doll skin <doll>` (abre o menu), `/doll skin <doll> <nome|url> [classic|slim]`, `/doll skin <doll> self`, `/doll skin <doll> reset` (e suporte em `/doll create <nome> extern <skin>`).
  - Novo arquivo `plugins/PlayerDoll/skins.yml` para catálogo curado de skins do servidor; novas chaves em `config.yml` (`skinsrestorer-integration`, `skinsrestorer-include-player-cache`, `skin-live-apply-mode`) e `skin-name` em `doll/<nome>.yml` (configs bump `32` → `34`).
  - Permissões `playerdoll.command.skin`, `playerdoll.personalflag.skin` (`gset`/`pset`) e `playerdoll.skin.url` (`op` por padrão).
  - Traduções completas adicionadas em `default.yml`, `pt_BR.yml` e `pt-br.yml`.

### Adaptações Críticas do Núcleo e Protocolo (`26.1`–`26.4.1`)
- **Detecção de versão Paper `26.1+` (`PlayerDoll.resolveMinecraftVersion`)**: normaliza tanto `<mc>.build.<n>-<canal>` (novo formato do Paper `26.x`) quanto `-R0.1-SNAPSHOT` (Spigot).
- **Listagem instantânea da aba Customizadas (SkinsRestorer)**: removidas chamadas HTTP de fallback (`findSkinData`) durante a listagem em massa de `.customskin` / `gui.custom.list` em `SkinsRestorerBridge`.
- **Console colorido e cache de boot (`ColoredConsoleLogger`, `PlayerDoll`, `FileUtil`, `AbstractConfig`)**:
  - Novo `ColoredConsoleLogger` exibindo o prefixo `[PlayerDoll]` em amarelo/dourado e mensagens coloridas no terminal via `ConsoleCommandSender` (verde para sucesso/addons/hook, ciano para ciclo de vida da Doll, lilás para versão/plataforma, amarelo para avisos e vermelho para erros), mantendo `latest.log` limpo e stacktraces intactos.
  - Extrai em `plugins/PlayerDoll/addon/` **apenas** os addons compatíveis com a versão atual do servidor e grava o estado em `.bundled-state.properties` (versão do plugin + versão do MC + branch). Em reinícios subsequentes, pula a reextração/redetecção e sobe em 1 linha (`Ready [...]`), reextraindo automaticamente apenas quando o plugin ou o Minecraft for atualizado.
  - Removido spam de `WARN` para addons de outras versões e para configs novas/atualizadas; aviso `ServerLoginPacketListenerImpl has no ServerPlayer field. Using fallback path.` registrado apenas 1 vez via `.logged-notices.txt`.
- **Compressão Netty desofuscada e compressão adiada da `26.4+`**:
  - `PacketHandler` migrado de `PacketCompressor`/`PacketDecompressor` para `CompressionEncoder`/`CompressionDecoder` nativos.
  - Suporte ao novo `ClientboundSetupCompressionPacket` (`26.4+`) com ativação adiada de compressão após o envio/recebimento de `ServerboundLoginAcknowledgedPacket` (`StateChangePacketHandler`, `DollLoginListener` e `PlayerLoginListener`).
- **Mudanças NMS `26.1`–`26.4.1`**:
  - `Player.interactOn(Entity, InteractionHand, Vec3.ZERO)` e `Entity.interact(Player, InteractionHand, Vec3)` unificados em `26.1+`.
  - Removido override obsoleto `ServerDoll.checkFallDamage` (vanilla `ServerPlayer.checkFallDamage` já delega diretamente para `Player.checkFallDamage`).
  - `LivingEntity.drop(..., Prediction.SERVER_ONLY)` na `26.3+` e `Math.clamp(...)` (substituindo `Mth.clamp`) na `26.4+`.
  - `ServerLoginPacketListenerImpl.startOfflineClientVerification` e `net.minecraft.network.ServerboundPacketListener` na `26.4+`.
- **Brigadier `26.4+` (`CommandRegisterHelper`)**:
  - Adaptação transparente de argumentos primitivos (`IntegerArgumentType`, `StringArgumentType`, `BoolArgumentType`, `DoubleArgumentType`, `FloatArgumentType`, `LongArgumentType`) para `SerializableArgument$BrigadierWrapper`.
  - Sincronização automática de `ParseBox`/`SuggestionBox` no Spigot `26.4+`, com adaptação segura de `PermissionProviderCheck.ALWAYS_PASS` (preservando a checagem de permissões na execução) e `ServerOnlyCustomSuggestion` (preservando tab-complete ao vivo).
- **Novo layout de mundo `26.1+` (`FileUtil.getPlayerDataDir`)**: resolve automaticamente `world/players/data/` (subindo da pasta de dimensão `world/dimensions/minecraft/overworld` no Paper `26.x`) com fallback para `playerdata/`.
- **`plugin.yml`**: `api-version: '26.1'` mantendo `folia-supported: true`.

### Validação
- Compilação limpa em JDK 25 (`10/10` módulos `BUILD SUCCESS`).
- Matriz E2E automatizada ao vivo em **6 servidores reais** com JDK 25 e `-Dio.netty.leakDetection.level=PARANOID`: **Paper `26.1.2` (15/15), Paper `26.2` (15/15), Paper `26.3` (15/15), Paper `26.4.1` (15/15), Spigot `26.4.1` (15/15) e Folia `26.3` (4/4)** — **79/79 testes core aprovados**.
- Bateria E2E dedicada do **JAR Único Universal `PlayerDoll-4.0.0.jar`** (`JDK 25` + `-Dio.netty.leakDetection.level=PARANOID`): **Paper `26.4.1` + SR Boot #1 e Boot #2 cache (19/19 cada)**, **Spigot `26.4.1` + SR (19/19)**, **Paper `26.1.2` + SR (19/19)**, **Folia `26.3` com migração da pasta do Paper `26.4.1` (10/10)** e **Paper `26.4.1` sem SR (12/12)** — **98/98 PASS**, `0` erros/exceções/leaks Netty.

---

## [3.0.2] - 2026-12-15

### Empacotamento e Suporte Oficial (`1.21.6`–`1.21.11`)
- **Bundles unificados enxutos (`Output/pom.xml`)**: removidos os módulos legados `1.21.0`–`1.21.5` (`Addon-Doll` e `Addon-Wrapper`) dos 3 JARs unificados (`PaperPurpur`, `Spigot` e `Folia`), mantendo apenas a faixa oficial validada **`1.21.6`, `1.21.7`, `1.21.8`, `1.21.9`, `1.21.10` e `1.21.11`** (`10` addons em PaperPurpur/Spigot e `11` em Folia).
- **Limpeza automática em upgrades**: ao atualizar para a `3.0.2`, o `extractBundledAddons()` remove automaticamente da pasta `plugins/PlayerDoll/addon/` os addons `1.21.0–1.21.5` extraídos em versões anteriores.

### Documentação
- Atualizados `README.md` e `README.pt-BR.md` com a faixa oficial `1.21.6`–`1.21.11` (`Java 21+`, `v3.0.2`) e a seção **How to Use / Como Usar** explicando a instalação com JAR único e detecção/mapeamento automático.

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
