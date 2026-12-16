# Informe de QA · App móvil Refugio (Android)

Fecha: 7 de diciembre de 2026 · Alcance: `mobile/` y la API que consume (`backend/`) · Método: skills del proyecto `fixer-bugs`, `seguridad-web` (adaptada a Android) y `critica-proyecto`.

> **Actualización (7-dic-2026, misma noche):** D-21, D-22 y D-23 quedaron **corregidos** con las pruebas de regresión CP-QA01 a CP-QA05 (`mobile/app/src/test/.../QaRegressionTest.kt`). Suite móvil: 41/41 aprobadas; lizard: 0 advertencias (200 funciones, CCN promedio 1,8). Falta verificarlos en el emulador.

## Resumen en una frase

La app está **sólida en estructura, pruebas de datos y seguridad básica**, pero tiene **un defecto alto que la cierra** si la dirección del servidor se escribe mal, y dos defectos medios de consistencia y validación.

## Evidencia ejecutada

| Prueba | Resultado |
|---|---|
| Pruebas unitarias móvil (`./gradlew test`) | 28/28 aprobadas (DiaryPaging 3, HomeAndTexts 4, Models 6, Steps 8, Validation 7) |
| Complejidad (`lizard mobile/app/src -C 10 -w`) | 0 advertencias · 182 funciones · CCN promedio 1,8 |
| Contrato de la API usado por el móvil (21 casos, script en Python contra una API de QA con SQLite temporal) | Todos con el código esperado; ver tabla abajo |
| Suite de la API (`pytest`) | 67/69; las 2 que fallan (CP-46, CP-47) prueban archivos de `web/`, que no existe en este checkout → fallo de entorno, no del móvil |
| Revisión del APK de entrega (`aapt2`, `apksigner`, `strings`) | Sin secretos ni claves embebidas; `allowBackup=false`; no depurable; solo permiso `INTERNET` |
| Prueba en emulador | **No completada**: el Mac (8 GB) no soporta un segundo emulador junto al que ya estaba en uso por otra sesión. Pendiente para la siguiente ronda |

### Casos de contrato y límites (API que consume el móvil)

| Caso | Esperado | Obtenido |
|---|---|---|
| Registro con nombre "QA Ñandú" | 201 | 201 |
| Correo duplicado (distinto uso de mayúsculas) | 409 | 409 "Ya existe una cuenta con ese correo" |
| Diario con ñ y tildes; búsqueda "manana" | Encuentra "Mañana difícil" | 1 resultado, `X-Total-Count: 1` |
| Título solo con espacios | 422 en español | 422 "Este campo no puede estar vacío" |
| Título de 121 caracteres / nombre de 81 | 422 en español | 422 **en inglés** → D-23 |
| Ánimo 0 o 6, recomendación con ánimo 9 | 422 | 422 (mensaje en inglés, pero la app nunca envía esos valores) |
| Borrar entrada de otro usuario (IDOR) | 404 | 404 "La entrada no existe" |
| Token inválido | 401 | 401 → la app cierra la sesión |
| Favorito dos veces seguidas | Idempotente | 201 y 201 → base del D-22 |
| 6 inicios de sesión fallidos | Bloqueo | 5 × 401, el 6.º 429 "Demasiados intentos…" |

## Lo que está bien (no tocar)

- Arquitectura simple y clara: `ApiClient` (HTTP), `RefugioViewModel` (estado) y pantallas que solo leen estado.
- Errores de red y de la API traducidos a mensajes en español ("No hay conexión con el servidor…").
- Validación en cliente de correo, contraseña (≥ 8, letras y números), confirmación, términos y reflexión (≤ 5000).
- Paginación del diario robusta (`appendPage` sin duplicados, total de `X-Total-Count` con valor de respaldo).
- Manifiesto mínimo y seguro: sin respaldo automático, una sola actividad exportada (el lanzador), sin permisos extra.
- Complejidad muy baja y sin duplicación detectada.

## Problemas CRÍTICOS (corregir antes de entregar)

1. **D-21 · La app se cierra con una dirección de servidor mal escrita (Alta) — corregido.** `openConnection()` está fuera del `try` de `ApiClient.send` y `launchSafely` solo captura `ApiException`. Si en el campo se escribe `10.0.2.2:8001` (sin `http://`) o se deja vacío, `MalformedURLException` no se maneja y la app se cierra. Es muy probable el día de la sustentación, cuando haya que escribir la IP del computador. → Mover `openConnection` dentro del `try`, validar el esquema en `updateServer` y convertir `JSONException`/`ClassCastException` en `ApiException`.

## Riesgos IMPORTANTES (decidir conscientemente)

2. **D-22 · Favorito con doble toque (Media) — corregido.** El corazón queda vacío mientras el servidor lo guarda como favorito. → Usar el valor solicitado (`favorite`) en lugar de invertir el actual, o desactivar el botón mientras carga.
3. **D-23 · Límites sin validar en el cliente (Media) — corregido.** Título > 120 y nombre > 80 muestran mensajes en inglés. → Validar en `validateEntry` y `validateRegister`.
4. **Pruebas sin cubrir la capa de red ni el ViewModel.** Las 28 pruebas cubren datos y validaciones; `ApiClient` y `RefugioViewModel` no tienen pruebas porque dependen de `Context`. Los tres defectos anteriores viven justo ahí. → Ya existe la interfaz `Session` y `ApiClient` tiene sus primeras pruebas en la JVM (CP-QA01 a CP-QA03); falta cubrir el ViewModel. No hay medición de cobertura del móvil (JaCoCo).
5. **Indicador de carga compartido.** `loading` es un solo booleano para varias corrutinas: al iniciar sesión se lanzan 4 cargas y la primera que termina lo pone en `false`, aunque las demás sigan en curso. Hoy solo afecta a cuándo se reactivan los botones; no se registró como defecto.

## Seguridad (skill seguridad-web adaptada a Android)

| # | Hallazgo | Severidad | Ubicación | Corrección |
|---|---|---|---|---|
| S-1 | Tráfico HTTP sin cifrar permitido en toda la app; el JWT y la contraseña viajan en claro por la red | MEDIO (aceptado y documentado para el entorno académico) | `res/xml/network_security_config.xml` | Para producción: API con HTTPS y `cleartextTrafficPermitted="false"` (o permitirlo solo para `10.0.2.2`) |
| S-2 | El JWT se guarda en texto plano en `SharedPreferences` (en la versión de depuración se lee con `run-as`) | BAJO | `data/SessionStore.kt` | `EncryptedSharedPreferences` o Android Keystore. `allowBackup=false` ya reduce el riesgo |
| S-3 | El inicio de sesión siempre envía `remember: true` → el token dura 30 días | BAJO | `ApiClient.login` | Ofrecer la casilla "Recordarme" como en la web, o aceptar el riesgo y documentarlo |
| S-4 | La dirección del servidor se puede cambiar en la pantalla de acceso sin validarla: alguien podría hacer que las credenciales se envíen a otro servidor | BAJO | `AuthScreen.ServerField` | Formato validado (D-21). En producción, fijar la URL en la compilación |
| S-5 | El APK de entrega está firmado con el certificado de depuración y sin minificar | BAJO (válido para el curso) | `app/build.gradle.kts` | Keystore propio y `isMinifyEnabled = true` si se publica |
| — | Sin secretos en el APK, sin `innerHTML`/WebView, bcrypt, límite de intentos e IDOR verificados en la API | OK | — | — |

## La pregunta que el equipo debe responder antes de continuar

¿La sustentación será en el emulador (`10.0.2.2`) o en un celular real con la IP del computador? En el segundo caso, el D-21 deja de ser un riesgo teórico y pasa a ser lo primero que hay que corregir.

## Pendiente para la siguiente ronda de QA

- Recorrido completo en el emulador: registro, ánimo, recomendación, reproductor, diario (crear, buscar, ver más, eliminar), favoritos, SOS, borrar cuenta.
- Verificar en el dispositivo las correcciones de D-21 a D-23 (dirección sin `http://`, doble toque en ♥, título de 121 caracteres).
- Casos de red: modo avión a mitad de una acción, servidor apagado, sesión vencida (token con `exp` pasado).
