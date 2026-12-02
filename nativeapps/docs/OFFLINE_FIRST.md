# Offline-first (nativeapps)

## Principio

Misma filosofía que webapp Clean Architecture:

- **Infraestructura** posee Room, DataStore, ApiClient, OutboxSyncWorker.
- **Features** no abren bases de datos ni archivos; consumen puertos.
- Mutaciones de piso (confirm pick, receive, putaway) pueden **encolarse** si la red falla y reintentarse sin perder la fuente de verdad del servidor.

## Capas

| Pieza | Ubicación | Rol |
|-------|-----------|-----|
| `SmartWmsDatabase` | `shared/.../infrastructure/db` | Room KMP + BundledSQLiteDriver |
| `OutboxEntity` / `OutboxDao` | idem | Cola durable de mutaciones |
| `OutboxRepository` | idem | Puerto que usan features / worker |
| `OutboxSyncWorker` | idem | Drena cola → ApiClient |
| `PreferencesStore` | `infrastructure/cache` | Sesión, warehouse activo (no outbox) |

## Host paths

Apps inyectan rutas absolutas (igual que DataStore):

- **Android**: `filesDir/smartwms.db`
- **Desktop**: `~/.smartwms/smartwms.db`
- **Tests**: `databasePath = null` → `InMemoryOutboxRepository`

```kotlin
infrastructureModule(
    engineFactory = …,
    preferencesDataStorePath = prefsPath,
    databasePath = dbPath,
)
```

## Flujo outbox

1. Feature intenta API.
2. Si `ApiError.isNetwork` → `outbox.enqueue(feature, operation, payloadJson, warehouseId)`.
3. `OutboxSyncWorker.syncOnce()` (botón Sync en floor home, o loop futuro):
   - `listReady` → `markInFlight` → POST path según operación → `markDone` / `markFailed`.
4. UI observa `observePendingCount()` para badge “pendientes de sync”.

### Operaciones mapeadas

| operation | path |
|-----------|------|
| `confirm_pick` | `POST /api/picking/confirm` |
| `short_pick` | `POST /api/picking/short` |
| `complete_batch` | `POST /api/picking/complete-batch` |
| `receive` | `POST /api/receiving/receive` |

## Qué no hacer

- No poner entidades Room dentro de `feature/*/data` salvo caché de lectura de esa feature (futuro).
- No sincronizar inventario completo offline en v1: solo cola de mutaciones operativas.
- Backend sigue siendo autoridad; el outbox no altera reglas de negocio, solo reenvía.
- No ejecutar el worker desde datasources de feature — solo infra / shell de app.
