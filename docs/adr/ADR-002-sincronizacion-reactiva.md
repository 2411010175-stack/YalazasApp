# ADR 002 Sincronización reactiva mediante listeners

Fecha: 2026-11-26

Estado: documentada para revisión del equipo

## Contexto

Los cinco roles necesitan observar cambios y recuperarse de pérdidas de conexión.

## Decisión

Utilizar Snapshot Listeners, Flow y limpieza de suscripciones; conservar borrador local e ID estable en comandas.

## Consecuencias

La actualización reactiva no equivale a un bus durable ni a FCM. Controlar escuchas, caché, volumen y reconciliación.

## Referencias

Manual técnico v1.0.0; código actual del repositorio. Confirmar responsable y aprobación antes de adoptar cambios de producción.
