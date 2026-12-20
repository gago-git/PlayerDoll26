# PlayerDoll (PlayerDoll26)
Plugin standalone de Fake Player para **Paper, Purpur, Spigot e Folia** (`26.1`–`26.4.1`) `[Java 25+]`

[Modrinth](https://modrinth.com/plugin/playerdoll)

Documentação (Wiki): **[Wiki em Português](./docs/pt-BR/Home.md)** | **[English Wiki](./docs/en/Home.md)** | [CHANGELOG.md](./CHANGELOG.md)

> **Procurando Minecraft `1.21.0`–`1.21.11` (Java 21)?** Use a linha de release **`v3.1.x`** (`PlayerDoll-3.1.0.jar`, `release/3.0-1.21.0-1.21.11`). A versão **`4.0.0`** é dedicada ao **Minecraft `26.1`–`26.4.1`** (**Java 25+**, server jars desofuscados).

## Aviso do Fork

Este repositório é um fork mantido do projeto original:

- Projeto original: https://github.com/sjavi4/PlayerDoll
- Autor original: `sjavi4`
- Maintainer do fork: `gago-git`

Notas de atribuição e publicação:

- `NOTICE.md` / `NOTICE.en.md`
- `CREDITS.md` / `CREDITS.en.md`

## Versões Suportadas (`v4.0.0`)

- **Minecraft**: **26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 e 26.4.1**
- **Plataformas**: Paper, Purpur, Spigot e Folia (`26.1.2`, `26.2`, `26.3`)
- **Java**: **Java 25+**
- **Versão atual**: **4.0.0**

### Módulos NMS Desofuscados Ativos (`26.1`–`26.4.1`)

- `Addon-Doll-v26_1` (`26.1`, `26.1.1`, `26.1.2` — protocolo `775`)
- `Addon-Doll-v26_2` (`26.2` — protocolo `776`)
- `Addon-Doll-v26_3` (`26.3` — protocolo `777`)
- `Addon-Doll-v26_4` (`26.4` protocolo `778`, `26.4.1` protocolo `779`)
- `Addon-Wrapper-26` (compartilhado em `26.1`–`26.4.1`)
- `Addon-Folia` (embutido no JAR universal e extraído automaticamente apenas no Folia)

## Aviso

**Este plugin depende muito de NMS. Pequenas mudanças da Mojang ou do server jar podem quebrar compatibilidade. Teste sempre em um servidor de homologação antes de usar em produção.**

## Como Usar

### Instalação Rápida (1 Único JAR Universal — 26.x Desofuscado)

A partir do Minecraft `26.1`, os server jars são distribuídos **desofuscados** no Paper, Purpur, Spigot e Folia — a `v4.0.0` oferece **1 único JAR universal** para todas as plataformas:

1. Baixe **`PlayerDoll-4.0.0.jar`** e coloque na pasta `plugins/`.
2. Inicie o servidor com **Java 25+**. Ao iniciar, o PlayerDoll faz tudo automaticamente:
   - Detecta a versão do Minecraft (`26.1`–`26.4.1`, suportando tanto o formato `<mc>.build.<n>-<canal>` do Paper quanto `-R0.1-SNAPSHOT` do Spigot) e a plataforma (`Folia` vs `Paper`/`Purpur`/`Spigot`);
   - Extrai **apenas** os 2 addons exatos (ou 3 no Folia, incluindo `Addon-Folia.jar`) em `plugins/PlayerDoll/addon/` (removendo arquivos antigos em upgrades ou migrações);
   - Salva o estado em cache para que os próximos restarts subam em uma única linha limpa (`Ready`).

> **Nota sobre Minecraft `26.3+`:** A Mojang alterou o valor padrão de `white-list` no `server.properties` para `true`. Verifique a configuração da whitelist do seu servidor ao spawnar dolls.

### Atualizando da `v3.x`

1. Substitua o `PlayerDoll-*.jar` antigo na pasta `plugins/` por **`PlayerDoll-4.0.0.jar`** (os addons `1.21.x` antigos são removidos automaticamente no boot).
2. Mantenha seus arquivos existentes em `plugins/PlayerDoll/doll/*.yml`.
3. Para recarregar as configurações sem reiniciar o servidor, use `/doll misc reload config`.

### Em jogo

1. Jogadores sem permissão não verão os comandos/argumentos correspondentes.
2. Famílias de comandos principais:
   - `/doll` ou `/playerdoll:doll`
   - `/dollmanage` ou `/playerdoll:dollmanage` *(OP por padrão; ignora checagens de dono/permissão individual)*
3. Fluxo básico:
   - Criar uma doll: `/doll create <nome> [skin | extern <jogador>]`
   - Spawnar uma doll: `/doll spawn <nome>`
   - Despawnar uma doll: `/doll despawn <nome>`
   - Trocar skin / abrir Menu de Skins: `/doll skin <nome>` (ou `/doll skin <nome> <skin|url|self|reset>` — suporta integração opcional com **SkinsRestorer v15** para skins customizadas/URL/jogadores e catálogo `skins.yml`)
   - Remover permanentemente: `/doll remove <nome>` *(funciona com a doll online ou offline, limpando `world/players/data/*.dat`)*
   - Configurar permissões/flags: `/doll set <nome>` (config da doll), `/doll gset <nome>` (todos os jogadores), `/doll pset <nome> <jogador>` (override por jogador)
   - Recarregar configs: `/doll misc reload config`

## Build (JDK 25+)

O repositório já inclui o Apache Maven Wrapper (`mvnw` / `mvnw.cmd`):

```powershell
.\mvnw.cmd clean package -DskipTests
```

Pré-requisito: instalar localmente os artefatos Spigot `26.1.2`, `26.2`, `26.3` e `26.4.1` no `~/.m2` usando o Spigot `BuildTools.jar` com JDK 25.

O JAR universal final é gerado em `Output_Addons/PlayerDoll-4.0.0.jar`.
