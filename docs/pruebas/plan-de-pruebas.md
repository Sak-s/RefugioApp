# Plan y especificación de pruebas · Refugio

Estructura basada en ISO/IEC/IEEE 29119-3 (documentación de pruebas).

## 1. Alcance

| Elemento | Incluido |
|---|---|
| API REST (FastAPI) | Autenticación, ejercicios, recomendaciones, ánimo, diario cifrado, favoritos, recursos, administración, visitantes anónimos con ejercicio de prueba (RF6), cabeceras de seguridad y caché |
| Sitio web | Las 5 pantallas del diseño (Inicio, Ejercicios, Diario, Iniciar sesión, Crear cuenta) más Mi espacio y Administración |
| Escritorio (Java) | Lector JSON, modelos, exportación CSV, validación del formulario, cliente HTTP, integración con la API |
| Móvil (Kotlin) | Modelos y conversión JSON, validaciones de formularios y de cuenta, historial del diario de 5 en 5, reproductor (duraciones y aclaración de pasos), movimiento de las guías, transición de entrada y regresión de los defectos D-21 a D-23 |

Fuera de alcance: pruebas de carga, pruebas con usuarios reales y pruebas en dispositivos iOS.

## 2. Estrategia

| Nivel (29119-2) | Técnica | Herramienta | Criterio de salida |
|---|---|---|---|
| Unitario | Partición de equivalencia, valores límite | pytest, suite Java propia, JUnit 4 | 100 % de casos aprobados |
| Integración | Pruebas de API con cliente HTTP | FastAPI TestClient, CP-D13 (Java contra API real) | 100 % aprobados, cobertura ≥ 80 % |
| Sistema | Recorrido de flujos de usuario en navegador | Playwright (Chromium, 1280 px y 390 px) | Sin errores en consola, flujos completos |
| Estático | Revisión de código, linters, métricas | radon, lizard, `javac -Xlint:all` | 0 funciones con CCN > 10, 0 advertencias |

## 3. Entorno

Python 3.13, Java 21 (compila para 17), Chromium (Playwright), SQLite temporal por cada prueba (por defecto) o PostgreSQL con `REFUGIO_TEST_DATABASE_URL`.

## 4. Casos de prueba de la API (92)

La lista completa con su resultado está en `pytest-casos.txt`. Casos principales:

| ID | Requisito | Caso | Técnica | Resultado esperado |
|---|---|---|---|---|
| CP-01 | RF1 | Registro válido | Partición válida | 201 y token |
| CP-02 | RF1 / RNF3 | Contraseña sin números | Partición inválida | 422 con mensaje claro |
| CP-03 | RF1 / RNF3 | Sin aceptar términos | Partición inválida | 422 |
| CP-04 | RF1 | Correo duplicado | Partición inválida | 409 |
| CP-06 | RNF3 | Login incorrecto no revela qué dato falló | Seguridad | Mismo mensaje en ambos casos |
| CP-07 | RNF3 | 5 intentos fallidos | Valor límite | 429 en el sexto |
| CP-08 | RNF3 | Ruta privada sin token o con token falso | Seguridad | 401 |
| CP-09 | RF1 | Recuperar contraseña; el enlace no se puede reutilizar | Transición de estados | 200 y luego 400 |
| CP-10 | RNF3 (Ley 1581) | Eliminar cuenta borra sus datos | Funcional | 401 al volver a entrar |
| CP-12 | RF3 | Búsqueda sin tildes ni mayúsculas | Equivalencia | Mismos resultados |
| CP-14 | RF3 | Filtros combinados | Combinatoria | Solo "Vuelve al presente" |
| CP-16 | RF4 | Recomendación según los 5 estados | Tabla de decisión | Categoría correcta por estado |
| CP-18 | RF2 / RNF3 | Usuario normal intenta crear ejercicio | Seguridad (rol) | 403 |
| CP-19 | RF2 | Admin crea, edita y elimina | CRUD | 201 / 200 / 404 |
| CP-24 | RNF3 | El diario se guarda cifrado | Seguridad | El texto no aparece en la base |
| CP-25 | RNF3 | Usuario B no ve entradas de A | Seguridad | 404 y lista vacía |
| CP-29 | RF5 | Texto vacío, 5001 caracteres | Valores límite | 422 |
| CP-34 | RNF3 | Estadísticas sin datos personales | Seguridad | No incluye correos ni texto |
| CP-35 | RNF3 | Cabeceras de seguridad | Seguridad | nosniff, DENY, CSP |
| CP-39 | RF5 | Entrada sin `entry_date` | Equivalencia | Se fecha con el día de hoy (America/Bogota) |
| CP-40 | RF5 | Fecha pasada o futura enviada al crear | Valores límite | Se ignora; queda la fecha de hoy |
| CP-41 | RF5 | Intentar editar una entrada (`PUT`) | Equivalencia | 405 con mensaje claro y `Allow: GET, DELETE`; la entrada no cambia |
| CP-42 | RF5 | 02:00 UTC = 21:00 del día anterior en Bogotá | Valores límite | Fecha local de Colombia, no UTC |
| CP-43 | RF5 | Paginación `limit`/`offset` y cabecera `X-Total-Count` | Partición | Página correcta, total 7, sin `limit` devuelve todo |
| CP-44 | RF3/RF5 | Paginación con búsqueda; `limit` 0 o 51, `offset` −1 | Combinatoria / valores límite | Total filtrado 5; 422 en los límites |
| CP-45 | RF2 | Pasos de respiración del seed con unidad de tiempo | Revisión de datos | Todos dicen "durante N segundos" |
| CP-46 | RNF | Estáticos de la web con `Cache-Control: no-cache` y ETag | Integración | 304 al revalidar; CSP intacta; /api sin cambios |
| CP-47 | RNF3 | Diario, perfil y login con `Cache-Control: no-store` | Seguridad | no-store en privadas; /api/health sin cabecera; estáticos con no-cache |
| CP-48 | RF6 | Visita anónima repetida con el mismo `anon_id` | Equivalencia | 200 `trial_available: true`; cuenta 1 visitante |
| CP-49 | RF6 | Primera prueba gratis y segundo intento | Transición de estados | 201 y luego 403 "Ya usaste tu ejercicio de prueba…" |
| CP-50 | RF6 | Ejercicio inexistente, `anon_id` no UUID, `exercise_id` 0 | Valores límite | 404 / 422 / 422 |
| CP-51 | RF6 | Registro con `anon_id` | Integración | Cuenta como conversión; la respuesta no expone el id |
| CP-52 | RF1/RF6 | Registro sin `anon_id` o con uno desconocido | Compatibilidad | 201; no se crean visitantes |
| CP-53 | RF6/RNF3 | Métricas anónimas en `/api/admin/stats` | Partición | 4 visitantes, 2 pruebas, 2 convertidos, tasas 50 %; sin ids en la respuesta |
| CP-54 | RNF3 | Más de N solicitudes anónimas por minuto | Seguridad | 429 con mensaje claro |
| CP-55 a CP-72 | RF1 / RNF3 (RC-17) | Mi espacio: editar nombre y teléfono (E.164), cambiar contraseña y correo con código de 6 dígitos (incorrecto, vencido, 5 intentos, reenvío 1/min, cancelar, correo tomado), exportar solo mis datos, rutas con sesión, SMTP con falla controlada y migración sin pérdida de datos | Partición, valores límite, transición de estados, seguridad | Ver `tests/test_account.py` (Santiago) |
| CP-73 | RF1 (RC-17) | El token nuevo tras cambiar contraseña o correo respeta "Recordar sesión" (`remember`) | Partición | 30 días con `remember: true`; 8 horas sin él |
| CP-74 a CP-80 | RF1 / RNF3 (RC-18) | Gestión de cuentas por el administrador: solo rol admin, filtrar, ordenar y paginar, crear con autorización y activación por enlace, el admin no cambia correos, admin protegido, borrado con sus datos y restablecer cierra sesiones | Partición, valores límite, seguridad | `tests/test_admin_users.py` |

## 5. Casos de escritorio (17) y móvil (48)

- Escritorio: CP-D01 a CP-D17 en `desktop/src/test/`. Se ejecutan con `desktop/build.sh`; CP-D13 corre contra la API real (`REFUGIO_API`). La suite incluye además tres pruebas de regresión sin número (sesión, contraseña y perfil).
- Móvil: 48 casos en `mobile/app/src/test/java/co/edu/cun/refugio/data/`, de CP-M01 a CP-M43 y de CP-QA01 a CP-QA05. Se ejecutan con `./gradlew test` (48/48 aprobados). Por grupo:
  - Modelos y conversión JSON: CP-M01 a CP-M07 (`ModelsTest.kt`).
  - Validaciones de formularios y fecha automática del diario: CP-M08 a CP-M13 (`ValidationTest.kt`).
  - Historial del diario de 5 en 5: CP-M14 a CP-M17 (`DiaryPagingTest.kt`).
  - Reproductor: pasos, duraciones y elección de guías: CP-M18 a CP-M25 (`StepsTest.kt`).
  - Inicio y textos: CP-M26 a CP-M28 (`HomeAndTextsTest.kt`).
  - Movimiento de las guías visuales: CP-M29 a CP-M33 (`GuideMotionTest.kt`).
  - Transición de entrada: CP-M34 a CP-M36 (`EntranceTest.kt`).
  - Cuenta en Mi espacio: CP-M37 a CP-M43 (`AccountValidationTest.kt`).
  - Regresión QA (D-21 a D-23): dirección del servidor inválida, servidor caído, favoritos idempotentes y límites de nombre y título: CP-QA01 a CP-QA05 (`QaRegressionTest.kt`).
- Capturas de la app móvil en `docs/pruebas/capturas/movil/`.

## 6. Pruebas de sistema (web)

| ID | Flujo | Resultado |
|---|---|---|
| CP-S01 | Elegir estado de ánimo y ver 3 recomendaciones | Aprobado |
| CP-S02 | Buscar "respiracion" y abrir el reproductor 4-4 | Aprobado |
| CP-S03 | Crear cuenta → Inicio con sesión iniciada | Aprobado |
| CP-S04 | Escribir y guardar entrada del diario | Aprobado |
| CP-S05 | Marcar favorito y verlo en Mi espacio | Aprobado |
| CP-S06 | Admin entra al panel y ve indicadores y catálogo | Aprobado |
| CP-S07 | Vista móvil 390 px: navegación inferior y columnas apiladas | Aprobado |
| CP-S08 | Tu cuenta: nombre y teléfono, contraseña (la sesión sigue; token y contraseña viejos dan 401; otro dispositivo vuelve al inicio de sesión con aviso), correo con código (incorrecto, reenvío con espera, confirmar, cancelar) y descarga de datos | Aprobado |

Capturas en `docs/pruebas/capturas/`. Consola del navegador sin errores.

## 7. Resultados

| Componente | Casos | Aprobados | Cobertura de código |
|---|---|---|---|
| API | 99 | 99 | 99 % (SQLite; CP-74 a CP-80 sin correr en PostgreSQL) |
| Escritorio | 17 | 17 | — |
| Web (unitarias) | 30 | 30 | Lógica sin DOM (`node --test`) |
| Web (sistema) | 8 | 8 | — |
| Móvil | 48 | 48 | — |
