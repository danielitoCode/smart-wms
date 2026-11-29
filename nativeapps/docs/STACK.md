# nativeapps — stack de dependencias

Alineado con Kotlin **2.4.21**, Compose Multiplatform **1.12.2**, AGP **9.1.1**.

| Capacidad | Biblioteca | Versión | Notas |
|-----------|------------|---------|-------|
| Navegación | `org.jetbrains.androidx.navigation3:navigation3-ui` | 1.2.0 | Nav3 multiplataforma (fork JetBrains) |
| Adaptive / window size | `org.jetbrains.compose.material3.adaptive:adaptive*` | 1.3.0 | Incluye `adaptive-navigation3` para escenas list-detail con Nav3 |
| DI | Koin (`koin-core`, `koin-compose`, `koin-compose-viewmodel`) | 4.2.2 | `koin-android` solo en androidMain / androidApp |
| Iconos | `material-icons-extended` | 1.7.3 | Último artefacto CMP publicado (pinned); migrar a Material Symbols a medio plazo |
| HTTP | Ktor client | 3.6.2 | Engines: OkHttp (Android), Darwin (iOS), CIO (Desktop) |
| Serialización | kotlinx.serialization JSON | 1.11.0 | Plugin `kotlin.plugin.serialization` = versión Kotlin |
| Offline DB | Room3 (`androidx.room3`) | 3.0.3 | KSP `2.3.12`; plugin Room3 listo en catálogo |
| SQLite driver | `androidx.sqlite:sqlite-bundled` | 2.6.2 | Backend KMP de Room3 |
| Cache / prefs | DataStore Preferences | 1.3.0 | `datastore-preferences-core` en common; Android artifact en androidMain |

## Dónde vive cada dependencia

- **commonMain (`shared`)**: Nav3, Adaptive, Koin core/compose, Ktor core, serialization, Room3 runtime, DataStore core, icons extended.
- **androidMain**: Ktor OkHttp, Koin Android, DataStore Android.
- **iosMain**: Ktor Darwin.
- **jvmMain**: Ktor CIO.
- **androidApp**: Koin Android + proyectos `:shared` y features.

## Room3 / KSP (siguiente paso de código)

Cuando se añadan `@Database` / `@Dao`:

1. Aplicar `alias(libs.plugins.ksp)` y `alias(libs.plugins.room3)` en el módulo que genere código.
2. `ksp(libs.room3.compiler)` por target según la doc Room3 KMP.
3. Configurar `room { schemaDirectory(...) }` si se versionan esquemas.

## Material Icons Extended

El artefacto CMP quedó fijado en **1.7.3** y no recibe updates. Usar R8/Proguard para strip de iconos no usados, o migrar iconos críticos a vectores / Material Symbols.
