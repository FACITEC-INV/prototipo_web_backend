param(
    [string]$RaspberryPath = 'D:\workspace_py\proyecto_sensores\prototipo_raspberry',
    [string]$FrontendPath = 'D:\workspace_web\prototipo_web_frontend'
)
$ErrorActionPreference = 'Stop'
$backendPath = Split-Path $PSScriptRoot -Parent
$containerName = 'water-language-test-db'
$pythonPath = Join-Path $RaspberryPath '.venv\Scripts\python.exe'
if (-not (Test-Path -LiteralPath $pythonPath)) {
    throw 'Create the Raspberry .venv and install requirements.txt before running this script.'
}
$existing = docker ps -a --filter "name=^/$containerName$" --format '{{.Names}}'
if ($existing) { throw "Container $containerName already exists; choose another test session or stop it explicitly." }
$created = $false
try {
    docker run --name $containerName -d -e POSTGRES_USER=water_test `
        -e POSTGRES_PASSWORD=local_test_only -e POSTGRES_DB=water_language_test `
        -p 127.0.0.1:55439:5432 postgres:16-alpine3.20 | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not start disposable PostgreSQL.' }
    $created = $true
    $ready = $false
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        docker exec $containerName pg_isready -U water_test -d water_language_test *> $null
        if ($LASTEXITCODE -eq 0) { $ready = $true; break }
        Start-Sleep -Seconds 1
    }
    if (-not $ready) { throw 'PostgreSQL did not become ready.' }
    Push-Location $RaspberryPath
    try {
        & $pythonPath -m unittest -v test_reading_contract test_experimental test_schema_migration
        if ($LASTEXITCODE -ne 0) { throw 'Raspberry tests failed.' }
    } finally { Pop-Location }
    Push-Location $FrontendPath
    try {
        node --test tests/contracts.test.mjs
        if ($LASTEXITCODE -ne 0) { throw 'Frontend tests failed.' }
    } finally { Pop-Location }
    Push-Location $backendPath
    try {
        & .\mvnw.cmd '-Dcontract.integration=true' "-Dcontract.pi=$RaspberryPath" "-Dcontract.frontend=$FrontendPath" test
        if ($LASTEXITCODE -ne 0) { throw 'Backend or live communication tests failed.' }
    } finally { Pop-Location }
} finally {
    # This exact disposable container was created above; no existing database is touched.
    if ($created) { docker rm -f $containerName | Out-Null }
}
