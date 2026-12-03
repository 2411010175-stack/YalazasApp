# Disponibilidad del mesero con Firestore Emulator y teléfono físico

Esta prueba usa **Firebase Authentication Emulator** para el mesero y **Firestore Emulator**
para mesas, carta, pedidos y stock. La compilación `debug` los usa cuando se construye
con `-PfirebaseEmulators=true`; la compilación `release` siempre usa Firebase publicado.
No publiques ni uses cuentas reales durante esta prueba.

## 1. Preparar el teléfono y la compilación de prueba

El modo de prueba utiliza una instancia Firebase con nombre propio para no compartir
la sesión de Firebase publicado. Deja
`ORDER_API_URL` vacío: esta prueba usa la transacción temporal de comandas del mesero.

Conecta **un teléfono físico** por USB y acepta la depuración. En PowerShell, desde la raíz:

```powershell
.\scripts\PruebasDispositivo.ps1 -Accion estado
```

## 2. Iniciar emuladores en una ventana de PowerShell

Mantén esta ventana abierta durante toda la prueba:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
firebase emulators:start --config .\firebase.disponibilidad.json --only auth,firestore --project yalazas-5fc9a
```

Verifica que Authentication escuche en `127.0.0.1:9099` y Firestore en
`127.0.0.1:8080`. La interfaz web local está en `http://127.0.0.1:4000`.

## 3. Preparar datos y conectar el teléfono en otra ventana

Sustituye `SERIAL_DEL_TELEFONO` por el valor de `estado`. `adb reverse` permite que
`127.0.0.1` en el teléfono llegue a los puertos de la computadora:

```powershell
$env:FIREBASE_AUTH_EMULATOR_HOST = '127.0.0.1:9099'
$env:FIRESTORE_EMULATOR_HOST = '127.0.0.1:8080'
node .\OrderApi\scripts\disponibilidadEmulator.js preparar

$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
$serial = 'SERIAL_DEL_TELEFONO'
& $adb -s $serial reverse tcp:9099 tcp:9099
& $adb -s $serial reverse tcp:8080 tcp:8080
& $adb -s $serial reverse --list
.\gradlew.bat :app:assembleDebug -PfirebaseEmulators=true --console=plain
& $adb -s $serial install -r .\app\build\outputs\apk\debug\app-debug.apk
```

No uses `adb shell pm clear` ni desinstales la app: ambas acciones borran datos locales.
La instalación con `-r` conserva datos. Si `adb reverse` desaparece al reconectar el
cable, vuelve a ejecutar las dos líneas `reverse`.

## 4. Probar el corte y la recuperación

1. Con Internet activo, inicia sesión en la app con
   `mesero.prueba@yalazas.test` / `MeseroPrueba2026!`.
2. Abre **Nuevo pedido**, elige **Mesa 1**, agrega **una** unidad de
   **Alitas de prueba** y llega a la confirmación.
3. Cierra y abre el proceso con
   `.\scripts\PruebasDispositivo.ps1 -Accion inicio-frio -Serial $serial`.
   La mesa, el producto y la cantidad deben seguir en el borrador.
4. Desactiva **Wi-Fi y datos móviles** en el teléfono. Pulsa **Enviar comanda**.
   Debe conservarse localmente y aparecer **Reintentar confirmación**.
5. Reactiva una conexión con Internet validado. La app consulta el ID del pedido
   en Firestore Emulator. Si no existe, pulsa **Reintentar confirmación** una vez.
   El resultado esperado es **Comanda enviada a cocina**.
6. En PowerShell ejecuta:

```powershell
node .\OrderApi\scripts\disponibilidadEmulator.js verificar
```

La salida `APROBADA` exige **un solo pedido** del mesero, consumo de **6 alitas**,
stock final de **18** y `inventoryVersion = 1`. Si aparece `NO APROBADA`, revisa
los IDs y el stock impresos, las reglas del emulador y el registro del teléfono:

```powershell
.\scripts\PruebasDispositivo.ps1 -Accion fallos -Serial $serial
```

## 5. Terminar

Detén los emuladores con `Ctrl+C`. Compila e instala de nuevo sin el modo de prueba:

```powershell
.\gradlew.bat :app:assembleDebug -PfirebaseEmulators=false --console=plain
& $adb -s $serial install -r .\app\build\outputs\apk\debug\app-debug.apk
```

El emulador arranca sin datos la próxima vez porque esta configuración no importa ni
exporta información. También se puede activar el modo de prueba con
`FIREBASE_EMULATORS=true` en `local.properties`, pero el parámetro de PowerShell
tiene prioridad y evita editar ese archivo.
