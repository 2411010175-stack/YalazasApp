param(
    [ValidateSet('estado', 'instalar', 'iniciar', 'inicio-frio', 'memoria', 'fallos')]
    [string]$Accion = 'estado',
    [string]$Serial
)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
$paquete = 'com.yalazas.app'

# Busca adb en el SDK local aunque no esté agregado al PATH.
$adbEnPath = Get-Command adb -ErrorAction SilentlyContinue
$candidatos = @(
    $(if ($adbEnPath) { $adbEnPath.Source }),
    $(if ($env:ANDROID_HOME) { Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe' }),
    $(if ($env:ANDROID_SDK_ROOT) { Join-Path $env:ANDROID_SDK_ROOT 'platform-tools\adb.exe' }),
    $(if ($env:LOCALAPPDATA) { Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe' })
) | Where-Object { $_ -and (Test-Path -LiteralPath $_) }
$adb = $candidatos | Select-Object -First 1
if (-not $adb) { throw 'No se encontró adb. Instala Android SDK Platform-Tools desde Android Studio.' }

$lineas = & $adb devices -l
if ($LASTEXITCODE -ne 0) { throw 'adb no pudo enumerar los dispositivos.' }
$conectados = @($lineas | ForEach-Object {
    if ($_ -match '^(\S+)\s+device\b') { $Matches[1] }
})

if ($Serial) {
    if ($Serial -notin $conectados) { throw "El dispositivo $Serial no está conectado o no autorizó la depuración USB." }
    if ($Serial -match '^emulator-') { throw 'Este comando está destinado a un teléfono físico.' }
} else {
    $telefonos = @($conectados | Where-Object { $_ -notmatch '^emulator-' })
    if ($telefonos.Count -eq 0) { throw 'No hay un teléfono físico conectado. Activa la depuración USB y autoriza este equipo.' }
    if ($telefonos.Count -gt 1) { throw 'Hay varios teléfonos conectados. Indica -Serial con el identificador que muestra adb devices -l.' }
    $Serial = $telefonos[0]
}

Write-Host "Dispositivo: $Serial"
switch ($Accion) {
    'estado' {
        & $adb -s $Serial shell getprop ro.product.model
        & $adb -s $Serial shell getprop ro.build.version.release
        & $adb -s $Serial shell pm path $paquete
        if ($LASTEXITCODE -ne 0) { Write-Host 'La app aún no está instalada. Ejecuta -Accion instalar.' }
    }
    'instalar' {
        $gradle = Join-Path $raiz 'gradlew.bat'
        & $gradle :app:assembleDebug --console=plain
        if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación; no se instaló nada.' }
        $apk = Join-Path $raiz 'app\build\outputs\apk\debug\app-debug.apk'
        if (-not (Test-Path -LiteralPath $apk)) { throw "No se encontró el APK: $apk" }
        & $adb -s $Serial install -r $apk
        if ($LASTEXITCODE -ne 0) { throw 'Falló la instalación. Revisa la autorización USB y el espacio del teléfono.' }
    }
    'iniciar' {
        & $adb -s $Serial shell am start -n "$paquete/.MainActivity"
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo iniciar la app.' }
    }
    'inicio-frio' {
        & $adb -s $Serial shell am force-stop $paquete
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo detener la app para medir el inicio.' }
        & $adb -s $Serial shell am start -W -n "$paquete/.MainActivity"
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo medir el inicio.' }
        Write-Host 'TotalTime mide el arranque de Activity; no mide cuándo la carta ya es utilizable.'
    }
    'memoria' {
        $procesos = & $adb -s $Serial shell pidof $paquete
        if ($LASTEXITCODE -ne 0 -or -not $procesos) {
            throw 'La app no está abierta. Ejecuta -Accion iniciar y vuelve a medir.'
        }
        & $adb -s $Serial shell dumpsys meminfo $paquete | Select-Object -First 65
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo consultar el uso de memoria.' }
    }
    'fallos' {
        $coincidencias = @(& $adb -s $Serial logcat -d -b crash -v time |
            Select-String -Pattern "Process: $([regex]::Escape($paquete))" -Context 1,25)
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo leer el registro de fallos.' }
        if ($coincidencias.Count -eq 0) { Write-Host 'No hay fallos de la app en el búfer de fallos disponible.' }
        else { $coincidencias | ForEach-Object { $_.ToString(); $_.Context.PostContext } }
        Write-Host 'El registro puede contener fallos antiguos; comprueba la fecha y hora de cada entrada.'
    }
}
