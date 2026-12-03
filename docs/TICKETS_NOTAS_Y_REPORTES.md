# Tickets, notas de venta y reporte PDF del panel web

## Uso desde administración

En **Ventas y filtros**, abrir un pedido por su código o con **Ver ticket**. El detalle conserva la revisión privada del comprobante y añade dos formatos:

- **Ticket de venta**: composición compacta de 80 mm con logo, sede configurada, código del pedido, fecha, cliente, productos, cantidades, salsas, notas, subtotal, delivery, total y pago. En efectivo distingue monto declarado/vuelto previsto de efectivo recibido/vuelto registrado según el pago esté pendiente o confirmado.
- **Nota de venta**: composición A4, identificada mediante una referencia interna `NV-` seguida del código visible del pedido. Incluye el ID completo del pedido, datos del cliente, entrega o mesa, productos, observaciones y pago. No genera una numeración fiscal.

Cada formato puede descargarse como PDF o imprimirse. La impresión utiliza un marco aislado que contiene únicamente el documento; no arrastra la interfaz, las acciones administrativas ni la imagen bancaria. La preparación del ticket usa papel de 80 × 297 mm; el PDF del ticket conserva 80 mm de ancho y ajusta el largo al contenido. La impresora debe admitir ese papel y su configuración se selecciona en el diálogo del navegador. No se probó una impresora física.

El botón superior **PDF de ventas** descarga un reporte del conjunto completo que cumple los filtros vigentes: fechas, método de pago, canal, estado y búsqueda. La limitación visual de 30 filas no limita el archivo. Los rangos de fechas invertidos se señalan y deshabilitan las exportaciones.

## Contenido del reporte

El reporte muestra logo, sede configurada, fecha y hora de generación en Perú, filtros, cantidad de pedidos, ventas realizadas, pagos pendientes, anulados, cobros de pedidos en curso y desglose por medio de pago. El detalle incluye código, fecha/hora, cliente, atención registrada, canal/mesa, estado del pedido, situación del pago, método e importe. Se repiten cabecera, encabezado de tabla y número de página al continuar.

Solo `ENTREGADO` + `PAGADO` suma a **ventas realizadas**. Los pedidos en curso ya cobrados se informan por separado; los anulados no suman a ventas ni al saldo pendiente. El delivery indicado en el resumen está incluido en las ventas, no se suma dos veces. Los importes se agregan en céntimos para evitar errores de suma decimal.

Los textos se ajustan a sus columnas; las filas que caben en una página se mantienen juntas. Los textos que exceden una página continúan en la siguiente. Las tildes y la ñ se conservan; los caracteres que no admite la fuente PDF, como ciertos emojis, se sustituyen por espacios.

## Datos históricos y límites del documento

Los documentos leen `items[].subtotal`, `deliveryFee`, `total`, `paymentAmount` y `paymentChange` del pedido guardado. No recalculan los precios consultando el catálogo actual. Si un pedido antiguo tiene diferencias entre sus líneas, delivery y total, muestran un **Ajuste registrado del pedido** con esa diferencia, sin atribuirle una promoción ni modificar el documento en Firestore.

La sede procede de la configuración actual de sucursales y se identifica como «Sede mostrada» en el PDF. El sistema todavía no atribuye ventas históricas a sucursales independientes. Estos documentos son internos: no sustituyen una boleta o factura, no calculan un IGV nuevo y no crean RUC, series ni autorizaciones fiscales. Si existe `receiptNumber`, se muestra como boleta fiscal asociada.

Generar, descargar e imprimir no escribe en Firebase ni publica datos. La fotografía del pago continúa en el visor privado existente; nunca se inserta en el ticket, la nota o el reporte.

## Archivos y motivo del cambio

| Archivo | Cambio | Motivo |
| --- | --- | --- |
| `Ventas.tsx` | Selector de documento, vista previa, descarga de cada formato, impresión aislada y reporte PDF con filtros. Añade estado de generación y mensajes de error. | Completa el flujo administrativo y bloquea clics repetidos durante la generación. |
| `App.tsx` | Pasa la sede configurada a Ventas. | Evita direcciones inventadas y utiliza la configuración existente. |
| `DocumentoVenta.tsx` | Composición reutilizable del ticket y la nota. | La vista previa y la impresión comparten el contenido del documento. |
| `documentosVenta.css` | Tipografía, tablas, totales, estados del pago y formatos adaptables. | Mejora la lectura en pantalla, móvil y papel. |
| `documentosVenta.ts` | Modelo de presentación, cálculo en céntimos, resumen financiero y fechas de Perú. | Centraliza las mismas reglas para vista previa y PDF. |
| `pdfVentas.ts` | Generadores de ticket, nota y reporte; maquetador con ajuste de líneas y paginación. | Separa la generación del archivo del componente de pantalla y reutiliza el maquetado. |
| `salidaDocumentosVenta.ts` | Descarga local, carga del logo y marco de impresión. | Aísla las operaciones del navegador y evita imprimir información privada de la interfaz. |
| `documentosVenta.test.mjs` | Pruebas financieras, conservación de importes históricos, paginación y formatos. | Comprueba errores que afectarían la integridad de los documentos. |
| `documentos-venta.html`, `documentos-venta.tsx` | Entrada de desarrollo con datos ficticios. | Permite comprobar botones y descargas sin operar ventas reales; no se incluye en producción. |

La separación mantiene la interfaz, las reglas de presentación y la salida de documentos con responsabilidades distintas. Los repositorios y las transiciones State existentes no se modifican. La biblioteca PDF se carga al solicitar un archivo, sin añadir dependencias nuevas.

## Verificación del 2 de diciembre de 2026

- 20 pruebas automatizadas aprobadas, incluidas 6 sobre documentos y resumen financiero.
- Compilación TypeScript y generación de producción correctas.
- 10 casos de navegador aprobados: exportar 67 pedidos aunque solo se vean 30; filtrar 32 pedidos; bloquear fechas invertidas; visualizar importes y vuelto; descargar ticket; visualizar nota A4; descargar nota; aislar impresión; retirar el marco tras imprimir; adaptar la nota al móvil.
- Regresión de los 15 casos del visor privado de comprobantes aprobada.
- Comprobación de los PDF descargados: presencia de todos los códigos esperados, importes y sumas, nombres con tildes, notas y salsas; revisión de sus páginas renderizadas. Se usaron datos ficticios, sin pagos reales.

Para repetir las pruebas automatizadas desde `AppWebAdmin`:

```powershell
npm.cmd test
npm.cmd run build
```
