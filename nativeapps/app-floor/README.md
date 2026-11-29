# app-floor — Smart WMS Floor Operations

## Propósito

Aplicación principal de **ejecución de piso de almacén**.  
Es la herramienta del operario (y del puesto desktop de muelle/packing) para los flujos físicos de entrada, estiba, picking, packing, shipping, conteo y transferencias.

## Objetivo

- Sustituir / complementar la app Expo actual y el uso del webapp en el piso.
- Trabajar con **escaneos, confirmaciones rápidas y feedback inmediato**.
- Mantener **una sola fuente de verdad** (backend Flask) con capacidad **offline-first** en operaciones críticas.
- Activar capacidades por **rol / grants** del mismo modelo de permisos del webapp.

## Plataformas

- Android (handheld / tablet) — primario
- Desktop (JVM) — packing stations, muelle, kioscos
- iOS — futuro opcional vía shared

## Features incluidas (plan)

| Feature | Offline-first |
|---------|---------------|
| receiving | Sí |
| putaway | Sí |
| picking | Sí |
| packing | Sí |
| shipping | Sí |
| inventory (cycle count) | Sí |
| transfer | Sí |
| auth + warehouse context | cache sesión (DataStore) |

## No es

- No es backoffice de sales orders, customers, users, connectors o settings.
- No reemplaza el webapp SvelteKit de gestión.

## Arquitectura

Consume módulos `feature:*` (Clean Architecture Feature-First) y `shared`.  
UI propia (Compose) + Nav3 + Adaptive.  
Ver `../feature/ARCHITECTURE.md` y `../docs/STACK.md`.
