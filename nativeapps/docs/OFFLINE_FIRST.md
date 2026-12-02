# Offline-first (nativeapps)

## Principio

Misma filosofía que webapp Clean Architecture:

- **Infraestructura** posee Room, DataStore, ApiClient.
- **Features** no abren bases de datos ni archivos; consumen puertos.
- Mutaciones de piso (confirm pick, receive, putaway) deben poder **encolarse** si la red falla y reintentarse sin perder la fuente de verdad del servidor.

## Capas

| Pieza | Ubicación | Rol |
|-------|-----------|-----|
| `SmartWmsDatabase` | `shared/.../infrastructure/db` | Room KMP + BundledSQLiteDriver |
| `OutboxEntity` / `OutboxDao` | idem | Cola durable de mutaciones |
| `OutboxRepository` | idem | Puerto que usan features / workers |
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

## Flujo outbox (siguiente iteración por feature)

1. Feature intenta API.
2. Si `ApiError.network` / timeout → `outbox.enqueue(feature, operation, payloadJson, warehouseId)`.
3. Worker (aún no implementado) `listReady` → `markInFlight` → POST → `markDone` / `markFailed`.
4. UI observa `observePendingCount()` para badge “pendientes de sync”.

## Qué no hacer

- No poner entidades Room dentro de `feature/*/data` salvo caché de lectura de esa feature (futuro).
- No sincronizar inventario completo offline en v1: solo cola de mutaciones operativas.
- Backend sigue siendo autoridad; el outbox no altera reglas de negocio, solo reenvía.
