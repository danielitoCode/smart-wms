# app-inventory — Smart WMS Inventory & Counts

## Propósito

Aplicación **enfocada en inventario y conteos** para contadores, auditores y supervisores de stock.

## Objetivo

- Ejecutar cycle counts, verificación de bins y consultas de stock con UI optimizada para conteo (no el flujo completo de piso).
- Permitir trabajo en planta con **offline-first** (conteos en cola hasta sincronizar).
- Reducir dependencia del panel web para tareas de exactitud de inventario.

## Plataformas

- Android (primario)

## Features incluidas (plan)

| Feature | Offline-first |
|---------|---------------|
| inventory (cycle count, overview, adjustments controlados) | **Sí** |
| items (lookup) | cache |
| warehouses / bins (lookup) | cache |
| auth + warehouse scope | cache sesión |

## No es

- No incluye picking, packing, shipping ni receiving completo.
- No es el admin de aprobaciones de variance (eso puede quedar en web o supervisor).

## Arquitectura

Depende solo de los features que necesita (`feature:inventory`, auth/shared).  
UI distinta a `app-floor` (más lista/detalle de bins y conteos).  
Ver `../feature/ARCHITECTURE.md`.
