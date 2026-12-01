# Warehouse context (F0.3 native)

Aligned with webapp F0.3 warehouse isolation rules.

## Ownership

| Concern | Location |
|---------|----------|
| Active WH id, authorized ids, generation | `shared/.../infrastructure/warehouse/WarehouseContext` |
| Persistence of active id | PreferencesStore (infra) |
| List warehouses API | `feature/warehouses` |
| Login/logout syncs grants | `AuthRepositoryImpl` |

## Rules

- `resolveActiveWarehouseId(authorized, preferred)` — preferred if authorized, else first grant
- `assertWarehouseAuthorized` — empty authorized list = open (bootstrap); else must be in set
- `requireWarehouseId()` — throws if none active
- `generation` increments on change (features can reload)

## App gate

```text
Login → WarehousePicker (if no active WH) → Receiving
```

Single authorized warehouse auto-confirms.
