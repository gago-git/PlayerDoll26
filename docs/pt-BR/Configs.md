# Arquivos de Configuração

> **Idioma**: Português (Brasil) | [English](../en/Configs.md)

Todos os arquivos de configuração ficam em `plugins/PlayerDoll/` e podem ser recarregados sem reiniciar usando `/doll misc reload config` (exige `playerdoll.command.reload`).

---

## 1. `config.yml` (Configuração Básica)

```yaml
version: 34

# Força um tipo de servidor caso a detecção automática falhe.
# Deixe vazio para detecção automática, ou informe: 'Spigot', 'PaperSeries' ou 'Folia'.
server-mod: ''

# Arquivo de idioma carregado de plugins/PlayerDoll/language/<valor>.yml
# Embutidos: 'default' (Inglês), 'pt_BR' / 'pt-br' (Português do Brasil)
plugin-language: default

# Verifica atualizações ao iniciar
check-update: true

# Prefixo adicionado antes do nome de toda Doll spawnada (0 ou 1 caractere).
# Evite caracteres que conflitem com seletores vanilla ou outros plugins.
doll-identifier: '-'

# Nomes reservados (em minúsculas) que jogadores não podem criar
preserved-doll-name:
  - ''

# Aumenta dinamicamente o limite de slots do servidor enquanto Dolls estão online
adjustable-max-player: true

# Limite máximo de Dolls online simultaneamente no servidor
# -1 = ilimitado | 0 = nenhuma permitida | N > 0 = máximo de N Dolls online
server-max-doll-spawn: -1

# Anunciar eventos do ciclo de vida das Dolls no chat
broadcast-doll-death: true
broadcast-doll-join: false
broadcast-doll-disconnect: false

# Contar Dolls online no ping da lista de servidores
display-doll-when-ping: false

# Permitir que OPs vejam Dolls marcadas com a flag pessoal 'hidden'
op-can-see-hidden-doll: true

# Permissões Bukkit extras concedidas a todas as Dolls spawnadas
doll-permission:
  - ''

# Chaves de Metadata Bukkit aplicadas a todas as Dolls spawnadas (útil para integração com outros plugins)
doll-metadata:
  - ''

# Intervalo em ticks entre cada mensagem/comando de chat-when-join
chat-when-join-interval: 10

# Mensagens ou comandos (começando com '/') enviados pela Doll ao entrar
# Variáveis: %name% (nome da Doll), %uuid% (UUID da Doll)
chat-when-join:
  - ''

# Permite envolver jogadores reais como ExtendPlayer para executarem ações em si mesmos ('_')
# Jogadores convertidos são desconectados de forma limpa ao desligar/recarregar
convert-player: false
broadcast-convert-shutdown: true

# Força conexões locais das Dolls a usarem IP/Porta customizados
# (IP vazio, 0.0.0.0 ou :: é normalizado automaticamente para 127.0.0.1)
force-proxy-ip: false
proxy-ip: 127.0.0.1
proxy-port: 25565

# Atraso em segundos entre cada Doll spawnada automaticamente via 'join_at_start'
auto-join-delay: 1

# Integração opcional com o SkinsRestorer v15
skinsrestorer-integration: true

# Incluir arquivos de cache .playerskin do SkinsRestorer na aba Customizadas & Favoritas
skinsrestorer-include-player-cache: false

# Modo de aplicação ao vivo em Dolls já online:
# AUTO = atualização instantânea via SkinApplier do SkinsRestorer (fallback automático para Soft Respawn sem SR ou no Folia)
# SKINSRESTORER = somente via SkinApplier
# RESPAWN = sempre executa Soft Respawn no mesmo local
skin-live-apply-mode: AUTO
```

---

## 2. `flag.yml` (Ícones do GUI)

Define o `Material` Bukkit exibido para cada flag nos menus `/doll set`, `/doll gset` e `/doll pset`:

```yaml
version: 34

Global-Flag:
  glow: GLOW_INK_SAC
  gravity: GRAVEL
  hostility: TARGET
  hide_from_list: TINTED_GLASS
  invulnerable: TOTEM_OF_UNDYING
  join_at_start: RECOVERY_COMPASS
  large_step_size: STONE_STAIRS
  phantom: PHANTOM_MEMBRANE
  pickable: HOPPER
  pushable: ARMOR_STAND
  real_player_tick_update: FISHING_ROD
  real_player_tick_action: CARROT_ON_A_STICK

Personal-Flag:
  admin: WOODEN_PICKAXE
  attack: WOODEN_SWORD
  despawn: CRYING_OBSIDIAN
  dismount: MINECART
  drop: DROPPER
  echest: ENDER_EYE
  exp: EXPERIENCE_BOTTLE
  gset: CRAFTING_TABLE
  hidden: SPECTRAL_ARROW
  inv: CHEST_MINECART
  jump: RABBIT_FOOT
  look: SPYGLASS
  lookat: OBSERVER
  menu: BARREL
  mount: MINECART
  move: POWERED_RAIL
  pset: FURNACE
  set: LECTERN
  skin: ARMOR_STAND
  slot: HOPPER
  sneak: MAGMA_BLOCK
  spawn: RED_BED
  sprint: ICE
  stop: BLAZE_POWDER
  swap: DAYLIGHT_DETECTOR
  tp: ENDER_PEARL
  turn: IRON_TRAPDOOR
  unsneak: MAGMA_BLOCK
  unsprint: ICE
  use: OAK_BUTTON
```

---

## 3. `perm.yml` (Limites por Grupo e Prefixos)

Configure limites de criação e prefixos/sufixos por grupo usando seu plugin de permissões (ex.: LuckPerms):

```yaml
version: 34

# Defina como true para ativar limites de criação e prefixos/sufixos abaixo
enable: false

playerdoll:
  perm:
    max-doll-create: # Permissão: playerdoll.perm.max-doll-create.<grupo>
      default: 1
      # vip: 3
      # staff: 10
    doll-prefix:     # Permissão: playerdoll.perm.doll-prefix.<grupo>
      default: '[BOT]'
    doll-suffix:     # Permissão: playerdoll.perm.doll-suffix.<grupo>
      default: ''
```

> **Nota (`v3.0.1+`)**: Se um jogador possuir várias permissões `playerdoll.perm.max-doll-create.<grupo>`, o PlayerDoll aplica automaticamente o **maior limite numérico** (`Math.max`), independentemente da ordem dos grupos no arquivo `perm.yml`.

---

## 4. `skins.yml` (Catálogo de Skins do Servidor — `v3.1.0+`)

Define o catálogo curado exibido na aba **Catálogo do Servidor** em `/doll skin <doll>`. Aceita nomes de jogadores, skins customizadas do SkinsRestorer, URLs diretas de textura (com SkinsRestorer) ou Base64 (`value` + `signature`):

```yaml
version: 34

skins:
  steve:
    display-name: '&fSteve'
    skin: 'MHF_Steve'
  # cavaleiro:
  #   display-name: '&bCavaleiro Real'
  #   skin: 'https://example.com/cavaleiro.png'
  #   variant: 'CLASSIC' # ou 'SLIM'
```
