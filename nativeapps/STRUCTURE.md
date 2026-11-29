# nativeapps — estructura objetivo (Feature-First + KMP)

Este directorio contiene el proyecto Kotlin Multiplatform de Smart WMS.

## Estado actual

Plantilla KMP funcional (Compose Multiplatform):

- `shared/` — código compartido (bootstrap actual)
- `androidApp/` — aplicación Android de entrada
- `desktopApp/` — aplicación Desktop de entrada
- `iosApp/` — aplicación iOS de entrada

## Estructura objetivo (scaffolding añadido)

```text
nativeapps/
├── shared/                    # Kotlin Multiplatform Library (núcleo)
│   └── src/
│       ├── commonMain/kotlin/
│       ├── androidMain/kotlin/
│       ├── desktopMain/kotlin/   # o jvmMain según template
│       └── iosMain/kotlin/
│
├── feature/                   # Features operativas (KMP Library cada una)
│   ├── receiving/
│   ├── putaway/
│   ├── picking/
│   ├── packing/
│   ├── shipping/
│   ├── inventory/
│   └── transfer/
│
├── ui-common/                 # Componentes UI compartidos (KMP + Compose)
│
├── app-floor/                 # App principal de piso (familia multiplataforma)
│   ├── sharedApp/             # navegación + composición de features
│   ├── androidApp/
│   └── desktopApp/
│
├── app-inventory/             # App distinta (solo Android, UI propia)
│   └── androidApp/
│
├── app-supervisor/            # App distinta (solo Android, opcional)
│   └── androidApp/
│
├── androidApp/                # Bootstrap actual (se migrará hacia app-floor)
├── desktopApp/                # Bootstrap actual
└── iosApp/                    # Bootstrap actual
```

## Tipos de módulo Gradle

| Carpeta | Tipo de módulo |
|---------|----------------|
| `shared` | Kotlin Multiplatform Library |
| `feature/*` | Kotlin Multiplatform Library |
| `ui-common` | Kotlin Multiplatform Library (Compose) |
| `app-*/sharedApp` | Kotlin Multiplatform Library |
| `app-*/androidApp` | Android Application |
| `app-*/desktopApp` | Compose Desktop Application |
| `iosApp` | Xcode / iOS entry |

## Regla de dependencias

```text
App  →  Feature(s)  →  shared
App  →  ui-common
Feature ↛ App
Feature ↛ Feature (evitar acoplamiento fuerte)
```

- **shared**: entidades, DTOs, mappers, ApiClient, auth, WarehouseContext.
- **feature-***: casos de uso y estado de dominio de una capacidad.
- **ui-common**: componentes visuales realmente reutilizables.
- **app-***: entry points + UI propia + selección de features.

## Apps previstas

| App | Rol | Plataformas | Features típicas |
|-----|-----|-------------|------------------|
| app-floor | Operario de piso | Android + Desktop (+ iOS futuro) | receiving, putaway, picking, packing, shipping, inventory, transfer |
| app-inventory | Contador / auditor | Android | inventory (+ auth) |
| app-supervisor | Supervisor de piso | Android | subset + excepciones |

## Notas

- Las carpetas de `feature/`, `ui-common/` y `app-*` están preparadas con `.gitkeep`.
- Aún **no** están registradas en `settings.gradle.kts` ni tienen `build.gradle.kts`.
- El siguiente paso es registrar módulos uno a uno y mover el bootstrap actual hacia `app-floor`.
- No modificar el backend Flask desde este árbol.
