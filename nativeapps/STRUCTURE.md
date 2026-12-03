# nativeapps — estructura objetivo (Feature-First + KMP)

Este directorio contiene el proyecto Kotlin Multiplatform de Smart WMS.

## Estado actual

- `shared/` — infraestructura KMP (ApiClient, auth, warehouse context, Room outbox, Nav3 keys, theme)
- `feature/*` — features operativas (auth, warehouses, receiving, putaway, picking, packing, shipping)
- `feature/floor-shell` — **shell compartido** de la app de piso (AuthGate + FloorNavHost + home)
- `androidApp/` / `desktopApp/` — entry points delgados (Koin bootstrap + `FloorShellApp()`)

## Dependencias

```text
androidApp / desktopApp
        │
        ▼
feature:floor-shell  ──►  feature:{auth,warehouses,receiving,putaway,picking,packing,shipping}
        │                              │
        └──────────────┬───────────────┘
                       ▼
                    shared
```

- **shared**: nunca depende de features ni de apps.
- **feature-***: solo dependen de `shared` (salvo floor-shell, que compone features).
- **floor-shell**: compone UI + módulos Koin de features de piso; no contiene reglas de negocio propias.
- **apps**: solo paths, engine HTTP, `ApiConfig` y llamada a `FloorShellApp()`.

## Apps previstas (scaffolding)

| App | Rol | Plataformas | Shell |
|-----|-----|-------------|-------|
| floor (actual androidApp/desktopApp) | Operario de piso | Android + Desktop | `:feature:floor-shell` |
| app-inventory | Contador / auditor | Android | shell propio futuro |
| app-supervisor | Supervisor | Android | shell propio futuro |

## Notas

- Backend Flask no se modifica desde este árbol.
- Offline-first (outbox) vive en `shared` y se orquesta desde el shell.
