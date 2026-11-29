# app-supervisor — Smart WMS Floor Supervisor

## Propósito

Aplicación **ligera de supervisión de piso**: estado de olas/batches, excepciones (short pick, variance pendiente), y visibilidad operativa sin el panel web completo.

## Objetivo

- Dar al líder de turno visibilidad en tiempo real y acciones limitadas (reasignar, revisar excepciones).
- No sustituir el backoffice; complementar `app-floor` con una vista de control.
- Offline **parcial**: lectura cacheada y acciones que requieran red se encolan o se bloquean con mensaje claro.

## Plataformas

- Android (primario)

## Features incluidas (plan)

| Capacidad | Offline-first |
|-----------|---------------|
| Resumen picking / waves / batches | cache + refresh |
| Excepciones (short pick, variance) | cola de acciones opcional |
| inventory overview (consulta) | cache |
| auth + warehouse scope | cache sesión |

## No es

- No es app de ejecución masiva de scans (usar `app-floor`).
- No es gestión de usuarios, SO, PO o configuración de almacén.

## Arquitectura

Compone un subconjunto de features + UI propia de supervisión.  
Ver `../feature/ARCHITECTURE.md`.
