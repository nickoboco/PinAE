# PinAE

> Plugin não oficial para **AutomationEdge Process Studio** (PS Framework v4 / Process Studio 8.5+) que permite **fixar (pin)** os dados capturados no **Preview Data** diretamente em um step **Data Grid** pré-configurado — inspirado no *Pin Data* do n8n.

*[Read in English below](#english)*

<img width="800" height="412" alt="ezgif-1796f272cb74381f" src="https://github.com/user-attachments/assets/7be57277-d863-416c-bc19-2b4c804c01b2" />


Ideal para desenvolvimento de workflows com muitas chamadas de API ou cargas demoradas: rode a coleta uma vez, fixe o resultado em um `Data Grid`, desative os steps anteriores e continue desenvolvendo e testando os próximos steps instantaneamente sem re-executar o início do fluxo.

---

## Recursos (Português - Brasil)

- **Botão `📌 PinAE -> Data Grid` na aba Preview Data**: lê todas as colunas (`String`, `Number`, `BigNumber`, `Integer`, `Date`, `Boolean`, incluindo valores `null` e storage normal/binário) e todas as linhas visíveis no preview.
- **Menu de contexto no canvas (`📌 PinAE: Fixar Preview em Data Grid`)**: ao clicar com o botão direito sobre um step que já possui dados de preview/debug, cria um novo step `PinAE - <NomeDoStep>` do tipo `Data Grid` logo abaixo no fluxo, sem alterar os hops existentes.
- **Compatibilidade nativa**: gera metadados reais de `Data Grid` via `PluginRegistry` do Process Studio (não exige alterar os arquivos `.jar` originais da instalação).

## Instalação (usuário final)

### Opção 1 — Instalador automático (Windows)

1. Baixe o arquivo `pinae-v<versão>.zip` na aba **[Releases](https://github.com/nickoboco/PinAE/releases)**.
2. Extraia o `.zip` em uma pasta temporária.
3. Feche o **AutomationEdge Process Studio** completamente.
4. Execute **`install.bat`** (ou via PowerShell: `powershell -ExecutionPolicy Bypass -File .\install.ps1 -ProcessStudioDir "C:\caminho\para\process-studio"`).
5. Abra o Process Studio novamente.

### Opção 2 — Instalação manual

> **Por que usar `lib_ext\` e não `psplugins\`?** O *Sync Plugins* do AutomationEdge apaga qualquer pasta em `psplugins\` que não faça parte do catálogo oficial do servidor. Colocando o JAR diretamente em `lib_ext\` e registrando via `-DKETTLE_PLUGIN_CLASSES`, o plugin sobrevive ao Sync Plugins e às atualizações automáticas.

1. Baixe `pinae-v<versão>.zip` (ou `pinae.jar`) em **[Releases](https://github.com/nickoboco/PinAE/releases)**.
2. Copie o arquivo `pinae.jar` **diretamente** para dentro de:
   ```text
   <pasta-do-process-studio>\lib_ext\pinae.jar
   ```
   *(Não coloque dentro de subpastas em `lib_ext\`, pois `bin\process-studio.bat` usa `lib_ext\*`.)*
3. Em `<pasta-do-process-studio>\bin\set-process-studio-env.bat` *(arquivo preservado pelos updates automáticos do AutomationEdge)*, adicione ao final:
   ```bat
   set "CUSTOM_PLUGIN_CLASSES=com.automationedge.ps.plugins.pinae.PinAEPreviewToolbarExtension,com.automationedge.ps.plugins.pinae.PinAEStepContextMenuExtension"
   if "%PROCESS_STUDIO_DI_JAVA_OPTIONS%"=="" set "PROCESS_STUDIO_DI_JAVA_OPTIONS=-Xms1024m -Xmx2048m %PROXY_DETAILS%"
   set "PROCESS_STUDIO_DI_JAVA_OPTIONS=%PROCESS_STUDIO_DI_JAVA_OPTIONS% -DKETTLE_PLUGIN_CLASSES=%CUSTOM_PLUGIN_CLASSES%"
   ```
   *(Se já existir `CUSTOM_PLUGIN_CLASSES`, apenas acrescente as classes acima separadas por vírgula.)*
4. Caso existam pastas antigas (`psplugins\AE-PinData`, `psplugins\PinAE` ou `lib_ext\PinAE`), remova-as.
5. Reinicie o Process Studio.

> **Importante:** nunca substitua o `pinae.jar` com o Process Studio aberto. Feche o programa antes de instalar ou atualizar.

## Como usar

1. Execute um **Preview** de qualquer workflow no Process Studio.
2. Na aba **Preview Data**, clique no botão **`📌 PinAE -> Data Grid`** na barra de ferramentas da aba de preview (ou clique com o botão direito no step e escolha **`📌 PinAE: Fixar Preview em Data Grid`**).
3. Um novo step **`PinAE - <NomeDoStep>`** (`Data Grid`) será criado no canvas com todos os campos, formatos e linhas preenchidos.
4. Desative/desconecte os steps de entrada anteriores se quiser iterar rápido nos próximos steps a partir dos dados fixados.

## Como compilar a partir do código-fonte

### Pré-requisitos

- **JDK 21** (`javac` / `jar` disponíveis no `JAVA_HOME` ou `PATH`)
- Instalação local do **AutomationEdge Process Studio** (usada apenas em tempo de compilação para resolver `lib\*` e `libswt\win64\*`; as bibliotecas proprietárias não fazem parte deste repositório)

### Build + deploy local

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 -ProcessStudioDir "C:\caminho\para\process-studio"
```

Ou definindo a variável `PROCESS_STUDIO_HOME` e gerando também o `.zip` de release:

```powershell
$env:PROCESS_STUDIO_HOME = "C:\caminho\para\process-studio"
powershell -ExecutionPolicy Bypass -File .\build.ps1 -CreateReleaseZip
```

Os artefatos gerados ficam em `build\pinae.jar` e `build\release\pinae-v1.1.2.zip`.

## Estrutura do projeto

```text
PinAE/
├── src/com/automationedge/ps/plugins/pinae/
│   ├── PinAEPreviewToolbarExtension.java   # Botão na barra do Preview Data
│   ├── PinAEStepContextMenuExtension.java  # Item no menu de contexto do step
│   └── PinAEService.java                   # Conversão de schema/linhas e criação do Data Grid
├── test/
│   └── PinAESmokeTest.java                 # Smoke test de registro e round-trip de Data Grid
├── build.ps1                               # Compilação, empacotamento JAR/ZIP e deploy local
├── install.ps1 / install.bat               # Instalador para usuários finais
└── LICENSE                                 # Licença MIT
```

## Aviso Legal

Este projeto é independente, open source e não oficial — não possui vínculo, patrocínio ou manutenção pela AutomationEdge.

---

## English

> Unofficial plugin for **AutomationEdge Process Studio** (PS Framework v4 / Process Studio 8.5+) that lets you **pin** captured **Preview Data** straight into a pre-configured **Data Grid** step — inspired by n8n's *Pin Data*.

### Features

- **`PinAE -> Data Grid` toolbar button**: captures all visible preview columns (`String`, `Number`, `BigNumber`, `Integer`, `Date`, `Boolean`, including `null`s and normal/binary-string storage) and rows.
- **Canvas step context menu (`PinAE: Fixar Preview em Data Grid`)**: right-click any step with captured preview/debug rows to insert a `PinAE - <StepName>` `Data Grid` step right below it without altering existing hops.
- **Non-invasive**: installed cleanly into `lib_ext\pinae.jar` and registered via `KETTLE_PLUGIN_CLASSES` so AutomationEdge Plugin Sync never overwrites or deletes it.

### Quick Install

1. Download `pinae-v<version>.zip` from **[Releases](https://github.com/nickoboco/PinAE/releases)**.
2. Extract it, close AutomationEdge Process Studio completely, and run `install.bat` (installs `pinae.jar` into `lib_ext\` and registers `KETTLE_PLUGIN_CLASSES` in `bin\set-process-studio-env.bat`, surviving AE Plugin Sync and auto-updates).
3. Reopen Process Studio.

## Licença / License

Distribuído sob a licença [MIT](LICENSE).
