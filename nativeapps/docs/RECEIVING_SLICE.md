# Receiving vertical slice (native)

Aligned with `webapp/src/core/feature/receiving` + `webapp/src/core/infrastructure`.

## Ownership

| Concern | Location |
|---------|----------|
| HttpClient / ApiClient / ApiConfig / ApiError | `shared/.../infrastructure/api` |
| Auth token port | `shared/.../infrastructure/auth` |
| Preferences / cache port | `shared/.../infrastructure/cache` |
| Koin infrastructure module | `shared/.../infrastructure/di` |
| PO domain + use cases | `feature/receiving/.../domain` |
| DTO / mapper / remote datasource / repo impl | `feature/receiving/.../data` |
| Feature Koin module | `feature/receiving/.../di` |
| Lookup UI | `feature/receiving/.../ui` |
| startKoin + engine (OkHttp / CIO) | `androidApp` / `desktopApp` only |

## Flow

```text
ReceivingLookupScreen
  → ReceivingLookupState
    → LookupPurchaseOrderUseCase
      → ReceivingRepository (port)
        → ReceivingRepositoryImpl
          → ReceivingRemoteDataSource
            → ApiClient (infrastructure)
              → HttpClient (single instance)
                → Flask GET /api/receiving/po/{barcode}
```

## Run

Backend on host `:5000`:

- Android emulator: `ApiConfig(baseUrl = "http://10.0.2.2:5000")`
- Desktop: `ApiConfig(baseUrl = "http://127.0.0.1:5000")`

```bash
cd nativeapps
./gradlew :feature:receiving:compileKotlinJvm
./gradlew :androidApp:assembleDebug
./gradlew :desktopApp:run
```

## Next

- AuthSession implementing AuthTokenProvider + DataStore PreferencesStore
- Room local datasource under `data/datasource/local` for offline receive queue
- Nav3 route keys for floor home → receiving
