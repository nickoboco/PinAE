param(
    [string]$ProcessStudioDir
)

$ErrorActionPreference = "Stop"

$jarSource = Join-Path $PSScriptRoot "AE-PinData\ae-pin-data.jar"
if (-not (Test-Path $jarSource)) {
    $jarSource = Join-Path $PSScriptRoot "build\ae-pin-data.jar"
}
if (-not (Test-Path $jarSource)) {
    throw "ae-pin-data.jar not found next to install.ps1 (expected AE-PinData\ae-pin-data.jar)."
}

if (-not $ProcessStudioDir) {
    $candidates = @(
        $env:PROCESS_STUDIO_HOME,
        "C:\Program Files\AutomationEdge\process-studio",
        "C:\AutomationEdge\process-studio",
        "D:\AutomationEdge\process-studio",
        (Join-Path $PSScriptRoot "process-studio")
    ) | Where-Object { $_ -and (Test-Path (Join-Path $_ "psplugins")) }

    if ($candidates.Count -gt 0) {
        $ProcessStudioDir = $candidates[0]
    } else {
        $ProcessStudioDir = Read-Host "Informe o caminho da pasta process-studio (ex: C:\AutomationEdge\process-studio)"
    }
}

$psPluginsDir = Join-Path $ProcessStudioDir "psplugins"
if (-not (Test-Path $psPluginsDir)) {
    throw "Pasta 'psplugins' nao encontrada em '$ProcessStudioDir'. Verifique o caminho do Process Studio."
}

$targetDir = Join-Path $psPluginsDir "AE-PinData"
New-Item -ItemType Directory -Force -Path $targetDir | Out-Null
$targetJar = Join-Path $targetDir "ae-pin-data.jar"
Copy-Item -Force $jarSource $targetJar

Write-Host "AE-PinData instalado com sucesso em: $targetJar" -ForegroundColor Green
Write-Host "Feche e abra novamente o AutomationEdge Process Studio para ativar o plugin." -ForegroundColor Yellow
