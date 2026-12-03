# Yalaza’s: cinco vistas 4+1 y arquitectura completa

Fecha de revisión: 3 de diciembre de 2026.

## Entrega

| Imagen | Contenido |
| --- | --- |
| 01_vista_escenarios | Vista +1 con cinco roles, casos de uso y escenarios S1–S5. |
| 02_vista_logica | Clases, atributos y responsabilidades organizados en nueve bloques; patrones y colaboraciones. |
| 03_vista_desarrollo | Organización real de Android, AppWebAdmin y OrderApi; repositorios y módulos recientes. |
| 04_vista_procesos | Diagrama de flujo de registro, recuperación, stock, preparación, cobro y entrega. |
| 05_vista_fisica | Dispositivos y servicios; excluye el entorno de pruebas y los emuladores. |
| 06_arquitectura_completa | Aplicaciones, políticas, SDK, autorización, datos, imágenes, mapas y API preparada. |

Las imágenes en `png/` se insertan en Word o PowerPoint. Las versiones de `svg/` se pueden ampliar sin perder nitidez; son la opción recomendada para revisar el detalle. `vista_previa.png` es solo una hoja de contacto.

## Fuentes editables

`plantuml/` contiene seis archivos independientes, UTF-8 y sin includes remotos. Se comprobó su sintaxis con PlantUML 1.2024.5 y 1.2026.10. Pegue TODO el archivo desde @startuml hasta @enduml en PlantUML Online, sin las marcas de un bloque Markdown.

Las vistas 01, 03, 04, 05 y 06 se renderizan directamente desde PlantUML. La vista lógica principal 02 se compone de forma vectorial con posiciones fijas para conservar la lectura de sus bloques. Su SVG es editable; `fuentes_dibujo/dibujar_logica.py` y `modelo_logico.json` documentan la composición. El .puml de la vista 02 conserva el modelo de clases ampliado y más relaciones; su distribución automática es distinta a la lámina principal.

Para regenerar las cinco imágenes PlantUML, utilizar Java y PlantUML, con un límite de imagen suficiente para las láminas grandes. La fuente de dibujo de la vista lógica utiliza Python y Pillow, con Arial de Windows. No se requieren credenciales del proyecto para abrir, editar ni renderizar los diagramas.

## Criterios recuperados de las indicaciones anteriores

- Se utiliza el modelo 4+1, no C4.
- La vista lógica incluye información para explicar clases, reglas y patrones.
- La vista de procesos utiliza acciones, decisiones y rutas como un diagrama de flujo.
- La vista física no añade una sección de uso exclusivo para pruebas.
- Se incorpora el estado actual del panel web: comprobantes privados, tickets, notas e informes.

## Alcance y condiciones reales

- Android utiliza capas con MVVM parcial. ModeloVistaMesero se encuentra en ui/mesero, mientras que ModeloVistaMenu está en modelovista.
- Los roles se autorizan con users/{uid}.role y active; no hay roles por Custom Claims integrados.
- La carta compacta se combina con disponibilidad por recetas, insumos y pausas. awaitClose libera sus escuchas.
- El mesero Android tiene descuento temporal de stock en una transacción con la comanda. Cliente/POS no descuentan mientras OrderApi no esté activada.
- OrderApi está preparada: falta publicación y configurar sus URL. El Admin SDK necesita autorización propia y no pasa por Security Rules.
- Los comprobantes JPEG privados están en orders/{id}/privado/comprobante, hasta 700 KiB. Cloudinary almacena fotografías públicas de productos.
- Aprobar el pago no cambia el estado de cocina. La entrega digital actual no está bloqueada automáticamente por un comprobante aún no aprobado.
- El recorrido actual de retiro/POS se muestra tal como lo permite State: no se inventa una transición directa LISTO → ENTREGADO.
- OSM/osmdroid y OSRM aportan mapa y ruta orientativa. La distancia de tarifa y la distancia directa no representan tráfico en tiempo real.
- Sucursales modifica nombre/dirección mostrados; no aísla operaciones por sede. El origen geográfico de tarifa continúa fijo en código.
- Functions y Storage conservan código/reglas de una alternativa que no se usa en el flujo de imágenes actual. Hosting, FCM, Crashlytics, Performance y CI/CD no se muestran como servicios activos.

Se verificó la configuración local de activación de API y el contenido de firebase.json. No se consultaron datos personales, no se publicaron reglas ni servicios y no se modificó el comportamiento de Android o web. Los diagramas no certifican qué reglas están desplegadas en Firebase.

`evidencia_fuentes.json` identifica los archivos de código utilizados y sus huellas; `validacion.json` registra los seis resultados. La documentación anterior del modelo está en docs/manual-tecnico/plantuml-4mas1 del repositorio.
