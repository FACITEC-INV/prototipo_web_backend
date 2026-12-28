"""Generate the requested TXT from the current Git inventory and test evidence."""
from datetime import datetime
from pathlib import Path
import hashlib
import re
import subprocess

backend = Path(__file__).resolve().parents[1]
roots = [backend, Path(r'D:\workspace_py\proyecto_sensores\prototipo_raspberry'),
         Path(r'D:\workspace_web\prototipo_web_frontend')]
destination = backend / 'workspace_unification_changes.txt'


def read_log(path):
    content = path.read_bytes()
    return content.decode('utf-16' if content.startswith((b'\xff\xfe', b'\xfe\xff')) else 'utf-8', errors='replace')


def git(root, *args):
    return subprocess.check_output(['git', '-c', 'core.quotepath=false', *args], cwd=root, stderr=subprocess.DEVNULL).decode('utf-8')


evidence = read_log(backend / '.local-artifacts/final-tests.log')
assert 'Ran 28 tests' in evidence, 'Missing final Python test evidence'
assert 'Tests run: 5, Failures: 0, Errors: 0, Skipped: 0' in evidence, 'Missing final Java test evidence'
assert 'PASS: real frontend stores' in evidence, 'Missing live frontend evidence'
assert 'PASS: bilingual parsing' in evidence, 'Missing live Raspberry evidence'
assert re.search(r'tests\s+3', evidence), 'Missing frontend test evidence'
assert 'BUILD SUCCESS' in evidence, 'The integration run did not complete successfully'

report = f'''UNIFICACIÓN DEL WORKSPACE Y PRUEBAS DE COMUNICACIÓN
Generado: {datetime.now().astimezone().isoformat(timespec='seconds')}

1. ALCANCE Y CRITERIO

Proyectos: backend Java/Spring, terminal Python/Raspberry y frontend Next.js.
Nombres de dominio y contratos en inglés. Java/JavaScript: camelCase;
Python: snake_case; clases: PascalCase; constantes: UPPER_SNAKE_CASE.
La interfaz sigue en español. Solo se habilita es; no se incorporó un selector
multilenguaje. Comentarios, documentación histórica, nombres propios, rutas de
páginas públicas y artefactos de experimentos históricos pueden seguir en español.
No se hicieron commits, pushes ni despliegues remotos.

2. MODELOS, CAMPOS Y ABREVIATURAS

Dispositivo -> Device; Lectura -> Reading; Suscripcion -> Subscription;
Diagnostico -> DeviceDiagnostic. Sus controladores, DTO, repositorios, servicios,
imports y consultas JPQL se adaptaron a los nombres nuevos.
sevices -> services; LecturasReveicedDto -> ReadingBatchRequest;
PromedioLecturaDto -> ReadingAverageDto.

Parámetros, conservados abreviados:
ph -> ph; od -> do; con -> ec; tsd -> tds; tur -> turb; tem -> temp.
Java usa DO porque do es una palabra reservada. Jackson publica exactamente do.
Unidades: pH sin unidad; do mg/L; ec µS/cm; tds ppm; turb NTU; temp °C.
No se modificaron los rangos científicos existentes de los gráficos.

Campos principales:
rio -> riverName; ubicacion -> location;
intervaloActualizacion -> syncIntervalMinutes;
ultimaConexion -> lastConnectedAt;
dispositivoId/dispositivo_id -> deviceId en JSON, device_id en Python;
loteId/lote_id -> batchId en JSON, batch_id en Python;
lecturas -> readings; fecha -> measuredAt en JSON, measured_at en Python;
nombre -> name; correo -> email; organizacion -> organization;
diagnostico -> diagnostic; is_send -> is_sent en Python.

LecturaDto y Reading usan Double nullable. Un sensor ausente permanece null
desde SQLite hasta PostgreSQL, los promedios y las series; cero se conserva.
measuredAt es obligatorio; el lote debe contener lecturas no nulas y válidas.
Se incorporó el id al listado público de dispositivos, sin exponer su token.
Los UUID locales de lecturas y los IDs numéricos del servidor se mantienen como
identificadores distintos. Los UUID de dispositivo y lote son compartidos.

3. API Y COMPATIBILIDAD

Rutas principales:
GET /api/devices/all
POST /api/readings/add
GET /api/readings/averages?location=...&year=...&month=...&day=...
POST /api/subscriptions/save
/api/admin/devices/*; /api/admin/subscriptions/*; /api/admin/users/*
GET /api/sync/{{id}}; POST /api/sync/status; POST /api/sync/refresh-token

Se aceptan las rutas españolas y campos antiguos de entrada mediante aliases.
En la consulta de promedios también se admite ubicacion como parámetro anterior.
Las respuestas usan nombres ingleses incluso al acceder por rutas antiguas.
Esta compatibilidad de entrada NO garantiza que un cliente antiguo sin adaptar
pueda consumir las nuevas respuestas. Orden sugerido: backend primero; luego
actualizar Raspberry y frontend de forma coordinada.

Respuesta exitosa: success=true, data=<resultado>, error=null.
Respuesta fallida: success=false, data=null, error={{code:<código>}}.
response se conserva como campo transitorio para consumidores existentes.
Códigos de lote: BATCH_STORED, BATCH_UPDATED, INVALID_BATCH.
Errores estables: INVALID_CREDENTIALS, ENTITY_NOT_FOUND, INVALID_REQUEST,
TOKEN_INVALID, TOKEN_EXPIRED, ACCESS_DENIED, INTERNAL_ERROR.
Las respuestas inválidas reciben 400; las de autenticación, 401; las de
pertenencia de dispositivo, 403. El frontend traduce los códigos al español.
Se actualizó la clasificación de rutas protegidas y los esquemas de OpenAPI.
Se eliminó la impresión de contraseñas en la actualización de usuarios y el DTO
de usuario acepta password como entrada pero no lo publica en las respuestas.
El envío de diagnósticos comprueba la confirmación real de persistencia.

4. RASPBERRY: LECTOR BILINGÜE Y CONSOLA

Nuevo reading_contract.py: catálogo, unidades, aliases y parser compartido.
El ciclo real de adquisición y la captura experimental usan el parser común.
Acepta, entre otras etiquetas:
PH / pH;
DO / OD / Oxígeno disuelto / Dissolved oxygen;
COND / EC / Conductividad / Conductividad eléctrica / Conductivity;
TDS / TSD / Sólidos disueltos totales / Total dissolved solids;
Turbidez / Turbidity / TURB;
Temperatura / Temperature / TEMP.
También acepta las etiquetas actuales con unidades del firmware Arduino.
Normaliza mayúsculas, tildes y espacios; acepta punto o coma decimal, signos y
notación científica. Rechaza valores no finitos, etiquetas desconocidas,
entradas malformadas y unidades incompatibles; no convierte unidades.
La captura experimental acepta Voltaje/Voltage y turbidez en ambos idiomas,
conserva la trama original y normaliza el valor numérico para el análisis.

conf_service.py -> config_service.py. Funciones principales: load_config,
save_config, update_config, save_reading, mark_sent, get_pending_batch,
create_pending_batch, get_or_create_pending_batch, count_pending,
start_reading, read_sensor_data, send_readings, batch_payload,
get_sync_info, start_sync, stop_sync, start_diagnostics, stop_diagnostics.
Se adaptaron imports, herramientas de análisis/reenvío y pruebas existentes.
Se normalizaron variables principales de los servicios y mensajes técnicos de
consola a inglés. La pregunta de continuación acepta y/yes y también s/si/sí.

Configuración local convertida sin mostrar ni cambiar las credenciales:
device_id, reading_interval_seconds, sync_interval_minutes,
windows_serial_port, readings_endpoint, sync_endpoint.
El cargador reconoce las claves antiguas. SENSOR_CONFIG_PATH permite aislar la
configuración usada durante las pruebas.

5. FRONTEND EN ESPAÑOL

stores/dispositivos -> stores/devices;
stores/monitoreo -> stores/monitoring.
SelectParametros -> SelectParameters; SelectRios -> SelectRivers;
subscribeFromStatus -> subscriptionFormState.
Se adaptaron imports, estado, formularios, consultas y propiedades de gráficos.
Se centralizaron las peticiones de los stores y la decodificación en lib/api.js.
lib/i18n contiene idioma por defecto es y el diccionario español de errores y
parámetros. lib/parameters.js contiene códigos, etiquetas y unidades.
El layout usa el idioma por defecto. Las etiquetas al usuario siguen en español,
incluidos los nombres completos de parámetros. Los títulos de gráficos incluyen
unidades. Los valores null se muestran como huecos de datos y se conserva cero.
El selector de dispositivos admite una lista vacía sin crear elementos undefined.
Se retiró un volcado de dispositivos con credenciales a la consola del navegador.
Se unificaron imports ES en los módulos de estado modificados.
La extracción completa de todos los textos a traducciones queda para el trabajo
multilenguaje posterior. Los textos informativos originales se preservaron.

6. BASES DE DATOS Y TIEMPO

No se renombraron ni borraron tablas, columnas, secuencias o registros de bases
existentes. JPA y Peewee mapean explícitamente los nombres ingleses a las tablas
y columnas históricas españolas. No se ejecutaron migraciones en producción.
Se probó una SQLite creada con el esquema anterior para verificar lectura,
lotes, valores null y marcado de enviados con los modelos nuevos.

No se reinterpretaron fechas históricas ni se migró a UTC. Se conserva el
contrato de hora local sin offset de adquisición; measuredAt identifica esa
fecha y lastConnectedAt la última conexión. Una migración temporal o un cambio
físico de nombres SQL necesitaría un trabajo separado sobre los datos reales.
Los valores de diagnóstico de hardware conservan su representación string;
no deben confundirse con los seis parámetros numéricos de calidad del agua.

7. PRUEBAS EJECUTADAS Y RESULTADOS

Raspberry: 28 tests unittest, todos correctos (incluidos 20 tests previos).
Frontend: 3 tests Node, todos correctos.
Java: 5 tests, 0 fallos, 0 errores, 0 omitidos en la ejecución de integración.
Total de métodos/casos reportados por estos runners: 36.

Prueba de comunicación real, automatizada desde Java:
1) Arranque de Spring Boot con HTTP real y PostgreSQL 16 de prueba aislada.
2) Login real de usuario y registro de dispositivo, recuperando su JWT.
3) Lectura bilingüe desde Python, persistencia SQLite y creación de lote.
4) Handshake, carga autenticada de lote y confirmación local de enviados.
5) Reenvío del mismo lote sin duplicar las lecturas (idempotencia existente).
6) Entrada con nombres y ruta antiguos; nulos y ceros; rechazo de fecha ausente,
   falta de autenticación y discrepancia entre dispositivo y token.
7) Diagnóstico persistido y renovación de token.
8) Consulta de promedios por hora, día y mes; búsqueda de dispositivos;
   registro/búsqueda de suscripciones y alta/búsqueda/baja de usuario de prueba.
9) Ejecución de los stores REALES del frontend contra esa misma API HTTP.
10) Comprobación de las seis series para gráficos y de errores en español.
11) Confirmación en repositorio del servidor de 4 lecturas y 1 diagnóstico.

Compilaciones adicionales: WAR backend generado mediante Maven package;
build de producción Next.js correcto, con todas sus páginas prerenderizadas.
Se verificó lang=es en HTML generado de inicio, login y monitoreo.
Avisos no bloqueantes: regla CSS @property de daisyUI, antigüedad de Browserslist,
detección de ES modules en pruebas Node y carga dinámica del agente de Mockito.
No se actualizaron dependencias ni lockfiles para ocultar estos avisos.

Evidencias locales:
- backend/.local-artifacts/final-tests.log
- backend/.local-artifacts/package-check.log
- raspberry/contract-test.log
- frontend/build-contract.log
- backend/target/surefire-reports (los del último comando Maven ejecutado)

El script scripts/run-communication-tests.ps1 crea una PostgreSQL desechable
water-language-test-db en 127.0.0.1:55439 y la elimina al finalizar, incluso si
una prueba falla. No utiliza volúmenes ni bases de datos remotas.
El perfil contract usa credenciales locales exclusivamente de prueba.
Los tests de integración son opt-in: -Dcontract.integration=true.

8. CÓMO REPETIR Y LÍMITES

Desde el backend:
powershell -File scripts/run-communication-tests.ps1

Desde Raspberry:
.venv\\Scripts\\python.exe -m unittest -v test_reading_contract test_experimental

Desde frontend:
pnpm test
pnpm build

Desde backend, pruebas JSON sin base externa:
.\\mvnw.cmd test

La compilación de frontend realizada para validar usó una URL local de prueba.
Antes de compilar para un despliegue real, configurar NEXT_PUBLIC_API_BASE con
la dirección correspondiente. No se modificó ningún .env de despliegue.

No se conectó un Arduino ni una Raspberry física. El ciclo serial se probó con
un puerto simulado, además de probar el parser y el transporte HTTP reales.
No se validaron sensores, precisión metrológica, USB real, cortes de energía,
red móvil, servicio systemd ni funcionamiento prolongado del hardware.
No se efectuó una prueba de interacción visual completa en navegador: se
verificaron build, HTML generado, stores reales, API y series para gráficos.

9. RECUPERACIÓN

Los originales de las operaciones masivas están en:
backend/.local-artifacts/unification-backup (110 archivos originales)
backend/.local-artifacts/contract-backup (incluye config.json anterior)
backend/.local-artifacts/identifier-backup
backend/.local-artifacts/format-backup
Estos respaldos están ignorados por Git y pueden contener configuración local:
no se incluyen sus contenidos ni credenciales en este TXT.
El estado final queda en los tres directorios de trabajo, sin commits.

10. INVENTARIO COMPLETO DE ARCHIVOS CAMBIADOS

M = modificado; A = nuevo; D = eliminado o sustituido por un nombre inglés.
Los renombrados se ven como D del original y A del sustituto mientras no se
prepare un commit. Se indica SHA-256 abreviado del contenido final existente.
Este inventario excluye dependencias, builds, logs ignorados y respaldos.
'''

for root in roots:
    changed = set(git(root, 'diff', '--name-only', '-z').split('\0')) - {''}
    added = set(git(root, 'ls-files', '--others', '--exclude-standard', '-z').split('\0')) - {''}
    files = sorted(changed | added)
    files = [name for name in files if root/name != destination]
    report += f'\nPROYECTO: {root}\nARCHIVOS: {len(files)}\n'
    for name in files:
        path = root/name
        status = 'D' if not path.exists() else ('A' if name in added else 'M')
        digest = hashlib.sha256(path.read_bytes()).hexdigest()[:16] if path.is_file() else '-'
        report += f'{status} | {name} | sha256={digest}\n'

report += f'\nInforme generado: {destination.name}\n'
destination.write_text(report, encoding='utf-8', newline='\n')
print(f'Report generated: {destination} ({len(report.splitlines())} lines)')
