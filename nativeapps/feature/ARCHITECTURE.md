# Feature modules — Clean Architecture (Feature-First)

Espejo de `webapp/src/core/feature/*` adaptado a KMP.

## Capas (por feature)

```text
feature/<name>/
└── src/
    ├── commonMain/kotlin/com/tecnotactil/smartwms/feature/<name>/
    │   ├── domain/
    │   │   ├── entity/
    │   │   ├── repository/          # puertos (interfaces)
    │   │   ├── usecase/
    │   │   └── validation/          # opcional
    │   ├── data/
    │   │   ├── datasource/
    │   │   │   ├── remote/          # Ktor
    │   │   │   └── local/           # Room3 (solo offline-first)
    │   │   ├── dto/
    │   │   ├── mapper/
    │   │   └── repository/          # implementaciones
    │   ├── di/                      # módulos Koin del feature
    │   └── ui/                      # opcional en common (Compose)
    │       ├── screens/
    │       ├── state/
    │       └── components/
    ├── androidMain/...
    └── commonTest/...
```

## Reglas (igual que webapp)

1. **domain** no importa data, ui, Ktor, Room ni Compose.
2. **data** implementa puertos de domain; no conoce pantallas.
3. **ui** solo consume use cases / state; no hace HTTP directo.
4. **di** compone datasource → repository → use cases.
5. Un feature no importa la implementación interna de otro feature.

## Offline-first (única variación respecto a Svelte)

Features de **piso** que deben tolerar red intermitente:

| Feature | Offline-first | Motivo |
|---------|---------------|--------|
| receiving | **Sí** | Cola de recepciones / scans sin cobertura |
| putaway | **Sí** | Confirmaciones de bin en pasillo |
| picking | **Sí** | Confirm/short pick en ruta |
| packing | **Sí** | Verify items en estación |
| shipping | **Sí** | Cierre de envío en muelle |
| inventory | **Sí** | Cycle count / ajustes en planta |
| transfer | **Sí** | Moves bin-to-bin |

En esos features, `data/datasource/local/` (Room3) + cola de sincronización viven junto al remote.  
Auth y catálogos de solo lectura pueden ser online-first + DataStore cache ligera.

## Features operativas previstas en nativo

`receiving`, `putaway`, `picking`, `packing`, `shipping`, `inventory`, `transfer`  
(+ `auth` transversal en `shared` o feature propio si crece).
