# ADR 001 Firebase como plataforma principal

Fecha: 2026-11-26

Estado: documentada para revisión del equipo

## Contexto

Android y web necesitan autenticación, persistencia y sincronización de pedidos con bajo esfuerzo operativo.

## Decisión

Mantener Authentication y Firestore como BaaS y preparar OrderApi para validación comercial confiable. Cloud Functions no es parte necesaria del flujo actual.

## Consecuencias

Reduce infraestructura inicial; introduce cuotas, dependencia del proveedor y necesidad de servidor para invariantes comerciales completas.

## Referencias

Manual técnico v1.0.0; código actual del repositorio. Confirmar responsable y aprobación antes de adoptar cambios de producción.
