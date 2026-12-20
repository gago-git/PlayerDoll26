# Primeiros Passos e Instalação

> **Idioma**: Português (Brasil) | [English](../en/Getting-Started.md)

## Versões Suportadas (`v4.0.0` — Linha Java 25+ Desofuscada)

O PlayerDoll26 `v4.0.0` exige **Java 25+** e suporta **Minecraft `26.1` até `26.4.1`** (bytecode 100% desofuscado em Paper, Purpur, Spigot e Folia):

| Versão Minecraft | Protocolo | Paper / Purpur | Spigot | Folia | Módulos NMS Ativos |
| --- | :---: | :---: | :---: | :---: | --- |
| `26.1` / `26.1.1` / `26.1.2` | `775` | ✓ | ✓ | ✓ | `Addon-Doll-v26_1` + `Addon-Wrapper-26` |
| `26.2` | `776` | ✓ | ✓ | ✓ | `Addon-Doll-v26_2` + `Addon-Wrapper-26` |
| `26.3` | `777` | ✓ | ✓ | ✓ | `Addon-Doll-v26_3` + `Addon-Wrapper-26` |
| `26.4` / `26.4.1` | `778` / `779` | ✓ | ✓ | — | `Addon-Doll-v26_4` + `Addon-Wrapper-26` |

> Usando **Minecraft `1.21.0`–`1.21.11`** em **Java 21+**? Use a linha `v3.1.x` (`PlayerDoll-3.1.0.jar`). Sempre teste em um servidor de homologação antes de levar para produção.

---

## Instalação Rápida (1 Único JAR Universal — 100% Automático)

Você **não** precisa escolher plataforma nem baixar addons separados. O **`PlayerDoll-4.0.0.jar`** funciona automaticamente em **Paper, Purpur, Spigot e Folia**:

### Passo a passo
1. Baixe **`PlayerDoll-4.0.0.jar`** e coloque na pasta `plugins/`.
2. *(Opcional)* Instale o **SkinsRestorer** para atualização de skin ao vivo sem desconectar a Doll, galeria de ~93 skins recomendadas e skins customizadas/URL.
3. Inicie o servidor em **Java 25+**. Na inicialização, o PlayerDoll faz tudo automaticamente:
   - Detecta a versão exata do Minecraft (`26.1`–`26.4.1`) e a plataforma (`PAPERSERIES`, `SPIGOT` ou `FOLIA`);
   - Extrai **apenas** os 2 addons compatíveis (ou 3 no Folia, incluindo `Addon-Folia.jar`) em `plugins/PlayerDoll/addon/` e limpa arquivos antigos em upgrades ou migrações;
   - Salva o estado em `.bundled-state.properties` para que os próximos restarts subam em uma única linha limpa (`Ready`).

> **Nota sobre Minecraft `26.3+`:** A Mojang alterou o valor padrão de `white-list` no `server.properties` para `true`. Verifique a configuração da whitelist do seu servidor ao spawnar Dolls.

---

## Atualizando da `v3.x`

1. Pare o servidor e remova o `PlayerDoll-*.jar` antigo de dentro de `plugins/`.
2. Coloque **`PlayerDoll-4.0.0.jar`** em `plugins/` (mantenha seus arquivos existentes em `plugins/PlayerDoll/doll/*.yml`).
3. Inicie o servidor em **Java 25+** — os addons `1.21.x` antigos são removidos automaticamente no primeiro boot.
4. Para recarregar `config.yml`, `flag.yml`, `perm.yml`, `skins.yml` e arquivos de idioma sem reiniciar, execute:
   ```text
   /doll misc reload config
   ```

---

## Idiomas Embutidos

Defina `plugin-language` em `plugins/PlayerDoll/config.yml` (o arquivo é extraído automaticamente ao iniciar ou recarregar):

| Valor de `plugin-language` | Idioma | Status |
| --- | --- | --- |
| `default` | Inglês | Embutido |
| `pt_BR` ou `pt-br` | Português (Brasil) | Embutido |
| Personalizado (`<nome>`) | Qualquer arquivo colocado em `plugins/PlayerDoll/language/<nome>.yml` | Suportado |
