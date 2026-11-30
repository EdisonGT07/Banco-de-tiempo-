# Pasaporte de Saberes

Proyecto full-stack: backend en Spring Boot (Java) y frontend en React + Vite.

---

## Requisitos previos

| Herramienta | Versión mínima |
|-------------|---------------|
| Java JDK    | 21            |
| Node.js     | 22.12         |
| npm         | incluido con Node |
| Maven       | no hace falta instalarlo, el proyecto trae `mvnw` |

---

## Variables de entorno

Deben estar configuradas en las **variables de entorno del sistema** (o de usuario) de Windows.  
En PowerShell, para configurarlas de forma permanente:

```powershell
[System.Environment]::SetEnvironmentVariable("NOMBRE", "valor", "User")
```

### Base de datos (Supabase)

| Variable             | Descripción                              |
|----------------------|------------------------------------------|
| `SUPABASE_DB_URL`    | URL JDBC de la base de datos PostgreSQL  |
| `SUPABASE_DB_USER`   | Usuario de la base de datos              |
| `SUPABASE_DB_PASSWORD` | Contraseña de la base de datos         |

### Seguridad

| Variable             | Descripción                                                        |
|----------------------|--------------------------------------------------------------------|
| `JWT_SECRET_BASE64`  | Clave secreta para firmar tokens JWT (Base64, mínimo 64 bytes)     |
| `DOC_PEPPER`         | Secreto HMAC para documentos (Base64, 32 bytes)                    |
| `FIRMA_CLAVE`        | Secreto para firma de credenciales (Base64, 32 bytes)              |

> ⚠️ Estos tres secretos deben ser **iguales en todas las máquinas del equipo**.
> Compartirlos solo por canales privados; nunca subirlos a un repositorio público.

#### Valores del equipo

Solicita los valores a un miembro del equipo por un canal privado (no los compartas por aquí).

```powershell
[System.Environment]::SetEnvironmentVariable("JWT_SECRET_BASE64", "<valor-secreto>", "User")
[System.Environment]::SetEnvironmentVariable("DOC_PEPPER", "<valor-secreto>", "User")
[System.Environment]::SetEnvironmentVariable("FIRMA_CLAVE", "<valor-secreto>", "User")
```

### Parámetros de negocio

| Variable                                      | Ejemplo   | Descripción                                      |
|-----------------------------------------------|-----------|--------------------------------------------------|
| `PASAPORTE_BONO_INICIAL`                      | `5.00`    | Horas de bono al registrarse                     |
| `PASAPORTE_VIGENCIA_HANDSHAKE`                | `PT30M`   | Tiempo máximo para confirmar inicio de sesión    |
| `PASAPORTE_RATING_MINIMO_VALIDACION`          | `3.0`     | Rating mínimo para validar un pasaporte          |
| `PASAPORTE_APRENDICES_MINIMOS_VALIDACION`     | `3`       | Aprendices mínimos para validar un pasaporte     |

Los valores de la tabla son ejemplos de desarrollo y deben coincidir con las reglas
acordadas por el equipo. Para guardarlos en las variables de usuario de Windows:

```powershell
[System.Environment]::SetEnvironmentVariable("PASAPORTE_BONO_INICIAL", "5.00", "User")
[System.Environment]::SetEnvironmentVariable("PASAPORTE_VIGENCIA_HANDSHAKE", "PT30M", "User")
[System.Environment]::SetEnvironmentVariable("PASAPORTE_RATING_MINIMO_VALIDACION", "3.0", "User")
[System.Environment]::SetEnvironmentVariable("PASAPORTE_APRENDICES_MINIMOS_VALIDACION", "3", "User")
```

### CORS

`CORS_ORIGINS` debe enumerar los orígenes locales exactos del frontend (host y puerto).
La configuración cubre Vite en los puertos `5173` y `5174`, usando `localhost` o
`127.0.0.1`:

```powershell
[System.Environment]::SetEnvironmentVariable(
    "CORS_ORIGINS",
    "http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173,http://127.0.0.1:5174",
    "User"
)
```

Después de cambiar esta variable, reinicia las terminales y Spring Boot para que el
backend herede la configuración. No uses `*` como origen permitido.

### Opcionales (funcionalidades extra)

| Variable                        | Descripción                                 |
|---------------------------------|---------------------------------------------|
| `SUPABASE_URL`                  | URL base del proyecto Supabase (storage)    |
| `SUPABASE_STORAGE_BUCKET`       | Bucket para evidencias (default: evidencias)|
| `SUPABASE_SERVICE_ROLE_KEY`     | Service role key de Supabase                |
| `SMTP_HOST`                     | Servidor SMTP para notificaciones           |
| `SMTP_PORT`                     | Puerto SMTP (default: 587)                  |
| `SMTP_USERNAME`                 | Usuario SMTP                                |
| `SMTP_PASSWORD`                 | Contraseña SMTP                             |

---

## Correr el proyecto

Desde la raíz del proyecto, abre PowerShell y ejecuta:

```powershell
.\start.ps1
```

El script valida las variables requeridas, abre dos ventanas y elige puertos libres:
`8080` o `8081` para Spring Boot, y `5173` o `5174` para Vite. También configura el
proxy de Vite para apuntar al puerto elegido para el backend y permite los orígenes
locales exactos del frontend.

> Si PowerShell bloquea la ejecución de scripts, corre esto una sola vez:
> ```powershell
> Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
> ```

### O manualmente (una terminal por proceso)

```powershell
# Backend
cd pasaporte-saberes
.\mvnw.cmd spring-boot:run

# Frontend (otra terminal)
cd frontend
npm install      # solo la primera vez
npm run dev
```

El proxy del frontend (`VITE_API_PROXY_TARGET` en `frontend/.env`) debe apuntar al
mismo puerto donde escucha Spring Boot. Si el backend se inicia en `8081`, cambia el
destino del proxy a `http://localhost:8081` y reinicia Vite; si ambos usan `8080`, no
se requiere ajuste.

---

## Swagger UI

Con el backend corriendo, la documentación de la API está en:

```
http://localhost:8080/swagger-ui.html
```

---

## Perfil de persona e historial de clases

Las cuentas de tipo **Persona** pueden abrir su perfil desde el bloque con su nombre y
correo, en la parte inferior de la barra lateral. En pantallas pequeñas también hay un
acceso al perfil en la barra superior.

Desde el perfil se puede actualizar el nombre, la zona y el estrato. El correo, la fecha
de nacimiento y el documento no se pueden editar desde esta pantalla. La sección de
historial muestra las clases completadas como aprendiz o tutor, ordenadas de la más
reciente a la más antigua. Si no existen clases completadas, la API responde `200 OK`
con una lista vacía y la pantalla muestra un mensaje informativo.

La API obtiene la identidad desde el JWT; no acepta un ID de persona enviado por el
cliente para seleccionar el perfil o el historial:

| Método | Ruta | Propósito |
|--------|------|-----------|
| `PUT` | `/api/v1/cuentas/me` | Actualizar nombre, zona y estrato del perfil autenticado |
| `GET` | `/api/v1/sesiones/me/historial` | Consultar las clases completadas de la persona autenticada |
