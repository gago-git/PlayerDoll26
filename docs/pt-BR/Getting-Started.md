# Primeiros Passos e Instalação

> **Idioma**: Português (Brasil) | [English](../en/Getting-Started.md)

## Versões Suportadas (`v3.1.0` — Linha Java 21+)

O PlayerDoll26 `v3.1.0` exige **Java 21+** e suporta toda a linha **Minecraft `1.21.0` até `1.21.11`**:

| Versão Minecraft | Paper / Purpur | Spigot | Folia | Módulos NMS Ativos |
| --- | :---: | :---: | :---: | --- |
| `1.21` / `1.21.1` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_0-1_21_1` + `Addon-Wrapper-1_20_2-1_21_1` |
| `1.21.2` / `1.21.3` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_2-1_21_3` + `Addon-Wrapper-1_21_2-1_21_4` |
| `1.21.4` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_4` + `Addon-Wrapper-1_21_2-1_21_4` |
| `1.21.5` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_5` + `Addon-Wrapper-1_21_5` |
| `1.21.6` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_6A` + `Addon-Wrapper-1_21_6` |
| `1.21.7` / `1.21.8` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_7-1_21_8` + `Addon-Wrapper-1_21_7_1_21_8` |
| `1.21.9` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_9` + `Addon-Wrapper-1_21_9` |
| `1.21.10` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_10` + `Addon-Wrapper-1_21_10` |
| `1.21.11` | ✓ | ✓ | ✓ | `Addon-Doll-v1_21_11` + `Addon-Wrapper-1_21_11` |

> Usando **Minecraft `26.1`–`26.4.1`** em **Java 25+**? Use a linha `v4.0.x` (`PlayerDoll-4.0.0.jar`). Sempre teste em um servidor de homologação antes de levar para produção.

---

## Instalação Rápida (1 Único JAR Universal — 100% Automático)

Você **não** precisa escolher plataforma, baixar addons separados nem configurar mapeamentos Mojang/Spigot manualmente. O **`PlayerDoll-3.1.0.jar`** funciona automaticamente em **Paper, Purpur, Spigot e Folia**:

### Passo a passo
1. Baixe **`PlayerDoll-3.1.0.jar`** e coloque na pasta `plugins/`.
2. *(Opcional)* Instale o **SkinsRestorer v15** para atualização de skin ao vivo sem desconectar a Doll, galeria de ~93 skins recomendadas e skins customizadas/URL.
3. Inicie o servidor. Na inicialização, o PlayerDoll faz tudo automaticamente:
   - Detecta a versão exata do Minecraft (`1.21.0`–`1.21.11`), o mapeamento em runtime (`mojang` vs `spigot`) e a plataforma (`PAPERSERIES`, `SPIGOT` ou `FOLIA`);
   - Extrai **apenas** os 2 addons compatíveis (ou 3 no Folia, incluindo `Addon-Folia.jar`) em `plugins/PlayerDoll/addon/` e limpa arquivos obsoletos em upgrades ou migrações de servidor;
   - Salva o estado em `.bundled-state.properties` para que os próximos restarts subam em uma única linha limpa (`Ready`).

---

## Atualizando de Versões Anteriores

1. Pare o servidor e remova o `PlayerDoll-*.jar` antigo de dentro de `plugins/`.
2. Coloque **`PlayerDoll-3.1.0.jar`** em `plugins/` (mantenha seus arquivos existentes em `plugins/PlayerDoll/doll/*.yml`).
3. Inicie o servidor — os addons embutidos e configs (`version: 34`) serão atualizados automaticamente.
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
