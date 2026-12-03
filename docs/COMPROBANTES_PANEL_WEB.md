# Revisión de comprobantes desde el panel web

El administrador puede consultar las fotografías de pago que los clientes envían desde Android y aprobarlas o solicitar otra imagen desde **Ventas y filtros**. El comprobante bancario es distinto del número de boleta fiscal de la columna «Comprobante emitido».

## Funcionamiento

La fila de un pago pendiente muestra **Revisar comprobante**. Al abrirla, el detalle carga automáticamente el documento privado de Firestore, muestra la foto con zoom y presenta el monto esperado. Para aprobar se necesita ver la imagen, comprobar manualmente la recepción del dinero y confirmar la acción. El panel no consulta cuentas bancarias ni verifica transferencias de forma automática.

La aprobación escribe `paymentProofStatus: APROBADO`, `paymentStatus: PAGADO`, el UID del administrador y una fecha del servidor. El rechazo cambia `paymentProofStatus` a `RECHAZADO` y conserva el pago pendiente. El cliente puede enviar otra foto desde su pedido; el visor abierto se actualiza al recibirla.

Cada revisión relee el pedido y el comprobante en una transacción. Compara pedido, autor, fecha de subida e imagen con la versión mostrada. Si hubo otra revisión o llegó otro archivo, no aplica una aprobación sobre la evidencia anterior. El estado operativo de cocina o reparto se conserva.

## Archivos modificados y motivo

| Archivo | Cambio | Importancia |
| --- | --- | --- |
| `Ventas.tsx` | Conserva el ID del pedido y obtiene el detalle de los datos en vivo. Añade acceso directo y coloca el visor al principio del detalle. | Evita un estado de pago desactualizado y facilita encontrar la imagen. |
| `AccesoComprobantePago.tsx` | Muestra el estado de la fotografía y su botón en una misma celda o tarjeta, usando `paymentProofStatus`. | Evita confundir el comprobante bancario con `receiptNumber`, que corresponde a una boleta fiscal. |
| `Resumen.tsx`, `App.tsx` | Añaden una sección superior de pagos pendientes y abren directamente el pedido elegido desde ella. | La revisión se encuentra desde el inicio del panel, sin buscar la última columna de la tabla. |
| `RevisionComprobantePago.tsx` | Componente con carga automática, zoom, mensajes de error, confirmación manual, rechazo y estado de guardado. | Separa la revisión visual de la tabla de ventas y bloquea dobles confirmaciones. |
| `comprobantes.ts` | Interpreta Bytes y Timestamp, crea el Blob JPEG privado y compara versiones. Distingue cobros presenciales sin foto. | Comparte un contrato explícito y verificable entre datos e interfaz. |
| `repositorioComprobantes.ts` | Escucha un documento privado y guarda la revisión transaccional. | Aplica Repository para concentrar el acceso a Firestore y permite probarlo con el emulador. |
| `repository.ts` | Delega la observación y revisión al repositorio específico y comprueba el UID de la sesión. | Mantiene el acceso centralizado que ya utiliza el panel. |
| `styles.css` | Distribución adaptable, fondo oscuro, acentos rosa y lima, visor desplazable y exclusión de la fotografía al imprimir el ticket. | Mantiene la identidad de la aplicación y la lectura en escritorio y móvil. |
| `package.json`, `firebase.comprobantes.json` | Comando y configuración de pruebas locales de Firestore. | Permiten repetir la comprobación sin operar sobre el proyecto real. |
| `comprobantes.test.mjs` | Pruebas de conversión, versiones, errores y selección del visor. | Comprueban el contrato de la fotografía. |
| `comprobantes.emulator.mjs` | Pruebas de lectura, aprobación, rechazo, permisos y concurrencia con las reglas reales del repositorio. | Comprueban el comportamiento de las operaciones y el RBAC. |
| `revision-comprobante.html`, `revision-comprobante.tsx`, `comprobante-prueba.jpg` | Vista de prueba con datos ficticios y servicio local. No forma parte de la compilación de producción. | Permite comprobar la interfaz sin leer imágenes ni revisar pagos de clientes reales. |
| `README.md` del panel | Explica el recorrido del administrador y los comandos de comprobación. | Facilita operar y mantener la funcionalidad. |

## Protección de la imagen

La fotografía permanece en `orders/{id}/privado/comprobante`. El SDK la lee con la sesión autenticada y el servidor aplica las reglas: administrador activo o dueño del pedido para lectura; la validación del pago corresponde al administrador. No se crea un enlace público de Cloudinary ni se guarda la fotografía en el catálogo.

En el navegador se utiliza una URL de Blob local en memoria. Se libera al cambiar la imagen o cerrar el visor; la escucha también se cancela. La URL no concede acceso al documento de Firestore. El visor detecta las imágenes dañadas: impide aprobarlas y permite solicitar otra foto cuando la evidencia está sincronizada con el servidor.

Las reglas locales existentes ya contemplan estas operaciones. No se cambiaron ni publicaron reglas en esta tarea. Una prueba local no confirma qué versión está desplegada: si aparece un error de permisos con una cuenta administrativa activa, se debe comparar la regla publicada con `firestore.rules`, en particular `orders/{orderId}/privado/{documento}` y la transición de revisión del pago.

## Comprobación

Desde `AppWebAdmin`, ejecutar:

```powershell
npm.cmd test
npm.cmd run build
npm.cmd run test:comprobantes:emulator
```

El emulador usa un proyecto `demo-` y direcciones de loopback; las pruebas rechazan ejecutarse sin `FIRESTORE_EMULATOR_HOST`. La prueba crea únicamente datos ficticios locales.

Se comprobó en navegador la carga, el zoom, la confirmación manual, el doble clic, la nueva imagen durante una revisión, el rechazo, la imagen dañada, los errores de permisos, el caso sin fotografía, el cierre de la escucha y de la URL, la apertura desde la tabla real de Ventas y la vista móvil sin desborde. La prueba visual emplea un servicio local; las pruebas de Firestore verifican por separado las operaciones reales contra el emulador.

Resultado de la verificación del 2 de diciembre de 2026: **14 pruebas unitarias aprobadas, 6 pruebas de integración con Firestore Emulator aprobadas y 11 casos de navegador aprobados**. La compilación TypeScript y la generación de producción finalizaron correctamente. No se revisaron pagos reales ni se publicaron reglas o servicios durante estas pruebas.

## Corrección de visibilidad del comprobante

La tabla anterior mostraba «Comprobante emitido / No registrado» leyendo `receiptNumber`. Ese campo indica una boleta fiscal y no refleja si el cliente envió la fotografía del pago. La tabla ahora muestra **Comprobante de pago**, con **Comprobante enviado / Pendiente de validación** y **Revisar comprobante** cuando `paymentProofStatus` vale `EN_REVISION`. La información de la boleta permanece en el ticket y en la exportación, identificada como boleta fiscal. Un pago sin número de boleta puede revisarse normalmente.

El resumen muestra **Pagos por revisar** encima de los indicadores. Cada acceso abre directamente el pedido con la fotografía y las acciones de revisión. La columna de pago está antes de «Atendido por»; también se puede abrir el detalle pulsando el código del pedido.

Se confirmó que la configuración local de Android y la del panel apuntan a `yalazas-5fc9a`, y que el servidor de desarrollo del puerto 5173 entrega el código actualizado. La comprobación de navegador usa datos ficticios e incluye la aparición de la fotografía sin boleta, el acceso directo desde el resumen y la visibilidad del botón en escritorio. No se consultaron ni validaron pagos reales.

Tras esta corrección, pasaron **15 casos de navegador** sin errores JavaScript ni conexiones externas durante la prueba, las **14 pruebas unitarias** y la compilación de producción. Las operaciones y reglas de revisión no se modificaron en esta corrección; la verificación previa de 6 casos en Firestore Emulator conserva un alcance local.
