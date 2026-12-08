# AE-PinData

Plugin para **AutomationEdge Process Studio** (PS Framework v4 / Process Studio 8.5+) que permite **fixar (pin)** os dados capturados no **Preview Data** diretamente em um step **Data Grid** pré-configurado — inspirado no *Pin Data* do n8n.

Ideal para desenvolvimento de workflows com muitas chamadas de API ou cargas demoradas: rode a coleta uma vez, fixe o resultado em um `Data Grid`, desative os steps anteriores e continue desenvolvendo e testando os próximos steps instantaneamente sem re-executar o início do fluxo.

## Funcionalidades

- **Botão `Pin -> Data Grid` na aba Preview Data**: lê todas as colunas (tipos `String`, `Number`, `BigNumber`, `Integer`, `Date`, `Boolean`, incluindo valores `null` e storage normal/binário) e todas as linhas visíveis no preview.
- **Menu de contexto no canvas (`Fixar Preview em Data Grid (...)`)**: ao clicar com o botão direito sobre um step que já possui dados de preview/debug, cria um novo step `Pinned - <NomeDoStep>` do tipo `Data Grid` logo abaixo no fluxo, sem alterar os hops existentes.
- **Compatibilidade nativa**: gera metadados reais de `Data Grid` via `PluginRegistry` do Process Studio (não exige alterar os arquivos `.jar` originais da instalação).

## Instalação (usuário final)

### Opção 1 — Instalador automático (Windows)

1. Baixe o arquivo `AE-PinData-v1.0.0.zip` na página de [Releases](https://github.com/nickoboco/ae-pin-data/releases).
2. Extraia o `.zip` em uma pasta temporária.
3. Feche o **AutomationEdge Process Studio** completamente.
4. Execute **`install.bat`** (ou via PowerShell: `powershell -ExecutionPolicy Bypass -File .\install.ps1 -ProcessStudioDir "C:\caminho\para\process-studio"`).
5. Abra o Process Studio novamente.

### Opção 2 — Instalação manual

1. Baixe `AE-PinData-v1.0.0.zip` (ou `ae-pin-data.jar`) em [Releases](https://github.com/nickoboco/ae-pin-data/releases).
2. Copie a pasta `AE-PinData` (contendo `ae-pin-data.jar`) para dentro de:
   ```text
   <pasta-do-process-studio>\psplugins\AE-PinData\ae-pin-data.jar
   ```
3. Reinicie o Process Studio.

> **Importante:** nunca substitua o `ae-pin-data.jar` com o Process Studio aberto. Feche o programa antes de instalar ou atualizar.

## Como usar

1. Execute um **Preview** de qualquer workflow no Process Studio.
2. Na aba **Preview Data**, clique no botão **`Pin -> Data Grid`** na barra de ferramentas da aba de preview (ou clique com o botão direito no step e escolha **`Fixar Preview em Data Grid`**).
3. Um novo step **`Pinned - <NomeDoStep>`** (`Data Grid`) será criado no canvas com todos os campos, formatos e linhas preenchidos.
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

Os artefatos gerados ficam em `build\ae-pin-data.jar` e `build\release\AE-PinData-v1.0.0.zip`.

## Estrutura do projeto

```text
ae-pin-data/
├── src/com/automationedge/ps/plugins/pindata/
│   ├── PinDataPreviewToolbarExtension.java   # Botão na barra do Preview Data
│   ├── PinDataStepContextMenuExtension.java  # Item no menu de contexto do step
│   └── PinDataService.java                   # Conversão de schema/linhas e criação do Data Grid
├── test/
│   └── PinDataSmokeTest.java                 # Smoke test de registro e round-trip de Data Grid
├── build.ps1                                 # Compilação, empacotamento JAR/ZIP e deploy local
├── install.ps1 / install.bat                 # Instalador para usuários finais
└── LICENSE                                   # Licença MIT
```

## Licença

Distribuído sob a licença [MIT](LICENSE).
