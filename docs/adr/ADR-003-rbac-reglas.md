# ADR 003 Roles persistidos y reglas de seguridad

Fecha: 2026-11-26

Estado: documentada para revisión del equipo

## Contexto

Las pantallas no son una frontera de autorización y los estados/pagos requieren privilegios distintos.

## Decisión

Usar users/{uid}.role, active y reglas por documento/campo; mantener State local. Custom Claims permanece como evolución no integrada.

## Consecuencias

Evita una segunda fuente de rol; implica lecturas de perfil y límites de reglas. Admin SDK necesita autorización explícita y las reglas publicadas requieren verificación.

## Referencias

Manual técnico v1.0.0; código actual del repositorio. Confirmar responsable y aprobación antes de adoptar cambios de producción.
