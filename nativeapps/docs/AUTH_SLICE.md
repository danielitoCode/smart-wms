# Auth vertical slice (native)

Aligned with `webapp/src/core/feature/auth` + `webapp/src/core/infrastructure/auth`.

## Ownership

| Concern | Module |
|---------|--------|
| AuthSession + AuthTokenProvider | shared/infrastructure |
| PreferencesStore (token persistence) | shared/infrastructure |
| ApiClient (Bearer when !anonymous) | shared/infrastructure |
| User / Login / Logout / Me | feature/auth domain+data |
| Login UI | feature/auth ui |
| startKoin modules | androidApp / desktopApp |

## Flow

```text
LoginScreen → LoginState → LoginUseCase → AuthRepositoryImpl
  → AuthRemoteDataSource (anonymous POST /api/auth/login)
  → AuthSession.setSession(token, user)
  → subsequent receiving calls send Bearer via ApiClient
```

## Run

Backend on `:5000` with a valid user:

```bash
cd nativeapps
./gradlew :desktopApp:run
```
