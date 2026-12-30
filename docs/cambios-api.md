# Cambios en el contrato de la API

Registro de los cambios que tuvo la API después de la primera versión. Lo usamos para que la web, el escritorio y el móvil se mantuvieran al día. Cada cambio dice si es compatible con los clientes que ya existían.

## 5 de diciembre de 2026 · Diario

Los clientes actuales siguen funcionando sin cambios.

- `POST /api/diary`: `entry_date` pasa a ser **opcional**. La entrada siempre se fecha con el día en que se crea, en hora de Colombia (America/Bogota, UTC−5). Si el cliente envía otra fecha, se ignora (no da error).
- `GET /api/diary`: acepta `limit` (1–50, opcional) y `offset` (≥ 0, por defecto 0). Se aplican después de los filtros `q`, `mood` y `month`. La respuesta sigue siendo una lista y la cabecera `X-Total-Count` trae el total filtrado antes del límite. Sin `limit` se devuelven todas las entradas, igual que antes.

## 5 de diciembre de 2026 · Diario sin edición (⚠️ cambio incompatible)

- `PUT /api/diary/{id}` ya no modifica entradas: responde **405** con la cabecera `Allow: GET, DELETE` y `{"detail": "Las entradas del diario no se pueden editar. Si quieres, puedes eliminarla y escribir una nueva."}`. Es una regla de producto: las entradas solo se crean, se consultan y se eliminan. `DELETE` sigue igual.
- **Qué debe cambiar en la app móvil:** quitar la opción *Editar* de las entradas del diario (y el modo edición del formulario, que hoy llama a `PUT` en `ApiClient.saveEntry` cuando recibe un `id`). Mientras no se cambie, al guardar una edición la app mostrará el mensaje de error de la API. Crear y eliminar siguen funcionando. La web ya no ofrece edición; escritorio no usa el diario.

## 5 de diciembre de 2026 · Caché

Compatible: no cambia ningún cuerpo de respuesta.

- Las respuestas de `/api/auth/*` y de cualquier petición autenticada (con `Authorization`) llevan `Cache-Control: no-store`, para que ni el navegador ni un proxy guarden diario, perfil o tokens.
- Los archivos de la web llevan `Cache-Control: no-cache`: el navegador los revalida con ETag (304 si no cambiaron).

## 5 de diciembre de 2026 · Visitantes anónimos con un ejercicio de prueba

Compatible: solo se agregan endpoints y campos opcionales.

Quien no tiene cuenta puede ver todo el catálogo y hacer **un** ejercicio a su elección. El cliente genera un UUID v4 aleatorio (`anon_id`) y lo guarda (en la web, en `localStorage`). No se guarda correo, IP ni huella del navegador.

- `POST /api/anonymous/visit` `{"anon_id": "<uuid>"}` → **200** `{"trial_available": true|false}`. Es idempotente: el visitante se cuenta solo la primera vez que se ve el id.
- `POST /api/anonymous/trial` `{"anon_id": "<uuid>", "exercise_id": 3}` → **201** `{"trial_available": false}`. Si ese id ya usó su prueba, responde **403** `{"detail": "Ya usaste tu ejercicio de prueba. Crea una cuenta gratis para seguir."}`. Si el ejercicio no existe o está inactivo, **404**.
- Las dos rutas tienen un límite de 30 solicitudes por minuto por cliente (se ajusta en `config.py`, `anonymous_requests_per_minute`). Al superarlo responden **429**. La IP solo se cuenta en memoria.
- Si el `anon_id` no es un UUID válido, la respuesta es **422**.
- `POST /api/auth/register`: nuevo campo **opcional** `anon_id`. Si viene, ese visitante se marca como convertido. No se guarda a qué usuario corresponde.
- `GET /api/admin/stats`: se **agregan** (no se quita ninguno) `anonymous_visitors`, `anonymous_trials`, `anonymous_converted`, `anonymous_trial_converted` (usaron la prueba y luego se registraron), `anonymous_conversion_rate` (convertidos / visitantes, en %) y `anonymous_trial_conversion_rate` (convertidos con prueba / pruebas, en %).
- `GET /api/exercises` sigue público y sin cambios. El límite de un ejercicio lo aplica el cliente al abrir el reproductor; el servidor registra la prueba y rechaza la segunda.
- **Limitación conocida:** si se borra el `localStorage`, el navegador obtiene un id nuevo y puede repetir la prueba. Se acepta porque es una prueba gratuita, no un control de seguridad.

## 14 y 15 de diciembre de 2026 · Mi espacio: gestión de la cuenta (RC-17)

Compatible: solo se agregan rutas y campos.

- `GET /api/auth/me` y el `user` de login y registro traen `phone` y `pending_email`.
- Rutas nuevas, todas con `Authorization: Bearer`:
  - `PATCH /api/auth/me`: cambia `name` y `phone` (E.164; vacío lo borra).
  - `POST /api/auth/me/password`: cambia la contraseña y devuelve un token nuevo.
  - `POST /api/auth/me/email`: envía un código de 6 dígitos al correo nuevo.
  - `POST /api/auth/me/email/verify`: confirma el código y devuelve un token nuevo.
  - `POST /api/auth/me/email/resend`: reenvía el código (uno por minuto; 429 con `Retry-After`).
  - `DELETE /api/auth/me/email/pending`: cancela el cambio de correo.
  - `GET /api/auth/me/export`: descarga los datos de la persona (Ley 1581).
- Cambiar la contraseña o el correo cierra las demás sesiones: los tokens anteriores responden 401. El cliente debe guardar el token nuevo que llega en la respuesta.
- `password` y `email/verify` aceptan `remember` (opcional). Si es `true`, el token nuevo dura 30 días, igual que una sesión con "Recordar sesión".
- Los correos salen por SMTP si están definidas `REFUGIO_SMTP_HOST`, `REFUGIO_SMTP_PORT`, `REFUGIO_SMTP_USER`, `REFUGIO_SMTP_PASSWORD` y `REFUGIO_MAIL_FROM`. Si no, se escriben en la consola del servidor.
- Al arrancar, la API agrega las columnas nuevas a `users` sin borrar datos.

## 23 de diciembre de 2026 · Gestión de cuentas para el escritorio (RC-18)

Compatible: se agregan rutas. Todas exigen `Authorization: Bearer` de un administrador (401 sin sesión, 403 con rol de usuario).

- `GET /api/admin/users-page`: `q`, `id_filter`, `name`, `email`, `role` (filtros, sin distinguir tildes ni mayúsculas), `sort` (`id`, `name`, `email`, `role`), `descending`, `limit` (1–50) y `offset`. Responde `{"items": [{"id", "name", "email", "role"}], "total": n}`.
- `POST /api/admin/users` `{"name", "email", "consent": true}` → **201**. Crea una cuenta con rol de usuario y envía a la persona un enlace para crear su contraseña; **422** sin `consent`, **409** si el correo existe.
- `PUT /api/admin/users/{id}` `{"name", "email"}`: solo cambia el nombre. Un correo distinto responde **403**, para que el administrador no pueda apropiarse de la cuenta.
- `DELETE /api/admin/users/{id}`: borra la cuenta y todos sus datos.
- Las cuentas administradoras no se pueden editar ni eliminar (**403**).
- El escritorio deja de llamar a `POST /api/auth/logout` y `PUT /api/auth/me`, que no existen: cierra la sesión en el equipo y usa `PATCH /api/auth/me`.
- `POST /api/auth/reset-password` ahora cierra las sesiones abiertas, anula los demás enlaces y cancela un cambio de correo pendiente. Los clientes no cambian: un token anterior responde 401.
- Los enlaces de los correos incluyen el dominio (`REFUGIO_PUBLIC_URL`).
