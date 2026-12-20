# Comandos e Permissões

> **Idioma**: Português (Brasil) | [English](../en/Commands-and-Permissions.md)

O PlayerDoll usa **duas camadas de controle de acesso**:
1. **Permissões de Comando** — nós Bukkit que definem quais subcomandos `/doll` o jogador pode ver e executar.
2. **Acesso à Doll** — autorização por doll concedida por ser o **dono da Doll**, via **`/doll gset`** (todos os jogadores) ou **`/doll pset`** (override para um jogador específico), ou ignorada usando **`/dollmanage`** (OP por padrão).

---

## Permissões Base e Administrativas

| Permissão | Descrição | Padrão |
| --- | --- | --- |
| `playerdoll.doll` | Acesso a `/doll` e `/playerdoll:doll` | Todos (`true`) |
| `playerdoll.dollmanage` | Acesso a `/dollmanage` e `/playerdoll:dollmanage` (ignora checagens de dono/flag) | OP |
| `playerdoll.command.reload` | Acesso a `/doll misc reload config` | OP |
| `playerdoll.argument.create.skin` | Permissão avulsa para escolher skin no `/doll create` *(não incluída em wildcards)* | OP |
| `playerdoll.skin.url` | Permissão avulsa para aplicar skins por URL (`https://...`) via `/doll skin` *(requer SkinsRestorer)* | OP |

### Wildcards

| Permissão | Descrição |
| --- | --- |
| `playerdoll.command.*` | Concede todas as permissões de subcomandos `/doll` (exceto `playerdoll.argument.create.skin` e `playerdoll.command.reload`) |
| `playerdoll.globalflag.*` | Permite alternar todas as Flags Globais (`/doll set`) |
| `playerdoll.personalflag.*` | Permite alternar todas as Flags Pessoais (`/doll gset` / `/doll pset`) |

---

## Referência Completa de Comandos (Brigadier)

> Os comandos são registrados nativamente no Brigadier com tab-complete dinâmico e dicas no hover. Jogadores sem permissão não veem subcomandos restritos.

| Comando e Sintaxe | Permissão Necessária | Descrição e Notas |
| --- | --- | --- |
| `/doll create <nome>` | `playerdoll.command.create` | Cria uma nova Doll com skin padrão (máx. 15 caracteres, `[A-Za-z0-9_]`) |
| `/doll create <nome> <jogador>` | `playerdoll.command.create` + `playerdoll.argument.create.skin` | Cria uma Doll copiando o perfil/skin de um jogador online/conhecido |
| `/doll create <nome> extern <skin>` | `playerdoll.command.create` + `playerdoll.argument.create.skin` | Cria uma Doll buscando skin externa na API Mojang de forma **assíncrona** (timeout de 5s) |
| `/doll spawn <nome>` | `playerdoll.command.spawn` | Spawna uma Doll existente na sua posição (respeita `server-max-doll-spawn` e adiciona à whitelist se ativa) |
| `/doll despawn <doll>` | `playerdoll.command.despawn` | Desconecta uma Doll online e salva sua posição e config |
| `/doll remove <nome>` | `playerdoll.command.remove` | Remove permanentemente uma Doll (online ou offline). Se online, desconecta de forma limpa **sem matar nem dropar itens** e apaga `.yml`, `.dat` e `.dat_old` |
| `/doll give <nome> <jogador>` | `playerdoll.command.give` | Transfere a posse de uma Doll **offline** para outro jogador online |
| `/doll tp <doll> [center]` | `playerdoll.command.tp` | Teleporta a Doll até você; com `center`, alinha exatamente ao centro do bloco (`x.5, z.5`) |
| `/doll info [doll]` | `playerdoll.command.info` | Lista Dolls online ou exibe detalhes (afetado pela flag `hide_from_list`) |
| `/doll menu <doll>` | `playerdoll.command.menu` | Abre o painel de controle/informações da Doll (atalho: agachar + clique direito com mão vazia; inclui botão **Skin** no slot 5) |
| `/doll skin <doll> [skin \| url \| self \| reset]` | `playerdoll.command.skin` *(+ `playerdoll.skin.url` para URLs)* | Abre o **Menu de Skins** com 4 abas (Galeria SkinsRestorer, Customizadas & Favoritas, Catálogo `skins.yml`, Jogadores Online) ou aplica/reseta a skin diretamente |
| `/doll inv <doll>` | `playerdoll.command.inv` | Abre o GUI de mochila da Doll (snapshot com atalhos vanilla + botão no canto superior direito para o inventário real) |
| `/doll echest <doll>` | `playerdoll.command.echest` | Abre diretamente o Ender Chest da Doll |
| `/doll exp <doll> [all \| <níveis>] [asOrb]` | `playerdoll.command.exp` | Retira XP da Doll (padrão: `1` nível; adicione `asOrb` para dropar em orbes) |
| `/doll set <doll> [flag <bool>]` | `playerdoll.command.set` | Abre o GUI de configurações globais da Doll ou alterna uma Flag Global por comando |
| `/doll gset <doll> [flag <bool>]` | `playerdoll.command.gset` | Define permissões padrão da Doll para **todos os jogadores** (sobrescrito pelo `pset`) |
| `/doll pset <doll> <jogador> [flag <bool>]` | `playerdoll.command.pset` | Define overrides de permissão da Doll para um **jogador específico** |
| `/doll attack <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.attack` | Clique esquerdo (atacar/minerar) na direção da mira |
| `/doll use <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.use` | Clique direito (usar item/interagir/colocar bloco) na direção da mira |
| `/doll jump <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.jump` | Faz a Doll pular *(não suportado em `convert-player`)* |
| `/doll look <doll> <north\|south\|east\|west\|up\|down\|at <x y z>\|<yaw pitch>>` | `playerdoll.command.look` | Define a direção exata para onde a Doll olha |
| `/doll lookAt <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.look` | Faz a Doll acompanhar a entidade sob sua mira *(nota: no código checa `playerdoll.command.look`)* |
| `/doll turn <doll> <left\|right\|back\|<yaw pitch>>` | `playerdoll.command.turn` | Gira a cabeça da Doll relativamente à direção atual |
| `/doll move <doll> [forward\|backward\|left\|right]` | `playerdoll.command.move` | Move a Doll em uma direção (sem direção = para o movimento) |
| `/doll sneak <doll>` / `/doll unSneak <doll>` | `playerdoll.command.sneak` | Ativa/desativa o modo agachado |
| `/doll sprint <doll>` / `/doll unSprint <doll>` | `playerdoll.command.sprint` | Ativa/desativa o modo corrida |
| `/doll slot <doll> <1..9>` | `playerdoll.command.slot` | Seleciona o slot ativo da hotbar da Doll |
| `/doll swapHands <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.swap` | Troca os itens entre mão principal e mão secundária |
| `/doll drop <doll> [once \| continuous \| interval <ticks> \| all \| mainhand \| offhand \| helmet \| chestplate \| leggings \| boots]` | `playerdoll.command.drop` | Dropa 1 item (ou um slot específico de mão/armadura) |
| `/doll dropStack <doll> [once \| continuous \| interval <ticks>]` | `playerdoll.command.drop` | Dropa o pack inteiro do item |
| `/doll mount <doll>` | `playerdoll.command.mount` | Monta na entidade montável mais próxima (barco, carrinho, cavalo, etc.) |
| `/doll dismount <doll>` | `playerdoll.command.mount` | Desmonta do veículo atual *(nota: no código checa `playerdoll.command.mount`)* |
| `/doll stop <doll>` | `playerdoll.command.stop` | Interrompe todas as ações e movimentos da Doll |
| `/doll misc version` | `playerdoll.doll` | Exibe a versão ativa do PlayerDoll |
| `/doll misc reload config` | `playerdoll.command.reload` | Recarrega `config.yml`, `flag.yml`, `perm.yml`, `skins.yml` e arquivos de idioma em tempo real |

---

## Permissões de Flags Globais (`/doll set`)

| Permissão | Descrição |
| --- | --- |
| `playerdoll.globalflag.glow` | Ativa/desativa efeito brilhante (glowing) |
| `playerdoll.globalflag.gravity` | Ativa/desativa gravidade |
| `playerdoll.globalflag.hostility` | Define se mobs hostis atacam a Doll |
| `playerdoll.globalflag.hide_from_list` | Oculta a Doll na listagem do `/doll info` |
| `playerdoll.globalflag.invulnerable` | Torna a Doll imune a dano |
| `playerdoll.globalflag.join_at_start` | Spawna a Doll automaticamente ao iniciar o servidor |
| `playerdoll.globalflag.large_step_size` | Permite subir degraus de `1.0` bloco (em vez de `0.6`) |
| `playerdoll.globalflag.phantom` | Reseta automaticamente a estatística de insônia (`TIME_SINCE_REST`) para evitar Phantoms |
| `playerdoll.globalflag.pickable` | Permite coletar itens e orbes de XP próximos |
| `playerdoll.globalflag.pushable` | Permite que entidades empurrem/colidam com a Doll |
| `playerdoll.globalflag.real_player_tick_update` | Executa atualização de ticks como um jogador real |
| `playerdoll.globalflag.real_player_tick_action` | Agenda ações do ActionPack como um jogador real |

## Permissões de Flags Pessoais (`/doll gset` e `/doll pset`)

Todas seguem o padrão `playerdoll.personalflag.<flag>`:
- `admin` (acesso administrativo completo à doll), `hidden` (oculta a doll para jogadores não-OP),
- `attack`, `despawn`, `dismount`, `drop`, `echest`, `exp`, `gset`, `inv`, `jump`, `look`, `lookat`, `menu`, `mount`, `move`, `pset`, `set`, `skin`, `slot`, `sneak`, `spawn`, `sprint`, `stop`, `swap`, `tp`, `turn`, `unsneak`, `unsprint`, `use`.

---

## Dicas no Hover do Tab-Complete

Ao selecionar uma Doll no chat, o Brigadier exibe informações contextuais ao passar o mouse:

| Subcomandos | Informação exibida no Hover |
| --- | --- |
| `spawn`, `give`, `remove` | Nome do dono da Doll |
| `tp`, `despawn` | Coordenadas da Doll (`X, Y, Z`) |
| `look`, `turn` | Direção atual da mira |
| `slot` | Slot selecionado na hotbar (`1–9`) |
| `exp` | Nível atual de XP |
| `mount`, `dismount` | Se está montada em algum veículo |
| `sneak`, `unSneak` | Se está agachada |
| `sprint`, `unSprint` | Se está correndo |
| `set`, `gset` | Resumo das flags ativadas |
| `pset` | Jogadores com overrides configurados |
| Comandos de ação (`attack`, `use`, `drop`, etc.) | Itens segurados na mão principal e secundária |
