# Refugio

Proyecto ACA de Calidad de Software · Ingeniería de Sistemas · CUN

Refugio es una aplicación para manejar el estrés del día a día. Registras cómo te sientes, te recomienda ejercicios de respiración, calma o movimiento suave, los haces con una guía animada y, si quieres, escribes en un diario privado que se guarda cifrado. También tiene un botón SOS con líneas de ayuda.

> Refugio es una herramienta de bienestar. **No reemplaza la ayuda profesional.**

## Qué hay en el repositorio

| Carpeta | Qué es | Tecnología | Responsable |
|---|---|---|---|
| `backend/` | API REST que usan las tres aplicaciones | Python, FastAPI, SQLAlchemy, PostgreSQL | Juan Diego Domínguez |
| `web/` | Sitio web (lo sirve la misma API) | HTML, CSS, JavaScript | Juan Diego Domínguez |
| `desktop/` | Aplicación de escritorio para el administrador | Java 17, Swing | Jackson Alexis Londoño |
| `mobile/` | Aplicación Android | Kotlin, Jetpack Compose | Santiago Velasco |
| `docs/` | UML, plan de pruebas, métricas, defectos y capturas | | Todos |
| `entregables/` | Ejecutables listos para usar (`.jar` y `.apk`) | | Jackson Londoño y Santiago Velasco |

Las tres aplicaciones necesitan la API encendida, así que ese es siempre el primer paso.

## 1. API y sitio web

Necesitas Python 3.11 o superior y PostgreSQL 16 o superior. En Mac lo más fácil es [Postgres.app](https://postgresapp.com); en Windows, el instalador de postgresql.org.

```bash
cd backend
python -m venv .venv
source .venv/bin/activate          # en Windows: .venv\Scripts\activate
pip install -r requirements.txt
createdb refugio                   # solo la primera vez
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Con eso queda:

- El sitio web en http://localhost:8000
- La documentación de la API en http://localhost:8000/docs
- Una cuenta de administrador para probar: `admin@refugio.app` / `Admin1234`

La primera vez que arranca, la API crea las tablas, carga los ejercicios y genera sus llaves en `backend/data/`. Esa carpeta no se sube al repositorio.

Algunas variables de entorno útiles:

| Variable | Para qué |
|---|---|
| `REFUGIO_DATABASE_URL` | Conectarse a otra base, por ejemplo `postgresql+psycopg://usuario:clave@host:5432/refugio` |
| `REFUGIO_PUBLIC_URL` | Dirección pública del sitio para los enlaces de los correos (por defecto `http://localhost:8000`) |
| `REFUGIO_ADMIN_EMAIL`, `REFUGIO_ADMIN_PASSWORD` | Cambiar la cuenta de administrador antes de publicar |
| `REFUGIO_SMTP_HOST`, `REFUGIO_SMTP_PORT`, `REFUGIO_SMTP_USER`, `REFUGIO_SMTP_PASSWORD`, `REFUGIO_MAIL_FROM` | Enviar correos de verdad (recuperar contraseña, cambiar correo). Sin ellas, los correos aparecen en la consola del servidor |

### Pruebas

```bash
pip install -r requirements-dev.txt
pytest --cov=app                   # usa una base SQLite temporal
```

Para correrlas contra PostgreSQL, crea una base aparte (`createdb refugio_test`) y usa:

```bash
REFUGIO_TEST_DATABASE_URL=postgresql+psycopg://localhost/refugio_test pytest
```

Las pruebas de la web necesitan Node 22 o superior (con versiones anteriores `node --test` no reconoce el patrón de archivos) y se corren desde la raíz del repositorio:

```bash
node --test "web/tests/*.test.mjs"
```

Los cambios que tuvo la API durante el proyecto están en [docs/cambios-api.md](docs/cambios-api.md).

## 2. Aplicación de escritorio

Necesitas Java 17 o superior y la API encendida.

```bash
java -jar entregables/refugio-desktop.jar
```

Entra con la cuenta de administrador. Desde ahí se ven los indicadores, se administran el catálogo de ejercicios y las cuentas de usuario (al crear una se confirma la autorización de la persona, que recibe un enlace para poner su propia contraseña; su correo solo lo cambia ella), se edita el perfil propio (el cambio de correo se confirma con un código), se cambia la contraseña y se exporta un reporte en CSV.

En la pantalla de acceso, **¿Olvidaste tu contraseña?** pide el enlace de recuperación y permite crear la contraseña nueva pegando ese enlace. **Servidor** cambia la dirección de la API (por defecto `http://localhost:8000`). Sin SMTP configurado, el enlace y los códigos aparecen en la consola del servidor.

Para compilarla desde el código: `cd desktop && ./build.sh` (en Windows, con Git Bash).

## 3. Aplicación móvil

1. Abre la carpeta `mobile/` en Android Studio y espera a que Gradle sincronice.
2. En el emulador la app busca la API en `http://10.0.2.2:8000`, que es el computador.
3. En un celular de verdad: conecta el celular a la misma red Wi-Fi, arranca la API con `--host 0.0.0.0` y escribe `http://IP-DEL-COMPUTADOR:8000` en la pantalla de acceso.
4. El instalador está en `entregables/Refugio.apk`. Para generarlo de nuevo: `./gradlew assembleRelease`.
5. Pruebas: `./gradlew test`.

## Seguridad

- Las contraseñas se guardan con bcrypt y las sesiones usan JWT (8 horas, o 30 días con "Recordar sesión").
- El título y el texto del diario se guardan cifrados.
- Cada persona solo ve sus propios datos. El administrador ve totales y, para gestionar cuentas, nombre, correo y rol; nunca el diario, los ánimos ni los favoritos.
- Después de 5 intentos fallidos, el inicio de sesión se bloquea 15 minutos.
- Cambiar o restablecer la contraseña, o cambiar el correo, cierra las sesiones abiertas en otros dispositivos.
- Cualquiera puede descargar sus datos o borrar su cuenta desde Mi espacio (Ley 1581 de 2012).
- Para publicarla en internet, la API debe ir detrás de HTTPS.

## Líneas de ayuda del botón SOS

- **106:** orientación en salud mental, gratis y las 24 horas.
- **123:** emergencias.

## Documentación

- `docs/uml/`: casos de uso, componentes, clases, secuencia, entidad-relación y despliegue.
- `docs/pruebas/`: plan de pruebas (ISO/IEC/IEEE 29119), resultados y capturas.
- `docs/metricas/`: complejidad, mantenibilidad, duplicación, defectos, cambios de requisitos y plan del proyecto. Se regeneran con `python docs/metricas/generar_metricas.py`.
