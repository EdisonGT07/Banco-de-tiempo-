$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$backendPath = Join-Path $root 'pasaporte-saberes'
$frontendPath = Join-Path $root 'frontend'

function Get-ConfiguredValue {
    param([string]$Name)

    foreach ($scope in 'Process', 'User', 'Machine') {
        $value = [System.Environment]::GetEnvironmentVariable($Name, $scope)
        if (-not [string]::IsNullOrWhiteSpace($value)) {
            return $value
        }
    }

    return $null
}

function Test-PortInUse {
    param([int]$Port)

    $listeners = @(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
    return $listeners.Count -gt 0
}

function Select-AvailablePort {
    param(
        [int]$PreferredPort,
        [int]$FallbackPort,
        [string]$ServiceName
    )

    foreach ($port in @($PreferredPort, $FallbackPort)) {
        if (-not (Test-PortInUse -Port $port)) {
            return $port
        }
    }

    throw "No hay un puerto libre para $ServiceName. Libera $PreferredPort o $FallbackPort y vuelve a ejecutar el script."
}

if (-not (Test-Path (Join-Path $backendPath 'mvnw.cmd'))) {
    throw "No se encontró mvnw.cmd en $backendPath."
}

if (-not (Get-Command npm.cmd -ErrorAction SilentlyContinue)) {
    throw 'No se encontró npm.cmd. Instala Node.js y asegúrate de que npm esté en PATH.'
}

$requiredSettings = @(
    'SUPABASE_DB_URL',
    'SUPABASE_DB_USER',
    'SUPABASE_DB_PASSWORD',
    'JWT_SECRET_BASE64',
    'DOC_PEPPER',
    'FIRMA_CLAVE',
    'PASAPORTE_BONO_INICIAL',
    'PASAPORTE_VIGENCIA_HANDSHAKE',
    'PASAPORTE_RATING_MINIMO_VALIDACION',
    'PASAPORTE_APRENDICES_MINIMOS_VALIDACION'
)
$missingSettings = @()

foreach ($name in $requiredSettings) {
    $value = Get-ConfiguredValue -Name $name
    if ([string]::IsNullOrWhiteSpace($value)) {
        $missingSettings += $name
    }
    else {
        [System.Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}

if ($missingSettings.Count -gt 0) {
    throw "Faltan variables requeridas: $($missingSettings -join ', '). Configúralas según la sección 'Variables de entorno' del README."
}

$storageSettings = @('SUPABASE_URL', 'SUPABASE_SERVICE_ROLE_KEY', 'SUPABASE_STORAGE_BUCKET')
$missingStorageSettings = @()

foreach ($name in $storageSettings) {
    $value = Get-ConfiguredValue -Name $name
    if ([string]::IsNullOrWhiteSpace($value)) {
        if ($name -ne 'SUPABASE_STORAGE_BUCKET') {
            $missingStorageSettings += $name
        }
    }
    else {
        [System.Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}

if ($missingStorageSettings.Count -gt 0) {
    Write-Warning "La carga de fotos requiere configurar: $($missingStorageSettings -join ', '). Consulta la sección 'Variables de entorno' del README."
}

$backendPort = Select-AvailablePort -PreferredPort 8080 -FallbackPort 8081 -ServiceName 'backend'
$frontendPort = Select-AvailablePort -PreferredPort 5173 -FallbackPort 5174 -ServiceName 'frontend'

$corsOrigins = Get-ConfiguredValue -Name 'CORS_ORIGINS'
if ([string]::IsNullOrWhiteSpace($corsOrigins)) {
    $corsOrigins = ''
}

$origins = @($corsOrigins -split ',' | ForEach-Object { $_.Trim() } | Where-Object { $_ })
if ($origins -match '\*') {
    throw 'CORS_ORIGINS no debe contener comodines. Usa orígenes locales explícitos.'
}

foreach ($origin in @("http://localhost:$frontendPort", "http://127.0.0.1:$frontendPort")) {
    if ($origins -notcontains $origin) {
        $origins += $origin
    }
}

[System.Environment]::SetEnvironmentVariable('CORS_ORIGINS', ($origins -join ','), 'Process')

$backendCommand = ".\mvnw.cmd '-Dspring-boot.run.arguments=--server.port=$backendPort' spring-boot:run"
Start-Process -FilePath 'powershell.exe' `
    -WorkingDirectory $backendPath `
    -ArgumentList @('-NoExit', '-Command', $backendCommand) | Out-Null

$frontendCommand = "`$env:VITE_API_PROXY_TARGET='http://localhost:$backendPort'; npm.cmd run dev -- --host 127.0.0.1 --port $frontendPort --strictPort"
Start-Process -FilePath 'powershell.exe' `
    -WorkingDirectory $frontendPath `
    -ArgumentList @('-NoExit', '-Command', $frontendCommand) | Out-Null

Write-Host "Backend:  http://localhost:$backendPort"
Write-Host "Frontend: http://127.0.0.1:$frontendPort/"
Write-Host "Vite proxy: http://localhost:$backendPort"
