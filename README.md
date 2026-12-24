# COBAEM Refactor (`v2.0.0-modular`)

Aplicación Android modularizada en Kotlin + Jetpack Compose para control escolar, ver califificaciones y pagos sin internet y con un núcleo nativo en C++17 (JNI) y scripts Lua de respaldo/lógica para minijuegos educativos.

## Radiografía del código

| Módulo | Rol | Contenido clave |
| --- | --- | --- |
| `:app` | Punto de entrada y navegación | `MainActivity.kt` con `NavHost` (Compose Navigation) conectando todas las pantallas. |
| `:core-designsystem` | Tema e iconografía | `CobaemTheme.kt` y drawables vectoriales (`ic_calificaciones`, `ic_materias`, `ic_calendario`, `ic_pagos`, `ic_juegos`, `ic_acerca`). |
| `:core-data` | Datos y menú principal | `CobaemRepository.kt` con `DashboardEntry` y las rutas del dashboard. |
| `:core-native` | Núcleo nativo C++17 + Lua | `NativeBridge.kt` (JNI con fallback en Kotlin para JVM), `cobaem_core.cpp`, `CMakeLists.txt` y scripts `dilemas_eval.lua` / `reflejo_gen.lua`. |
| `:feature-home` | Pantalla de inicio | `HomeScreen.kt` con acceso a las secciones principales. |
| `:feature-academic` | Secciones académicas | `AcademicSectionScreen.kt` (Calificaciones, Materias, Calendario y Pagos). |
| `:feature-games` | Minijuegos | `GamesHubScreen.kt`, `DilemasScreen.kt` (`dilemas.json`) y `ReflejoScreen.kt` (2 jugadores en pantalla partida). |
| `:feature-about` | Información y créditos | `AcercaDeScreen.kt` con arquitectura, licencia MIT y créditos. |

## Stack técnico

- **Android Gradle Plugin:** 8.7.3 | **Kotlin:** 2.0.21 | **Compose Compiler:** 2.0.21
- **SDK:** `minSdk = 21`, `targetSdk = 35`, `compileSdk = 35`
- **JVM:** Java 17
- **Nativo:** CMake 3.22.1 + NDK `26.1.10909125` (`arm64-v8a`, `armeabi-v7a`)

## Compilación local

```bash
gradle assembleDebug
```

El APK se genera en: `app/build/outputs/apk/debug/app-debug.apk`.

## CI/CD

- **CI (`.github/workflows/ci.yml`):** Compila el proyecto en cada `push` y `pull_request` hacia `main` y sube el APK debug como artefacto.
- **Release (`.github/workflows/release.yml`):** Al crear un tag `v*` (ej. `git tag v2.0.0 && git push origin v2.0.0`), compila el APK y publica un GitHub Release con el binario adjunto.

## Licencia

Distribuido bajo licencia MIT. Ver [LICENSE](LICENSE).
