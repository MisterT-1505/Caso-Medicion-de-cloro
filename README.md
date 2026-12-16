# App Cloro — Monitoreo de cloro en bebederos avícolas

Aplicación Android nativa (Kotlin + Jetpack Compose) para monitorear el nivel
de cloro de los bebederos de una red de granjas avícolas, detectar
desviaciones, registrar acciones correctivas y validarlas por supervisión.

| | |
|---|---|
| **Asignatura** | DSY1105 — Desarrollo de Aplicaciones Móviles |
| **Evaluación** | Evaluación Final Transversal (EFT): app funcional + microservicios + pruebas + APK firmado |
| **Integrantes** | Benjamin ([MisterT-1505](https://github.com/MisterT-1505)) y Javier |
| **App** | <https://github.com/MisterT-1505/Caso-Medicion-de-cloro> |
| **Backend** | <https://github.com/MisterT-1505/AppCloroBackend> |
| **Paquete** | `com.example.cloromonitoreo` |
| **Versión** | 1.0 (versionCode 1) |

## Contexto

En una red de granjas avícolas el cloro del agua de bebida debe mantenerse en
un rango seguro para evitar enfermedades. Hoy la medición se hace a mano, en
planillas, y las desviaciones se detectan tarde. La app digitaliza ese proceso:
el operario registra o simula la lectura de cada punto (galpón), la app evalúa
el nivel, genera alertas cuando está fuera de rango y permite documentar la
corrección con foto, responsable y nuevo nivel. El supervisor valida y cierra
la acción. El clima de la granja se consulta en línea para contextualizar la
medición.

## Funcionalidades

- **Login real** contra `ms-operaciones` (correo + contraseña) con roles
  `OPERARIO`, `SUPERVISOR` y `JEFATURA`; sin usuarios hardcodeados.
- **Panel de control** con bienvenida por rol, contadores Normal / Advertencia /
  Crítico, indicadores (promedio, mínimo y máximo), clima actual y referencia
  de rangos técnicos.
- **Puntos de medición**: 3 granjas × 4 galpones = 12 puntos cargados desde el
  backend; última lectura por punto, estado y hora.
- **Simulación de sensores**: `POST /api/mediciones/simular` genera lecturas y
  la app las guarda en Room y evalúa cada una.
- **Registro manual** de una medición con validación de rango; informa si quedó
  guardada en el backend o solo en el teléfono.
- **Alertas** sincronizadas con `ms-operaciones`: se crean automáticamente
  cuando una lectura queda fuera de 3.00–5.00 ppm, tanto al registrar a mano
  como al sincronizar sensores. Se pueden filtrar solo las críticas.
- **Acciones correctivas** con descripción, responsable, nuevo nivel de cloro y
  respaldo fotográfico (cámara o galería). Al guardar se envía al backend y se
  resuelve la alerta asociada.
- **Validación de supervisor**: solo `SUPERVISOR` y `JEFATURA` ven el botón
  para validar y cerrar la acción.
- **Historial** con filtros por período (24 h, 7 días, 30 días) y por tipo
  (mediciones o acciones correctivas).
- **Notificaciones locales** cuando se detecta una lectura crítica.
- **Room como caché**: si el backend no responde, la app sigue mostrando los
  últimos datos y avisa del problema de conexión.
- **Clima en línea** con Open-Meteo (temperatura, humedad y precipitación).

## Arquitectura

```text
┌──────────────────────────┐   Retrofit / HTTP   ┌────────────────────────────┐
│ App Android              │ ──────────────────► │ ms-mediciones  :6767       │
│ Kotlin + Jetpack Compose │                     │ Spring Boot + H2 (archivo) │
│ Room (caché local)       │ ──────────────────► │ ms-operaciones :8082       │
│                          │                     │ Spring Boot + H2 (archivo) │
│                          │ ──────────────────► │ Open-Meteo (HTTPS)         │
└──────────────────────────┘                     └────────────────────────────┘
```

- La app es la única que conoce a los dos microservicios: **no comparten base
  de datos**. `ms-mediciones` guarda mediciones y `ms-operaciones` guarda
  usuarios, alertas y acciones.
- Room replica lo necesario para funcionar sin red (mediciones y acciones).
- La URL de cada servicio se inyecta en tiempo de compilación desde
  `local.properties` (`BuildConfig.API_MEDICIONES_BASE_URL` y
  `BuildConfig.API_OPERACIONES_BASE_URL`).

### Estructura del código

```text
app/src/main/java/com/example/cloromonitoreo/
├── data/
│   ├── local/          Room: entidades, DAOs y base de datos
│   ├── model/          Reglas de negocio (rango de cloro, última por punto)
│   ├── remote/         Retrofit, APIs, DTOs y mappers
│   └── repository/     CloroRepository y ClimaRepository
├── ui/
│   ├── navigation/     Drawer + NavHost
│   ├── screen/         Login, Panel, Puntos, Detalle, Alertas, Acción, Historial
│   └── viewmodel/      Auth, Monitoreo, Alertas, RegistroAccion, Clima
└── MainActivity.kt
```

## Regla de cloro

| Estado | Rango (ppm) |
|---|---|
| Normal | 3.00 a 5.00 |
| Advertencia | 2.00 a < 3.00, o > 5.00 a 6.00 |
| Crítico | < 2.00, o > 6.00 |

La misma regla se aplica en la app y en los datos semilla del backend.

## Capturas

| Login | Panel de control |
|---|---|
| ![Login](docs/capturas/01-login.png) | ![Panel](docs/capturas/02-inicio.png) |

| Puntos de medición | Detalle y simulación |
|---|---|
| ![Puntos](docs/capturas/03-puntos.png) | ![Detalle](docs/capturas/04-detalle.png) |

| Medición guardada en el backend | Alertas sincronizadas |
|---|---|
| ![Medición](docs/capturas/05-medicion.png) | ![Alertas](docs/capturas/06-alertas.png) |

| Acción correctiva | Acción validada por supervisor |
|---|---|
| ![Acción](docs/capturas/07-accion.png) | ![Validación](docs/capturas/10-validacion.png) |

| Historial de mediciones | Historial de acciones |
|---|---|
| ![Historial](docs/capturas/08-historial.png) | ![Acciones](docs/capturas/09-acciones.png) |

Las capturas se tomaron en el emulador con el APK **release firmado** y ambos
microservicios levantados.

## Requisitos

- Android Studio (Ladybug o superior) y Android SDK 35.
- JDK 21 para compilar (el proyecto usa `sourceCompatibility 11`).
- Backend `AppCloroBackend` con JDK 21 y Maven Wrapper (incluido).
- Emulador (API 26+) o celular físico con Android 8.0 o superior.

## Configuración de la conexión

Crear `local.properties` en la raíz de `App/` (no se versiona):

```properties
sdk.dir=C\:\\Users\\<usuario>\\AppData\\Local\\Android\\Sdk

# Emulador: 10.0.2.2 es el PC visto desde el emulador.
# Celular físico: usar la IP LAN del PC, por ejemplo 192.168.1.50.
API_HOST=10.0.2.2
API_MED_PORT=6767
API_OPS_PORT=8082
```

> La IP y los puertos se insertan al compilar. Si cambias `API_HOST` debes
> volver a compilar el APK (debug o release).

## Cómo ejecutar

1. **Levantar el backend** (dos terminales, desde `AppCloroBackend/`):

   ```powershell
   cd ms-mediciones
   .\mvnw.cmd spring-boot:run     # http://localhost:6767

   cd ms-operaciones
   .\mvnw.cmd spring-boot:run     # http://localhost:8082
   ```

   Verificar: <http://localhost:6767/api/health> y
   <http://localhost:8082/api/health>.

2. **Compilar e instalar la app**:

   ```powershell
   cd App
   .\gradlew.bat :app:assembleDebug
   .\gradlew.bat :app:installDebug
   ```

   O abrir `App/` en Android Studio y ejecutar en el emulador.

3. **Ingresar** con una de las cuentas de prueba.
4. Si se prueba en un celular físico: misma red WiFi que el PC, `API_HOST` con
   la IP LAN, recompilar y permitir los puertos 6767 y 8082 en el firewall de
   Windows.

## Verificación del backend y consolas H2

| Servicio | Health | Consola H2 |
|---|---|---|
| `ms-mediciones` | <http://localhost:6767/api/health> | <http://localhost:6767/h2-console> |
| `ms-operaciones` | <http://localhost:8082/api/health> | <http://localhost:8082/h2-console> |

Datos de conexión de H2 (los dos servicios):

```text
Driver:   org.h2.Driver
Usuario:  sa
Password: (vacía)
JDBC URL ms-mediciones: jdbc:h2:file:./data/mediciones
JDBC URL ms-operaciones: jdbc:h2:file:./data/operaciones
```

Tablas que puedes revisar:

| Servicio | Tablas |
|---|---|
| `ms-mediciones` | `granjas`, `puntos_medicion`, `mediciones` |
| `ms-operaciones` | `usuarios`, `alertas`, `acciones_correctivas` |

Consultas útiles en la consola:

```sql
SELECT * FROM mediciones ORDER BY fecha_hora DESC;
SELECT * FROM alertas WHERE resuelta = FALSE;
SELECT * FROM acciones_correctivas;
```

> La consola solo funciona con el servicio levantado y en la misma máquina.
> Las carpetas `data/` se crean solas en el primer arranque; si borras
> `data/` con el servicio detenido, vuelven las semillas originales
> (12 puntos y 3 alertas).

### Prueba manual sugerida

1. Abre los dos `health` y confirma `"status":"UP"`.
2. Entra como operario y revisa el panel (contadores y clima).
3. En Puntos cambia de granja y pulsa **Sincronizar lectura de sensores**.
4. En Detalle registra `4.2` (normal) y luego `1.5` (crítico): la segunda debe
   crear una alerta y una notificación.
5. En Alertas aplica una corrección y verifica que la alerta desaparece.
6. Entra como supervisor, abre Historial → Acciones Correctivas y valida la
   acción; en H2 debe quedar `validada_por_supervisor = TRUE`.

## Credenciales de prueba (`ms-operaciones`)

| Rol | Correo | Contraseña | Granja asignada |
|---|---|---|---|
| Operario | `operario@appcloro.cl` | `123456` | Granja Melipilla |
| Supervisor | `supervisor@appcloro.cl` | `123456` | Granja Melipilla |
| Operario | `javier@appcloro.cl` | `123456` | Granja Paine |
| Jefatura | `jefatura@appcloro.cl` | `123456` | Todas las granjas |

La pantalla de login tiene botones de autocompletado para las cuentas de
operario y supervisor.

## Endpoints consumidos

### `ms-mediciones` (`:6767`)

| Método | Ruta | Uso en la app |
|---|---|---|
| GET | `/api/health` | Verificar disponibilidad |
| GET | `/api/granjas` | Listar granjas |
| GET | `/api/puntos?granja=` | Puntos de medición |
| GET | `/api/mediciones/ultimas?granja=` | Última lectura por punto |
| GET | `/api/mediciones/punto/{puntoId}` | Historial de un punto |
| POST | `/api/mediciones` | Registrar medición manual |
| PUT | `/api/mediciones/{id}` | Actualizar medición |
| DELETE | `/api/mediciones/{id}` | Eliminar medición |
| POST | `/api/mediciones/simular?granja=` | Simular sensores |

### `ms-operaciones` (`:8082`)

| Método | Ruta | Uso en la app |
|---|---|---|
| GET | `/api/health` | Verificar disponibilidad |
| POST | `/api/auth/login` | Inicio de sesión |
| GET | `/api/usuarios` | Listado de usuarios |
| GET | `/api/alertas?granja=&resuelta=` | Alertas activas |
| POST | `/api/alertas` | Crear alerta por lectura fuera de rango |
| PATCH | `/api/alertas/{id}/resolver` | Resolver alerta al aplicar corrección |
| GET | `/api/acciones?puntoId=&alertaId=` | Acciones correctivas |
| POST | `/api/acciones` | Registrar acción correctiva |
| PUT | `/api/acciones/{id}` | Actualizar acción |
| DELETE | `/api/acciones/{id}` | Eliminar acción (Supervisor/Jefatura) |
| PATCH | `/api/acciones/{id}/validar` | Validar y cerrar acción |

### API externa

- **Open-Meteo** — `https://api.open-meteo.com/v1/forecast` con coordenadas de
  cada granja (Melipilla, Paine y Talagante). Se muestra en el panel y no
  requiere clave.

## Pruebas unitarias

```powershell
cd App
.\gradlew.bat :app:testDebugUnitTest
```

**75 pruebas** (JUnit 4 + MockK + `kotlinx-coroutines-test`):

| Clase | Pruebas | Qué cubre |
|---|---:|---|
| `CalculoEstadoCloroTest` | 3 | Normal, advertencia y crítico en los bordes |
| `UltimasPorPuntoTest` | 3 | Última medición por punto, sin duplicados |
| `MedicionMapperTest` | 2 | DTO de `ms-mediciones` ↔ entidad Room |
| `OperacionesMapperTest` | 5 | Alertas y acciones de `ms-operaciones` |
| `ClimaCoordenadasTest` | 3 | Coordenadas y fallback de granja |
| `ClimaRepositoryTest` | 4 | Consulta y mapeo de clima desde Open-Meteo |
| `CloroRepositoryTest` | 22 | Registro, sincronización, alertas y CRUD de acciones |
| `ClimaViewModelTest` | 5 | Carga, caché por granja y errores de clima |
| `MonitoreoViewModelTest` | 11 | Estado de granjas, mediciones y validación |
| `AuthViewModelTest` | 6 | Validación de login, errores HTTP/red y cierre |
| `RegistroAccionViewModelTest` | 3 | Validaciones y guardado de acción correctiva |
| `AlertasViewModelTest` | 3 | Carga de alertas, fallback local y filtro crítico |
| `ExampleUnitTest` | 5 | Utilidades generales |

El backend suma **24 pruebas** (10 de `ms-mediciones` y 14 de
`ms-operaciones`), documentadas en el repositorio del backend.

### Cobertura de pruebas (JaCoCo)

El build `debug` tiene habilitada la cobertura de pruebas unitarias
(`enableUnitTestCoverage = true` en `app/build.gradle.kts`). Para generar el
reporte:

```powershell
cd App
.\gradlew.bat :app:createDebugUnitTestCoverageReport
start app\build\reports\coverage\test\debug\index.html
```

Con las 75 pruebas actuales el reporte global es **25,5 % de líneas**. Es un
número bajo porque JaCoCo incluye todas las pantallas Compose, que no se
ejercitan con JUnit puro. Los paquetes con lógica cubierta son `ui/viewmodel`
(86,4 %), `data/repository` (88,5 %), `data/local/entity` (100 %),
`data/remote/dto` (83,5 %) y `data/model` (56,8 %). El reporte del backend es
la evidencia principal de cobertura.

![Reporte JaCoCo de las pruebas unitarias de la app](docs/jacoco/cobertura-app.jpg)

> En la captura, la columna `Cov` mide **instrucciones**; la cobertura de
> líneas se lee en `Missed Lines` (por ejemplo, `data/repository` 169/191 =
> 88,5 % y el total 707/2.771 = 25,5 %).

## APK firmado (release)

| Artefacto | Ruta |
|---|---|
| APK firmado | [`apk/AppCloro-v1.0-release.apk`](apk/AppCloro-v1.0-release.apk) |
| Keystore | [`keystore/appcloro-release.jks`](keystore/appcloro-release.jks) |
| Credenciales | [`keystore.properties`](keystore.properties) |
| Configuración | `signingConfigs` en `app/build.gradle.kts` |

- Alias: `appcloro`
- Contraseña del keystore y de la clave: `AppCloro2026` (llave de demostración
  del proyecto, **no usar en producción**)
- Validez: 10.000 días, RSA 2048
- Firma: APK Signature Scheme v2 verificada con `apksigner`
- SHA-256 del APK incluido: `841F4D3F26F41C27ABF1D196BA84BD38BD416C669302ACD663B3A75BEF671FB3`

Para regenerar el APK:

```powershell
cd App
.\gradlew.bat :app:assembleRelease
copy app\build\outputs\apk\release\app-release.apk apk\AppCloro-v1.0-release.apk
```

Para verificar la firma:

```powershell
$bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0"
& "$bt\apksigner.bat" verify --verbose apk\AppCloro-v1.0-release.apk
```

> El APK del repositorio está compilado con `API_HOST=10.0.2.2` (emulador).
> Para un celular, cambia `local.properties`, ejecuta `assembleRelease` y
> reemplaza el archivo en `apk/`.

## Limitaciones y notas de la defensa

- El login es simple (sin JWT ni HTTPS): es una simplificación acordada para el
  alcance de la evaluación. Las contraseñas se guardan con SHA-256 en el
  backend.
- La restricción de eliminar/validar acciones por rol se aplica en la app; el
  backend no valida roles en cada endpoint.
- Los sensores son simulados por `ms-mediciones`; no hay hardware real.
- La foto de respaldo se guarda como URI local en el teléfono; el backend
  conserva la referencia, no el archivo.
- El keystore y sus credenciales están en el repositorio porque la entrega lo
  exige; en un proyecto real irían fuera del control de versiones.
