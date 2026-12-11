$ErrorActionPreference = 'Stop'
$workspace = $PSScriptRoot
$portable = Get-ChildItem -LiteralPath (Join-Path $workspace '.tools') -Directory -Filter 'node-*-win-x64' -ErrorAction SilentlyContinue | Select-Object -First 1
if ($portable) { $env:PATH = $portable.FullName + ';' + $env:PATH }
if (-not (Get-Command node -ErrorAction SilentlyContinue)) { throw 'Instale Node.js LTS para executar a prévia.' }
Set-Location (Join-Path $workspace 'frontend')
if (-not (Test-Path -LiteralPath node_modules)) { & npm.cmd ci; if ($LASTEXITCODE -ne 0) { throw 'Falha ao instalar dependências.' } }
& npm.cmd run dev
