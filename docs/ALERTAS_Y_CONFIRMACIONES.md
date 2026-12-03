# Alertas y confirmaciones de Yalaza’s

Fecha de revisión: 30 de noviembre de 2026. Alcance: aplicación Android.

La revisión identificó **115 avisos breves**, **23 construcciones de diálogos Material** y **tres funciones locales de Snackbar**. Se unificó su presentación para los cinco roles. Las confirmaciones que ya tenían una vista personalizada conservan su contenido.

## Presentación común

- Fondo carbón, bordes sutiles y esquinas redondeadas.
- Verde lima para operaciones completadas, amarillo para advertencias y rosa o rojo para acciones destructivas y errores.
- Icono y texto explicativo para comunicar el significado sin depender únicamente del color.
- Cabecera con marca y título, mensajes que admiten varias líneas y botones con un área táctil mínima de 48 dp.
- Los avisos breves se ubican sobre la navegación visible. Dentro de una hoja emergente usan la ventana de esa hoja.
- Los mensajes de stock insuficiente permanecen hasta que se cierre el diálogo; no desaparecen como un Toast.
- Las listas emergentes muestran filas con borde, separación y texto adaptable. Las sucursales presentan la dirección en la cabecera para permitir que la lista de acciones siga visible.

## Componentes compartidos y relación con el diseño

| Archivo | Cambio y motivo |
| --- | --- |
| `AvisosYalazas.kt` | Centraliza los mensajes, su apariencia y la elección de ventana. Su `object` Kotlin reutiliza una única instancia; actúa como punto de acceso de la presentación. La pantalla no necesita repetir la construcción de cada Snackbar. |
| `ConstructorDialogoYalazas.kt` | Extiende el constructor fluido de Material. Reutiliza su construcción de diálogos y conserva los listeners, formularios y opciones existentes. Añade cabecera, filas de selección y colores de acción. No es una fábrica de paneles ni reemplaza al Builder del pedido. |
| `TipoAviso.kt` | Define el significado visual de éxito, información, advertencia y error, con icono y color. Es una configuración de presentación; no sustituye al patrón State del ciclo de vida del pedido. |
| `cabecera_dialogo_yalazas.xml` | Cabecera reutilizable con icono, marca, título multilínea y subtítulo opcional. |
| `styles_avisos.xml`, `colors_avisos.xml`, `strings_avisos.xml` | Separan apariencia y marca de los flujos de negocio. Permiten ajustar el diseño en un punto común. |
| `ic_aviso_informacion.xml`, `ic_aviso_advertencia.xml`, `ic_aviso_error.xml` | Iconos vectoriales para reconocer el tipo de mensaje. |
| `themes.xml` de `values` y `values-night` | Aplican el tema de diálogos en ambas variantes de la aplicación. |
| `styles_cocina.xml` | Hereda el diseño común y conserva los acentos de cocina. |

Los repositorios, las transacciones, las reglas de Firestore y las políticas State, Strategy y Decorator no se modificaron en esta tarea.

## Casos atendidos por pantalla

| Archivo | Casos revisados y cambio aplicado |
| --- | --- |
| `MenuFragment.kt` | Ubicación guardada, producto no disponible y fallo al cargar su detalle: aviso con icono y mensaje legible. |
| `HojaSeleccionSalsas.kt` | Validaciones de selección de salsas con el formato común. |
| `HojaConfirmacionPedido.kt` | Cambios de tarifa o total, carrito vacío, sesión requerida, monto insuficiente y fallos de registro. La falta de stock muestra «Disculpe, pero el stock no es suficiente para completar el pedido», con indicaciones y botón «Entendido», conservando la selección. |
| `HojaCompletarPerfil.kt` | Resultado del guardado y errores del formulario con mensajes comunes. |
| `TrackingFragment.kt` | Progreso, éxito y error del envío de comprobante; confirmación de cancelación y su resultado. El éxito indica que administración revisará la imagen, sin afirmar que el pago ya está aprobado. |
| `DialogoUbicacionRepartidor.kt` | Tema común del contenedor y del botón de cierre; conserva mapa, seguimiento y liberación de escuchas. |
| `ProfileFragment.kt` | Datos requeridos, ubicación, perfil actualizado y cierre de sesión. |
| `HojaSeleccionUbicacion.kt` | Búsqueda vacía, dirección encontrada, fallo de búsqueda y centrado en el mapa. |
| `LoginFragment.kt` | Mantiene su contenido de error y emplea botones coherentes con el nuevo tema. |
| `RegisterFragment.kt` | Cuenta creada y errores de registro con el aviso común. |
| `DialogoCerrarSesion.kt` | Su diseño personalizado se conserva. El resultado se muestra en la actividad para que no desaparezca al cerrar el diálogo. |
| `DeliveryOrdersFragment.kt` | Explicación previa al permiso de ubicación; activación del seguimiento; toma individual o múltiple; confirmación de entrega; disponibilidad y errores. |
| `DeliveryProfileFragment.kt` | Disponibilidad, descanso, entregas en curso y resultados de las operaciones. |
| `DeliveryMapFragment.kt` | Actualización de mapa, errores de rutas y ausencia de teléfono o dirección. |
| `DeliveryHistoryFragment.kt` | Fallos al cargar el historial. |
| `AdaptadorPedidosReparto.kt` | Falta de teléfono o dirección y errores al abrir WhatsApp. |
| `ServicioUbicacionRepartidor.kt` | Comprueba el permiso de notificaciones antes de actualizar un aviso del sistema en Android 13+. La ausencia de ese permiso no detiene el seguimiento. |
| `AndroidManifest.xml` | Declara el permiso de notificaciones requerido por esos avisos. Esta declaración no concede el permiso ni abre una solicitud automática. |
| `CocinaDashboardFragment.kt` | Conserva las confirmaciones personalizadas de preparación y listo; unifica sus botones y avisos de resultado. |
| `MeseroDashboardFragment.kt` | Guardar y salir, validaciones de la comanda, borrador y reconexión, stock insuficiente y cobro/entrega. El formulario conserva su selección ante el error. |
| `AdminSettingsFragment.kt` | Listado y acciones de sucursales, edición, guardado, activación y tarifas. La dirección pasa al subtítulo para que no oculte las opciones de la lista. |
| `AdminMesasFragment.kt` | Confirmaciones de alta o retirada de mesa y resultados de la operación. |
| `AdminInsumosFragment.kt` | Resultados de entradas, ajustes, recetas y ejemplo BBQ; confirmación de retirada de receta con una explicación acorde al contrato de disponibilidad. |
| `AdminInventoryFragment.kt` | Selección de producto para promoción; guardar o retirar oferta y fallos de carga. Conserva las vistas de oferta ya personalizadas. |
| `AdminPanelFragment.kt` | Imagen, validación de producto, guardado, eliminación y sus resultados. |
| `AdminUsersFragment.kt` | Restricción de permisos propios, validaciones y resultados de edición de usuarios. |
| `AdminSalesFragment.kt` | Errores de carga y resultado del cambio de estado. |
| `HojaCambioEstadoPedido.kt` | Confirmación de cancelación con acciones cortas y señales visuales destructivas. |
| `HojaDetalleVenta.kt` | Ver comprobante, validar pago, rechazar imagen y resultados. La validación recuerda el código del pedido y exige comprobar el ingreso del dinero. Se conserva `FLAG_SECURE` del visor privado. |
| `dialogo_confirmacion_cocina.xml`, `dialogo_producto_mesa.xml`, `item_borrador_mesa.xml` | Uso de `app:tint` para que los iconos de estas vistas respeten AppCompat. |

## Comprobación

Compilar con `:app:assembleDebug`, ejecutar regresión con `:app:testDebugUnitTest` y analizar con `:app:lintDebug`. Las pruebas de interacción están en `AvisosYalazasTest.kt`; sus callbacks de ejemplo no escriben en Firebase.

La prueba de stock comprueba que se muestra el aviso y se conserva la selección. La de confirmación comprueba que cancelar no ejecuta la operación y confirmar la ejecuta una vez. La de comprobantes verifica que el aviso pertenece a la ventana de la hoja y no recorta su texto. La de sucursales comprueba las opciones y el índice seleccionado.

Resultados de la revisión: APK debug compilada; **36 pruebas unitarias sin fallos**; Lint sin errores. Los cuatro casos de interacción se comprobaron en el emulador. Stock y comprobante se comprobaron también en modo nocturno y con escala de fuente **1,3**. Se inspeccionaron sus capturas para corregir el tintado automático del fondo y verificar contraste y lectura del mensaje.

Antes de distribuir la APK, revisar en el teléfono los tamaños de letra habituales y grandes, una hoja de confirmación de pedido, un comprobante enviado, la cancelación de un pedido, las acciones de sucursal y el aviso de ubicación. Los cuadros de permiso que presenta Android pertenecen al sistema operativo.
