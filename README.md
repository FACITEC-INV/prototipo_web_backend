![banner](https://uccc8e4b245aaeff0f682bc9b0ff.previews.dropboxusercontent.com/p/thumb/AC4YQ87P-3mtvTgCWc0YrAdmKdjLSL4wqXUo9flTrku5SHqGuSxZIYryELd3KRCu3dhqUSnYKupdY1ncid_rqH9faIQatwT7gqsempNWH6KdKfn_3BtW1tEIXrrPSjXyCEOVYmtMJwdClP5u0jBCrPqZDpXXb3sDl_8rVEvIDED-beQAJ8Wj6KMkR3WzaNJFjsaohCk4NfK6VCBQghrmfYDD7kdL4-SHtjaZgQBRSBNYgNeexbkFJPFXygw9N8KRnF4GsgHTdopuARIKJSWi0G9ES3BCg8H1TwRkTSifynprOumgFoJYCLQmbRmfLrNCOPGDQSZqXyU8aITF79NNbB3dE0B8JKrOkoquHTeeferOaGN6H86s0EO5s_9CbYelrvI/p.png?is_prewarmed=true)

# Backend del Sistema de Monitoreo de Calidad de Agua (pinv01_267_ws)

Este repositorio contiene el código fuente para el servicio backend del Prototipo de Sistema de Monitoreo y Alerta Temprana de la Calidad del Agua, desarrollado en el marco de un proyecto de investigación de FACITEC.

## Sobre el Proyecto

- **Título del Proyecto:** PINV01-267: Sistema de red de sensores inalámbricos para el monitoreo de la calidad del agua en cauces hídricos del departamento del Canindeyú.
- **Institución:** FACITEC (Facultad de Ciencias y Tecnología - Universidad Nacional de Canindeyú).
- **Financiamiento:** CONACYT (Consejo Nacional de Ciencia y Tecnología).
- **Objetivo:** Desarrollar un sistema informático para el monitoreo de la calidad del agua de cauces hídricos utilizando datos obtenidos a través una red de sensores inalámbricos

## Arquitectura y Características del Backend

Esta aplicación, `pinv01_267_ws`, es el cerebro del sistema. Construida con **Java 21** y el framework **Spring Boot 3**, provee una API RESTful para centralizar y gestionar todos los datos del proyecto.

### Características Principales

*   **Gestión de Dispositivos:** Permite registrar y administrar los dispositivos de monitoreo IoT desplegados.
*   **Recepción de Lecturas:** Ofrece un endpoint robusto para que los dispositivos envíen los datos recolectados (pH, oxígeno disuelto, temperatura, etc.) de forma masiva y eficiente, utilizando procesamiento por lotes (batch processing) identificados por un `batchId` para evitar duplicados en reintentos.
*   **Consulta de Datos:** Expone endpoints públicos para consultar promedios de lecturas, permitiendo filtrar por ubicación y granularidad temporal (hora, día, mes).
*   **Gestión de Usuarios:** Implementa un sistema de administración de usuarios con roles (`ROOT`, `ADMIN`) para el manejo del sistema.
*   **Gestión de Suscripciones:** Permite a los interesados suscribirse para recibir futuras notificaciones o informes.
*   **Seguridad:** La comunicación está securizada mediante autenticación basada en JSON Web Tokens (JWT). Las rutas de administración están protegidas con tokens de usuario y las transacciones de dispositivo con tokens JWT emitidos por dispositivo.
*   **Documentación de API:** La API está autodocumentada y es explorable a través de una interfaz de Swagger UI.

## Tecnologías Utilizadas

*   **Lenguaje:** Java 21
*   **Framework:** Spring Boot 3.5.0
    *   Spring Web
    *   Spring Data JPA
    *   Spring Security
    *   Spring Boot Actuator
*   **Base de Datos:** PostgreSQL
*   **Autenticación:** JSON Web Tokens (JWT)
*   **Mapeo de Objetos:** ModelMapper
*   **Documentación:** Springdoc OpenAPI (Swagger)
*   **Build Tool:** Maven

## Endpoints de la API

La API se divide en dos secciones principales: endpoints públicos y endpoints de administración.

### Documentación Interactiva (Swagger)

La documentación completa y explorable de los endpoints públicos se puede consultar en:
`http://<servidor>:<puerto>/<context-path>/api/docs`

(Nota: El `context-path` por defecto es `pinv01_267_ws` si se despliega la aplicación como un archivo WAR).

### Endpoints Principales

*   `POST /api/auth/login`: Autentica a un usuario y retorna un token JWT.
*   `GET /api/devices/all`: Retorna una lista pública de los dispositivos de monitoreo.
*   `GET /api/readings/averages`: Retorna promedios de lecturas. Requiere parámetros `location`, `year`, y opcionalmente `month` y `day`.
*   `POST /api/subscriptions/save`: Permite a un usuario crear una nueva suscripción.
*   `POST /api/readings/add`: Endpoint para que los dispositivos IoT envíen sus datos en un lote identificado por `batchId`. Requiere `Authorization: Bearer <JWT del dispositivo>`. Ver contrato de ingesta idempotente más abajo.
*   `GET /api/sync/{id}`: Consulta de un dispositivo. Requiere `Authorization: Bearer <JWT del dispositivo>` y que `{id}` sea el mismo dispositivo del token.
*   `POST /api/sync/status`: Envío de diagnóstico. Requiere `Authorization: Bearer <JWT del dispositivo>` y que `dispositivo_id` del body coincida con el token.
*   `POST /api/sync/refresh-token`: Renueva el JWT del dispositivo. Requiere una credencial de dispositivo verificable (vigente o vencida) y no aparece en Swagger público; rota el token persistido. Ver contrato más abajo.
*   `/api/admin/**`: Endpoints para la administración de usuarios, dispositivos y suscripciones. Requieren un token JWT de usuario con los permisos adecuados.

### Autenticación de dispositivos

Al crear un dispositivo desde `/api/admin/devices/save`, la respuesta incluye el campo `token` con el JWT asignado. Ese token queda persistido en la columna `devices.device_token` y **no** se regenera al actualizar los datos del dispositivo; solo cambia al renovarlo explícitamente.

Errores de las transacciones de dispositivo:

| Situación | HTTP | `response` |
| --------- | ---- | ---------- |
| Token vencido (firma válida) | 401 | `TOKEN_EXPIRED` |
| Token ausente, inválido o de usuario | 401 | `TOKEN_INVALID` |
| El ID del token no coincide con el de la petición | 403 | `ACCESS_DENIED` |

Todas las respuestas de error usan `success=false`.

#### Renovación del token

```http
POST /api/sync/refresh-token
Authorization: Bearer <JWT anterior, puede estar vencido>
Content-Type: application/json

{
  "deviceId": "11111111-1111-1111-1111-111111111111"
}
```

Respuesta correcta (`200`):

```json
{
  "success": true,
  "response": "<nuevo JWT>"
}
```

El `deviceId` del body debe coincidir con el `subject` del token y con un dispositivo existente. Si la firma es inválida, el dispositivo no existe o falta la cabecera, la respuesta es `401` con `response=TOKEN_INVALID`; si el ID del body no coincide con el del token, es `403` con `response=ACCESS_DENIED`. El token anterior deja de estar vigente porque se guarda el nuevo en `device_token`.

Los endpoints públicos `GET /api/devices/all` y `GET /api/readings/averages` no requieren credencial de dispositivo.

### Ingesta idempotente de lecturas

`POST /api/readings/add` recibe un lote completo identificado por `batchId`, un UUID generado por el dispositivo que debe reutilizarse en cada reintento del mismo lote:

```http
POST /api/readings/add
Authorization: Bearer <JWT del dispositivo>
Content-Type: application/json

{
  "deviceId": "11111111-1111-1111-1111-111111111111",
  "batchId": "22222222-2222-2222-2222-222222222222",
  "readings": [
    {
      "ph": 7.1,
      "do": 8.2,
      "ec": 120.5,
      "tds": 25.4,
      "turb": 3.1,
      "temp": 21.2,
      "measuredAt": "2026-12-22T10:00:00"
    }
  ]
}
```

Reglas de procesamiento:

| Situación | HTTP | `response` |
| --------- | ---- | ---------- |
| Lote nuevo | 200 | `LOTE_GUARDADO` |
| El mismo `(dispositivo, loteId)` ya existe y la cantidad de lecturas coincide | 200 | `LOTE_GUARDADO` (no se modifica nada) |
| El mismo `(dispositivo, loteId)` ya existe y la cantidad de lecturas difiere | 200 | `LOTE_ACTUALIZADO` (se descartan las lecturas anteriores del lote y se guardan las enviadas) |
| Falta `batchId`, no es un UUID válido o `readings` está vacío | 400 | `LOTE_INVALIDO` |

Todas las respuestas usan `success=true` para los estados `LOTE_GUARDADO`/`LOTE_ACTUALIZADO` y `success=false` para los errores. La ingesta se ejecuta en una sola transacción y bloquea la fila del dispositivo para serializar sus envíos; otros dispositivos pueden procesar sus lotes en paralelo. Ante un error 5xx o un timeout, el dispositivo debe reintentar con el mismo `batchId`.

> Nota de migración: al iniciar la aplicación se ejecuta un backfill idempotente que genera el JWT de los dispositivos preexistentes con `device_token` nulo. No rota tokens ya emitidos. Las actualizaciones normales tampoco los crean ni los cambian. Las lecturas históricas quedan con `lote_id` nulo y no participan en la reconciliación de lotes.

## Configuración

La configuración de la aplicación se gestiona a través de variables de entorno, definidas en un archivo `.env` en la raíz del proyecto. Se proporciona un archivo `.env.example` como plantilla.

| Variable                 | Descripción                                                                 |
| ------------------------ | --------------------------------------------------------------------------- |
| `SPRING_PROFILES_ACTIVE` | Perfil de Spring a activar (`dev` o `prod`).                                |
| `POSTGRES_HOST`          | Host de la base de datos PostgreSQL.                                        |
| `POSTGRES_PORT`          | Puerto de la base de datos PostgreSQL.                                      |
| `POSTGRES_PASSWORD`      | Contraseña del superusuario de PostgreSQL (usada por docker-compose).       |
| `DB_NAME`                | Nombre de la base de datos de la aplicación.                                |
| `DB_USER`                | Usuario para la conexión a la base de datos.                                |
| `DB_USER_PASSWORD`       | Contraseña para la conexión a la base de datos.                             |
| `JWT_SECRET`             | Secreto de 256 bits (en Base64) para firmar los tokens JWT.                  |
| `JWT_EXP`                | Tiempo de expiración del token JWT de usuario en milisegundos.              |
| `DEVICES_JWT_EXP`        | Tiempo de expiración del token JWT de dispositivo en milisegundos.          |
| `ROOT_USERNAME`          | Nombre de usuario para el superusuario que se crea al iniciar la aplicación.|
| `ROOT_PASS`              | Contraseña para dicho superusuario.                                         |
| `FRAME_OPTIONS`          | Configuración de la cabecera `X-Frame-Options` (`deny`, `sameOrigin`).      |

## Cómo Ejecutar

### Prerrequisitos
*   JDK 21 o superior.
*   Maven 3.x.
*   Una instancia de PostgreSQL en ejecución.
*   Docker y Docker Compose (recomendado para levantar la base de datos fácilmente).

### Pasos

1.  **Clonar el repositorio:**
    ```bash
    git clone <url-del-repositorio>
    cd prototipo_web_backend
    ```

2.  **Configurar el entorno:**
    *   Copie el archivo `.env.example` a uno nuevo llamado `.env`.
    *   Modifique las variables en `.env` con la configuración de su base de datos y un secreto JWT seguro y único.

3.  **Levantar la base de datos con Docker:**
    *   Asegúrese de que las variables en `docker-compose.yml` coincidan con su configuración si es necesario.
    *   Ejecute el siguiente comando en la raíz del proyecto:
        ```bash
        docker-compose up -d
        ```

4.  **Ejecutar la aplicación con Maven:**
    ```bash
    ./mvnw spring-boot:run
    ```

La aplicación estará disponible en `http://localhost:8080`.

## Autores y Contacto

- **Investigador Principal:** Daniel Romero
- **Director del proyecto:** Rodrigo Martínez
- **Equipo de Desarrollo:** David Ruiz Diaz, Nazario Ayala, Angel Heimann, Gloria Ortiz.
- **Contacto:** dir.invext@facitec.edu.py

## Licencia

Este proyecto está licenciado bajo los términos de la Licencia Pública General de GNU v3.0. Consulta [LICENSE.md](LICENSE.md) para más detalles.


## Language and data contract (2026-12-28)

**Database update:** physical tables and columns now also use English, with no
Spanish column mappings. Existing databases must be migrated before startup;
SQL deployment files are kept locally and distributed separately.

The current Java domain and JSON contract use English names and abbreviated
parameters `ph`, `do`, `ec`, `tds`, `turb`, `temp`. Spanish frontend presentation
is independent of these identifiers. Only English API routes are registered.
Legacy Spanish route aliases and the `ubicacion` query parameter were removed;
use `/api/devices`, `/api/readings`, `/api/subscriptions` and `location`.
The refresh endpoint is hidden from public OpenAPI and requires a verified
device credential; signed expired credentials are accepted only for renewal.
Most deployment files in `db/` and `scripts/`, and the `target/` build stay local and are
excluded from Git. Payload aliases remain readable for immutable historical
batches; this does not expose legacy endpoint routes.


## Reading synchronization

POST `/api/readings/add` accepts `deviceId`, `batchId` and 1–1000 `readings`,
each with its original UUID in `id`, `measuredAt`, and nullable abbreviated
measurements. Valid readings commit individually. The response contains
`data.batchId` and only `data.rejectedIds`; an empty list confirms all members.
Identical retries are deduplicated by `(device_id, source_id)` in `readings`;
conflicting content under an existing UUID is rejected without overwriting.
Invalid envelopes, unidentified/duplicate member UUIDs and authorization
failures reject the request. Infrastructure failures remain retryable.

Existing installations require `db/migrations/20261231_reading_source_id.sql`.
Historical rows keep their original values and a null source ID. No auxiliary
validation table or alternative ingestion endpoint is used. M2 marks rejected
originals `is_corrupt=true` and continues with other pending readings.

For an older Spanish physical schema, first apply the existing
`db/migrations/V20261228__english_schema.sql` to the intended schema after
stopping writers and taking a backup. Technical names use English and retain
`ph`, `do`, `ec`, `tds`, `turb`, `temp`; units are pH, mg/L, uS/cm, ppm, NTU,
and degC as appropriate. Missing measurements remain null; zero is valid.

## Quality diagnostics

POST `/api/sync/status` retains its device JWT and ownership checks. Alongside
hardware diagnostics, `diagnostic.qualityEvent` accepts one structured event:
`eventId`, `readingId`, `observedAt`, `evaluatedAt`, `parameter`, `test`,
`transition`, `value`, `unit`, `threshold`, and `flag`.

Parameters are `ph`, `ec`, `do`, `temp`, `turb`; tests are `gross_range`, `spike`,
`flat_line`. Transitions are `anomaly`, `severity_change` (flag 3/4), or
`recovery` (flag 1). Times include an offset. Malformed inputs return 400;
missing credentials return 401, and another device ID returns 403.
The existing acknowledgment requires `success=true` and `data=true`.

The existing `device_diagnostics` table adds JSONB `quality_event` and UUID
`quality_event_id`, unique per device. Repeating an identical event confirms
it without reinsertion; conflicting content under its UUID returns a negative
acknowledgment. Original measurements and hardware-critical email behavior
are unchanged. No new server table or endpoint is introduced.

Before starting the upgraded backend on an existing database, run:

```sh
psql -h HOST -U USER -d DATABASE -v ON_ERROR_STOP=1 -f scripts/add-quality-diagnostics.sql
```

The migration is transactional, repeatable and preserves existing rows.
M2 queues incidents and recoveries, suppresses persistent repetitions, and
retries failures with the same UUID and exponential backoff (5–300 seconds).
Individual QC flags remain local; the measurement synchronization JSON is
unchanged. Automatic publication remains disabled on Windows/in experimental
mode, while normal Linux operation can enable it through M2 configuration.

Five JSON/validation and six HTTP/PostgreSQL tests passed, including the real
M2 sender, recovery, concurrent duplicate retries and original-data preservation.
Eighteen other integration tests were not activated. For the dedicated tests,
use an independent database and the contract profile (which uses create-drop):

```sh
./mvnw -Dquality.integration=true -Dspring.config.location=classpath:application-contract.properties -Dspring.datasource.url=jdbc:postgresql://127.0.0.1:55449/water_quality_test test
```

Set `quality.pi` to the M2 repository path if needed. On Windows use `mvnw.cmd`.
Never target an existing experiment or production database with these tests.
No deployment, production migration or physical experiment was performed.