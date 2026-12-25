# Aventuras X Chile 360°

> *"Tú eliges el destino, nosotros te ayudamos a vivir la aventura"*

Aplicación móvil nativa para Android desarrollada en **Kotlin** y **Jetpack Compose (Material Design 3)** con integración completa de **Firebase Authentication (Google Sign-In)**, **Cloud Firestore**, **Firebase AI Logic (Gemini)**, geolocalización GPS y **Photo Picker**.

---

## Funcionalidades principales

1. **INICIO**: Portada con identidad visual oficial, estado de Pasaporte Digital, carrusel de destinos icónicos de Chile, acceso rápido a viajes guardados, comunidad y Centro de Notificaciones.
2. **CREA TU AVENTURA**: Planificador turístico inteligente con IA (`Firebase.ai` con `gemini-4-hydrogen` y failover automático a `gemini-3.5-flash-lite`) que genera itinerarios estructurados día por día en **pesos chilenos (CLP)**, con edición de actividades, guardado en Firestore y envío por ShareSheet.
3. **VIVE TU AVENTURA**: Mapa turístico interactivo de Chile, solicitud segura de GPS en tiempo real (`ACCESS_FINE_LOCATION`), cálculo de distancias en km, filtros por atractivos/restaurantes/excursiones, apertura de rutas en Google Maps, acceso a itinerarios guardados, información práctica (emergencias 131/132/133/136, CONAF) y chat en streaming con el **Asistente Turístico IA**.
4. **RECUERDA TU AVENTURA & COMUNIDAD**:
   - **Pasaporte Digital**: Sellos digitales por destino, insignias, puntos, recompensas y álbum fotográfico con selección de imágenes mediante **Android Photo Picker** (sin permisos amplios de almacenamiento).
   - **Comunidad de Viajeros**: Publicación de experiencias con fotos, calificación por estrellas, filtros por macrozona y recomendaciones útiles en tiempo real.
5. **PERFIL DEL VIAJERO**: Gestión de datos personales, preferencias turísticas, fotografía de perfil, configuración de notificaciones y recordatorios, enlace a seguridad/recuperación de Cuenta Google y cierre de sesión seguro.

---

## Estructura del proyecto

- `app/src/main/java/com/example/`:
  - `MainActivity.kt` — Arranque con `configureAppCheck(this, intent)`, gating de autenticación y barra inferior de 5 pestañas.
  - `ai/TravelAiService.kt` — Generación estructurada de itinerarios JSON y chat multi-turno con Firebase AI Logic.
  - `core/` — `AppCheckHelper.kt`, `AuthHelper.kt` (Credential Manager) y `FirestoreErrorHandler.kt`.
  - `data/AventurasRepository.kt` — Capa de datos Firestore con base de datos nombrada (`R.string.firestore_database_id`).
  - `location/LocationHelper.kt` — Geolocalización GPS y cálculo de distancias Haversine.
  - `model/` — Modelos de dominio (`TravelModels.kt`) y catálogo geográfico de Chile (`ChileCatalog.kt`).
  - `ui/` — Tema (`Color.kt`, `Type.kt`, `Theme.kt`), componentes y pantallas (`AuthScreen`, `InicioScreen`, `CreaScreen`, `ViveScreen`, `RecuerdaScreen`, `PerfilScreen`).
- `firestore.rules`, `firebase-blueprint.json`, `firestore.test.js` — Esquema, reglas de seguridad Zero-Trust y pruebas automatizadas en emulador.
- `.github/workflows/android-ci.yml` — Flujo de integración continua para generar APK y AAB.

---

## Requisitos y configuración

- **Android Studio** (Ladybug o superior) con **JDK 17 / 21** y Android SDK 37.
- **Firebase**:
  - `app/google-services.json` y `app/src/main/res/values/firebase_applet_config.xml` ya están configurados para el entorno del proyecto (`firestore_database_id` y `recaptcha_site_key`).
  - Para publicar en Google Play con tu propia firma de producción (`release`), registra el certificado SHA-1 / SHA-256 de Play App Signing en Firebase Console y configura las variables de firma (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) en tus secretos de CI/CD.
  - No se requiere `GEMINI_API_KEY` en el cliente: las llamadas a Gemini utilizan **Firebase AI Logic** protegido por **Firebase App Check**.

---

## Compilación local (APK y AAB)

```bash
# Compilar Kotlin y verificar código
./gradlew :app:compileDebugKotlin

# Generar APK instalable de prueba (debug)
./gradlew :app:assembleDebug
# Salida: app/build/outputs/apk/debug/app-debug.apk

# Generar Android App Bundle (AAB) para Google Play
./gradlew :app:bundleRelease
# Salida: app/build/outputs/bundle/release/app-release.aab
```

### Pruebas de reglas de seguridad Firestore

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## Publicación en GitHub y actualizaciones

1. Inicializa o vincula tu repositorio en GitHub y realiza push a la rama `main`.
2. El workflow `.github/workflows/android-ci.yml` compilará automáticamente el APK de depuración y validará las pruebas unitarias en cada push o pull request.
3. Para nuevas versiones hacia Google Play, incrementa `versionCode` y `versionName` en `app/build.gradle.kts`, genera el AAB con `./gradlew :app:bundleRelease` y súbelo a Google Play Console.
