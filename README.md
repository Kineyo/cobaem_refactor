# COBAEM Refactor (`v2.0.0-modular`)

Migración completa y modular de la app estudiantil **COBAEM** (`com.cobaem.app.refactor`, convive sin colisionar con `com.cobaem.app`) con **Kotlin / Jetpack Compose únicamente como frontend** y **C++17 + SQLite3 embebido como backend**.

## Radiografía del código

| Módulo | Rol | Contenido clave |
| --- | --- | --- |
| `:app` | Arranque y navegación | `CobaemApplication.kt` (init DB SQLite3 + `DailySyncScheduler`), `MainActivity.kt` (`NavHost` completo). |
| `:core-designsystem` | Tema rojo escolar e íconos | `CobaemTheme.kt`, `CobaemComponents.kt`, Material Icons vectoriales y activos institucionales (`banner_cobaem.jpg`, `logo_cobaem.png`, `logo_edomex.png`). |
| `:core-native` | Backend completo C++17 (NDK) | SQLite3 3.55.0 embebido, `domain/grade_calculator.*` (fórmula `(P1+P2)/2` + `Trabajo Final` aparte en `6.0–7.9`), `parsers/siades_parser.*` (HTML + hash FNV-1a), `db/database.*`, `games/game_engines.*` (física de Hormiga Run, Dilemas y Reflejo 2P) y `NativeBridge.kt`. |
| `:core-data` | Transporte HTTPS delgado + sync diario | `SiadesEndpoints.kt`, `SecureSessionStore.kt` (Android Keystore), `SiadesHttpClient.kt` (OkHttp), `DailySyncWorker.kt` (WorkManager 24h con batería no baja) y `CobaemRepository.kt`. |
| `:feature-home` | Pantalla principal | `HomeScreen.kt` con banner institucional y cuadrícula de acceso rápido. |
| `:feature-academic` | Portal estudiantil y docente | Login, Dashboard (sin QR ni Prefectura), Calificaciones offline con desglose de TF, Materias, Pagos, Docentes, Evaluación Docente, Constancias, Credencial, Calendario PDF (`calendario.pdf`) y Panel Docente. |
| `:feature-games` | 3 minijuegos funcionales | **Hormiga Run** (migrado del original con récords en SQLite), **Dilemas en 10 Segundos** y **Reflejo Matemático / Lógico (2P)** (math, comparación y Stroop). |
| `:feature-about` | Información y créditos | `AcercaDeScreen.kt` con aviso legal, estado del backend nativo y licencia MIT. |

## Endpoints SIADES conectados

- `POST /siades/login/validar` · `GET /siades/login/logout`
- `GET /siades/dashboard`
- `GET /siades/alumno/calificaciones`
- `GET /siades/alumno/materias`
- `GET /siades/alumno/pagos`
- `GET /siades/alumno/docentes`
- `GET /siades/docente/evaluacion`
- `GET /siades/alumno/solicitud/constancia` · `POST /siades/alumno/solicitud/solicitud_cons`
- `GET /siades/alumno/solicitud/credencial` · `POST /siades/alumno/solicitud/solicitud_cred`
- `GET /fotos/alumnos/{matricula}.jpg`

## Fórmula de calificaciones

- `promedio_parcial = (P1 + P2) / 2`
- `Trabajo Final` viene vacío por defecto (`NULL`).
- Si el alumno no exentó (`6.0 ≤ promedio_parcial ≤ 7.9`), se marca elegible a Trabajo Final; al existir calificación de `Trabajo Final`, se muestra aparte y se suma (`final_calculado = promedio_parcial + trabajo_final`).

## Compilación local y pruebas

```bash
# Tests nativos C++17 (host)
gcc -O1 -DSQLITE_THREADSAFE=1 -DSQLITE_OMIT_LOAD_EXTENSION=1 -c core-native/src/main/cpp/third_party/sqlite3/sqlite3.c -o /tmp/sqlite3.o
g++ -std=c++17 -O2 -Icore-native/src/main/cpp -Icore-native/src/main/cpp/third_party/sqlite3 \
  core-native/src/test/cpp/test_core.cpp core-native/src/main/cpp/domain/grade_calculator.cpp \
  core-native/src/main/cpp/parsers/siades_parser.cpp core-native/src/main/cpp/db/database.cpp \
  core-native/src/main/cpp/games/game_engines.cpp /tmp/sqlite3.o -lpthread -ldl -o /tmp/test_core && /tmp/test_core

# APK Android (Debug)
gradle assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## CI/CD

- **CI (`.github/workflows/ci.yml`):** Compila `assembleDebug` en cada `push`/`PR` a `main` y sube el APK como artefacto.
- **Release (`.github/workflows/release.yml`):** Al crear un tag `v*`, compila y publica el GitHub Release con el APK adjunto.

## Licencia

Distribuido bajo licencia MIT. Ver [LICENSE](LICENSE).
