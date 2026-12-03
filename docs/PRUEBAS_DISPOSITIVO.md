# Pruebas de calidad en un teléfono Android conectado

Ejecuta estos comandos en **PowerShell** desde la raíz del proyecto. El script elige un
teléfono físico conectado por USB y omite los emuladores. Si conectas dos teléfonos,
agrega `-Serial IDENTIFICADOR`. Activa **Depuración USB** y acepta la autorización
en el teléfono.

```powershell
.\scripts\PruebasDispositivo.ps1 -Accion estado
.\scripts\PruebasDispositivo.ps1 -Accion instalar
.\scripts\PruebasDispositivo.ps1 -Accion iniciar
.\scripts\PruebasDispositivo.ps1 -Accion inicio-frio
.\scripts\PruebasDispositivo.ps1 -Accion memoria
.\scripts\PruebasDispositivo.ps1 -Accion fallos
```

`instalar` compila la versión de desarrollo y la instala conservando los datos de la
app. `inicio-frio` detiene el proceso antes de abrirlo; `TotalTime` mide el arranque
de la actividad, **no** el instante en que la carta ya puede usarse. `fallos` muestra
eventos del búfer disponibles, incluidos los antiguos. Si PowerShell impide ejecutar
el script, usa `powershell -ExecutionPolicy Bypass -File .\scripts\PruebasDispositivo.ps1 -Accion estado`
para esa ejecución.

## Rendimiento: 100 clientes abren la carta

1. En el teléfono, inicia sesión como cliente y abre **Menú**. Repite la medición
   con la misma conexión y sin cambiar el catálogo. En Android Studio selecciona
   **el teléfono físico** en Profiler y observa CPU, memoria y red.
2. Registra el tiempo desde la entrada a Menú hasta que aparecen productos
   actualizados y se puede pulsar **Agregar**. Para una cifra reproducible hace
   falta una traza de este flujo; Firebase Performance Monitoring todavía debe
   integrarse si se quiere medir ese intervalo automáticamente.
3. Consulta las lecturas en Firebase Console → Firestore → Uso. Un solo teléfono
   no representa 100 clientes: esa carga requiere 100 sesiones o un generador de
   carga autorizado en un entorno de ensayo. `inicio-frio` solo mide el arranque.

## Escalabilidad: 20 pedidos compiten por un insumo

Esta prueba **no se ejecuta desde 20 teléfonos**. La prueba de concurrencia vive en
`OrderApi/tests/firestoreEmulator.test.js` y usa Firebase Emulator Suite en la
computadora, sin tocar el inventario real. Consulta `OrderApi/README.md` para
preparar el emulador de Firestore y después ejecuta:

```powershell
npm --prefix OrderApi test
```

Verifica la invariante: pedidos aceptados ≤ porciones disponibles y stock final ≥ 0.
La API atómica aún no está publicada ni activada en Android; una prueba manual
en el teléfono con la app actual **no demuestra** esa garantía en producción.

## Seguridad: cliente intenta aprobar su comprobante

Las reglas se prueban en la computadora con una identidad de cliente simulada y
escrituras directas, sin pasar por los botones de Android:

```powershell
npx firebase-tools@13.35.1 emulators:exec --only firestore,storage --project demo-yalazas "npm --prefix firebase-rules-tests test"
```

La respuesta esperada es `permission-denied` al intentar poner
`paymentProofStatus = APROBADO` o `paymentStatus = PAGADO` como cliente. Una
prueba con la app del teléfono puede comprobar la interfaz, pero no reemplaza
la prueba de reglas. Comprueba aparte que las reglas publicadas sean las mismas
que las probadas antes de afirmar seguridad en Firebase real.

## Mantenibilidad: cambia la tarifa base

La lógica de cálculo se verifica localmente con JUnit; no necesita un teléfono:

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
git diff --stat
```

En el teléfono, entra como administrador en **Ajustes**, modifica la tarifa en
un entorno de ensayo y comprueba que el cliente ve el nuevo importe antes de
confirmar. No uses la base de producción para una demostración: cambiaría el
precio real. La configuración versionada requiere las reglas correspondientes
publicadas; consulta `docs/TARIFA_ENTREGA.md`.

## Disponibilidad: el mesero pierde conexión al confirmar

Para ejecutar este escenario con un mesero, mesas, pedidos y stock aislados en
Firebase Emulator Suite, sigue primero `PRUEBA_DISPONIBILIDAD_EMULADOR.md`.

1. En el teléfono, inicia sesión como mesero y prepara una comanda de prueba
   con mesa, platos, salsas, nombre y nota. Sin enviarla, ejecuta
   `.\scripts\PruebasDispositivo.ps1 -Accion inicio-frio`. Abre **Nuevo pedido**:
   debe recuperar los mismos datos aun después de cerrar el proceso.
2. Antes de pulsar **Enviar comanda a cocina**, desactiva Wi-Fi y datos móviles
   desde los ajustes rápidos. Desactivar solo Wi-Fi **no** simula un corte si
   el teléfono conserva datos móviles. Pulsa **Enviar** una vez: debe aparecer
   «Comanda guardada en este teléfono», y el botón debe quedar habilitado como
   **Reintentar confirmación**.
3. Reconecta la red. La pantalla consulta si `orders/{requestId}` ya existe.
   Si aparece, vuelve a Mesas y limpia el borrador. Si no, conserva la comanda
   y ofrece **Reintentar confirmación** con el mismo ID. El mesero decide cuándo
   reintentar; al recuperar Internet la app consulta el servidor, pero no envía
   automáticamente una segunda comanda. Si una solicitud tarda más de 20 segundos,
   el botón se habilita de nuevo y el borrador permanece guardado.
4. Comprueba en Firestore que se guardó **un solo documento** y que coincide
   con la mesa y los productos. Usa `.\scripts\PruebasDispositivo.ps1 -Accion fallos`
   y Logcat si aparece un error.

El borrador se guarda por UID en las preferencias privadas de la app. El ID estable
también se utiliza en la escritura directa actual, aunque `OrderApi` todavía no
está desplegada. La conciliación requiere una respuesta del servidor; sin conexión,
la app conserva el borrador pendiente para evitar una segunda comanda.

Para ejecutar la prueba automatizada del borrador en el teléfono:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
```

Si el teléfono devuelve `INSTALL_FAILED_USER_RESTRICTED`, permite la instalación
por USB desde sus opciones de desarrollador y acepta el aviso de instalación en
pantalla. Gradle no podrá ejecutar esa prueba hasta que el propio teléfono autorice
el APK de pruebas.

El **Firestore Emulator** es un servicio de prueba que corre en la computadora.
Puede usarse junto con un teléfono, pero no es un dispositivo Android ni hay que
reemplazarlo por un teléfono para las pruebas de reglas y transacciones.
