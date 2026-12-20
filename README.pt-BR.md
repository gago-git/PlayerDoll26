# PlayerDoll (PlayerDoll26)
Plugin standalone de Fake Player para **Paper, Purpur, Spigot e Folia** (`1.21.0`–`1.21.11`) `[Java 21+]`

[Modrinth](https://modrinth.com/plugin/playerdoll)

Documentação (Wiki): **[Wiki em Português](./docs/pt-BR/Home.md)** | **[English Wiki](./docs/en/Home.md)** | [CHANGELOG.md](./CHANGELOG.md)

## Aviso do Fork

Este repositório é um fork mantido do projeto original:

- Projeto original: https://github.com/sjavi4/PlayerDoll
- Autor original: `sjavi4`
- Maintainer do fork: `gago-git`

Notas de atribuição e publicação:

- `NOTICE.md` / `NOTICE.en.md`
- `CREDITS.md` / `CREDITS.en.md`

## Versões Suportadas (Linha Unificada `1.21.x`)

- **Minecraft**: **1.21.0 até 1.21.11** (`1.21`, `1.21.1`, `1.21.2`, `1.21.3`, `1.21.4`, `1.21.5`, `1.21.6`, `1.21.7`, `1.21.8`, `1.21.9`, `1.21.10`, `1.21.11`)
- **Plataformas**: Paper, Purpur, Spigot e Folia
- **Java**: **Java 21+**
- **Versão atual**: **3.1.0** *(para Minecraft `26.1`–`26.4.1` em Java 25+, consulte a linha `v4.0.0`)*

### Módulos NMS ativos (`1.21.0`–`1.21.11`)

- `Addon-Doll-v1_21_0-1_21_1` (`1.21`, `1.21.1`) + `Addon-Wrapper-1_20_2-1_21_1`
- `Addon-Doll-v1_21_2-1_21_3` (`1.21.2`, `1.21.3`) + `Addon-Wrapper-1_21_2-1_21_4`
- `Addon-Doll-v1_21_4` (`1.21.4`) + `Addon-Wrapper-1_21_2-1_21_4`
- `Addon-Doll-v1_21_5` (`1.21.5`) + `Addon-Wrapper-1_21_5`
- `Addon-Doll-v1_21_6A` (`1.21.6`) + `Addon-Wrapper-1_21_6`
- `Addon-Doll-v1_21_7-1_21_8` (`1.21.7`, `1.21.8`) + `Addon-Wrapper-1_21_7_1_21_8`
- `Addon-Doll-v1_21_9` (`1.21.9`) + `Addon-Wrapper-1_21_9`
- `Addon-Doll-v1_21_10` (`1.21.10`) + `Addon-Wrapper-1_21_10`
- `Addon-Doll-v1_21_11` (`1.21.11`) + `Addon-Wrapper-1_21_11`
- `Addon-Folia` (embutido automaticamente no JAR de Folia)

## Principais Novidades na `v3.1.0`

- **Integração Opcional com SkinsRestorer v15**: detecta o SkinsRestorer automaticamente (`softdepend`, sem dependência obrigatória) e aplica skins ao vivo sem desconectar a Doll, com fallback automático para *Soft Respawn* quando o SkinsRestorer não está presente ou no Folia.
- **Menu Interativo de Skins com 4 Abas (`/doll skin <doll>`)**: navegue pela Galeria do SkinsRestorer (~93 skins), Skins Customizadas & Favoritas do SkinsRestorer, Catálogo do Servidor (`skins.yml`) e Jogadores Online — além de botões rápidos (*Usar Minha Skin*, *Digitar Nome/URL*, *Resetar Skin*).
- **Camadas Externas da Skin (`0x7F`)**: corrige pernas/braços pretos e falta da 2ª camada em todas as versões `1.21.0`–`1.21.11`.
- **1 Único JAR Universal (`PlayerDoll-3.1.0.jar`)**: um único arquivo funciona automaticamente em **Paper, Purpur, Spigot e Folia** (`1.21.0`–`1.21.11`), extraindo **apenas** os 2–3 addons compatíveis com a versão, o mapeamento e a plataforma do servidor, com console colorido e inicialização em uma única linha limpa nos restarts seguintes.

## Aviso

**Este plugin depende muito de NMS. Pequenas mudanças da Mojang ou do server jar podem quebrar compatibilidade. Teste sempre em um servidor de homologação antes de usar em produção.**

## Como Usar

### Instalação Rápida (1 Único JAR Universal — 100% Automático)

Não é preciso escolher plataforma, baixar addons separados nem configurar mapeamento manualmente — a `v3.1.0` traz **um único JAR universal** para Paper, Purpur, Spigot e Folia (`1.21.0`–`1.21.11`):

1. Baixe **`PlayerDoll-3.1.0.jar`** e coloque na pasta `plugins/` do servidor.
2. Inicie o servidor. Ao iniciar, o PlayerDoll faz tudo automaticamente:
   - Detecta a versão do Minecraft (`1.21.0`–`1.21.11`), o mapeamento em runtime (`mojang` vs `spigot`) e a plataforma (`Paper`/`Purpur`/`Spigot`/`Folia`);
   - Extrai **apenas** os 2 addons exatos (ou 3 no Folia, incluindo `Addon-Folia.jar`) em `plugins/PlayerDoll/addon/` (limpando arquivos antigos em upgrades ou migrações de plataforma);
   - Salva o estado em cache para que reinicializações futuras tenham console limpo.

### Atualizando de versões antigas

1. Substitua o `PlayerDoll-*.jar` antigo na pasta `plugins/` pelo novo JAR unificado (os addons embutidos são atualizados automaticamente ao iniciar).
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
   - Trocar skin da doll (GUI ou comando): `/doll skin <nome> [skin | url | self | reset]`
   - Despawnar uma doll: `/doll despawn <nome>`
   - Remover permanentemente: `/doll remove <nome>` *(funciona com a doll online ou offline)*
   - Configurar permissões/flags: `/doll set <nome>` (config da doll), `/doll gset <nome>` (todos os jogadores), `/doll pset <nome> <jogador>` (override por jogador)
   - Recarregar configs: `/doll misc reload config`

## Build (JDK 21+)

O repositório já inclui o Apache Maven Wrapper (`mvnw` / `mvnw.cmd`):

```powershell
.\mvnw.cmd clean package -DskipTests
```

O JAR universal final é gerado em `Output_Addons/PlayerDoll-3.1.0.jar`.
