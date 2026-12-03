# ADR 004 Capas y MVVM con evolución incremental

Fecha: 2026-11-26

Estado: documentada para revisión del equipo

## Contexto

El proyecto tiene modelos, repositorios y ViewModels parciales con accesos directos a Firebase desde vistas.

## Decisión

Refactorizar progresivamente a contratos y casos de uso independientes; no declarar Clean Architecture ni Hilt completos.

## Consecuencias

Permite cambios graduales y pruebas por política. Persisten estilos mixtos y duplicación entre Kotlin y web hasta completar la separación.

## Referencias

Manual técnico v1.0.0; código actual del repositorio. Confirmar responsable y aprobación antes de adoptar cambios de producción.
