# Caso-Medicion-de-cloro

Aplicación móvil Android (Kotlin + Jetpack Compose + Room + Retrofit) para el monitoreo de niveles de cloro en bebederos, gestión de alertas sanitarias y registro de acciones correctivas.

## Arquitectura y Microservicios

La app consume dos microservicios Spring Boot del repositorio `AppCloroBackend`:

| Microservicio | Puerto por defecto | Responsabilidad |
| :--- | :---: | :--- |
| `ms-mediciones` | `6767` | Registro, consulta y simulación de mediciones de cloro (ppm). |
| `ms-operaciones` | `8082` | Autenticación de usuarios, alertas activas, acciones correctivas y validación de supervisor. |

> En el emulador de Android se usa `10.0.2.2` como host del PC. Para probar en un celular físico, configura `API_HOST=<IP_LAN_DEL_PC>` en `local.properties`.

## Endpoints consumidos de `ms-operaciones` (`:8082`)

* `POST /api/auth/login` — Inicio de sesión con correo y contraseña.
* `GET /api/usuarios` — Listado de usuarios registrados.
* `GET /api/alertas` — Consulta de alertas (filtrable por `granja` y `resuelta`).
* `POST /api/alertas` — Creación de alerta ante mediciones fuera de rango.
* `PATCH /api/alertas/{id}/resolver` — Marca una alerta como resuelta al aplicar una corrección.
* `GET /api/acciones` — Listado de acciones correctivas.
* `POST /api/acciones` — Registro de una nueva acción correctiva.
* `PUT /api/acciones/{id}` — Actualización de una acción correctiva.
* `DELETE /api/acciones/{id}` — Eliminación de una acción correctiva (rol Supervisor/Jefatura).
* `PATCH /api/acciones/{id}/validar` — Validación y cierre de una acción por parte del Supervisor.

## Credenciales de prueba (`ms-operaciones`)

| Rol | Correo | Contraseña |
| :--- | :--- | :--- |
| Operario | `operario@appcloro.cl` | `123456` |
| Supervisor | `supervisor@appcloro.cl` | `123456` |
| Operario | `javier@appcloro.cl` | `123456` |
| Jefatura | `jefatura@appcloro.cl` | `123456` |

## Compilación y pruebas

```bash
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest